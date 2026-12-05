package com.aether.app;

public final class AetherNative {
    static {
        System.loadLibrary("aether");
    }

    private AetherNative() {}

    public static native String version();
    public static native String identityOpen(String payload);
    public static native String identitySummary(long id);
    public static native String scanStart(long identityId, String payload);
    public static native String tunnelStart(long identityId, String payload);
    public static native String jobPoll(long jobId);
    public static native String jobCancel(long jobId);
    public static native String jobFree(long jobId);
    public static native String identityFree(long identityId);
}
