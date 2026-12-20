package ru.givler.mbo.core;

/** No client types: the optional scheduler also exists on dedicated servers. */
public final class EntryPopulation {
    private static volatile Thread loading;

    static void begin() { loading = Thread.currentThread(); }

    static void end(Thread owner) {
        if (loading == owner) loading = null;
    }

    // FastLoad keeps its started flag across saves. Match cold entry on this one thread only.
    public static boolean tickingStarted(boolean original) {
        return original && loading != Thread.currentThread();
    }
}
