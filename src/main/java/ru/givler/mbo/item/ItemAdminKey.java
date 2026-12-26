package ru.givler.mbo.item;

import ru.givler.mbo.api.content.MboBlocks;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.network.PacketManager;
import ru.givler.mbo.network.packet.PacketLockOpenConfig;
import ru.givler.mbo.registry.BlockRegistry;
import ru.givler.mbo.registry.CreativeTabRegistry;

public class ItemAdminKey extends Item {
    public ItemAdminKey() {
        setUnlocalizedName("AdminKey");
        setTextureName(MoreBeyondOrdinary.MODID + ":tool/admin_key");
        setCreativeTab(CreativeTabRegistry.tabMBOitems);
        setMaxStackSize(1);
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world,
                                  int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (!player.isSneaking()) return false;

        if (world.getBlock(x, y, z) == MboBlocks.lockableDoor
                && (world.getBlockMetadata(x, y, z) & 8) != 0) {
            y--;
        }

        boolean lockableBlock = world.getBlock(x, y, z) == MboBlocks.lockableDoor
                || world.getBlock(x, y, z) == MboBlocks.lockableTrapdoor
                || world.getBlock(x, y, z) == MboBlocks.lockableChest;
        if (!lockableBlock) return false;

        if (world.isRemote) {
            PacketManager.INSTANCE.sendToServer(new PacketLockOpenConfig(x, y, z));
        }
        return true;
    }
}
