package ru.givler.mbo.client.gui;

import java.util.ArrayDeque;

public final class EntryChunkWarmupSmoke {
    public enum Update { INITIAL_BUILD, REBUILD }
    public static class FrameSection {
        Update update = Update.INITIAL_BUILD;
        boolean busy;
        int submitted = -1, built = -1;
        public boolean isDisposed() { return false; }
        public boolean isBuilt() { return false; }
        public int getLastSubmittedFrame() { return submitted; }
        public int getLastBuiltFrame() { return built; }
        public Object getBuildCancellationToken() { return busy ? this : null; }
        public Update getPendingUpdate() { return update; }
    }
    public static final class Section extends FrameSection {
        public int getLastSubmittedId() { return -1; }
        public int getLastBuiltId() { return -1; }
    }
    private final FrameSection[] sections = new FrameSection[10];
    private boolean shadow = true;
    public boolean isInShadowPass() { return shadow; }
    private FrameSection getRenderSection(int x, int y, int z) { return sections[x]; }

    public boolean built(int x, int y, int z) { return x != 4; }

    public static void run() throws Exception {
        EntryChunkWarmupSmoke manager = new EntryChunkWarmupSmoke();
        EntrySectionDiagnostics diagnostics = new EntrySectionDiagnostics();
        FrameSection older = manager.sections[0] = new FrameSection();
        if (diagnostics.unsubmitted(manager, 0, 0, 0) != older) throw new AssertionError("Frame API");
        older.submitted = 0;
        if (diagnostics.unsubmitted(manager, 0, 0, 0) != null) throw new AssertionError("Already submitted");
        older.submitted = -1;
        older.built = 0;
        if (diagnostics.unsubmitted(manager, 0, 0, 0) != null) throw new AssertionError("Already built");
        EntryChunkWarmup warm = new EntryChunkWarmup();
        ArrayDeque<Object> jobs = new ArrayDeque<>();
        warm.begin(manager);
        for (int i = 0; i < 10; i++) {
            manager.sections[i] = new Section();
            warm.observe(i, 4, 0, i == 9, i == 8, 1, 0);
        }
        manager.sections[1].busy = true;
        manager.sections[2].update = Update.REBUILD;
        jobs.add(manager.sections[0]);
        if (warm.beginPass(false, manager, false)) throw new AssertionError("Shadow pass");
        warm.pump(jobs, manager, diagnostics, true, false);
        if (jobs.size() != 1) throw new AssertionError("Shadow work");
        manager.shadow = false;
        if (warm.beginPass(false, new Object(), false) || !warm.beginPass(false, manager, false))
            throw new AssertionError("Idle queue gate");
        warm.pump(jobs, manager, diagnostics, false, false);
        if (jobs.size() != 1) throw new AssertionError("Exhausted budget");
        warm.beginPass(true, manager, false);
        warm.pump(jobs, manager, diagnostics, true, false);
        if (jobs.size() != 2 || jobs.remove() != manager.sections[9])
            throw new AssertionError("Queue priority or budget");
        warm.pump(jobs, manager, diagnostics, true, false);
        warm.beginPass(true, manager, false);
        warm.pump(jobs, manager, diagnostics, true, false);
        if (jobs.size() != 1 || jobs.remove() != manager.sections[0]) throw new AssertionError("Duplicate");
        for (int i = 3; i <= 7; i++) {
            if (i == 6) {
                warm.pump(jobs, manager, diagnostics, true, false);
                if (!jobs.isEmpty()) throw new AssertionError("Refill limit");
                warm.beginPass(false, manager, false);
            }
            warm.pump(jobs, manager, diagnostics, false, false);
            if (!jobs.isEmpty()) throw new AssertionError("Refilled without budget");
            warm.pump(jobs, manager, diagnostics, true, false);
            if (jobs.remove() != manager.sections[i]) throw new AssertionError("Unexpected candidate");
        }
        if (!jobs.isEmpty() || !warm.waitForNearby(1) || warm.waitForNearby(1_000_000_001L))
            throw new AssertionError("Duplicate job or unbounded wait");
        warm.refresh(manager, manager, manager.getClass().getMethod("built", int.class, int.class, int.class));
        if (warm.remaining() != 1) throw new AssertionError("Completed sections retained");
        jobs.add(manager.sections[9]);
        warm.beginPass(true, manager, true);
        warm.pump(jobs, manager, diagnostics, true, true);
        if (jobs.size() != 1 || jobs.remove() != manager.sections[9]) throw new AssertionError("Background priority");
        warm.pump(jobs, manager, diagnostics, true, true);
        if (jobs.remove() != manager.sections[4] || warm.beginPass(false, manager, true))
            throw new AssertionError("Idle drain");
        System.out.println("PASS entry warmup priority, budget, shadow pass, busy jobs and timeout");
    }
}
