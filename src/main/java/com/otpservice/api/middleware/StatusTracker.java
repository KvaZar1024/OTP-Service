package com.otpservice.api.middleware;

public class StatusTracker {

    private static final ThreadLocal<Integer> STATUS = new ThreadLocal<>();

    public static void set(int status) {
        STATUS.set(status);
    }

    public static int get() {
        Integer status = STATUS.get();
        return (status != null) ? status : 0;
    }

    public static void clear() {
        STATUS.remove();
    }
}
