package ru.givler.mbo.core;

public final class TickRateHooks {
  private static final TickRateClock SERVER = new TickRateClock(System.nanoTime());
  private static volatile int clientRate = 20;

  private TickRateHooks() { }

  public static long serverTimeMillis() { return SERVER.timeMillis(System.nanoTime()); }

  public static void sleepServer(long simulationMillis) throws InterruptedException {
    Thread.sleep(SERVER.sleepMillis(simulationMillis));
  }

  public static int getServerRate() { return SERVER.getRate(); }

  /** Crucible paces ticks in nanoseconds; keep its clock, catch-up and TPS accounting intact. */
  public static int crucibleTickNanos(int configuredNanos) {
    return (int)Math.max(1L, Math.min(Integer.MAX_VALUE,
        (long)configuredNanos * 20L / getServerRate()));
  }

  public static void setServerRate(int rate) { SERVER.setRate(rate, System.nanoTime()); }

  public static void setClientRate(int rate) {
    // runTick also advances player physics, held-item repeats and GUI input.
    // Slow motion still follows the server, fast-forward runs on the server alone.
    clientRate = rate >= 1 && rate < 20 ? rate : 20;
  }

  public static float clientTicksPerSecond(float vanillaRate) {
    return vanillaRate * clientRate / 20F;
  }

  public static int clientTickLimit() {
    if (LocalEntryPause.previewing()) return 1;
    return 10;
  }
}
