package com.autoheal.runner;

import com.autoheal.engine.AutoHealEngine;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Thread-scoped context linking a TestNG worker thread to its runId,
 * event sink, healing records, and cooperative stop flag.
 */
public final class ExecutionContextHolder {

    public record Context(
            String runId,
            String suiteName,
            String appVersion,
            String browser,
            boolean headless,
            boolean healingEnabled,
            AutoHealEngine.HealingEventSink eventSink,
            AtomicBoolean stopRequested,
            List<String> currentTestHealingIds,
            List<String> currentTestScreenshots
    ) {
        public void emit(String type, String message, Object payload) {
            if (eventSink != null) {
                eventSink.onEvent(type, message, payload);
            }
        }
    }

    private static final ThreadLocal<Context> CURRENT = new ThreadLocal<>();

    private ExecutionContextHolder() {
    }

    public static void set(Context ctx) {
        CURRENT.set(ctx);
    }

    public static Context get() {
        return CURRENT.get();
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static Context createDefault(String runId, String suiteName, String appVersion,
                                        String browser, boolean headless, boolean healingEnabled,
                                        AutoHealEngine.HealingEventSink sink) {
        return new Context(
                runId, suiteName, appVersion, browser, headless, healingEnabled,
                sink, new AtomicBoolean(false),
                new CopyOnWriteArrayList<>(), new CopyOnWriteArrayList<>()
        );
    }
}
