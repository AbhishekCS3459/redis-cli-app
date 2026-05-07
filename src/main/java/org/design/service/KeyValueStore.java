package org.design.service;

import org.design.model.Entry;
import org.design.model.ExpiringKey;
import org.design.model.ExpiryManager;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class KeyValueStore {

    private final ConcurrentHashMap<String, Entry> store =
            new ConcurrentHashMap<>();

    private final AtomicLong versionGenerator =
            new AtomicLong(0);

    private final ExpiryManager expiryManager =
            new ExpiryManager(store);

    public String set(String key, String value) {

        long version = versionGenerator.incrementAndGet();

        store.put(key,
                new Entry(value, -1, version));

        return "OK";
    }

    public String get(String key) {

        Entry entry = store.get(key);

        if (entry == null) {
            return null;
        }

        if (entry.isExpired()) {
            store.remove(key);
            return null;
        }

        return entry.getValue();
    }

    public int expire(String key, long seconds) {
        if (seconds < 0) {
            throw new IllegalArgumentException("seconds must be >= 0");
        }

        Entry oldEntry = store.get(key);

        if (oldEntry == null || oldEntry.isExpired()) {
            store.remove(key, oldEntry);
            return 0;
        }

        long expiryTime =
                System.currentTimeMillis()
                        + seconds * 1000;

        long version = versionGenerator.incrementAndGet();

        Entry newEntry =
                new Entry(
                        oldEntry.getValue(),
                        expiryTime,
                        version
                );

        store.put(key, newEntry);

        expiryManager.addExpiry(
                new ExpiringKey(
                        key,
                        expiryTime,
                        version
                )
        );

        return 1;
    }

    public long ttl(String key) {
        Entry entry = store.get(key);

        if (entry == null) {
            return -2;
        }

        if (entry.isExpired()) {
            store.remove(key, entry);
            return -2;
        }

        if (entry.getExpiryMillis() == -1) {
            return -1;
        }

        long remainingMillis =
                entry.getExpiryMillis() - System.currentTimeMillis();

        if (remainingMillis <= 0) {
            store.remove(key, entry);
            return -2;
        }

        return (remainingMillis + 999) / 1000;
    }

    public long incr(String key) {

        Entry result = store.compute(key,
                (k, oldEntry) -> {
                    long current;
                    long expiryMillis;

                    if (oldEntry == null || oldEntry.isExpired()) {
                        current = 0;
                        expiryMillis = -1;
                    } else {
                        try {
                            current = Long.parseLong(oldEntry.getValue());
                        } catch (NumberFormatException e) {
                            throw new IllegalStateException(
                                    "Value is not an integer");
                        }
                        expiryMillis = oldEntry.getExpiryMillis();
                    }

                    long version = versionGenerator.incrementAndGet();

                    return new Entry(
                            String.valueOf(current + 1),
                            expiryMillis,
                            version
                    );
                });

        return Long.parseLong(result.getValue());
    }

    public long decr(String key) {
        Entry result = store.compute(key,
                (k, oldEntry) -> {
                    if (oldEntry == null || oldEntry.isExpired()) {
                        throw new IllegalStateException("Key does not exist");
                    }

                    long current;
                    try {
                        current = Long.parseLong(oldEntry.getValue());
                    } catch (NumberFormatException e) {
                        throw new IllegalStateException(
                                "Value is not an integer");
                    }

                    long version = versionGenerator.incrementAndGet();
                    return new Entry(
                            String.valueOf(current - 1),
                            oldEntry.getExpiryMillis(),
                            version
                    );
                });

        return Long.parseLong(result.getValue());
    }

    public int del(String key) {

        Entry removed = store.remove(key);

        if (removed == null) {
            return 0;
        }

        return 1;
    }

    public List<String> allKeys() {

        List<String> keys = new ArrayList<>();

        for (String key : store.keySet()) {

            Entry entry = store.get(key);

            if (entry == null) {
                continue;
            }

            if (entry.isExpired()) {
                store.remove(key, entry);
            } else {
                keys.add(key);
            }
        }

        return keys;
    }

    public String flushAll() {

        store.clear();
        expiryManager.clear();

        return "OK";
    }
}