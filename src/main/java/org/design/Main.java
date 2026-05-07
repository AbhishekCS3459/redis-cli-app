package org.design;

import org.design.model.KeyValueStore;

import java.util.List;
import java.util.Locale;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        KeyValueStore store = new KeyValueStore();
        Scanner scanner = new Scanner(System.in);

        System.out.println("MiniRedis CLI started. Type EXIT to quit.");

        while (true) {
            if (!scanner.hasNextLine()) {
                break;
            }

            String rawLine = scanner.nextLine().trim();
            if (rawLine.isEmpty()) {
                continue;
            }

            if ("EXIT".equalsIgnoreCase(rawLine)) {
                System.out.println("BYE");
                break;
            }

            String[] parts = rawLine.split("\\s+", 3);
            String command = parts[0].toUpperCase(Locale.ROOT);

            try {
                switch (command) {
                    case "SET" -> {
                        ensureArity(parts, 3, "SET key value");
                        System.out.println(store.set(parts[1], parts[2]));
                    }
                    case "GET" -> {
                        ensureArity(parts, 2, "GET key");
                        String value = store.get(parts[1]);
                        System.out.println(value == null ? "null" : value);
                    }
                    case "DEL" -> {
                        ensureArity(parts, 2, "DEL key");
                        System.out.println(store.del(parts[1]));
                    }
                    case "EXPIRE" -> {
                        ensureArity(parts, 3, "EXPIRE key seconds");
                        long seconds = Long.parseLong(parts[2]);
                        System.out.println(store.expire(parts[1], seconds));
                    }
                    case "TTL" -> {
                        ensureArity(parts, 2, "TTL key");
                        System.out.println(store.ttl(parts[1]));
                    }
                    case "INCR" -> {
                        ensureArity(parts, 2, "INCR key");
                        System.out.println(store.incr(parts[1]));
                    }
                    case "DECR" -> {
                        ensureArity(parts, 2, "DECR key");
                        System.out.println(store.decr(parts[1]));
                    }
                    case "ALLKEYS" -> {
                        ensureArity(parts, 1, "ALLKEYS");
                        List<String> keys = store.allKeys();
                        System.out.println(keys);
                    }
                    case "FLUSHALL" -> {
                        ensureArity(parts, 1, "FLUSHALL");
                        System.out.println(store.flushAll());
                    }
                    default -> System.out.println("ERR unknown command");
                }
            } catch (Exception e) {
                System.out.println("ERR " + e.getMessage());
            }
        }
    }

    private static void ensureArity(String[] parts,
                                    int expected,
                                    String usage) {
        if (parts.length != expected) {
            throw new IllegalArgumentException("Usage: " + usage);
        }
    }
}