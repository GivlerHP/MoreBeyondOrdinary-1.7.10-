package ru.givler.mbo.client.handler;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.resources.I18n;

/** Display names keyed by the exact biome name used in saves and mod configs. */
public final class BiomeNames {
  private static final Set<Object> NPC_BIOME_LISTS = Collections.newSetFromMap(new WeakHashMap<>());

  private BiomeNames() {}

  public static String localized(String original) {
    String key = "mbo.biome." + original;
    String localized = I18n.format(key);
    return key.equals(localized) ? original : localized;
  }

  public static String detailed(String original) {
    String localized = localized(original);
    return original.equals(localized) ? original : localized + " (" + original + ")";
  }

  public static void markNpcBiomeList(Object scroll) {
    NPC_BIOME_LISTS.add(scroll);
  }

  public static String npcListLabel(Object scroll, String original) {
    return NPC_BIOME_LISTS.contains(scroll) ? localized(original) : original;
  }
}
