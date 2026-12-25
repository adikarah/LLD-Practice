package main.ratelimiter.slidingwindowwithclientcap;

import main.ratelimiter.RateLimiter;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class SlidingWindow implements RateLimiter {
    private final int windowCapacity;
    private final long timeWindowInSeconds;
    ArrayDeque<Request> windowQueue = new ArrayDeque<>();

    public SlidingWindow(int windowCapacity, int timeWindowInSeconds) {
        if (windowCapacity <= 0 || timeWindowInSeconds <= 0) {
            throw new IllegalArgumentException("Capacity and window must be positive");
        }
        this.windowCapacity = windowCapacity;
        this.timeWindowInSeconds = TimeUnit.SECONDS.toNanos(timeWindowInSeconds);
    }


    @Override
    public synchronized boolean grantAccess(UUID requestId) {
        Objects.requireNonNull(requestId, "requestId must not be null");
        long now = System.nanoTime();
        evictExpired(now);

        if (windowQueue.size() < windowCapacity) {
            windowQueue.offerLast(new Request(requestId, now));
            return true;
        }
        return false;
    }

    private void evictExpired(long now) {
        while (!windowQueue.isEmpty() && (now - windowQueue.peekFirst().timeStamp()) >= timeWindowInSeconds) {
            windowQueue.pollFirst();
        }
    }
}
