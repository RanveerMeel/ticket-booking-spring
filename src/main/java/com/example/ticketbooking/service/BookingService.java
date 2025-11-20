package com.example.ticketbooking.service;

import com.example.ticketbooking.model.Ticket;
import com.example.ticketbooking.repo.TicketRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
public class BookingService {

    private final TicketRepository ticketRepo;
    private final RedissonClient redisson;
    private final Counter successCounter;
    private final Counter failCounter;
    private final Timer lockTimer;

    public BookingService(TicketRepository ticketRepo, RedissonClient redisson, MeterRegistry registry) {
        this.ticketRepo = ticketRepo;
        this.redisson = redisson;
        this.successCounter = Counter.builder("tickets.purchased.success").register(registry);
        this.failCounter = Counter.builder("tickets.purchased.fail").register(registry);
        this.lockTimer = Timer.builder("tickets.lock.acquire.time").publishPercentiles(0.5, 0.95).register(registry);
    }

    @Transactional
    public synchronized String purchase(Long ticketId, String buyer) throws Exception {
        String lockName = "lock:ticket:" + ticketId;
        RLock lock = redisson.getLock(lockName);
        boolean acquired = false;
        // use lockTimer to record time waiting for lock
        long start = System.nanoTime();
        try {
            // try to acquire lock with wait time 5s and lease time 10s.
            // Redisson's lock (without leaseTime) uses watchdog to auto-extend.
            acquired = lock.tryLock(5, 10, TimeUnit.SECONDS);
            long waitMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            lockTimer.record(Duration.ofMillis(Math.max(0, waitMs)));
            if (!acquired) {
                failCounter.increment();
                return "LOCKED";
            }

            Optional<Ticket> tOpt = ticketRepo.findById(ticketId);
            if (tOpt.isEmpty()) {
                failCounter.increment();
                return "NOT_FOUND";
            }
            Ticket t = tOpt.get();
            if (t.getSold()) {
                failCounter.increment();
                return "ALREADY_SOLD";
            }
            t.setSold(true);
            ticketRepo.save(t);
            successCounter.increment();
            return "PURCHASED";
        } finally {
            if (acquired && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }
}
