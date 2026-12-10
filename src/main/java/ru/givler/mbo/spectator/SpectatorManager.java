package ru.givler.mbo.spectator;

import ru.givler.mbo.api.event.MboEvents;
import ru.givler.mbo.api.event.SpectatorEvent;

import cpw.mods.fml.relauncher.ReflectionHelper;
import java.lang.reflect.Field;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldSettings;
import ru.givler.mbo.network.PacketManager;
import ru.givler.mbo.network.packet.PacketSpectatorState;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class SpectatorManager {
    private static final String ACTIVE = "MBO_Spectator";
    private static final String PREVIOUS_FLY_SPEED = "MBO_SpectatorFlySpeed";
    private static final float SPECTATOR_FLY_SPEED = 0.06F;
    private static final Field FLY_TOGGLE_TIMER = ReflectionHelper.findField(
            EntityPlayer.class, "flyToggleTimer", "field_71101_bC");
    private static final Set<UUID> CLIENT_SPECTATORS = Collections.synchronizedSet(new HashSet<UUID>());

    private SpectatorManager() {}

    public static boolean isSpectator(EntityPlayer player) {
        if (player == null) return false;
        if (player.worldObj != null && player.worldObj.isRemote) return CLIENT_SPECTATORS.contains(player.getUniqueID());
        return persisted(player).getBoolean(ACTIVE);
    }

    public static void enter(EntityPlayerMP player) {
        if (isSpectator(player)) return;
        NBTTagCompound data = persisted(player);
        data.setFloat(PREVIOUS_FLY_SPEED, player.capabilities.getFlySpeed());
        data.setBoolean(ACTIVE, true);
        if (player.isRiding()) player.mountEntity(null);
        player.setGameType(WorldSettings.GameType.ADVENTURE);
        apply(player);
        player.sendPlayerAbilities();
        syncAll(player, true);
        MboEvents.post(new SpectatorEvent(player, true));
    }

    public static void leave(EntityPlayerMP player) {
        NBTTagCompound data = persisted(player);
        data.setBoolean(ACTIVE, false);
        if (data.hasKey(PREVIOUS_FLY_SPEED, 99)) {
            player.capabilities.setFlySpeed(data.getFloat(PREVIOUS_FLY_SPEED));
            data.removeTag(PREVIOUS_FLY_SPEED);
        }
        player.motionX = 0;
        player.motionY = 0;
        player.motionZ = 0;
        player.fallDistance = 0;
        player.noClip = false;
        player.setInvisible(false);
        player.capabilities.disableDamage = false;
        player.capabilities.isFlying = false;
        player.capabilities.allowFlying = false;
        player.capabilities.allowEdit = true;
        player.sendPlayerAbilities();
        syncAll(player, false);
        MboEvents.post(new SpectatorEvent(player, false));
    }

    public static void apply(EntityPlayer player) {
        if (player instanceof EntityPlayerMP && !persisted(player).hasKey(PREVIOUS_FLY_SPEED, 99)) {
            persisted(player).setFloat(PREVIOUS_FLY_SPEED, player.capabilities.getFlySpeed());
        }
        player.noClip = true;
        player.onGround = false;
        player.fallDistance = 0;
        player.setInvisible(true);
        player.capabilities.disableDamage = true;
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        player.capabilities.allowEdit = false;
        player.capabilities.setFlySpeed(Math.max(player.capabilities.getFlySpeed(), SPECTATOR_FLY_SPEED));
        try {
            FLY_TOGGLE_TIMER.setInt(player, 0);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Unable to reset spectator flight toggle", e);
        }
    }

    public static void syncTo(EntityPlayerMP receiver) {
        for (Object object : receiver.mcServer.getConfigurationManager().playerEntityList) {
            EntityPlayerMP player = (EntityPlayerMP) object;
            PacketManager.INSTANCE.sendTo(new PacketSpectatorState(player.getUniqueID(), isSpectator(player)), receiver);
        }
    }

    public static void setClientState(UUID id, boolean active) {
        if (active) CLIENT_SPECTATORS.add(id); else CLIENT_SPECTATORS.remove(id);
    }

    private static void syncAll(EntityPlayerMP player, boolean active) {
        PacketManager.INSTANCE.sendToAll(new PacketSpectatorState(player.getUniqueID(), active));
    }

    private static NBTTagCompound persisted(EntityPlayer player) {
        NBTTagCompound root = player.getEntityData();
        if (!root.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) root.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return root.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
}
