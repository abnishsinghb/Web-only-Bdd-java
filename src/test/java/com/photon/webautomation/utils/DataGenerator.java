package com.photon.webautomation.utils;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;

/**
 * UNIQUE, SYNTHETIC test data.
 *
 * The uniqueness recipe matters: thread id + epoch millis + a counter. Without the
 * thread id, two parallel scenarios generate the same "unique" reference within
 * the same millisecond and you get an intermittent duplicate-key failure that
 * looks like a product bug for a week.
 *
 * SYNTHETIC ONLY. A copy of production data in a test environment is a data
 * protection breach, regardless of how convenient it is.
 */
public final class DataGenerator {

    private static final AtomicLong SEQ = new AtomicLong();

    private DataGenerator() {
    }

    private static String unique() {
        return Thread.currentThread().threadId() + "" + System.currentTimeMillis() % 100000
                + SEQ.incrementAndGet();
    }

    public static String orderReference() {
        return "ORD" + unique();
    }

    public static String accountNumber() {
        return "ACC" + unique();
    }

    public static String email() {
        return "qa.auto+" + unique() + "@example.com";
    }

    public static String firstName() {
        String[] names = {"Priya", "Arjun", "Meera", "Rohit", "Sana", "Vikram"};
        return names[ThreadLocalRandom.current().nextInt(names.length)];
    }

    public static String postcode() {
        return "SW1A " + ThreadLocalRandom.current().nextInt(1, 9) + "AA";
    }

    public static int quantity(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max + 1);
    }
}
