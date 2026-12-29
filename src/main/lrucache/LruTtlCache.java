package main.lrucache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class LruTtlCache<K, V> implements Cache<K, V> {


    private record CacheEntry<V>(V value, long expiryTime) {
        boolean isExpired(long currTime) {
            return currTime - expiryTime >= 0;
        }
    }

    private final int capacity;
    private final Map<K, CacheEntry<V>> map;
    private final Object lock = new Object();

    public LruTtlCache(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be > 0");
        }
        this.capacity = capacity;
        // accessOrder = true moves accessed entries to the MRU tail on get() & put()
        this.map = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, CacheEntry<V>> eldest) {
                return size() > LruTtlCache.this.capacity;
            }
        };
    }

    @Override
    public Optional<V> get(K key) {
        Objects.requireNonNull(key, "key must not be null");
        synchronized (lock) {

            CacheEntry<V> entry = map.get(key);
            if (entry == null) {
                return Optional.empty();
            }
            if (entry.isExpired(System.nanoTime())) {
                map.remove(key); // lazy expiry
                return Optional.empty();
            }
            return Optional.of(entry.value());
        }
    }

    @Override
    public void put(K key, V value, long ttlInMillis) {
        Objects.requireNonNull(key, "key must not be null");
        Objects.requireNonNull(value, "value must not be null");
        if (ttlInMillis <= 0) {
            throw new IllegalArgumentException("ttlMillis must be > 0");
        }

        long now = System.nanoTime();
        long expiresAt = now + TimeUnit.MILLISECONDS.toNanos(ttlInMillis);

        synchronized (lock) {

            // If full and inserting a brand-new key, drop already-expired items first
            // so we don't evict a valid LRU entry unnecessarily.
            if (!map.containsKey(key) && map.size() >= capacity) {
                purgeExpiredLocked(now);
            }
            map.put(key, new CacheEntry<>(value, expiresAt));
        }

    }

    @Override
    public void remove(K key) {
        Objects.requireNonNull(key, "key must not be null");
        synchronized (lock) {
            map.remove(key);
        }
    }

    @Override
    public int size() {
        synchronized (lock) {
            purgeExpiredLocked(System.nanoTime());
            return map.size();
        }
    }

    @Override
    public void clear() {
        synchronized (lock) {
            map.clear();
        }

    }

    // Optional: call from a ScheduledExecutorService for proactive cleanup
    public void purgeExpired() {
        synchronized (lock) {
            purgeExpiredLocked(System.nanoTime());
        }
    }

    private void purgeExpiredLocked(long nowNanos) {
        map.entrySet().removeIf(entry -> entry.getValue().isExpired(nowNanos));
    }
}
