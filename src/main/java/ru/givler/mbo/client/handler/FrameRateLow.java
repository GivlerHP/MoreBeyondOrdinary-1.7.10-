package ru.givler.mbo.client.handler;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

/** Frame durations in a rolling 30-second window. */
final class FrameRateLow {
  private static final long WINDOW = TimeUnit.SECONDS.toNanos(30);
  private long[] times = new long[1024];
  private long[] durations = new long[times.length];
  private long[] sorted = new long[0];
  private int head, size;
  private long previousTime;

  void reset() {
    head = size = 0;
    previousTime = 0;
  }

  void record(long now) {
    long duration = now - previousTime;
    boolean hasPrevious = previousTime != 0;
    previousTime = now;
    if (duration >= WINDOW) head = size = 0;
    if (!hasPrevious || duration <= 0 || duration >= WINDOW) return;
    while (size > 0 && now - times[head] >= WINDOW) {
      head = (head + 1) % times.length;
      size--;
    }
    if (size == times.length) grow();
    int next = (head + size++) % times.length;
    times[next] = now;
    durations[next] = duration;
  }

  int framesPerSecond() {
    if (size < 30) return 0;
    if (sorted.length < size) sorted = new long[durations.length];
    copyWindow(durations, sorted);
    Arrays.sort(sorted, 0, size);
    int slowCount = (size + 99) / 100;
    long total = 0;
    for (int index = size - slowCount; index < size; index++) total += sorted[index];
    return Math.max(1, (int) Math.round(1_000_000_000D * slowCount / total));
  }

  private void grow() {
    long[] newTimes = new long[times.length * 2];
    long[] newDurations = new long[newTimes.length];
    copyWindow(times, newTimes);
    copyWindow(durations, newDurations);
    times = newTimes;
    durations = newDurations;
    head = 0;
  }

  private void copyWindow(long[] source, long[] destination) {
    int first = Math.min(size, source.length - head);
    System.arraycopy(source, head, destination, 0, first);
    System.arraycopy(source, 0, destination, first, size - first);
  }
}
