package ru.givler.mbo.api;

import cpw.mods.fml.common.Loader;

/**
 * Public API of MoreBeyondOrdinary for other mods.
 *
 * <p>Everything in {@code ru.givler.mbo.api} is a stable contract: class names, method names and
 * signatures are kept between MBO versions (new methods may be added, old ones are deprecated
 * before removal). Implementation classes outside this package can change at any time, so other
 * mods should call only the API, directly or by reflection.
 *
 * <ul>
 *   <li>{@code api.world} - {@link ru.givler.mbo.api.world.Waterlogging} (water inside blocks),
 *   {@link ru.givler.mbo.api.world.Connections} (saw-cut fence links, trapdoor latches),
 *   {@link ru.givler.mbo.api.world.WorldBlockData} (all world data of a block: save/transform/load),
 *   {@link ru.givler.mbo.api.world.BlockTraits}, {@link ru.givler.mbo.api.world.Cauldrons}</li>
 *   <li>{@code api.lighting} - {@link ru.givler.mbo.api.lighting.ColoredLight} (RGB light, world height)</li>
 *   <li>{@code api.player} - {@link ru.givler.mbo.api.player.Spectators}, {@link ru.givler.mbo.api.player.Effects}</li>
 *   <li>{@code api.lock} - {@link ru.givler.mbo.api.lock.Locks} (locks, lockpicks, admin key)</li>
 *   <li>{@code api.content} - {@link ru.givler.mbo.api.content.MboPotions},
 *   {@link ru.givler.mbo.api.content.MboBlocks}, {@link ru.givler.mbo.api.content.MboDecor},
 *   {@link ru.givler.mbo.api.content.MboItems} (references to MBO content)</li>
 *   <li>{@code api.entity} - {@link ru.givler.mbo.api.entity.MboEntities} (mob species by stable id)</li>
 *   <li>{@code api.platform} - {@link ru.givler.mbo.api.platform.MovingPlatforms}</li>
 *   <li>{@code api.render} - {@link ru.givler.mbo.api.render.Mirrors}</li>
 *   <li>{@code api.event} - Forge events (MinecraftForge.EVENT_BUS): waterlog, saw cuts, latches,
 *   locks, spectator mode, moving platforms. {@code *.Changed} reports any change after the fact,
 *   {@code @Cancelable} events come before a player action.</li>
 * </ul>
 *
 * <p>Mods with an optional MBO dependency should check {@link #isLoaded()} (or
 * {@code Loader.isModLoaded("mbo")}) before touching these classes.
 */
public final class MboApi {
    public static final String MOD_ID = "mbo";
    /** Bumped when methods are added; existing methods never change meaning. */
    public static final int VERSION = 1;

    private MboApi() {}

    public static boolean isLoaded() {
        return Loader.isModLoaded(MOD_ID);
    }
}
