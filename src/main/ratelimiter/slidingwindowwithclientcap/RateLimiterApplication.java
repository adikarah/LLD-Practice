package main.ratelimiter.slidingwindowwithclientcap;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class RateLimiterApplication {

    public static void main(String[] args) throws InterruptedException {
        UUID userId1 = UUID.randomUUID();
        RateLimiterService rateLimiterService = new RateLimiterService(userId -> new SlidingWindow(5, 1));

        ExecutorService executorService = Executors.newFixedThreadPool(20);

        AtomicInteger allowed = new AtomicInteger();
        AtomicInteger blocked = new AtomicInteger();

        for (int i = 0; i < 20; i++) {
            UUID requestId = UUID.randomUUID();
            executorService.execute(() -> {
                boolean ok = rateLimiterService.allowAccess(userId1, requestId);
                if (ok) allowed.incrementAndGet();
                else blocked.incrementAndGet();
                System.out.println(Thread.currentThread().getName() + " -> " + "userId ->" + userId1 + " -> " + (ok ? "ALLOWED" : "BLOCKED"));
            });
        }

        executorService.shutdown();
        executorService.awaitTermination(5, TimeUnit.SECONDS); // add throws InterruptedException to main
        System.out.println("Total Allowed: " + allowed.get() + " | Blocked: " + blocked.get());

    }
}
