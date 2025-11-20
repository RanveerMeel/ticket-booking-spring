package com.example.ticketbooking.controller;

import com.example.ticketbooking.model.Ticket;
import com.example.ticketbooking.repo.TicketRepository;
import com.example.ticketbooking.service.BookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class BookingController {

    private final TicketRepository ticketRepo;
    private final BookingService bookingService;

    public BookingController(TicketRepository ticketRepo, BookingService bookingService) {
        this.ticketRepo = ticketRepo;
        this.bookingService = bookingService;
    }

    @GetMapping("/health")
    public ResponseEntity<?> health() {
        return ResponseEntity.ok("ok");
    }

    @GetMapping("/tickets")
    public List<Ticket> list() {
        return ticketRepo.findAll();
    }

    @PostMapping("/purchase")
    public ResponseEntity<?> purchase(@RequestBody PurchaseRequest req) throws Exception {
        String result = bookingService.purchase(req.ticketId, req.buyer);
        switch (result) {
            case "PURCHASED": return ResponseEntity.ok().body("purchased");
            case "ALREADY_SOLD": return ResponseEntity.status(400).body("already_sold");
            case "NOT_FOUND": return ResponseEntity.status(404).body("not_found");
            case "LOCKED": return ResponseEntity.status(423).body("locked");
            default: return ResponseEntity.status(500).body("error");
        }
    }

    public static class PurchaseRequest {
        public Long ticketId;
        public String buyer = "anonymous";
    }
}
