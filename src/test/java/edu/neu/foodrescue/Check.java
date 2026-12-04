package edu.neu.foodrescue;

import java.util.Objects;

/**
 * Tiny assertion helpers in plain Java (no test framework).
 * A failed check throws AssertionError, which RunAllChecks reports as FAIL.
 */
public final class Check {

    /** Code that is expected to throw. */
    @FunctionalInterface
    public interface Action {
        void run() throws Throwable;
    }

    private Check() { }

    public static void assertTrue(boolean condition) { assertTrue(condition, "expected true"); }

    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void assertFalse(boolean condition) { assertFalse(condition, "expected false"); }

    public static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    public static void assertNull(Object value) { assertNull(value, "expected null"); }

    public static void assertNull(Object value, String message) {
        assertTrue(value == null, message + " (was " + value + ")");
    }

    public static void assertNotNull(Object value) { assertNotNull(value, "expected a value"); }

    public static void assertNotNull(Object value, String message) {
        assertTrue(value != null, message);
    }

    public static void assertEquals(Object expected, Object actual) { assertEquals(expected, actual, "values differ"); }

    public static void assertEquals(Object expected, Object actual, String message) {
        assertTrue(Objects.equals(expected, actual), message + ": expected <" + expected + "> but was <" + actual + ">");
    }

    public static void assertEquals(long expected, long actual) { assertEquals(expected, actual, "values differ"); }

    public static void assertEquals(long expected, long actual, String message) {
        assertTrue(expected == actual, message + ": expected <" + expected + "> but was <" + actual + ">");
    }

    public static void assertEquals(double expected, double actual) {
        assertTrue(Math.abs(expected - actual) < 1e-9, "expected <" + expected + "> but was <" + actual + ">");
    }

    public static void assertInstanceOf(Class<?> type, Object value) {
        assertTrue(type.isInstance(value), "expected a " + type.getSimpleName() + " but was "
                + (value == null ? "null" : value.getClass().getSimpleName()));
    }

    public static <T extends Throwable> T assertThrows(Class<T> type, Action action) {
        return assertThrows(type, action, "expected " + type.getSimpleName());
    }

    public static <T extends Throwable> T assertThrows(Class<T> type, Action action, String message) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return type.cast(t);
            }
            throw new AssertionError(message + ": expected " + type.getSimpleName() + " but got " + t, t);
        }
        throw new AssertionError(message + ": nothing was thrown");
    }
}
