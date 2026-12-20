package ru.givler.mbo.core;

public final class PauseScopeCheck {
    public static void verify() throws InterruptedException {
        if (LocalEntryPause.batchSize(0, false) != 8 || LocalEntryPause.batchSize(64, false) != 16
                || LocalEntryPause.batchSize(8, true) != 12 || LocalEntryPause.batchSize(64, true) != 24)
            throw new AssertionError("Local transfer pacing");
        for (int i = 0; i < 2; i++) {
            if (!EntryPopulation.tickingStarted(true) || EntryPopulation.tickingStarted(false))
                throw new AssertionError("Changed scheduler outside entry");
            EntryPopulation.begin();
            try {
                boolean[] seen = new boolean[1];
                Thread worker = new Thread(() -> {
                    seen[0] = EntryPopulation.tickingStarted(true) && !EntryPopulation.tickingStarted(false);
                    EntryPopulation.end(Thread.currentThread());
                });
                worker.start();
                worker.join();
                if (!seen[0] || EntryPopulation.tickingStarted(true) || EntryPopulation.tickingStarted(false))
                    throw new AssertionError("Pause must only affect the loading thread");
            } finally {
                EntryPopulation.end(Thread.currentThread());
            }
        }
        if (!EntryPopulation.tickingStarted(true)) throw new AssertionError("Pause not released");
        System.out.println("PASS repeated entry, scheduler isolation and cleanup");
    }
}
