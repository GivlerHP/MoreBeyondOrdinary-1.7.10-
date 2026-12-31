package ru.givler.mbo.item.fauna;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import ru.givler.mbo.entity.fauna.EntityDuckEgg;
import ru.givler.mbo.item.ItemBase;

public final class ItemDuckEgg extends ItemBase {
  public ItemDuckEgg() {
    super("DuckEgg", "food/duck_egg", 16);
  }

  @Override
  public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
    if (!world.isRemote && world.spawnEntityInWorld(new EntityDuckEgg(world, player, stack))) {
      if (!player.capabilities.isCreativeMode) stack.stackSize--;
      world.playSoundAtEntity(player, "random.bow", .5F, .4F / (itemRand.nextFloat() * .4F + .8F));
    }
    return stack;
  }
}
