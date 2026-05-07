package org.design.model;


public class Entry {

    private final String value;
    private final long expiryMillis;
    private final long version;

    public Entry(String value, long expiryMillis, long version) {
        this.value = value;
        this.expiryMillis = expiryMillis;
        this.version = version;
    }

    public String getValue() {
        return value;
    }

    public long getExpiryMillis() {
        return expiryMillis;
    }

    public long getVersion() {
        return version;
    }

    public boolean isExpired() {
        return expiryMillis != -1 &&
                System.currentTimeMillis() >= expiryMillis;
    }
}
