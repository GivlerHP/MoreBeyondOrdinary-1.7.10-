package ru.givler.mbo.api.lighting;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import ru.givler.mbo.lighting.ColoredLightApi;

/**
 * RGB block light. A light source has a packed emission: level (0..15) in bits 24..27 and RGB in
 * the low 24 bits, built with {@link #emission(int, int)}. Register sources during init or
 * post-init; tile entities can instead implement {@link Emitter}.
 */
public final class ColoredLight {
    private ColoredLight() {}

    /** Block light source; returns a packed emission or 0 when inactive. */
    public interface BlockSource { int getEmission(IBlockAccess world, int x, int y, int z); }
    /** Held or dropped item as a light source. */
    public interface ItemSource { int getEmission(ItemStack stack, Entity holder); }
    /** Entity as a light source. */
    public interface EntitySource { int getEmission(Entity entity); }
    /** Implemented by tile entities that emit colored light themselves. */
    public interface Emitter extends ColoredLightApi.Emitter {}

    /** Packs an RGB colour (0xRRGGBB) and a light level 1..15; 0 if dark. */
    public static int emission(int rgb, int level) {
        return ColoredLightApi.emission(rgb, level);
    }

    /** RGB part of a packed emission. */
    public static int rgb(int packed) {
        return ColoredLightApi.rgb(packed);
    }

    /** Light level part of a packed emission. */
    public static int level(int packed) {
        return packed >>> 24 & 15;
    }

    /** RGB (scaled by level) a block emits at the position, 0 if it gives no colored light. */
    public static int sample(Block block, IBlockAccess world, int x, int y, int z) {
        return ColoredLightApi.sample(block, world, x, y, z);
    }

    public static void registerBlock(Block block, BlockSource source) {
        ColoredLightApi.register(block, source::getEmission);
    }

    /** Registers unless a source (e.g. from config) is already set for the block. */
    public static void registerBlockDefault(Block block, BlockSource source) {
        ColoredLightApi.registerDefault(block, source::getEmission);
    }

    public static void registerItem(Item item, ItemSource source) {
        ColoredLightApi.registerItem(item, source::getEmission);
    }

    public static void registerEntity(Class<? extends Entity> type, EntitySource source) {
        ColoredLightApi.registerEntity(type, source::getEmission);
    }

    public static int itemEmission(ItemStack stack, Entity holder) {
        return ColoredLightApi.itemEmission(stack, holder);
    }

    public static int entityEmission(Entity entity) {
        return ColoredLightApi.entityEmission(entity);
    }

    /**
     * Mods that extend the world below Y=0 register the real lowest Y of a dimension
     * (section aligned, -4096..0), so light, rendering and data cover it.
     */
    public static void registerMinimumY(int dimension, int minimumY) {
        ColoredLightApi.registerMinimumY(dimension, minimumY);
    }

    /** Lowest block Y of the world's dimension, 0 unless a mod registered a lower one. */
    public static int minimumY(World world) {
        return ColoredLightApi.minimumY(world);
    }
}
