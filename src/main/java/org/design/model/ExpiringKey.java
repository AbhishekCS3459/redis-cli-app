package org.design.model;

import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;

public class ExpiringKey implements Delayed {

    private final String key;
    private final long expiryMillis;
    private final long version;

    public ExpiringKey(String key,
                       long expiryMillis,
                       long version) {
        this.key = key;
        this.expiryMillis = expiryMillis;
        this.version = version;
    }

    public String getKey() {
        return key;
    }

    public long getVersion() {
        return version;
    }

    @Override
    public long getDelay(TimeUnit unit) {
        long delay = expiryMillis - System.currentTimeMillis();
        return unit.convert(delay, TimeUnit.MILLISECONDS);
    }

    @Override
    public int compareTo(Delayed o) {
        ExpiringKey other = (ExpiringKey) o;
        return Long.compare(this.expiryMillis,
                other.expiryMillis);
    }
}
