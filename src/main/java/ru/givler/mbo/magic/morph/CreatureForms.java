package ru.givler.mbo.magic.morph;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import ru.givler.mbo.item.magic.ItemSpellScroll;
import ru.givler.mbo.magic.api.Spell;
import ru.givler.mbo.magic.registry.SpellRegistry;
import ru.givler.mbo.network.PacketManager;
import ru.givler.mbo.network.packet.PacketCreatureForm;
import ru.givler.mbo.api.content.MboPotions;

public final class CreatureForms {
  public static final String SPELL = "divine_form";
  private final Map<UUID, PacketCreatureForm> forms = new HashMap<>();

  public static Map<String, Class<? extends EntityLivingBase>> creatures() {
    Map<String, Class<? extends EntityLivingBase>> creatures = new HashMap<>();
    for (Object key : EntityList.stringToClassMapping.keySet()) {
      Class<? extends EntityLivingBase> type = creature((String) key);
      if (type != null) creatures.put((String) key, type);
    }
    return creatures;
  }

  private static Class<? extends EntityLivingBase> creature(String id) {
    Object entry = EntityList.stringToClassMapping.get(id);
    if (!(entry instanceof Class<?>)) return null;
    Class<?> type = (Class<?>) entry;
    if (!EntityLivingBase.class.isAssignableFrom(type) || EntityPlayer.class.isAssignableFrom(type)
        || Modifier.isAbstract(type.getModifiers())) return null;
    try {
      type.getConstructor(World.class);
      return type.asSubclass(EntityLivingBase.class);
    } catch (NoSuchMethodException e) {
      return null;
    }
  }

  public void select(EntityPlayerMP player, String id) {
    UUID owner = player.getUniqueID();
    if (id.isEmpty()) {
      if (forms.remove(owner) != null) PacketManager.INSTANCE.sendToAll(new PacketCreatureForm(owner, "", false));
      return;
    }
    if (!player.isEntityAlive() || !player.canCommandSenderUseCommand(2, "gamemode")
        || player.isPotionActive(MboPotions.arcaneJammer)
        || !CreatureFormCatalog.forms().containsKey(id)) return;

    PacketCreatureForm current = forms.get(owner);
    if (current != null && id.equals(current.form())) return;

    ItemStack held = player.getHeldItem();
    if (held == null || held.stackSize <= 0 || !(held.getItem() instanceof ItemSpellScroll)) return;
    Spell spell = ((ItemSpellScroll) held.getItem()).getSpell(held);
    if (spell == null || !SpellRegistry.id(SPELL).equals(spell.id())) return;

    if (!player.capabilities.isCreativeMode) {
      if (--held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
      player.inventoryContainer.detectAndSendChanges();
    }
    broadcast(player, id);
  }

  private void broadcast(EntityPlayer player, String form) {
    UUID owner = player.getUniqueID();
    PacketCreatureForm state = new PacketCreatureForm(owner, form, player.capabilities.isFlying);
    forms.put(owner, state);
    PacketManager.INSTANCE.sendToAll(state);
  }

  @SubscribeEvent
  public void flight(TickEvent.PlayerTickEvent event) {
    if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)
        || forms.isEmpty()) return;
    PacketCreatureForm current = forms.get(event.player.getUniqueID());
    if (current != null && current.flying() != event.player.capabilities.isFlying) {
      broadcast(event.player, current.form());
    }
  }

  @SubscribeEvent
  public void login(PlayerEvent.PlayerLoggedInEvent event) {
    if (!(event.player instanceof EntityPlayerMP)) return;
    for (PacketCreatureForm form : forms.values()) {
      PacketManager.INSTANCE.sendTo(form, (EntityPlayerMP) event.player);
    }
  }

  @SubscribeEvent
  public void logout(PlayerEvent.PlayerLoggedOutEvent event) {
    if (event.player instanceof EntityPlayerMP) select((EntityPlayerMP) event.player, "");
  }

  @SubscribeEvent
  public void respawn(PlayerEvent.PlayerRespawnEvent event) {
    if (event.player instanceof EntityPlayerMP) {
      select((EntityPlayerMP) event.player, "");
    }
  }
}
