package ru.givler.mbo.client.gui;

/** Called on Angelica's render thread. Manager time is included in renderer time. */
public final class EntryRendererTimer {
    private static long rendererStart, managerStart, managerNanos;
    private static long sectionsStart, builderStart, sectionNanos, builderNanos;
    private EntryRendererTimer() {}
    public static void startSections() { sectionsStart = System.nanoTime(); }
    public static void endSections() { sectionNanos = System.nanoTime() - sectionsStart; }
    public static void startBuilder() { builderStart = System.nanoTime(); }
    public static void endBuilder() { builderNanos = System.nanoTime() - builderStart; }

    public static void startRenderer() {
        rendererStart = System.nanoTime();
        managerNanos = sectionNanos = builderNanos = 0;
    }

    public static void startManager() { managerStart = System.nanoTime(); }
    public static void endManager() { managerNanos += System.nanoTime() - managerStart; }

    public static void endRenderer() {
        long elapsed = System.nanoTime() - rendererStart;
        org.apache.logging.log4j.LogManager.getLogger("MBO").info(
                "Angelica initRenderer: total={} ms, createRenderSectionManager={} ms, other={} ms, nested sections={} ms, nested builder={} ms",
                elapsed / 1_000_000L, managerNanos / 1_000_000L, (elapsed - managerNanos) / 1_000_000L,
                sectionNanos / 1_000_000L, builderNanos / 1_000_000L);
    }
}
