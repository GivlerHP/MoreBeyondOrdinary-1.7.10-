package ru.givler.mbo.block.fauna;


import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.block.BlockBase;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

public final class BlockSeaPickle extends BlockBase {
    public static int renderId=1;
    // Keep the existing water block and its 0..3 metadata for generated reefs.
    // 1.7.10 material is per block, so dry colonies use a hidden block ID.
    public static BlockSeaPickle dry;
    public final boolean wet;
    private static final ThreadLocal<Integer> PASS = new ThreadLocal<Integer>();

    public BlockSeaPickle() { this(true); }
    public BlockSeaPickle(boolean wet) {
        super(wet ? Material.water : Material.plants, "mbo.sea_pickle");
        this.wet=wet;
        setBlockTextureName("mbo:fauna/sea_pickle");
        withTab(wet ? CreativeTabs.tabDecorations : null).withOpacity(wet ? 3 : 0).withHardness(0);
        bounds(0);
    }
    public static final class PickleItem extends ItemBlock {
        public PickleItem(Block b) { super(b); }
        @Override
        public boolean placeBlockAt(ItemStack stack,EntityPlayer player,World w,int x,int y,int z,int side,
                                    float hitX,float hitY,float hitZ,int meta) {
            if (!source(w,x,y,z)) return w.setBlock(x,y,z,dry,0,3);
            return super.placeBlockAt(stack,player,w,x,y,z,side,hitX,hitY,hitZ,meta);
        }
        // A ray can hit either the small colony itself or the face behind it.
        private ForgeDirection target(World w,int x,int y,int z,int side) {
            if (w.getBlock(x,y,z) instanceof BlockSeaPickle) return ForgeDirection.UNKNOWN;
            ForgeDirection face=ForgeDirection.getOrientation(side);
            return w.getBlock(x+face.offsetX,y+face.offsetY,z+face.offsetZ) instanceof BlockSeaPickle ? face : null;
        }

        private boolean canAdd(World w,int x,int y,int z,int side,EntityPlayer player,ItemStack stack) {
            return stack.stackSize>0 && (w.getBlockMetadata(x,y,z)&3)<3 && player.canPlayerEdit(x,y,z,side,stack);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean func_150936_a(World w,int x,int y,int z,int side,EntityPlayer player,ItemStack stack) {
            ForgeDirection offset=target(w,x,y,z,side);
            if (offset==null) return super.func_150936_a(w,x,y,z,side,player,stack);
            return canAdd(w,x+offset.offsetX,y+offset.offsetY,z+offset.offsetZ,side,player,stack);
        }

        @Override
        public boolean onItemUse(ItemStack stack,EntityPlayer player,World w,int x,int y,int z,int side,
                                 float hitX,float hitY,float hitZ) {
            ForgeDirection offset=target(w,x,y,z,side);
            if (offset==null) return super.onItemUse(stack,player,w,x,y,z,side,hitX,hitY,hitZ);
            x+=offset.offsetX;
            y+=offset.offsetY;
            z+=offset.offsetZ;
            if (!canAdd(w,x,y,z,side,player,stack)) return false;
            if (w.isRemote) return true;
            int next=(w.getBlockMetadata(x,y,z)&3)+1;
            if (!w.setBlockMetadataWithNotify(x,y,z,next,3)) return false;
            w.func_147451_t(x,y,z);
            w.playSoundEffect(x+.5,y+.5,z+.5,"dig.grass",.6F,1.1F);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return true;
        }
    }
    public int getRenderType() { return renderId; }
    public int getRenderBlockPass() { return wet ? 1 : 0; }
    public boolean canRenderInPass(int pass) {
        PASS.set(pass);
        return pass==0 || wet && pass==1;
    }
    public boolean waterPass() { return wet && Integer.valueOf(1).equals(PASS.get()); }
    public boolean renderAsNormalBlock() { return false; }
    public boolean isOpaqueCube() { return false; }
    public boolean isReplaceable(IBlockAccess w,int x,int y,int z) { return false; }
    private void bounds(int meta) {
        float inset=(meta==0 ? 6 : meta==1 ? 3 : 2)/16F;
        withBounds(inset,0,inset,1-inset,(meta==3 ? 7 : 6)/16F,1-inset);
    }
    public void setBlockBoundsBasedOnState(IBlockAccess w,int x,int y,int z) {
        bounds(w.getBlockMetadata(x,y,z)&3);
    }
    public net.minecraft.util.AxisAlignedBB getCollisionBoundingBoxFromPool(World w,int x,int y,int z) {
        setBlockBoundsBasedOnState(w,x,y,z);
        return super.getCollisionBoundingBoxFromPool(w,x,y,z);
    }
    private static boolean source(World w,int x,int y,int z) {
        Block b=w.getBlock(x,y,z);
        return (b==Blocks.water || b==Blocks.flowing_water) && w.getBlockMetadata(x,y,z)==0;
    }
    private static boolean supported(World w,int x,int y,int z) {
        Block below=w.getBlock(x,y-1,z);
        if (below.isSideSolid(w,x,y-1,z,net.minecraftforge.common.util.ForgeDirection.UP)) return true;
        net.minecraft.util.AxisAlignedBB box=below.getCollisionBoundingBoxFromPool(w,x,y-1,z);
        return box!=null && box.maxY>=y;
    }
    public boolean canPlaceBlockAt(World w,int x,int y,int z) {
        return (w.isAirBlock(x,y,z) || source(w,x,y,z)) && supported(w,x,y,z);
    }
    public int getLightValue(IBlockAccess w,int x,int y,int z) {
        return wet ? 6+3*(w.getBlockMetadata(x,y,z)&3) : 0;
    }
    public Item getItemDropped(int meta,java.util.Random rand,int fortune) { return Item.getItemFromBlock(MboBlocks.seaPickle); }
    @SideOnly(Side.CLIENT)
    public Item getItem(World w,int x,int y,int z) { return Item.getItemFromBlock(MboBlocks.seaPickle); }
    public int quantityDropped(int meta,int fortune,java.util.Random rand) { return 1+(meta&3); }
    public void onNeighborBlockChange(World w,int x,int y,int z,Block other) {
        if (!w.isRemote && !supported(w,x,y,z)) {
            dropBlockAsItem(w,x,y,z,w.getBlockMetadata(x,y,z),0);
            w.setBlock(x,y,z,wet ? Blocks.water : Blocks.air,0,3);
        }
    }
    public boolean removedByPlayer(World w,EntityPlayer p,int x,int y,int z,boolean harvest) {
        return w.setBlock(x,y,z,wet ? Blocks.water : Blocks.air,0,3);
    }
    public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float u,float v,float d) {
        ItemStack stack=p.getHeldItem();
        if (!wet || stack==null || stack.getItem()!=Items.dye || stack.getItemDamage()!=15
                || w.getBlock(x,y-1,z)!=MboBlocks.coralBlock || !p.canPlayerEdit(x,y,z,side,stack)) return false;
        if (!w.isRemote) {
            w.setBlockMetadataWithNotify(x,y,z,3,3);
            w.func_147451_t(x,y,z);
            for (int dx=-2;dx<=2;dx++) {
                int span=2-Math.abs(dx);
                for (int dz=-span;dz<=span;dz++) for (int py=y-1;py<=y;py++) {
                    int px=x+dx,pz=z+dz;
                    if (px==x && pz==z && py==y || w.rand.nextInt(6)!=0) continue;
                    if (source(w,px,py,pz) && w.getBlock(px,py-1,pz)==MboBlocks.coralBlock
                            && p.canPlayerEdit(px,py,pz,side,stack)) w.setBlock(px,py,pz,this,w.rand.nextInt(4),3);
                }
            }
            w.playAuxSFX(2005,x,y,z,0);
            if (!p.capabilities.isCreativeMode) stack.stackSize--;
        }
        return true;
    }
}
