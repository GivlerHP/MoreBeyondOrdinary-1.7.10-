package ru.givler.mbo.network;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.FMLIndexedMessageToMessageCodec;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.ReflectionHelper;
import java.lang.reflect.Field;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.network.packet.PacketActivateAmulet;
import ru.givler.mbo.network.packet.PacketAdminFireColor;
import ru.givler.mbo.network.packet.PacketColoredBurning;
import ru.givler.mbo.network.packet.PacketApplyLockTemplate;
import ru.givler.mbo.network.packet.PacketAreaEditorInteract;
import ru.givler.mbo.network.packet.PacketBoatMove;
import ru.givler.mbo.network.packet.PacketCamelDash;
import ru.givler.mbo.network.packet.PacketElderGuardianCurse;
import ru.givler.mbo.network.packet.PacketDungeonAreaDelete;
import ru.givler.mbo.network.packet.PacketDungeonAreaOpenRequest;
import ru.givler.mbo.network.packet.PacketDungeonAreaSync;
import ru.givler.mbo.network.packet.PacketDungeonEditorOpen;
import ru.givler.mbo.network.packet.PacketDungeonEditorSettings;
import ru.givler.mbo.network.packet.PacketDungeonTriggerOpen;
import ru.givler.mbo.network.packet.PacketDungeonTriggerSettings;
import ru.givler.mbo.network.packet.PacketFenceConnectionDelta;
import ru.givler.mbo.network.packet.PacketFenceConnectionSnapshot;
import ru.givler.mbo.network.packet.PacketTrapdoorLatchDelta;
import ru.givler.mbo.network.packet.PacketTrapdoorLatchSnapshot;
import ru.givler.mbo.network.packet.PacketGamemodeMenuPermission;
import ru.givler.mbo.network.packet.PacketGamemodeMenuRequest;
import ru.givler.mbo.network.packet.PacketLockBarrierSettings;
import ru.givler.mbo.network.packet.PacketLockLootSettings;
import ru.givler.mbo.network.packet.PacketLockOpenConfig;
import ru.givler.mbo.network.packet.PacketLockpickPin;
import ru.givler.mbo.network.packet.PacketLockpickResult;
import ru.givler.mbo.network.packet.PacketLockpickSuccess;
import ru.givler.mbo.network.packet.PacketLootContainerConfig;
import ru.givler.mbo.network.packet.PacketLootContainerGiveItem;
import ru.givler.mbo.network.packet.PacketLootContainerRestore;
import ru.givler.mbo.network.packet.PacketPlatformAction;
import ru.givler.mbo.network.packet.PacketPlatformOpen;
import ru.givler.mbo.network.packet.PacketPlatformRemove;
import ru.givler.mbo.network.packet.PacketPlatformSync;
import ru.givler.mbo.network.packet.PacketPlatformStationConfig;
import ru.givler.mbo.network.packet.PacketSetLockDifficulty;
import ru.givler.mbo.network.packet.PacketSpawnParticle;
import ru.givler.mbo.network.packet.PacketSpawnParticleHandler;
import ru.givler.mbo.network.packet.PacketPotionEffectSync;
import ru.givler.mbo.network.packet.PacketSpectatorState;
import ru.givler.mbo.network.packet.PacketWaterloggedDelta;
import ru.givler.mbo.network.packet.PacketWaterloggedSnapshot;
import ru.givler.mbo.network.packet.PacketTickRate;
import ru.givler.mbo.network.packet.magic.PacketMagicBurst;
import ru.givler.mbo.network.packet.magic.PacketLightningArc;
import ru.givler.mbo.network.packet.magic.PacketStaticAuraImpact;

public class PacketManager {

  public static final SimpleNetworkWrapper INSTANCE =
      NetworkRegistry.INSTANCE.newSimpleChannel(MoreBeyondOrdinary.MODID);

  private static final Field PACKET_CODEC_FIELD =
      ReflectionHelper.findField(SimpleNetworkWrapper.class, "packetCodec");

  public static int nextID = 0;
  private static final int SELECT_CREATURE_FORM_ID = 118;
  private static final int CREATURE_FORM_STATE_ID = 119;
  private static final int EQUIPMENT_SKIN_PACKET_ID = 120;
  private static final int SILVER_MIRROR_VIEW_PACKET_ID = 121;
  private static final int WARDROBE_OPEN_PACKET_ID = 122;
  private static final int WARDROBE_VISUAL_PACKET_ID = 123;
  private static final int DOLL_POSE_PACKET_ID = 124;
  private static final int DEBUG_PERMISSION_REQUEST_ID = 125;
  private static final int DEBUG_PERMISSION_REPLY_ID = 126;

  public static void registerCommonPackets() {
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketDebugPermission.ServerHandler.class,
        ru.givler.mbo.network.packet.PacketDebugPermission.Request.class,
        DEBUG_PERMISSION_REQUEST_ID, Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketDollPose.Handler.class,
        ru.givler.mbo.network.packet.PacketDollPose.class, DOLL_POSE_PACKET_ID, Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketWardrobe.OpenHandler.class,
        ru.givler.mbo.network.packet.PacketWardrobe.Open.class, WARDROBE_OPEN_PACKET_ID, Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketSilverMirrorView.Handler.class,
        ru.givler.mbo.network.packet.PacketSilverMirrorView.class, SILVER_MIRROR_VIEW_PACKET_ID, Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketSelectCreatureForm.Handler.class,
        ru.givler.mbo.network.packet.PacketSelectCreatureForm.class, SELECT_CREATURE_FORM_ID, Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketCreatureForm.Handler.class,
        ru.givler.mbo.network.packet.PacketCreatureForm.class, CREATURE_FORM_STATE_ID, Side.CLIENT);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketPossessionInput.Handler.class,ru.givler.mbo.network.packet.PacketPossessionInput.class,nextID++,Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketPossessionState.Handler.class,ru.givler.mbo.network.packet.PacketPossessionState.class,nextID++,Side.CLIENT);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketHangingEscape.Handler.class,
        ru.givler.mbo.network.packet.PacketHangingEscape.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(PacketCamelDash.Handler.class,PacketCamelDash.class,nextID++,Side.SERVER);
    INSTANCE.registerMessage(
        PacketAdminFireColor.Handler.class, PacketAdminFireColor.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketActivateAmulet.Handler.class, PacketActivateAmulet.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketActivateBelt.Handler.class, ru.givler.mbo.network.packet.PacketActivateBelt.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketLootContainerConfig.Handler.class,
        PacketLootContainerConfig.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketLootContainerGiveItem.Handler.class,
        PacketLootContainerGiveItem.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketLootContainerRestore.Handler.class,
        PacketLootContainerRestore.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketBoatMove.Handler.class, PacketBoatMove.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketLockpickPin.Handler.class, PacketLockpickPin.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketLockOpenConfig.Handler.class, PacketLockOpenConfig.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketSetLockDifficulty.Handler.class,
        PacketSetLockDifficulty.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketLockpickSuccess.Handler.class, PacketLockpickSuccess.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketLockLootSettings.Handler.class, PacketLockLootSettings.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketLockBarrierSettings.Handler.class,
        PacketLockBarrierSettings.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketApplyLockTemplate.Handler.class,
        PacketApplyLockTemplate.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketGamemodeMenuRequest.Handler.class,
        PacketGamemodeMenuRequest.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketPlatformAction.Handler.class, PacketPlatformAction.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(
        PacketPlatformStationConfig.Handler.class,
        PacketPlatformStationConfig.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketAreaEditorInteract.Handler.class,
        PacketAreaEditorInteract.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketDungeonEditorSettings.Handler.class,
        PacketDungeonEditorSettings.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketDungeonAreaDelete.Handler.class,
        PacketDungeonAreaDelete.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketDungeonAreaOpenRequest.Handler.class,
        PacketDungeonAreaOpenRequest.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(
        PacketDungeonTriggerSettings.Handler.class,
        PacketDungeonTriggerSettings.class,
        nextID++,
        Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketItemDescription.Handler.class,
        ru.givler.mbo.network.packet.PacketItemDescription.class, nextID++, Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketWeaponSettings.Handler.class,
        ru.givler.mbo.network.packet.PacketWeaponSettings.class,nextID++,Side.SERVER);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketEquipmentSkin.Handler.class,
        ru.givler.mbo.network.packet.PacketEquipmentSkin.class,EQUIPMENT_SKIN_PACKET_ID,Side.SERVER);
  }

  public static void registerClientPackets() {
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketDebugPermission.ClientHandler.class,
        ru.givler.mbo.network.packet.PacketDebugPermission.class, DEBUG_PERMISSION_REPLY_ID, Side.CLIENT);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketWardrobe.ClientHandler.class,
        ru.givler.mbo.network.packet.PacketWardrobe.class, WARDROBE_VISUAL_PACKET_ID, Side.CLIENT);
    INSTANCE.registerMessage(PacketElderGuardianCurse.Handler.class, PacketElderGuardianCurse.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketLightningArc.Handler.class, PacketLightningArc.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketMagicBurst.Handler.class, PacketMagicBurst.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketPotionEffectSync.Handler.class, PacketPotionEffectSync.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketStaticAuraImpact.Handler.class, PacketStaticAuraImpact.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketSpawnParticleHandler.class, PacketSpawnParticle.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketLockpickResult.Handler.class, PacketLockpickResult.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketSpectatorState.Handler.class, PacketSpectatorState.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketGamemodeMenuPermission.Handler.class,
        PacketGamemodeMenuPermission.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketPlatformSync.Handler.class, PacketPlatformSync.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketPlatformOpen.Handler.class, PacketPlatformOpen.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketPlatformRemove.Handler.class, PacketPlatformRemove.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketDungeonEditorOpen.Handler.class,
        PacketDungeonEditorOpen.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketDungeonAreaSync.Handler.class, PacketDungeonAreaSync.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketDungeonTriggerOpen.Handler.class,
        PacketDungeonTriggerOpen.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketWaterloggedDelta.Handler.class, PacketWaterloggedDelta.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketWaterloggedSnapshot.Handler.class,
        PacketWaterloggedSnapshot.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketFenceConnectionDelta.Handler.class,
        PacketFenceConnectionDelta.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketFenceConnectionSnapshot.Handler.class,
        PacketFenceConnectionSnapshot.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketTrapdoorLatchDelta.Handler.class,
        PacketTrapdoorLatchDelta.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketTrapdoorLatchSnapshot.Handler.class,
        PacketTrapdoorLatchSnapshot.class,
        nextID++,
        Side.CLIENT);
    INSTANCE.registerMessage(
        PacketColoredBurning.Handler.class, PacketColoredBurning.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(
        PacketTickRate.Handler.class, PacketTickRate.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketLanternBeltVisual.Handler.class, ru.givler.mbo.network.packet.PacketLanternBeltVisual.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketSilverMirrorScene.Handler.class,
        ru.givler.mbo.network.packet.PacketSilverMirrorScene.class, nextID++, Side.CLIENT);
    INSTANCE.registerMessage(ru.givler.mbo.network.packet.PacketQuarterCubes.Handler.class,
        ru.givler.mbo.network.packet.PacketQuarterCubes.class, nextID++, Side.CLIENT);
  }

  /** Registers outgoing client-bound packet IDs without loading client-only handlers. */
  @SuppressWarnings({"rawtypes", "unchecked"})
  public static void registerClientPacketTypesForServer() {
    Class[] messages = {
      PacketElderGuardianCurse.class,
      PacketLightningArc.class,
      PacketMagicBurst.class,
      PacketPotionEffectSync.class,
      PacketStaticAuraImpact.class,
      PacketSpawnParticle.class,
      PacketLockpickResult.class,
      PacketSpectatorState.class,
      PacketGamemodeMenuPermission.class,
      PacketPlatformSync.class,
      PacketPlatformOpen.class,
      PacketPlatformRemove.class,
      PacketDungeonEditorOpen.class,
      PacketDungeonAreaSync.class,
      PacketDungeonTriggerOpen.class,
      PacketWaterloggedDelta.class,
      PacketWaterloggedSnapshot.class,
      PacketFenceConnectionDelta.class,
      PacketFenceConnectionSnapshot.class,
      PacketTrapdoorLatchDelta.class,
      PacketTrapdoorLatchSnapshot.class,
      PacketColoredBurning.class,
      PacketTickRate.class,
      ru.givler.mbo.network.packet.PacketLanternBeltVisual.class,
      ru.givler.mbo.network.packet.PacketSilverMirrorScene.class,
      ru.givler.mbo.network.packet.PacketQuarterCubes.class
    };
    try {
      FMLIndexedMessageToMessageCodec codec =
          (FMLIndexedMessageToMessageCodec) PACKET_CODEC_FIELD.get(INSTANCE);
      for (Class message : messages) codec.addDiscriminator(nextID++, message);
      codec.addDiscriminator(DEBUG_PERMISSION_REPLY_ID, ru.givler.mbo.network.packet.PacketDebugPermission.class);
      codec.addDiscriminator(WARDROBE_VISUAL_PACKET_ID, ru.givler.mbo.network.packet.PacketWardrobe.class);
    } catch (IllegalAccessException exception) {
      throw new RuntimeException("Could not access the MBO packet codec", exception);
    }
  }
}
