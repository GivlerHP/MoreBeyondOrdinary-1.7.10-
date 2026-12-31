package ru.givler.mbo.tileentity;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.block.fauna.BlockClutch;
import ru.givler.mbo.entity.fauna.Poultry;
import ru.givler.mbo.entity.fauna.EntityMBODuck;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.util.AxisAlignedBB;

/** Separate stacks preserve the trust tag on duck eggs. Capacity is shared. */
public final class TileClutch extends TileEntity implements ISidedInventory {
    private static final int[] OUTPUT = {0, 1, 2, 3}, NONE = {};
    private final ItemStack[] eggs = new ItemStack[OUTPUT.length];
    private int warmth, required;
    static final int LIFETIME = 3 * 24000;
    private long expiresAt;
    private int bird;
    private long until;

    public boolean available(int id, long tick) {
        return bird == id || until <= tick;
    }

    public void reserve(int id, long tick) {
        bird = id;
        until = tick + 40;
    }

    public void release(int id) {
        if (bird == id) until = 0;
    }

    public boolean nest() { return getBlockType() instanceof BlockClutch && ((BlockClutch)getBlockType()).nest; }
    public int capacity() { return nest() ? 16 : 4; }
    public int count() {
        int total = 0;
        for (ItemStack egg : eggs) if (egg != null) total += egg.stackSize;
        return total;
    }
    public String label() {
        return StatCollector.translateToLocalFormatted("mbo.clutch.count", count(), capacity());
    }
    public ItemStack first() {
        for (ItemStack egg : eggs) if (egg != null) return egg;
        return null;
    }

    public boolean canBrood(ItemStack kind) {
        return nest() && count() >= 4 && first().isItemEqual(kind);
    }

    /** Only time spent sitting counts. Emptying a nest never transfers warmth to another batch. */
    public boolean warm() {
        if (worldObj == null || worldObj.isRemote || !nest() || count() < 4) return false;
        if (required <= 0) required = 12000 + worldObj.rand.nextInt(6001);
        if (++warmth < required) {
            if (warmth % 100 == 0) super.markDirty();
            return false;
        }
        warmth = required - 1;
        Class<?> type = first().getItem()==MboItems.duckEgg ? EntityMBODuck.class : EntityChicken.class;
        AxisAlignedBB area = AxisAlignedBB.getBoundingBox(xCoord,yCoord,zCoord,xCoord+1,yCoord+1,zCoord+1).expand(8,4,8);
        int space = 12 - worldObj.getEntitiesWithinAABB(type,area).size();
        if (space <= 0) return true;
        ItemStack[] batch = new ItemStack[4];
        int[] used = new int[eggs.length];
        for (int i=0,n=0; i<eggs.length && n<4; i++) {
            if (eggs[i]==null) continue;
            used[i] = Math.min(4-n,eggs[i].stackSize);
            for (int j=0;j<used[i];j++) batch[n++] = eggs[i];
        }
        int chicks = Math.min(space,1+worldObj.rand.nextInt(3));
        boolean spawned = false;
        for (int i=0;i<chicks;i++) {
            int pick = i+worldObj.rand.nextInt(4-i);
            ItemStack origin = batch[pick];
            batch[pick] = batch[i];
            spawned |= Poultry.hatch(worldObj,xCoord,yCoord,zCoord,origin);
        }
        if (spawned) {
            for (int i=0;i<eggs.length;i++)
                if (used[i]>0 && (eggs[i].stackSize-=used[i])==0) eggs[i]=null;
            warmth=required=0;
            markDirty();
            worldObj.playSoundEffect(xCoord+.5,yCoord+.5,zCoord+.5,"mob.chicken.say",.7F,1.6F);
        }
        return true;
    }

    private int slotFor(ItemStack egg) {
        if (count() >= capacity() || first() != null && !first().isItemEqual(egg)) return -1;
        int free = -1;
        for (int i = eggs.length-1; i >= 0; --i) {
            if (eggs[i] == null) free = i;
            else if (ItemStack.areItemStackTagsEqual(eggs[i], egg)) return i;
        }
        return free;
    }

    public boolean accepts(ItemStack egg) { return slotFor(egg) >= 0; }
    public boolean lay(ItemStack egg) {
        int i = slotFor(egg);
        if (i < 0 || egg.stackSize != 1) return false;
        if (eggs[i] == null) eggs[i] = egg.copy();
        else eggs[i].stackSize++;
        if (worldObj != null && !worldObj.isRemote && !nest()) {
            expiresAt = worldObj.getTotalWorldTime() + LIFETIME;
            worldObj.scheduleBlockUpdate(xCoord,yCoord,zCoord,getBlockType(),LIFETIME);
        }
        markDirty();
        return true;
    }

    // Called after chunk load too. Old saves get a full grace period.
    public void scheduleDecay() {
        if (worldObj == null || worldObj.isRemote || isInvalid() || nest()) return;
        long now = worldObj.getTotalWorldTime();
        if (expiresAt == 0 && count() > 0) {
            expiresAt = now + LIFETIME;
            super.markDirty();
        }
        worldObj.scheduleBlockUpdate(xCoord,yCoord,zCoord,getBlockType(),
                (int)Math.max(1,Math.min(LIFETIME,expiresAt-now)));
    }

    public void checkDecay() {
        if (worldObj == null || worldObj.isRemote || isInvalid() || nest()) return;
        // Scheduled ticks are deduplicated. Another egg may have extended the deadline.
        if (count() > 0 && (expiresAt == 0 || expiresAt > worldObj.getTotalWorldTime())) {
            scheduleDecay();
            return;
        }
        java.util.Arrays.fill(eggs,null); // breakBlock must not scatter expired eggs.
        worldObj.setBlockToAir(xCoord,yCoord,zCoord);
    }

    public static int stage(boolean nest, int count) { return nest ? (count + 3) / 4 : count; }

    @Override public void markDirty() {
        super.markDirty();
        if (worldObj == null || worldObj.isRemote || isInvalid()) return;
        if (count() < 4) warmth = required = 0;
        int meta = stage(nest(), count());
        if (first() != null && first().getItem() == MboItems.duckEgg) meta |= 8;
        if (worldObj.getBlockMetadata(xCoord, yCoord, zCoord) != meta)
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, meta, 2);
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }
    @Override public boolean canUpdate() { return false; }
    // A new visual stage still owns the same inventory.
    @Override public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta,
            World world, int x, int y, int z) {
        return oldBlock != newBlock;
    }
    @Override public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Warmth",warmth);
        tag.setInteger("Required",required);
        if (expiresAt != 0) tag.setLong("ExpiresAt",expiresAt);
        for (int i = 0; i < eggs.length; i++)
            if (eggs[i] != null) tag.setTag("Egg"+i, eggs[i].writeToNBT(new NBTTagCompound()));
    }
    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        warmth=tag.getInteger("Warmth");
        required=tag.getInteger("Required");
        expiresAt=tag.getLong("ExpiresAt");
        for (int i = 0; i < eggs.length; i++)
            eggs[i] = ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Egg"+i));
    }
    @Override public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord,yCoord,zCoord,0,tag);
    }
    @Override public void onDataPacket(NetworkManager manager, S35PacketUpdateTileEntity packet) {
        readFromNBT(packet.func_148857_g());
    }

    @Override public int getSizeInventory() { return eggs.length; }
    @Override public ItemStack getStackInSlot(int i) { return eggs[i]; }
    @Override public ItemStack decrStackSize(int i, int amount) {
        if (eggs[i] == null || amount <= 0) return null;
        ItemStack taken = eggs[i].splitStack(Math.min(amount, eggs[i].stackSize));
        if (eggs[i].stackSize == 0) eggs[i] = null;
        markDirty();
        return taken;
    }
    @Override public ItemStack getStackInSlotOnClosing(int i) { return null; }
    // Vanilla hoppers restore their snapshot here if the destination rejects an egg.
    @Override public void setInventorySlotContents(int i, ItemStack stack) { eggs[i] = stack; markDirty(); }
    @Override public String getInventoryName() { return getBlockType().getUnlocalizedName()+".name"; }
    @Override public boolean hasCustomInventoryName() { return false; }
    @Override public int getInventoryStackLimit() { return capacity(); }
    @Override public boolean isUseableByPlayer(EntityPlayer player) { return false; }
    @Override public void openInventory() {}
    @Override public void closeInventory() {}
    @Override public boolean isItemValidForSlot(int slot, ItemStack stack) { return false; }
    @Override public int[] getAccessibleSlotsFromSide(int side) { return side == 0 && nest() ? OUTPUT : NONE; }
    @Override public boolean canInsertItem(int i, ItemStack stack, int side) { return false; }
    @Override public boolean canExtractItem(int i, ItemStack stack, int side) { return side == 0 && nest(); }
}
