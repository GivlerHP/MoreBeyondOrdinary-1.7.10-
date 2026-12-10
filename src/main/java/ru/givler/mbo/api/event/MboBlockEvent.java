package ru.givler.mbo.api.event;

import cpw.mods.fml.common.eventhandler.Event;
import net.minecraft.world.World;

/**
 * Base MBO event bound to a block. All MBO events are posted to
 * {@code MinecraftForge.EVENT_BUS} and only on the server (unless the class says otherwise).
 *
 * <p>Extension rule: an event with the {@code Changed} suffix reports a data change that has
 * already happened (it cannot be cancelled and fires for any source: player, WorldEdit,
 * MF2 schematic, API call). Cancelable events ({@code @Cancelable}) fire before the player's
 * action and allow forbidding it.
 */
public abstract class MboBlockEvent extends Event {
    public final World world;
    public final int x, y, z;

    protected MboBlockEvent(World world, int x, int y, int z) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
    }
}
