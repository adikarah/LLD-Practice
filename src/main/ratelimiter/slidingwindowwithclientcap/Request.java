package main.ratelimiter.slidingwindowwithclientcap;

import java.util.UUID;

public record Request(UUID requestId, long timeStamp) {
}
