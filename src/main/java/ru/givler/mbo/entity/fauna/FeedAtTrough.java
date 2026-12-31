package ru.givler.mbo.entity.fauna;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;

/** Optional MF2 integration. Only the server chooses a perch and spends the seed. */
final class FeedAtTrough extends EntityAIBase {
    private final EntityAnimal bird;
    private final World world;
    private TileEntity target;
    private PathEntity path;
    private int nextSearch, elapsed, peck;

    FeedAtTrough(EntityAnimal bird) {
        this.bird=bird;
        world=bird.worldObj;
        setMutexBits(3);
    }

    private boolean ready() {
        return bird.isEntityAlive() && bird.hurtTime==0 && bird.ridingEntity==null
                && !bird.isSneaking() && Poultry.hungry(bird);
    }

    private double distance(TileEntity t) {
        return bird.getDistanceSq(t.xCoord+.5,t.yCoord,t.zCoord+.5);
    }

    private boolean stocked(TileEntity t) {
        if (!(t instanceof IInventory) || t.isInvalid() || t.getBlockType()!=FaunaMineFantasy.poultryTrough())
            return false;
        ItemStack s=((IInventory)t).getStackInSlot(0);
        return s!=null && s.stackSize>0 && bird.isBreedingItem(s);
    }

    private boolean inReach(TileEntity t) {
        if (distance(t)>1.65 || !bird.onGround || bird.isInWater()) return false;
        return world.rayTraceBlocks(Vec3.createVectorHelper(bird.posX,bird.posY+bird.getEyeHeight(),bird.posZ),
                Vec3.createVectorHelper(t.xCoord+.5,t.yCoord+.36,t.zCoord+.5))==null;
    }

    @Override public boolean shouldExecute() {
        if (bird.ticksExisted<nextSearch || !bird.onGround && !bird.isInWater() || !ready()) return false;
        nextSearch=bird.ticksExisted+160+bird.getRNG().nextInt(80);
        int x=MathHelper.floor_double(bird.posX), z=MathHelper.floor_double(bird.posZ);
        List<TileEntity> feeders=new ArrayList<>();
        for (int cx=(x-12)>>4;cx<=((x+12)>>4);cx++) for (int cz=(z-12)>>4;cz<=((z+12)>>4);cz++) {
            if (!world.blockExists(cx<<4,64,cz<<4)) continue;
            for (Object obj:world.getChunkFromChunkCoords(cx,cz).chunkTileEntityMap.values()) {
                if (!(obj instanceof IInventory)) continue;
                TileEntity t=(TileEntity)obj;
                if (distance(t)<=144 && stocked(t)) feeders.add(t);
            }
        }
        feeders.sort(Comparator.comparingDouble(this::distance));
        for (TileEntity t:feeders) {
            path=null;
            if (inReach(t)) { target=t; return true; }
            int axis=t.getBlockMetadata()&1;
            int dx=axis, dz=1-axis;
            int first=(bird.posX-t.xCoord-.5)*dx+(bird.posZ-t.zCoord-.5)*dz>0 ? 1 : -1;
            for (int sign : new int[]{first,-first}) {
                int px=t.xCoord+sign*dx,pz=t.zCoord+sign*dz;
                if (!world.blockExists(px,t.yCoord,pz)) continue;
                PathEntity p=bird.getNavigator().getPathToXYZ(px+.5,t.yCoord,pz+.5);
                PathPoint end=p==null ? null : p.getFinalPathPoint();
                if (end==null || end.xCoord!=px || end.zCoord!=pz || end.yCoord!=t.yCoord) continue;
                target=t;
                path=p;
                return true;
            }
        }
        return false;
    }

    @Override public void startExecuting() {
        elapsed=peck=0;
        if (path!=null) bird.getNavigator().setPath(path,1);
        else bird.getNavigator().clearPathEntity();
    }

    @Override public boolean continueExecuting() {
        return elapsed<180 && peck<24 && ready() && world.blockExists(target.xCoord,target.yCoord,target.zCoord)
                && world.getTileEntity(target.xCoord,target.yCoord,target.zCoord)==target && stocked(target)
                && (!bird.getNavigator().noPath() || distance(target)<2.56);
    }

    @Override public void updateTask() {
        elapsed++;
        if (!inReach(target)) {
            peck=0;
            // The navigator can finish a duck's path over half a block before the
            // centre of the last cell. Walk the last step before trying to peck.
            if (bird.getNavigator().noPath() && path!=null) {
                PathPoint end=path.getFinalPathPoint();
                bird.getMoveHelper().setMoveTo(end.xCoord+.5,end.yCoord,end.zCoord+.5,.55);
            }
            return;
        }
        bird.getNavigator().clearPathEntity();
        double height=peck%8<4 ? .12 : .62;
        bird.getLookHelper().setLookPosition(target.xCoord+.5,target.yCoord+height,target.zCoord+.5,40,35);
        if (++peck==24) Poultry.takeSeed(bird,(IInventory)target);
    }

    @Override public void resetTask() {
        bird.getNavigator().clearPathEntity();
        target=null;
        path=null;
    }
}
