package ru.givler.mbo.client.gui;

import org.apache.logging.log4j.LogManager;

/** One stack per stalled loading frame, collected off the render thread. */
final class LoadingStalls implements Runnable {
    private final Thread client = Thread.currentThread();
    private volatile long lastDraw = System.nanoTime();
    private volatile String phase = "startup";
    private volatile boolean done;

    void start() {
        Thread watcher = new Thread(this, "MBO loading diagnostics");
        watcher.setDaemon(true);
        watcher.start();
    }

    void draw(String next) {
        phase = next;
        lastDraw = System.nanoTime();
    }

    void stop() { done = true; }

    @Override public void run() {
        long started = lastDraw, sampled = 0;
        int reports = 0;
        while (!done && reports < 16 && client.isAlive() && System.nanoTime() - started < 150_000_000_000L) {
            try {
                Thread.sleep(100);
            } catch (InterruptedException stop) {
                return;
            }
            long frame = lastDraw;
            long wait = System.nanoTime() - frame;
            if (done || frame == sampled || wait < 200_000_000L) continue;
            String stage = phase;
            StackTraceElement[] trace = client.getStackTrace();
            if (done || frame != lastDraw || trace.length == 0) continue;
            sampled = frame;
            reports++;
            StringBuilder message = new StringBuilder();
            for (int i = 0; i < Math.min(18, trace.length); i++) {
                if (i > 0) message.append(" <- ");
                message.append(trace[i]);
            }
            LogManager.getLogger("MBO").info("Loading stall after {} ({} ms): {}", stage,
                    wait / 1_000_000L, message);
        }
    }
}
