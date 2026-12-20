package ru.givler.mbo.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import ru.givler.mbo.cutscene.CameraRoute;
import ru.givler.mbo.cutscene.CameraSpace;

/** Temporary view only. Never spawned, tracked, or used to send player movement. */
final class SceneCamera extends EntityLivingBase {
    private static final ItemStack[] EMPTY = new ItemStack[5];
    private final Minecraft game;
    private final CameraRoute route;
    private final CameraRoute.Point pose = new CameraRoute.Point();
    private EntityLivingBase previous;
    private net.minecraft.util.MovingObjectPosition mouseOver;
    private net.minecraft.entity.Entity pointed;
    private int perspective;
    private boolean hidden, positioned;
    private float fov;

    SceneCamera(Minecraft game, CameraRoute route) {
        super(game.theWorld);
        this.game = game;
        this.route = route;
        yOffset = 1.62f;
        setSize(.01f, .01f);
    }

    boolean begin(long elapsed) {
        if (previous != null) restore();
        if (game.theWorld != worldObj || game.thePlayer == null || game.renderViewEntity != game.thePlayer)
            return false;
        route.sample(elapsed, pose);
        if (!CameraSpace.visible(game.thePlayer, pose)
                || positioned && !CameraSpace.clear(worldObj, posX, posY, posZ, pose)) return false;
        setPosition(pose.x, pose.y, pose.z);
        positioned = true;
        prevPosX = lastTickPosX = posX;
        prevPosY = lastTickPosY = posY;
        prevPosZ = lastTickPosZ = posZ;
        prevRotationYaw = rotationYaw = pose.yaw;
        prevRotationPitch = rotationPitch = pose.pitch;
        previous = game.renderViewEntity;
        mouseOver = game.objectMouseOver;
        pointed = game.pointedEntity;
        perspective = game.gameSettings.thirdPersonView;
        hidden = game.gameSettings.hideGUI;
        fov = game.gameSettings.fovSetting;
        game.gameSettings.thirdPersonView = 0;
        game.gameSettings.hideGUI = true;
        game.gameSettings.fovSetting = pose.fov;
        game.renderViewEntity = this;
        return true;
    }

    void restore() {
        if (previous == null) return;
        if (game.renderViewEntity == this) game.renderViewEntity = game.theWorld == worldObj ? previous : game.thePlayer;
        if (game.theWorld == worldObj) {
            game.objectMouseOver = mouseOver;
            game.pointedEntity = pointed;
        }
        game.gameSettings.thirdPersonView = perspective;
        game.gameSettings.hideGUI = hidden;
        game.gameSettings.fovSetting = fov;
        previous = null;
    }

    String caption() { return pose.caption; }
    @Override public float getEyeHeight() { return 0; }
    @Override public ItemStack getHeldItem() { return null; }
    @Override public ItemStack getEquipmentInSlot(int slot) { return null; }
    @Override public void setCurrentItemOrArmor(int slot, ItemStack item) {}
    @Override public ItemStack[] getLastActiveItems() { return EMPTY; }
}
