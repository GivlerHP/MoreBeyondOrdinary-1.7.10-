package ru.givler.mbo.registry;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import net.minecraft.potion.Potion;

public final class PotionArrayExpander {
    private PotionArrayExpander() {}

    /**
     * Expands any static Potion[] array in the Potion class to newSize.
     * Works in obfuscated builds, where the field name can be anything.
     */
    public static void expand(final int newSize) {
        try {
            Field targetField = null;
            for (Field f : Potion.class.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())
                        && f.getType().isArray()
                        && f.getType().getComponentType() == Potion.class) {
                    targetField = f;
                    break;
                }
            }
            if (targetField == null) {
                throw new RuntimeException("Potion[] field not found in the Potion class");
            }

            targetField.setAccessible(true);
            Field mod = Field.class.getDeclaredField("modifiers");
            mod.setAccessible(true);
            mod.setInt(targetField, targetField.getModifiers() & ~Modifier.FINAL);

            Potion[] oldArray = (Potion[]) targetField.get(null);
            if (oldArray.length >= newSize) return; // already large enough
            Potion[] newArray = new Potion[newSize];
            System.arraycopy(oldArray, 0, newArray, 0, oldArray.length);

            targetField.set(null, newArray);

            System.out.println("[MBO] Expanded Potion array from "
                    + oldArray.length + " to " + newSize);
        } catch (Exception e) {
            throw new RuntimeException("Failed to expand Potion array", e);
        }
    }
}
