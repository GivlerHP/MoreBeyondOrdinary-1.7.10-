package ru.givler.mbo.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFence;
import net.minecraft.block.BlockWall;
import net.minecraft.block.material.Material;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import ru.givler.mbo.registry.CreativeTabRegistry;

/** Shared floor and hanging lantern. Metadata bit 0 selects the ceiling anchor. */
public class Lantern extends Block {
    public static int renderId = -1;
    public final int rgb;

    /** One 16x16 sprite or vertical animation strip per variant, named after its registry ID. */
    public Lantern(String name, int rgb) {
        super(Material.iron);
        this.rgb = rgb & 0xFFFFFF;
        setBlockName("mbo." + name);
        setBlockTextureName("mbo:portablelights/" + name);
        setCreativeTab(CreativeTabRegistry.tabMBOblocks);
        setHardness(3.5F);
        setResistance(3.5F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 0);
        setLightLevel(1F);
        setLightOpacity(0);
        setLanternBounds(false);
    }

    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public int getRenderType() { return renderId; }

    @Override public void setBlockBoundsForItemRender() {
        setLanternBounds(false);
    }

    private void setLanternBounds(boolean hanging) {
        setBlockBounds(4.5F/16, hanging ? 1F/16 : 0, 4.5F/16, 11.5F/16, hanging ? 1 : 12F/16, 11.5F/16);
    }

    @Override public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setLanternBounds((world.getBlockMetadata(x,y,z)&1)!=0);
    }

    @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world,x,y,z);
        return super.getCollisionBoundingBoxFromPool(world,x,y,z);
    }

    private static boolean supported(World w, int x, int y, int z, boolean hanging) {
        if (hanging) return w.isSideSolid(x,y+1,z,ForgeDirection.DOWN);
        if (w.isSideSolid(x,y-1,z,ForgeDirection.UP)) return true;
        // Forge 1.7.10 only whitelists the vanilla fence and wall instances for torches.
        Block below = w.getBlock(x,y-1,z);
        return below instanceof BlockFence || below instanceof BlockWall || below.canPlaceTorchOnTop(w,x,y-1,z);
    }

    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        return super.canPlaceBlockAt(w,x,y,z) && (supported(w,x,y,z,false) || supported(w,x,y,z,true));
    }

    @Override public int onBlockPlaced(World w, int x, int y, int z, int side,
                                        float hitX, float hitY, float hitZ, int meta) {
        return supported(w,x,y,z,true) && (side==0 || !supported(w,x,y,z,false)) ? 1 : 0;
    }

    @Override public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbor) {
        if (w.isRemote || supported(w,x,y,z,(w.getBlockMetadata(x,y,z)&1)!=0)) return;
        dropBlockAsItem(w,x,y,z,0,0);
        w.setBlockToAir(x,y,z);
    }
}
