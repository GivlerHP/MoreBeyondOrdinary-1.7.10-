package ru.givler.mbo.item;
import ru.givler.mbo.block.BlockSuspiciousSediment;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class ItemArchaeologyBrush extends Item {
    public ItemArchaeologyBrush() {
        setUnlocalizedName("mbo.brush");
        setTextureName("mbo:tool/brush");
        setCreativeTab(net.minecraft.creativetab.CreativeTabs.tabTools);
        setMaxStackSize(1);
        setMaxDamage(64);
        setFull3D();
    }

    private static boolean unlocked(EntityPlayer player) {
        return !ru.givler.mbo.integration.minefantasy2.MineFantasyCompat.isLoaded()
                || ru.givler.mbo.integration.minefantasy2.knowledge.KnowledgeListMBO.canBrush(player);
    }

    public int getMaxItemUseDuration(ItemStack stack) { return 72000; }

    public boolean onItemUse(ItemStack stack, EntityPlayer player, World w, int x, int y, int z,
                             int face, float u, float v, float d) {
        if (!(w.getBlock(x,y,z) instanceof BlockSuspiciousSediment) || !player.canPlayerEdit(x,y,z,face,stack)
                || !unlocked(player)) return false;
        player.setItemInUse(stack,getMaxItemUseDuration(stack));
        return true;
    }

    public void onUsingTick(ItemStack stack, EntityPlayer player, int remaining) {
        MovingObjectPosition hit=getMovingObjectPositionFromPlayer(player.worldObj,player,false);
        World w=player.worldObj;
        if (hit==null || hit.typeOfHit!=MovingObjectPosition.MovingObjectType.BLOCK
                || !(w.getBlock(hit.blockX,hit.blockY,hit.blockZ) instanceof BlockSuspiciousSediment)
                || !player.canPlayerEdit(hit.blockX,hit.blockY,hit.blockZ,hit.sideHit,stack)
                || !unlocked(player)) {
            player.stopUsingItem();
            return;
        }
        if ((getMaxItemUseDuration(stack)-remaining)%10!=5) return;
        int x=hit.blockX,y=hit.blockY,z=hit.blockZ;
        if (w.isRemote) {
            ForgeDirection side=ForgeDirection.getOrientation(hit.sideHit);
            for (int i=0;i<9;i++) w.spawnParticle("blockdust_"+net.minecraft.block.Block.getIdFromBlock(w.getBlock(x,y,z))+"_0",
                    hit.hitVec.xCoord,hit.hitVec.yCoord,hit.hitVec.zCoord,
                    side.offsetX*.1+itemRand.nextGaussian()*.06,.07+side.offsetY*.1,side.offsetZ*.1+itemRand.nextGaussian()*.06);
        } else if (w.getTileEntity(x,y,z) instanceof BlockSuspiciousSediment.Find) {
            if (((BlockSuspiciousSediment.Find)w.getTileEntity(x,y,z)).stroke(hit.sideHit)) {
                stack.damageItem(1,player);
                player.stopUsingItem();
            }
        }
    }
}
