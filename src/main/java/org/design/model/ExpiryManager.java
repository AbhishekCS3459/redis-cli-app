package org.design.model;

import org.design.model.Entry;
import org.design.model.ExpiringKey;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.DelayQueue;

public class ExpiryManager {

    private final DelayQueue<ExpiringKey> expiryQueue =
            new DelayQueue<>();

    private final ConcurrentHashMap<String, Entry> store;

    public ExpiryManager(ConcurrentHashMap<String, Entry> store) {
        this.store = store;
        startCleanerThread();
    }

    public void addExpiry(ExpiringKey expiringKey) {
        expiryQueue.offer(expiringKey);
    }

    public void clear() {
        expiryQueue.clear();
    }

    private void startCleanerThread() {

        Thread cleaner = new Thread(() -> {

            while (true) {

                try {

                    ExpiringKey key = expiryQueue.take();

                    store.computeIfPresent(
                            key.getKey(),
                            (k, entry) -> {

                                if (entry.getVersion()
                                        == key.getVersion()
                                        && entry.isExpired()) {
                                    return null;
                                }

                                return entry;
                            });

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

        });

        cleaner.setDaemon(true);
        cleaner.start();
    }
}
