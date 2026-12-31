package ru.givler.mbo.entity.fauna;

import java.util.Arrays;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import ru.givler.mbo.block.fauna.BlockClutch;
import ru.givler.mbo.tileentity.TileClutch;
import sun.misc.Unsafe;

public final class ShelterSmoke {
    public static void check(Unsafe unsafe) throws Exception {
        Field w=(Field)unsafe.allocateInstance(Field.class);
        for (int n=0;n<=4;n++) {
            w.walls=n;
            w.roof=false;
            if (LayEgg.shelter(w,0,64,0)!=(n==4?-1:2*n)) throw new AssertionError("Wall count "+n);
            w.roof=true;
            if (LayEgg.shelter(w,0,64,0)!=(n==4?-1:2*n+1)) throw new AssertionError("Roof "+n);
        }
        TileClutch a=new TileClutch(), b=new TileClutch();
        a.xCoord=-16;
        b.zCoord=16;
        if (!LayEgg.crowded(Arrays.asList(a,b),0,0) || LayEgg.crowded(Arrays.asList(a,b),1,0))
            throw new AssertionError("Clutch limit radius");
        ItemStack egg=new ItemStack(new Item());
        w.block=new BlockClutch(false);
        a.setWorldObj(w);
        if (!a.lay(egg) || w.delay!=72000) throw new AssertionError("First deadline");
        w.now=5000;
        if (!a.lay(egg)) throw new AssertionError("Second egg");
        w.now=72000;
        a.checkDecay();
        if(w.delay!=5000 || w.removed || a.count()!=2) throw new AssertionError("Early expiration");
        w.now=77000;
        a.checkDecay();
        if (!w.removed || a.count()!=0) throw new AssertionError("Expired clutch must not drop eggs");
        w.removed=false;
        w.delay=0;
        w.block=new BlockClutch(true);
        b.setWorldObj(w);
        b.lay(egg);
        w.now+=100000;
        b.scheduleDecay();
        b.checkDecay();
        if (w.removed || w.delay!=0 || b.count()!=1) throw new AssertionError("Nest must persist");
        System.out.println("PASS shelter, ground limit, decay and permanent nests");
    }

    private static final class Field extends WorldServer {
        static final Block ROCK=new Block(Material.rock){}, AIR=new Block(Material.air){};
        int walls,delay;
        boolean roof,removed;
        long now;
        Block block;
        Field(){super(null,null,"test",0,null,new Profiler());}
        @Override public boolean blockExists(int x,int y,int z){return true;}
        @Override public Block getBlock(int x,int y,int z){
            if (block!=null) return block;
            if (y>64) return roof?ROCK:AIR;
            return (x>0?1:x<0?2:z>0?3:4)<=walls?ROCK:AIR;
        }
        @Override public long getTotalWorldTime(){return now;}
        @Override public void scheduleBlockUpdate(int x,int y,int z,Block b,int ticks){delay=ticks;}
        @Override public int getBlockMetadata(int x,int y,int z){return 0;}
        @Override public boolean setBlockMetadataWithNotify(int x,int y,int z,int meta,int flags){return true;}
        @Override public boolean setBlockToAir(int x,int y,int z){return removed=true;}
        @Override public void markTileEntityChunkModified(int x,int y,int z,TileEntity tile){}
        @Override public void func_147453_f(int x,int y,int z,Block b){}
        @Override public void markBlockForUpdate(int x,int y,int z){}
    }
}
