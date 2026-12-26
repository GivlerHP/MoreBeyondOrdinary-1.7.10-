package ru.givler.mbo.block;

import net.minecraft.util.Vec3;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import ru.givler.mbo.tileentity.TileEntityModelCollision;
import ru.givler.mbo.api.content.MboBlocks;
import net.minecraft.util.AxisAlignedBB;
import ru.givler.mbo.block.model.BlockDecorCage;
import ru.givler.mbo.tileentity.ModelTileBase;
import java.util.*;

final class CageMotionSmoke {
    static final class World extends net.minecraft.world.WorldServer {
        World() { super(null,null,"cage",0,null,null); }
        int tick, facing;
        ModelTileBase tile;
        @Override public long getTotalWorldTime() { return 100+tick; }
        @Override public int getBlockMetadata(int x,int y,int z) { return facing; }
        BlockDecorCage cage;
        TileEntityModelCollision[] helpers;
        boolean blocked;
        @Override public List getEntitiesWithinAABB(Class type, AxisAlignedBB box) { return Collections.emptyList(); }
        @Override public boolean blockExists(int x,int y,int z) { return true; }
        @Override public Block getBlock(int x,int y,int z) {
            if (y<0 || y>1 || x!=0 || z<0 || z>1) return Blocks.air;
            if (z==0) return cage;
            if (blocked && y==1) return Blocks.stone;
            return helpers[y]==null ? Blocks.air : MboBlocks.modelCollisionPart;
        }
        @Override public TileEntity getTileEntity(int x,int y,int z) { return z==0 ? tile : helpers[y]; }
        @Override public boolean setBlock(int x,int y,int z,Block block,int meta,int flags) {
            TileEntityModelCollision h=new TileEntityModelCollision();
            h.xCoord=x; h.yCoord=y; h.zCoord=z; h.setWorldObj(this);
            helpers[y]=h;
            return true;
        }
        @Override public boolean setBlockToAir(int x,int y,int z) { helpers[y]=null; return true; }
        @Override public void markTileEntityChunkModified(int x,int y,int z,TileEntity te) {}
        @Override public void markBlockForUpdate(int x,int y,int z) {}
        @Override public void scheduleBlockUpdate(int x,int y,int z,Block block,int delay) {}
        @Override public void playSoundEffect(double x,double y,double z,String name,float vol,float pitch) {}
    }

    static void check(sun.misc.Unsafe unsafe) throws Exception {
        World w=(World)unsafe.allocateInstance(World.class);
        BlockDecorCage cage=new BlockDecorCage();
        w.cage=cage;
        w.helpers=new TileEntityModelCollision[2];
        w.tile=(ModelTileBase)cage.createNewTileEntity(w,0);
        w.tile.setWorldObj(w);
        int[] dx={0,-1,0,1},dz={1,0,-1,0};
        for (int f=0;f<4;f++) {
            w.facing=f;
            w.tile.cageChangedAt=100;
            for (boolean opening:new boolean[]{true,false}) {
                w.tile.cageOpen=opening;
                float[] last=null;
                for (w.tick=0;w.tick<=10;w.tick++) {
                    int progress=opening?w.tick:10-w.tick;
                    float[] outline=cage.getModelOutline(w,0,0,0);
                    if (outline==null || Arrays.equals(last,outline)) throw new AssertionError("Still door "+progress);
                    if (progress==0 && outline.length!=12*6) throw new AssertionError("Expected one closed cage outline");
                    last=outline;
                    for (int y=0;y<2;y++) {
                        float[][] frame=cage.collisionCell(w,0,0,0,0,y,0);
                        float[][] leaf=cage.collisionCell(w,0,0,0,dx[f],y,dz[f]);
                        if (progress==0 && (frame.length!=5 || leaf.length!=0)
                                || progress==10 && (frame.length!=4 || leaf.length==0)
                                || progress==5 && leaf.length<2)
                            throw new AssertionError("Door cells "+progress+" "+f+" "+y+" "+frame.length+"/"+leaf.length);
                        // The transparent space between bars belongs to the same door panel.
                        double bx=.5, bz=.5;
                        if (progress==0) {
                            Vec3 start=Vec3.createVectorHelper(bx+.5*dx[f],y+.35,bz+.5*dz[f]);
                            Vec3 end=Vec3.createVectorHelper(bx,y+.35,bz);
                            net.minecraft.util.MovingObjectPosition hit=cage.rayTraceModel(w,0,0,0,0,y,0,start,end);
                            if (hit==null || !BlockDecorCage.canOperateDoor(f,hit.sideHit,.5+2*dx[f],0,.5+2*dz[f]))
                                throw new AssertionError("Boundary click on facing "+f+" level "+y);
                        }
                        if (progress==0 || progress==10) {
                            Vec3 start=Vec3.createVectorHelper(bx+.9*dx[f],y+.35,bz+.9*dz[f]);
                            Vec3 end=Vec3.createVectorHelper(bx,y+.35,bz);
                            if ((cage.rayTraceModel(w,0,0,0,0,y,0,start,end)!=null)!=(progress==0))
                                throw new AssertionError("Doorway ray "+y+" "+progress);
                        }
                    }
                    List<AxisAlignedBB> hits=new ArrayList<>();
                    cage.addCollisionBoxesToList(w,0,0,0,AxisAlignedBB.getBoundingBox(.2,.05,.2,.8,1,.8),hits,null);
                    if (!hits.isEmpty()) throw new AssertionError("Cage not hollow");
                }
            }
        }
        w.tile.cageChangedAt=-1;
        w.tile.cageOpen=true;
        if (cage.animationTime(w.tile,0)!=10) throw new AssertionError("Legacy open state");
        w.facing=0;
        Block previous=MboBlocks.modelCollisionPart;
        MboBlocks.modelCollisionPart=new ru.givler.mbo.block.model.BlockModelCollision();
        try {
            w.blocked=true;
            w.tile.cageOpen=false;
            cage.toggle(w,0,0,0,w.tile);
            if (w.tile.cageOpen || w.helpers[0]!=null || w.helpers[1]!=null) throw new AssertionError("Blocked swing");
            w.blocked=false;
            cage.toggle(w,0,0,0,w.tile);
            w.tick+=5;
            for (TileEntityModelCollision h:w.helpers) {
                h.checkOwner();
                if (h.getBoxes().length<2) throw new AssertionError("Missing moving leaf");
            }
            cage.toggle(w,0,0,0,w.tile);
            w.tick+=5;
            cage.updateTick(w,0,0,0,null);
            if (w.helpers[0]!=null || w.helpers[1]!=null) throw new AssertionError("Unreleased cells");
            net.minecraft.entity.player.EntityPlayerMP player=(net.minecraft.entity.player.EntityPlayerMP)
                    unsafe.allocateInstance(net.minecraft.entity.player.EntityPlayerMP.class);
            player.posX=.5;
            player.posZ=2.5;
            for (int cycle=0;cycle<4;cycle++) {
                int y=cycle%2;
                // The world ray tracer clips start to the front face of each visited cell.
                net.minecraft.util.MovingObjectPosition front=cage.rayTraceModel(w,0,0,0,0,y,0,
                        Vec3.createVectorHelper(.34375,y+.35,1),Vec3.createVectorHelper(.34375,y+.35,-1));
                if (front==null || front.sideHit!=3 ||
                        !cage.onBlockActivated(w,0,0,0,player,front.sideHit,.34375F,y+.35F,1) || !w.tile.cageOpen)
                    throw new AssertionError("Front click "+cycle);
                w.tick+=10;
                Block leaf=MboBlocks.modelCollisionPart;
                net.minecraft.util.MovingObjectPosition hit=leaf.collisionRayTrace(w,0,y,1,
                        Vec3.createVectorHelper(.5,y+.35,1.34375),Vec3.createVectorHelper(-.5,y+.35,1.34375));
                if (hit==null || !leaf.onBlockActivated(w,0,y,1,player,hit.sideHit,(float)hit.hitVec.xCoord,.35F,.34375F)
                        || w.tile.cageOpen) throw new AssertionError("Leaf click "+cycle);
                w.tick+=10;
                cage.updateTick(w,0,0,0,null);
                if (w.helpers[0]!=null || w.helpers[1]!=null) throw new AssertionError("Stale leaf "+cycle);
            }
            w.tile.cageOpen=true;
            w.tile.cageChangedAt=-1;
            cage.updateTick(w,0,0,0,null);
            if (w.helpers[0]==null || w.helpers[1]==null) throw new AssertionError("Legacy swing cells");
        } finally { MboBlocks.modelCollisionPart=previous; }
        ru.givler.mbo.client.render.decormodels.CageMeshSmoke.check(cage,w.tile);
        System.out.println("Cage opening and closing: frame, external leaf, rays and outline on both levels and all facings OK");
    }
}
