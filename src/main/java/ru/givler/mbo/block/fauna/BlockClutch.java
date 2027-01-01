package ru.givler.mbo.block.fauna;

import ru.givler.mbo.container.PlayerInventorySync;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.block.BlockBase;
import ru.givler.mbo.block.model.CollisionShapeParts;
import ru.givler.mbo.block.model.ModelHitboxes;
import ru.givler.mbo.block.model.ModelParts;
import ru.givler.mbo.tileentity.TileClutch;

public final class BlockClutch extends BlockBase {
    public static int renderId;
    public final boolean nest;
    private final Shape[] shapes = new Shape[5];

    public static String modelName(boolean nest, int stage) {
        if (stage == 0) return "poultry/hay_nest";
        return "poultry/" + (nest ? "nested_clutch" : "ground_clutch") + (stage == 4 ? "" : "_" + stage);
    }

    private static final class Shape {
        final double[][] parts, inverses;
        final float[] bounds, outline;

        Shape(String model) {
            // RenderClutch faces north (mirrored X, positive Z), decor defaults to south.
            parts = ModelParts.rotate(ModelHitboxes.parts(model), 2, 0);
            inverses = ModelParts.inverses(parts);
            outline = ModelParts.outline(parts);
            float[] b = CollisionShapeParts.envelope(ModelHitboxes.get(model));
            bounds = new float[]{1-b[3], b[1], 1-b[5], 1-b[0], b[4], 1-b[2]};
        }
    }

    public BlockClutch(boolean nest) {
        super(Material.circuits, nest ? "mbo.hay_nest" : "mbo.ground_clutch", "fauna/nest_straw", false);
        this.nest = nest;
        if (!nest) {
            setCreativeTab(null);
            withNoDrop();
        }
        setHardness(.25F);
        setResistance(.5F);
        setHarvestLevel(null, -1);
        setStepSound(soundTypeGrass);
        for (int i = nest ? 0 : 1; i <= 4; i++) shapes[i] = new Shape(modelName(nest, i));
        bounds(0);
    }
    @Override public int getRenderType() { return renderId; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public boolean getBlocksMovement(IBlockAccess w, int x, int y, int z) { return true; }
    @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) { return null; }
    @Override public boolean hasTileEntity(int meta) { return true; }
    @Override public TileEntity createTileEntity(World w, int meta) { return new TileClutch(); }
    private Shape shape(int meta) { return shapes[Math.min(4, meta & 7)]; }
    private void bounds(int meta) {
        Shape s = shape(meta);
        if (s == null) { setBlockBounds(0,0,0,0,0,0); return; }
        float[] b = s.bounds;
        setBlockBounds(b[0],b[1],b[2],b[3],b[4],b[5]);
    }
    @Override public void setBlockBoundsBasedOnState(IBlockAccess w,int x,int y,int z) {
        bounds(w.getBlockMetadata(x,y,z));
    }
    public float[] outline(int meta) {
        Shape s = shape(meta);
        return s == null ? null : s.outline;
    }
    @Override public MovingObjectPosition collisionRayTrace(World w,int x,int y,int z,Vec3 start,Vec3 end) {
        int meta = w.getBlockMetadata(x,y,z);
        bounds(meta);
        return trace(meta,x,y,z,start,end);
    }
    MovingObjectPosition trace(int meta,int x,int y,int z,Vec3 start,Vec3 end) {
        Shape s = shape(meta);
        if (s == null) return null;
        double[] hit = ModelParts.rayTrace(s.parts,s.inverses,
                start.xCoord-x,start.yCoord-y,start.zCoord-z,end.xCoord-x,end.yCoord-y,end.zCoord-z);
        return hit == null ? null : new MovingObjectPosition(x,y,z,(int)hit[4],
                Vec3.createVectorHelper(x+hit[1],y+hit[2],z+hit[3]));
    }
    public static boolean supported(World w, int x, int y, int z) {
        return y > 0 && (w.getBlock(x,y-1,z) == Blocks.hopper || w.isSideSolid(x,y-1,z,ForgeDirection.UP));
    }
    @Override public boolean canPlaceBlockAt(World w, int x,int y,int z) {
        return supported(w,x,y,z) && super.canPlaceBlockAt(w,x,y,z);
    }
    @Override public void onNeighborBlockChange(World w,int x,int y,int z,Block neighbor) {
        if (!w.isRemote && !supported(w,x,y,z)) w.func_147480_a(x,y,z,true);
    }
    @Override public void updateTick(World w,int x,int y,int z,java.util.Random random) {
        if (nest || w.isRemote) return;
        TileEntity tile = w.getTileEntity(x,y,z);
        if (tile instanceof TileClutch) ((TileClutch)tile).checkDecay();
    }
    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer player,
            int side,float hitX,float hitY,float hitZ) {
        TileEntity tile = w.getTileEntity(x,y,z);
        if (!(tile instanceof TileClutch)) return false;
        TileClutch clutch = (TileClutch)tile;
        ItemStack held = player.getHeldItem();
        if (nest && !player.isSneaking() && held != null && held.stackSize > 0
                && (held.getItem()==Items.egg || held.getItem()==MboItems.duckEgg)) {
            if (w.isRemote) return true;
            ItemStack one=held.copy();
            one.stackSize=1;
            if (clutch.lay(one)) {
                if (!player.capabilities.isCreativeMode && --held.stackSize==0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem,null);
                if (!player.capabilities.isCreativeMode) PlayerInventorySync.afterBlockUse(player);
                w.playSoundEffect(x+.5,y+.5,z+.5,"mob.chicken.plop",.4F,1.1F);
            }
            return true;
        }
        if (clutch.first() == null) return false;
        if (w.isRemote) return true;
        boolean all = player.isSneaking();
        for (int slot=0; slot<clutch.getSizeInventory(); slot++) {
            ItemStack stack = clutch.decrStackSize(slot,all ? 16 : 1);
            if (stack == null) continue;
            player.inventory.addItemStackToInventory(stack);
            if (stack.stackSize > 0)
                player.dropPlayerItemWithRandomChoice(stack,false);
            if (!all) break;
        }
        PlayerInventorySync.afterBlockUse(player);
        w.playSoundEffect(x+.5,y+.5,z+.5,"random.pop",.35F,1.4F);
        if (!nest && clutch.first() == null) w.setBlockToAir(x,y,z);
        return true;
    }
    @Override public void breakBlock(World w,int x,int y,int z,Block block,int meta) {
        TileEntity tile = w.getTileEntity(x,y,z);
        if (!w.isRemote && tile instanceof TileClutch) {
            TileClutch clutch = (TileClutch)tile;
            for (int i=0; i<clutch.getSizeInventory(); i++) {
                ItemStack stack = clutch.getStackInSlot(i);
                if (stack != null) dropBlockAsItem(w,x,y,z,stack.copy());
            }
        }
        super.breakBlock(w,x,y,z,block,meta);
    }
    @Override public ItemStack getPickBlock(MovingObjectPosition hit,World w,int x,int y,int z,EntityPlayer player) {
        return nest ? new ItemStack(this) : new ItemStack((w.getBlockMetadata(x,y,z)&8)!=0 ? MboItems.duckEgg : Items.egg);
    }
}
