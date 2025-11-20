import requests
import threading
import time
import json
from concurrent.futures import ThreadPoolExecutor

BASE_URL = "http://localhost:8080"   # nginx load balancer port

ENDPOINT_GET_TICKETS = f"{BASE_URL}/tickets"
ENDPOINT_PURCHASE = f"{BASE_URL}/purchase"

THREADS = 200
REQUESTS_PER_THREAD = 100

metrics = {
    "tickets_success": 0,
    "tickets_fail": 0,
    "purchase_success": 0,
    "purchase_fail": 0
}

lock = threading.Lock()

def worker():
    for i in range(REQUESTS_PER_THREAD):
        # 1) GET /tickets
        try:
            r = requests.get(ENDPOINT_GET_TICKETS, timeout=2)
            with lock:
                if r.status_code == 200:
                    metrics["tickets_success"] += 1
                else:
                    metrics["tickets_fail"] += 1
        except:
            with lock:
                metrics["tickets_fail"] += 1

        # 2) POST /purchase
        try:
            body = { "ticketId": i, "buyer": "test-user" }
            r = requests.post(ENDPOINT_PURCHASE, json=body, timeout=2)
            with lock:
                if r.status_code == 200:
                    metrics["purchase_success"] += 1
                else:
                    metrics["purchase_fail"] += 1
        except:
            with lock:
                metrics["purchase_fail"] += 1


# ==========================
# RUN TEST
# ==========================
start = time.time()

with ThreadPoolExecutor(max_workers=THREADS) as ex:
    for _ in range(THREADS):
        ex.submit(worker)

end = time.time()
duration = end - start

# ==========================
# REPORT
# ==========================
total_requests = sum(metrics.values())

print("\n====== LOAD TEST REPORT ======")
print(f"Duration: {duration:.2f}s")
print(f"Total Requests: {total_requests}")
print(f"RPS: {total_requests / duration:.2f}")
print("\n--- Per Endpoint ---")
print("GET /tickets      -> Success:", metrics["tickets_success"], " Fail:", metrics["tickets_fail"])
print("POST /purchase    -> Success:", metrics["purchase_success"], " Fail:", metrics["purchase_fail"])
print("================================\n")