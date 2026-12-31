package ru.givler.mbo.entity.fauna;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.world.ChunkEvent;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.block.fauna.BlockClutch;
import ru.givler.mbo.tileentity.TileClutch;

public final class LayEgg extends EntityAIBase {
    public static final class Events {
        @SubscribeEvent public void loaded(ChunkEvent.Load event) {
            if (event.world.isRemote) return;
            for (Object tile : event.getChunk().chunkTileEntityMap.values())
                if (tile instanceof TileClutch) ((TileClutch)tile).scheduleDecay();
        }
        @SubscribeEvent public void joined(EntityJoinWorldEvent event) {
            if (event.world.isRemote || !(event.entity instanceof EntityMBODuck)
                    && event.entity.getClass() != EntityChicken.class) return;
            EntityAnimal bird = (EntityAnimal)event.entity;
            for (Object entry : bird.tasks.taskEntries)
                if (((EntityAITasks.EntityAITaskEntry)entry).action instanceof LayEgg) return;
            if (bird instanceof EntityChicken) {
                if (bird.getEntityData().hasKey("MBOEggTimer"))
                    Poultry.timer(bird,Math.max(2,bird.getEntityData().getInteger("MBOEggTimer")));
                else Poultry.laid(bird,false);
            }
            bird.setSneaking(false);
            bird.tasks.addTask(3, new LayEgg(bird));
            if (ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy.poultryTrough() != null)
                bird.tasks.addTask(4, new FeedAtTrough(bird));
        }

        @SubscribeEvent(priority=EventPriority.LOWEST)
        public void feed(EntityInteractEvent event) {
            if (event.target.getClass()!=EntityChicken.class) return;
            EntityChicken hen=(EntityChicken)event.target;
            ItemStack held = event.entityPlayer.getHeldItem();
            if (held == null || !hen.isBreedingItem(held)) return;
            event.setCanceled(true);
            Poultry.feed(hen,event.entityPlayer);
        }

        @SubscribeEvent public void tooltip(ItemTooltipEvent event) {
            ItemStack egg = event.itemStack;
            if ((egg.getItem()!=Items.egg && egg.getItem()!=MboItems.duckEgg)
                    || !egg.hasTagCompound() || !egg.getTagCompound().hasKey(Breeds.KEY)) return;
            int breed = egg.getTagCompound().getByte(Breeds.KEY);
            String key = egg.getItem()==Items.egg ? "chicken."+breed
                    : egg.getTagCompound().getBoolean(EntityMBODuck.DOMESTIC) ? "duck.trusting" : "duck.wild";
            event.toolTip.add(StatCollector.translateToLocal("mbo.egg."+key));
        }

        // Run after winter restrictions and breed bonuses. Vanilla decrements once after AI.
        @SubscribeEvent(priority=EventPriority.LOWEST)
        public void beforeTick(LivingEvent.LivingUpdateEvent event) {
            if (event.entityLiving.worldObj.isRemote) return;
            if (event.entityLiving instanceof EntityMBODuck) {
                EntityMBODuck duck=(EntityMBODuck)event.entityLiving;
                if (duck.isInLove()) duck.resetInLove();
                return;
            }
            if (event.entityLiving.getClass()!=EntityChicken.class) return;
            EntityChicken hen = (EntityChicken) event.entityLiving;
            if (hen.isInLove()) hen.resetInLove();
            if (!hen.isChild() && !hen.func_152116_bZ() && Poultry.paused(hen)) hen.timeUntilNextEgg++;
            if (hen.ticksExisted%20==0) hen.getEntityData().setInteger("MBOEggTimer",Math.max(2,hen.timeUntilNextEgg));
            if (hen.timeUntilNextEgg < 2 && !hen.isChild() && !hen.func_152116_bZ()) hen.timeUntilNextEgg = 2;
        }
    }

    private final EntityAnimal bird;
    private final World world;
    private TileClutch target;
    private ChunkCoordinates spot;
    private PathEntity path;
    private int nextSearch, elapsed, settled, nextBrood;
    private boolean brooding, finished;
    private ItemStack egg;
    private static final int RADIUS = 16, SEARCH = 4;

    LayEgg(EntityAnimal bird) {
        this.bird = bird;
        world = bird.worldObj;
        setMutexBits(3);
    }

    private boolean ready() {
        return !bird.isChild() && bird.isEntityAlive() && !bird.isInLove() && !Poultry.paused(bird)
                && bird.ridingEntity == null && bird.hurtTime == 0
                && (!(bird instanceof EntityChicken) || !((EntityChicken)bird).func_152116_bZ());
    }
    private boolean canLayHere(int x,int y,int z) {
        return world.blockExists(x,y,z) && world.isAirBlock(x,y,z) && BlockClutch.supported(world,x,y,z)
                && world.getGameRules().getGameRuleBooleanValue("mobGriefing");
    }
    private double distance(int x,int y,int z) {
        return bird.getDistanceSq(x+.5,y,z+.5);
    }

    // Inspect loaded tile maps on a staggered schedule. Never generate terrain for a nest.
    private List<TileClutch> nearby(int x,int z) {
        List<TileClutch> choices = new ArrayList<>();
        for (int cx=(x-12)>>4; cx<=((x+12)>>4); cx++) for (int cz=(z-12)>>4; cz<=((z+12)>>4); cz++) {
            if (!world.blockExists(cx<<4,64,cz<<4)) continue;
            for (Object obj : world.getChunkFromChunkCoords(cx,cz).chunkTileEntityMap.values()) {
                if (!(obj instanceof TileClutch)) continue;
                TileClutch tile = (TileClutch)obj;
                if (!tile.isInvalid() && tile.available(bird.getEntityId(),world.getTotalWorldTime())
                        && distance(tile.xCoord,tile.yCoord,tile.zCoord) <= (tile.nest()?144:64)
                        && (tile.accepts(egg) || tile.canBrood(egg))) choices.add(tile);
            }
        }
        choices.sort(Comparator.comparingDouble(t -> (t.nest()?0:150) + distance(t.xCoord,t.yCoord,t.zCoord)));
        return choices;
    }

    private boolean approach(int x,int y,int z,TileClutch tile) {
        path = null;
        if (distance(x,y,z) > .81 || bird.isInWater()) {
            path = bird.getNavigator().getPathToXYZ(x+.5,y,z+.5);
            if (path == null || path.getFinalPathPoint() == null) return false;
            PathPoint end = path.getFinalPathPoint();
            if (end.xCoord != x || end.zCoord != z || end.yCoord != y) return false;
        }
        target = tile;
        spot = new ChunkCoordinates(x,y,z);
        return true;
    }

    @Override public boolean shouldExecute() {
        if (bird.ticksExisted < nextSearch || !ready()) return false;
        if (!bird.onGround && !bird.isInWater()) return false;
        boolean due = Poultry.timer(bird)<=2;
        if (!due && bird.ticksExisted < nextBrood) return false;
        nextSearch = bird.ticksExisted + 80 + bird.getRNG().nextInt(40);
        egg = Poultry.egg(bird);
        int x=MathHelper.floor_double(bird.posX), y=MathHelper.floor_double(bird.boundingBox.minY);
        int z=MathHelper.floor_double(bird.posZ);
        List<TileClutch> choices=nearby(x,z);
        brooding=false;
        if (due) for (TileClutch tile : choices)
            if (tile.accepts(egg) && approach(tile.xCoord,tile.yCoord,tile.zCoord,tile)) return true;
        if (bird.ticksExisted >= nextBrood) {
            nextBrood=bird.ticksExisted+240+bird.getRNG().nextInt(80);
            for (TileClutch tile : choices) {
                if (tile.canBrood(egg) && approach(tile.xCoord,tile.yCoord,tile.zCoord,tile)) {
                    brooding=true;
                    return true;
                }
            }
        }
        if (!due) return false;
        if (!world.getGameRules().getGameRuleBooleanValue("mobGriefing")) return false;
        return findShelter(x,y,z);
    }

    // Count both species, even full or reserved clutches. Do not load surrounding terrain.
    private List<TileClutch> groundNear(int x,int z,int range) {
        List<TileClutch> result = new ArrayList<>();
        for (int cx=(x-range)>>4; cx<=((x+range)>>4); cx++)
            for (int cz=(z-range)>>4; cz<=((z+range)>>4); cz++) {
                if (!world.blockExists(cx<<4,64,cz<<4)) continue;
                for (Object obj : world.getChunkFromChunkCoords(cx,cz).chunkTileEntityMap.values()) {
                    if (!(obj instanceof TileClutch)) continue;
                    TileClutch tile = (TileClutch)obj;
                    if (!tile.isInvalid() && !tile.nest()) result.add(tile);
                }
            }
        return result;
    }

    static boolean crowded(List<TileClutch> clutches,int x,int z) {
        int n=0;
        for (TileClutch tile : clutches) {
            int dx=tile.xCoord-x, dz=tile.zCoord-z;
            if (dx*dx+dz*dz <= RADIUS*RADIUS && ++n >= 2) return true;
        }
        return false;
    }

    private static boolean cover(World world,int x,int y,int z) {
        Block b = world.getBlock(x,y,z);
        return b.isNormalCube() || b.isLeaves(world,x,y,z);
    }

    static int shelter(World world,int x,int y,int z) {
        int walls=0, entrances=0;
        for (int side=0; side<4; side++) {
            int px=x+(side==0?1:side==1?-1:0), pz=z+(side==2?1:side==3?-1:0);
            if (!world.blockExists(px,y,pz)) continue;
            if (cover(world,px,y,pz)) walls++;
            else if (world.getBlock(px,y,pz).getBlocksMovement(world,px,y,pz)) entrances++;
        }
        if (entrances==0) return -1;
        boolean roof = cover(world,x,y+1,z) || cover(world,x,y+2,z);
        return walls*2 + (roof?1:0);
    }

    private static final class Site extends ChunkCoordinates {
        final double rank;
        Site(int x,int y,int z,int cover,double distance) {
            super(x,y,z);
            rank=32*cover-distance;
        }
    }

    private boolean findShelter(int x,int y,int z) {
        List<TileClutch> ground=groundNear(x,z,RADIUS+SEARCH);
        if (crowded(ground,x,z)) return false;
        List<Site> candidates=new ArrayList<>();
        ChunkCoordinates nearest=null;
        double closest=Double.MAX_VALUE;
        for (int dx=-SEARCH;dx<=SEARCH;dx++) for (int dz=-SEARCH;dz<=SEARCH;dz++) {
            if (dx*dx+dz*dz>SEARCH*SEARCH) continue;
            int px=x+dx, pz=z+dz;
            if (crowded(ground,px,pz)) continue;
            // Ducks in a pond may need to climb one block to reach the bank.
            for (int py=y+1;py>=y-1;py--) {
                if (!canLayHere(px,py,pz)) continue;
                int score=shelter(world,px,py,pz);
                if (score<0) continue;
                double d=distance(px,py,pz);
                Site pos=new Site(px,py,pz,score,d);
                if (d<closest) { nearest=pos; closest=d; }
                candidates.add(pos);
                break;
            }
        }
        candidates.sort(Comparator.comparingDouble(p -> -p.rank));
        // Do not pathfind to every hollow on the far side of a wall.
        for (int i=0;i<Math.min(6,candidates.size());i++) {
            ChunkCoordinates p=candidates.get(i);
            if (approach(p.posX,p.posY,p.posZ,null)) return true;
        }
        if (nearest!=null && approach(nearest.posX,nearest.posY,nearest.posZ,null)) return true;
        return false;
    }

    @Override public void startExecuting() {
        elapsed = settled = 0;
        finished = false;
        if (target != null) target.reserve(bird.getEntityId(),world.getTotalWorldTime());
        if (path != null) bird.getNavigator().setPath(path,1);
        else bird.getNavigator().clearPathEntity();
    }

    private boolean valid() {
        int x=spot.posX,y=spot.posY,z=spot.posZ;
        if (target == null) return canLayHere(x,y,z);
        return !target.isInvalid() && world.blockExists(x,y,z) && world.getTileEntity(x,y,z)==target
                && target.available(bird.getEntityId(),world.getTotalWorldTime()) && (brooding ? target.canBrood(egg) : target.accepts(egg));
    }
    @Override public boolean continueExecuting() {
        return !finished && elapsed < (brooding ? 1200 : 200) && ready() && valid()
                && (brooding ? Poultry.timer(bird)>2 || !target.accepts(egg) : Poultry.timer(bird)<=2);
    }
    @Override public void resetTask() {
        if (brooding) {
            bird.setSneaking(false);
            nextBrood=bird.ticksExisted+200+bird.getRNG().nextInt(100);
        }
        if (target != null) target.release(bird.getEntityId());
        bird.getNavigator().clearPathEntity();
        target = null;
        path = null;
        spot = null;
    }
    @Override public void updateTask() {
        elapsed++;
        int x=spot.posX,y=spot.posY,z=spot.posZ;
        if (target != null) target.reserve(bird.getEntityId(),world.getTotalWorldTime());
        if (distance(x,y,z) > .81 || bird.isInWater() || !bird.onGround) {
            if (brooding) bird.setSneaking(false);
            settled = 0;
            if (bird.getNavigator().noPath() && elapsed%15 == 0)
                bird.getNavigator().tryMoveToXYZ(x+.5,y,z+.5,1);
            return;
        }
        bird.getNavigator().clearPathEntity();
        if (brooding) {
            double dx=x+.5-bird.posX, dz=z+.5-bird.posZ;
            if (dx*dx+dz*dz>.04) {
                bird.getMoveHelper().setMoveTo(x+.5,y,z+.5,.45);
                return;
            }
            bird.setSneaking(true);
            if (elapsed%50==0) bird.getLookHelper().setLookPosition(x+bird.getRNG().nextDouble()*4-1.5,
                    y+.6,z+bird.getRNG().nextDouble()*4-1.5,15,12);
            finished=target.warm();
            return;
        }
        bird.getLookHelper().setLookPosition(x+.5,y,z+.5,20,30);
        if (++settled < 40 || !valid()) return;
        if (target == null) {
            // Other birds may have laid during the walk or the settling animation.
            if (crowded(groundNear(x,z,RADIUS),x,z)) { finished=true; return; }
            if (!world.setBlock(x,y,z,MboBlocks.groundClutch,0,3)) return;
            if (!(world.getTileEntity(x,y,z) instanceof TileClutch)) return;
            target = (TileClutch)world.getTileEntity(x,y,z);
        }
        // A duck can learn to trust a player while approaching its nest.
        if (!target.lay(Poultry.egg(bird))) return;
        bird.playSound("mob.chicken.plop",1,(bird.getRNG().nextFloat()-bird.getRNG().nextFloat())*.2F+1);
        // Reward an actual nest visit, never an inaccessible nest on the other side of a wall.
        Poultry.laid(bird,target.nest());
        finished=true;
    }
}
