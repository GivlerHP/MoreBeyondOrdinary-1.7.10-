package ru.givler.mbo.block.model;

import ru.givler.mbo.api.content.MboItems;

import net.minecraft.block.Block;
import ru.givler.mbo.block.BlockDecorModel;
import ru.givler.mbo.tileentity.ModelTileBase;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public final class BlockDecoratedPot extends BlockDecorModel {
    @Override public float outlineLift() { return 0; }
    public static final String MODEL="decorated_pot";
    public static final String TEXTURE="decorated_pot/decorated_pot_base";

    public BlockDecoratedPot() {
        super(Material.rock,"mbo.decorated_pot",TEXTURE,MODEL,false);
        withDynamicModelRender();
        withParticle(net.minecraft.init.Blocks.hardened_clay);
        setCreativeTab(CreativeTabs.tabDecorations);
        setHardness(.2F);
        applyModelHitboxes();
    }

    // The decor base uses ITileEntityProvider, so forward block events to the vessel explicitly.
    @Override public boolean onBlockEventReceived(World world,int x,int y,int z,int id,int value) {
        TileEntity tile=world.getTileEntity(x,y,z);
        return tile instanceof Vessel && tile.receiveClientEvent(id,value);
    }

    public static final class PotItem extends ItemBlock {
        public PotItem(Block b) { super(b); setMaxStackSize(1); }
    }

    public TileEntity createNewTileEntity(World w,int meta) { return new Vessel(); }
    public int quantityDropped(java.util.Random r) { return 0; }
    @Override public int quantityDropped(int meta,int fortune,java.util.Random random) { return 0; }

    public static int[] sides(NBTTagCompound tag) {
        int[] a=tag==null?null:tag.getIntArray("Sides");
        if (a==null || a.length!=4) return new int[4];
        for (int i=0;i<4;i++) if (a[i]<0 || a[i]>MboItems.POTTERY_PATTERNS.length) a[i]=0;
        return a;
    }

    public void onBlockPlacedBy(World w,int x,int y,int z,EntityLivingBase owner,ItemStack stack) {
        Vessel v=(Vessel)w.getTileEntity(x,y,z);
        v.sides=sides(stack.getTagCompound());
        w.setBlockMetadataWithNotify(x,y,z,MathHelper.floor_double(owner.rotationYaw/90+.5)&3,2);
        v.markDirty();
        w.markBlockForUpdate(x,y,z);
    }

    public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float a,float b,float c) {
        if (w.isRemote) return true;
        Vessel v=(Vessel)w.getTileEntity(x,y,z);
        ItemStack held=p.getHeldItem();
        boolean ok=held!=null && v.isItemValidForSlot(0,held);
        if (ok) {
            if (v.stack==null) { v.stack=held.copy(); v.stack.stackSize=1; }
            else v.stack.stackSize++;
            if (!p.capabilities.isCreativeMode && --held.stackSize==0) p.inventory.setInventorySlotContents(p.inventory.currentItem,null);
            v.markDirty();
        }
        w.addBlockEvent(x,y,z,this,1,ok?1:0);
        w.playSoundEffect(x+.5,y+.5,z+.5,ok?"random.pop":"dig.stone",.7F,ok?1.3F:.8F);
        return true;
    }

    public boolean hasComparatorInputOverride() { return true; }
    public int getComparatorInputOverride(World w,int x,int y,int z,int side) {
        return net.minecraft.inventory.Container.calcRedstoneFromInventory((Vessel)w.getTileEntity(x,y,z));
    }

    public void onBlockHarvested(World w,int x,int y,int z,int meta,EntityPlayer p) {
        Vessel v=(Vessel)w.getTileEntity(x,y,z);
        if (v==null) return;
        v.creative=p.capabilities.isCreativeMode;
        ItemStack s=p.getHeldItem();
        v.shatter=s!=null && !EnchantmentHelper.getSilkTouchModifier(p)
                && (s.getItem() instanceof ItemTool || s.getItem() instanceof ItemSword || !s.getItem().getToolClasses(s).isEmpty());
    }

    public void breakBlock(World w,int x,int y,int z,Block block,int meta) {
        Vessel v=(Vessel)w.getTileEntity(x,y,z);
        if (v!=null && !w.isRemote) {
            if (v.stack!=null) w.spawnEntityInWorld(new EntityItem(w,x+.5,y+.5,z+.5,v.stack));
            if (!v.creative) {
                if (v.shatter) {
                    for (int pattern:v.sides) dropBlockAsItem(w,x,y,z,new ItemStack(pattern==0?Items.brick:MboItems.potterySherds[pattern-1]));
                } else {
                    ItemStack pot=new ItemStack(this);
                    pot.setTagCompound(new NBTTagCompound());
                    pot.getTagCompound().setIntArray("Sides",v.sides);
                    dropBlockAsItem(w,x,y,z,pot);
                }
            }
        }
        super.breakBlock(w,x,y,z,block,meta);
    }

    public static final class Vessel extends ModelTileBase implements IInventory {
        public Vessel() { super(TEXTURE,MODEL); }
        @Override public boolean usesDynamicRender() { return true; }
        int[] sides=new int[4];
        ItemStack stack;
        boolean shatter,creative,positive;
        public int pattern(int face) { return sides[face]; }
        public boolean positiveWobble() { return positive; }
        public long wobbleStart() { return wobble; }
        long wobble=-100;
        public boolean canUpdate() { return false; }
        public boolean receiveClientEvent(int id,int value) {
            wobble=worldObj.getTotalWorldTime();
            positive=value==1;
            return true;
        }
        public int getSizeInventory() { return 1; }
        public ItemStack getStackInSlot(int i) { return stack; }
        public ItemStack decrStackSize(int i,int n) {
            if (stack==null) return null;
            ItemStack result=stack.splitStack(Math.min(n,stack.stackSize));
            if (stack.stackSize==0) stack=null;
            markDirty();
            return result;
        }
        public ItemStack getStackInSlotOnClosing(int i) { return decrStackSize(i,64); }
        public void setInventorySlotContents(int i,ItemStack value) { stack=value; markDirty(); }
        public String getInventoryName() { return "tile.mbo.decorated_pot.name"; }
        public boolean hasCustomInventoryName() { return false; }
        public int getInventoryStackLimit() { return 64; }
        public boolean isUseableByPlayer(EntityPlayer p) { return false; }
        public void openInventory() {}
        public void closeInventory() {}
        public boolean isItemValidForSlot(int i,ItemStack value) {
            return stack==null || (stack.isItemEqual(value) && ItemStack.areItemStackTagsEqual(stack,value)
                    && stack.stackSize<stack.getMaxStackSize());
        }
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            n.setIntArray("Sides",sides);
            if (stack!=null) n.setTag("Item",stack.writeToNBT(new NBTTagCompound()));
        }
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            // Original mbo:vessel saves predate the decor model fields.
            textureName=TEXTURE;
            modelName=MODEL;
            sides=BlockDecoratedPot.sides(n);
            stack=ItemStack.loadItemStackFromNBT(n.getCompoundTag("Item"));
        }
        public Packet getDescriptionPacket() {
            NBTTagCompound n=new NBTTagCompound();
            n.setIntArray("Sides",sides);
            return new S35PacketUpdateTileEntity(xCoord,yCoord,zCoord,1,n);
        }
        public void onDataPacket(NetworkManager net,S35PacketUpdateTileEntity packet) {
            sides=BlockDecoratedPot.sides(packet.func_148857_g());
        }
    }
}
