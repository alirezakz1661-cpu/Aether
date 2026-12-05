package com.aether.app;

import android.content.Context;
import android.os.Process;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;

public final class CrashRecorder {
    private CrashRecorder() {}

    public static void install(Context context) {
        final File log = new File(context.getFilesDir(), "aether-crash.log");
        final Thread.UncaughtExceptionHandler previous =
            Thread.getDefaultUncaughtExceptionHandler();

        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                StringWriter trace = new StringWriter();
                error.printStackTrace(new PrintWriter(trace));
                try (FileWriter out = new FileWriter(log, true)) {
                    out.write("\nTHREAD: " + thread.getName() + "\n");
                    out.write(trace.toString());
                    out.write("\n");
                }
            } catch (Exception ignored) {}

            if (previous != null) previous.uncaughtException(thread, error);
            else Process.killProcess(Process.myPid());
        });
    }
}
