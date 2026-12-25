package ru.givler.mbo.block.fauna;


import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

/** Metadata zero retains existing floor colonies. 2..5 are outward wall faces. */
public final class BlockCoralPlant extends Block {
    public static int renderId=1;
    public final boolean fan;

    public static void register() {
        for (String family:new String[]{"tube","brain","bubble","fire","horn"}) {
            for (String suffix:new String[]{"_coral","_coral_fan"}) {
                String name=family+suffix;
                GameRegistry.registerBlock(new BlockCoralPlant(name),name);
            }
        }
    }

    public BlockCoralPlant(String name) {
        super(Material.water);
        fan=name.endsWith("_fan");
        setBlockName("mbo."+name);
        setBlockTextureName("mbo:coral/"+name);
        setHardness(0);
        setLightOpacity(3);
        setStepSound(soundTypeGrass);
        setCreativeTab(CreativeTabs.tabDecorations);
        setBlockBounds(.1F,0,.1F,.9F,name.endsWith("_fan")?.4F:.8F,.9F);
    }
    public int getRenderType() { return renderId; }
    public int getRenderBlockPass() { return 1; }
    public boolean renderAsNormalBlock() { return false; }
    public boolean isOpaqueCube() { return false; }
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w,int x,int y,int z) { return null; }
    public static boolean supports(World w,int x,int y,int z,int face) {
        ForgeDirection dir=ForgeDirection.getOrientation(face);
        int bx=x-dir.offsetX, by=y-dir.offsetY, bz=z-dir.offsetZ;
        return w.blockExists(bx,by,bz) && w.getBlock(bx,by,bz).isSideSolid(w,bx,by,bz,dir);
    }
    private static boolean source(World w,int x,int y,int z) {
        Block b=w.getBlock(x,y,z);
        return (b==Blocks.water || b==Blocks.flowing_water) && w.getBlockMetadata(x,y,z)==0;
    }
    public boolean canPlaceBlockAt(World w,int x,int y,int z) {
        if (!source(w,x,y,z)) return false;
        for(int face=1;face<=(fan?5:1);face++) if(supports(w,x,y,z,face)) return true;
        return false;
    }
    public boolean canPlaceBlockOnSide(World w,int x,int y,int z,int side) {
        return source(w,x,y,z) && (supports(w,x,y,z,1)
                || fan && side>=2 && side<=5 && supports(w,x,y,z,side));
    }
    public int onBlockPlaced(World w,int x,int y,int z,int side,float u,float v,float d,int meta) {
        return fan && side>=2 && side<=5 && supports(w,x,y,z,side) ? side : 0;
    }
    public void setBlockBoundsBasedOnState(IBlockAccess w,int x,int y,int z) {
        if (!fan) { setBlockBounds(.125F,0,.125F,.875F,.9375F,.875F); return; }
        switch(w.getBlockMetadata(x,y,z)) {
            case 2: setBlockBounds(0,.25F,.3125F,1,.75F,1); break;
            case 3: setBlockBounds(0,.25F,0,1,.75F,.6875F); break;
            case 4: setBlockBounds(.3125F,.25F,0,1,.75F,1); break;
            case 5: setBlockBounds(0,.25F,0,.6875F,.75F,1); break;
            default: setBlockBounds(.125F,0,.125F,.875F,.25F,.875F);
        }
    }
    public void onNeighborBlockChange(World w,int x,int y,int z,Block b) {
        int face=w.getBlockMetadata(x,y,z);
        if (!w.isRemote && !supports(w,x,y,z,fan && face>=2 && face<=5 ? face : 1))
            w.setBlock(x,y,z,Blocks.water,0,3);
    }
    public int damageDropped(int meta) { return 0; }
    public boolean removedByPlayer(World w,EntityPlayer p,int x,int y,int z,boolean harvest) {
        return w.setBlock(x,y,z,Blocks.water,0,3);
    }
    protected boolean canSilkHarvest() { return true; }
    public int quantityDropped(java.util.Random r) { return 0; }
}
