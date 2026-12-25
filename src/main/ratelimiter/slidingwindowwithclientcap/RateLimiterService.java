package main.ratelimiter.slidingwindowwithclientcap;

import main.ratelimiter.RateLimiter;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

public class RateLimiterService {
    private final ConcurrentHashMap<UUID, RateLimiter> userLimiters = new ConcurrentHashMap<>();
    private final Function<UUID, RateLimiter> limiterFactory;

    // Factory lets you plug in SlidingWindow, TokenBucket, or per-user configs
    public RateLimiterService(Function<UUID, RateLimiter> limiterFactory) {
        this.limiterFactory = Objects.requireNonNull(limiterFactory, "limiterFactory must not be null");
    }

    public boolean allowAccess(UUID userId, UUID requestId) {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(requestId, "requestId must not be null");

        RateLimiter limiter = userLimiters.computeIfAbsent(userId, limiterFactory);
        return limiter.grantAccess(requestId);

    }
}
