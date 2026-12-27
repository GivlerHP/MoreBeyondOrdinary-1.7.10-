package ru.givler.mbo.block;

import ru.givler.mbo.api.content.MboBlocks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class BlockSuspiciousSediment extends BlockContainer {
    private final String name;
    private IIcon[] stages;

    public BlockSuspiciousSediment(boolean warm) {
        super(Material.sand);
        name=warm?"suspicious_sand":"suspicious_gravel";
        setBlockName("mbo."+name);
        setCreativeTab(CreativeTabs.tabBlock);
        setStepSound(warm?soundTypeSand:soundTypeGravel);
        setHardness(.25F);
        setHarvestLevel("shovel",0);
    }

    public TileEntity createNewTileEntity(World w,int meta) { return new Find(); }
    public int quantityDropped(Random r) { return 0; }
    protected boolean canSilkHarvest() { return false; }

    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister atlas) {
        stages=new IIcon[4];
        for (int i=0;i<4;i++) stages[i]=atlas.registerIcon("mbo:another/"+name+"_"+i);
    }

    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side,int meta) { return stages[meta&3]; }

    public void onBlockAdded(World w,int x,int y,int z) { if ((w.getBlockMetadata(x,y,z)&4)!=0) w.setBlockToAir(x,y,z);
        else w.scheduleBlockUpdate(x,y,z,this,2); }
    public void onNeighborBlockChange(World w,int x,int y,int z,Block neighbor) { onBlockAdded(w,x,y,z); }
    public void updateTick(World w,int x,int y,int z,Random random) {
        if (!w.isRemote && BlockFalling.func_149831_e(w,x,y-1,z)) {
            net.minecraft.entity.item.EntityFallingBlock fall=new net.minecraft.entity.item.EntityFallingBlock(w,x+.5,y+.5,z+.5,this,4);
            fall.field_145813_c=false;
            w.spawnEntityInWorld(fall);
        }
    }

    public static final class Find extends TileEntity {
        public int progress, face;
        public ItemStack loot;
        private long last;

        // Client presentation only. Keep the server's ten strokes and loot independent of FPS.
        private float fromProgress;
        private int animationAge, animationLength;
        private ItemStack retracting;

        @Override
        public boolean shouldRefresh(Block oldBlock,Block newBlock,int oldMeta,int newMeta,
                                     World world,int x,int y,int z) {
            // Bits 0..1 change the texture during brushing. Keep this renderer's live tile.
            return oldBlock!=newBlock || ((oldMeta^newMeta)&4)!=0;
        }

        public float visibleProgress(float partial) {
            if (animationAge>=animationLength) return progress;
            float t=Math.min(1F,(animationAge+partial)/animationLength);
            return fromProgress+(progress-fromProgress)*t*t*(3F-2F*t);
        }

        public ItemStack visibleLoot() {
            return progress>0 ? loot : retracting;
        }

        public boolean stroke(int side) {
            long now=worldObj.getTotalWorldTime();
            if (progress>0 && now-last<10) return false;
            boolean warm=getBlockType()==MboBlocks.suspiciousSand;
            if (progress==0) face=side;
            if (loot==null) loot=ArchaeologyLoot.roll(worldObj.rand,warm);
            last=now;
            worldObj.playSoundEffect(xCoord+.5,yCoord+.5,zCoord+.5,warm?"step.sand":"step.gravel",.8F,1.2F);
            if (++progress<10) {
                sync();
                return false;
            }
            ForgeDirection f=ForgeDirection.getOrientation(face);
            worldObj.setBlock(xCoord,yCoord,zCoord,warm?Blocks.sand:Blocks.gravel,0,3);
            EntityItem drop=new EntityItem(worldObj,xCoord+.5+f.offsetX*.7,yCoord+.5+f.offsetY*.7,zCoord+.5+f.offsetZ*.7,loot);
            drop.motionX=drop.motionY=drop.motionZ=0;
            worldObj.spawnEntityInWorld(drop);
            return true;
        }

        public void updateEntity() {
            if (worldObj.isRemote) {
                if (animationAge<animationLength && ++animationAge==animationLength) retracting=null;
                return;
            }
            if (progress>0 && worldObj.getTotalWorldTime()-last>=40) {
                progress=Math.max(0,progress-2);
                last=worldObj.getTotalWorldTime()-36;
                sync();
            }
        }

        private void sync() {
            markDirty();
            worldObj.setBlockMetadataWithNotify(xCoord,yCoord,zCoord,progress==0?0:progress<3?1:progress<6?2:3,2);
            worldObj.markBlockForUpdate(xCoord,yCoord,zCoord);
        }

        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setInteger("Progress",progress);
            tag.setInteger("Face",face);
            tag.setLong("Last",last);
            if (loot!=null) tag.setTag("Loot",loot.writeToNBT(new NBTTagCompound()));
        }
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            progress=tag.getInteger("Progress");
            face=tag.getInteger("Face");
            last=tag.getLong("Last");
            loot=ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Loot"));
        }
        public Packet getDescriptionPacket() {
            NBTTagCompound tag=new NBTTagCompound();
            writeToNBT(tag);
            if (progress==0) tag.removeTag("Loot");
            return new S35PacketUpdateTileEntity(xCoord,yCoord,zCoord,1,tag);
        }
        @Override
        public void onDataPacket(NetworkManager net,S35PacketUpdateTileEntity packet) {
            int previous=progress, previousFace=face;
            float start=visibleProgress(0F);
            ItemStack shown=visibleLoot();
            readFromNBT(packet.func_148857_g());
            if (progress==previous && face==previousFace) return;
            fromProgress=face==previousFace ? start : 0F;
            animationAge=0;
            // Strokes arrive every 10 ticks, decay steps every 4. A chunk snapshot can
            // already be partway through brushing, so don't replay all missed strokes.
            animationLength=progress>previous ? (progress==previous+1 ? 7 : 0) : 4;
            retracting=progress==0 ? shown : null;
        }
    }
}
