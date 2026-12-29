package main.lrucache;

import java.util.Optional;

public interface Cache<K, V> {

    Optional<V> get(K key);

    void put(K key, V value, long ttlInMillis);

    void remove(K key);

    int size();

    void clear();

}
