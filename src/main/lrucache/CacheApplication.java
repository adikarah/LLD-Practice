package main.lrucache;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class CacheApplication {
    public static void main(String[] args) throws InterruptedException {
        Cache<String, String> cache = new LruTtlCache<>(2);

        // 1. Test LRU eviction
        cache.put("A", "alpha", 5_000);
        cache.put("B", "beta", 5_000);
        cache.get("A");                 // A becomes MRU; B is now LRU
        cache.put("C", "gamma", 5_000); // Evicts B

        System.out.println("A (expect alpha): " + cache.get("A"));
        System.out.println("B (expect empty): " + cache.get("B"));
        System.out.println("C (expect gamma): " + cache.get("C"));

        // 2. Test TTL expiry
        cache.put("T", "temp", 200);
        Thread.sleep(250);
        System.out.println("T after TTL (expect empty): " + cache.get("T"));

        // 3. Quick concurrent smoke test
        Cache<Integer, Integer> concurrentCache = new LruTtlCache<>(100);
        ExecutorService pool = Executors.newFixedThreadPool(16);
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < 16; i++) {
            int threadId = i;
            pool.execute(() -> {
                try {
                    start.await();
                    for (int k = 0; k < 500; k++) {
                        concurrentCache.put((threadId * 10 + k) % 150, k, 5_000);
                        concurrentCache.get((threadId * 10 + k) % 150);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        start.countDown();
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("Final size (expect <= 100): " + concurrentCache.size());
    }
}
