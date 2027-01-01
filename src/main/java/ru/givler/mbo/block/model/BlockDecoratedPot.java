package ru.givler.mbo.block.model;

import ru.givler.mbo.container.PlayerInventorySync;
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
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.oredict.OreDictionary;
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
        TileEntity tile=w.getTileEntity(x,y,z);
        ItemStack held=p.getHeldItem();
        if (!(tile instanceof Vessel) || !p.canPlayerEdit(x,y,z,side,held)) return true;
        Vessel v=(Vessel)tile;
        boolean ok;
        if (held==null) {
            ok=v.withdraw(p.inventory,p.isSneaking());
        } else {
            int moved=v.deposit(held);
            ok=moved>0;
            if (ok && !p.capabilities.isCreativeMode)
                p.inventory.decrStackSize(p.inventory.currentItem,moved);
        }
        if (ok) PlayerInventorySync.afterBlockUse(p);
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
            for (ItemStack stack:v.slots)
                if (stack!=null) w.spawnEntityInWorld(new EntityItem(w,x+.5,y+.5,z+.5,stack));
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
        // Standard stacks keep hopper transfers, comparator levels and byte-sized NBT counts valid.
        private final ItemStack[] slots=new ItemStack[8];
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
        public int getSizeInventory() { return slots.length; }
        public ItemStack getStackInSlot(int i) { return slots[i]; }
        public ItemStack first() {
            for (ItemStack s:slots) if (s!=null && s.stackSize>0) return s;
            return null;
        }
        public int count() {
            int total=0;
            for (ItemStack s:slots) if (s!=null) total+=s.stackSize;
            return total;
        }

        public static boolean grain(ItemStack s) {
            if (s==null || s.stackSize<=0) return false;
            Item item=s.getItem();
            if (item==Items.wheat || item instanceof ItemSeeds) return true;
            // MF2, GardenStuff, BoP and Growthcraft each implement their own seed item.
            String name=item.getClass().getSimpleName();
            if (name.endsWith("Seeds") || name.equals("ItemCropSeedMF") || name.equals("ItemSeedThistle"))
                return true;
            for (int id:OreDictionary.getOreIDs(s)) {
                String key=OreDictionary.getOreName(id);
                switch (key) {
                    case "cropWheat": case "cropRice": case "cropBarley": case "cropOat": case "cropOats":
                    case "cropRye": case "cropMillet": case "cropCorn": case "cropMaize": case "cropSorghum":
                    case "cropBuckwheat": case "cropSpelt": case "grain": case "listAllgrain":
                    case "listAllseed": case "listAllSeeds": return true;
                    default:
                        if (key.startsWith("seed") && !key.startsWith("seedOil")) return true;
                }
            }
            return false;
        }

        private static boolean same(ItemStack a,ItemStack b) {
            return a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a,b);
        }

        // Returns the quantity accepted. The caller owns the source stack.
        public int deposit(ItemStack source) {
            if (!grain(source)) return 0;
            ItemStack sample=first();
            if (sample!=null && !same(sample,source)) return 0;
            int left=source.stackSize;
            int limit=Math.min(getInventoryStackLimit(),source.getMaxStackSize());
            for (int i=0;i<slots.length && left>0;i++) {
                int amount=Math.min(left,limit-(slots[i]==null ? 0 : slots[i].stackSize));
                if (amount<=0) continue;
                if (slots[i]==null) {
                    slots[i]=source.copy();
                    slots[i].stackSize=amount;
                } else slots[i].stackSize+=amount;
                left-=amount;
            }
            if (left!=source.stackSize) markDirty();
            return source.stackSize-left;
        }

        public boolean withdraw(InventoryPlayer inventory,boolean whole) {
            ItemStack sample=first();
            if (sample==null) return false;
            int limit=Math.min(inventory.getInventoryStackLimit(),sample.getMaxStackSize());
            int wanted=Math.min(count(),whole ? limit : 1);
            int left=wanted;
            // Merge first, then use empty slots. Leave the selected hand free for successive clicks.
            ItemStack[] bag=inventory.mainInventory;
            for (int pass=0;pass<2 && left>0;pass++) {
                for (int i=0;i<bag.length && left>0;i++) {
                    if (i==inventory.currentItem) continue;
                    if (pass==0) {
                        if (bag[i]==null || !same(bag[i],sample)) continue;
                        int moved=Math.min(left,Math.max(0,limit-bag[i].stackSize));
                        bag[i].stackSize+=moved;
                        left-=moved;
                    } else if (bag[i]==null) {
                        bag[i]=sample.copy();
                        bag[i].stackSize=left;
                        left=0;
                    }
                }
            }
            if (left>0 && inventory.getCurrentItem()==null) {
                bag[inventory.currentItem]=sample.copy();
                bag[inventory.currentItem].stackSize=left;
                left=0;
            }
            int moved=wanted-left;
            if (moved==0) return false;
            for (int i=slots.length-1;i>=0 && moved>0;i--) {
                if (slots[i]==null) continue;
                int n=Math.min(moved,slots[i].stackSize);
                slots[i].stackSize-=n;
                moved-=n;
                if (slots[i].stackSize==0) slots[i]=null;
            }
            markDirty();
            return true;
        }

        @Override public void markDirty() {
            if (worldObj==null) return;
            super.markDirty();
            if (!worldObj.isRemote && !isInvalid()) worldObj.markBlockForUpdate(xCoord,yCoord,zCoord);
        }
        public ItemStack decrStackSize(int i,int n) {
            if (slots[i]==null || n<=0) return null;
            ItemStack result=slots[i].splitStack(Math.min(n,slots[i].stackSize));
            if (slots[i].stackSize==0) slots[i]=null;
            markDirty();
            return result;
        }
        public ItemStack getStackInSlotOnClosing(int i) { return decrStackSize(i,64); }
        public void setInventorySlotContents(int i,ItemStack value) {
            if (value!=null && value.stackSize>0) {
                if (value.stackSize>Math.min(64,value.getMaxStackSize())) return;
                for (int j=0;j<slots.length;j++)
                    if (j!=i && slots[j]!=null && !same(slots[j],value)) return;
            }
            slots[i]=value==null || value.stackSize<=0 ? null : value;
            markDirty();
        }
        public String getInventoryName() { return "tile.mbo.decorated_pot.name"; }
        public boolean hasCustomInventoryName() { return false; }
        public int getInventoryStackLimit() { return 64; }
        public boolean isUseableByPlayer(EntityPlayer p) { return false; }
        public void openInventory() {}
        public void closeInventory() {}
        public boolean isItemValidForSlot(int i,ItemStack value) {
            if (i<0 || i>=slots.length || !grain(value)) return false;
            ItemStack sample=first();
            return (sample==null || same(sample,value))
                    && (slots[i]==null || slots[i].stackSize<Math.min(64,value.getMaxStackSize()));
        }
        // Slot zero retains the key used by original single-stack vessels.
        private static String key(int i) { return i==0 ? "Item" : "Item"+i; }
        private void writeContents(NBTTagCompound n) {
            n.setIntArray("Sides",sides);
            for (int i=0;i<slots.length;i++) {
                if (slots[i]==null) n.removeTag(key(i));
                else n.setTag(key(i),slots[i].writeToNBT(new NBTTagCompound()));
            }
        }
        private void readContents(NBTTagCompound n) {
            sides=BlockDecoratedPot.sides(n);
            for (int i=0;i<slots.length;i++)
                slots[i]=n.hasKey(key(i)) ? ItemStack.loadItemStackFromNBT(n.getCompoundTag(key(i))) : null;
        }
        public void writeToNBT(NBTTagCompound n) {
            super.writeToNBT(n);
            writeContents(n);
        }
        public void readFromNBT(NBTTagCompound n) {
            super.readFromNBT(n);
            textureName=TEXTURE;
            modelName=MODEL;
            readContents(n);
        }
        public Packet getDescriptionPacket() {
            NBTTagCompound n=new NBTTagCompound();
            writeContents(n);
            return new S35PacketUpdateTileEntity(xCoord,yCoord,zCoord,1,n);
        }
        public void onDataPacket(NetworkManager net,S35PacketUpdateTileEntity packet) {
            readContents(packet.func_148857_g());
        }
    }
}
