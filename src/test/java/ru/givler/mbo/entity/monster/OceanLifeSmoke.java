package ru.givler.mbo.entity.monster;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import ru.givler.mbo.block.fauna.BlockSeaPickle;
import ru.givler.mbo.api.content.MboBlocks;

public final class OceanLifeSmoke {
    static final class Sea extends WorldServer {
        Sea() { super(null,null,"sea",0,null,null); }
        int meta, spread, wall;
        Block colony;
        boolean rejectWrite;
        public void playSoundEffect(double x,double y,double z,String sound,float volume,float pitch) {}
        public boolean blockExists(int x,int y,int z) { return true; }
        public Block getBlock(int x,int y,int z) {
            if (colony!=null && x==0 && y==41 && z==0) return colony;
            if (y==40 || wall!=0 && y==48 && x==-net.minecraftforge.common.util.ForgeDirection.getOrientation(wall).offsetX
                    && z==-net.minecraftforge.common.util.ForgeDirection.getOrientation(wall).offsetZ) return Blocks.stone;
            return y>40 && y<63 ? Blocks.water : Blocks.air;
        }
        public int getBlockMetadata(int x,int y,int z) { return x==0 && z==0 && y==41 ? meta : 0; }
        public boolean setBlockMetadataWithNotify(int x,int y,int z,int m,int flags) {
            if (rejectWrite || x!=0 || y!=41 || z!=0) return false;
            meta=m;
            return true;
        }
        public boolean setBlock(int x,int y,int z,Block b,int m,int flags) {
            if (Math.abs(x)+Math.abs(z)>2 || y!=41 || m<0 || m>3) throw new AssertionError("Spread");
            spread++;
            return true;
        }
        public boolean func_147451_t(int x,int y,int z) { return true; }
        public void playAuxSFX(int id,int x,int y,int z,int data) {}
    }
    static final class Diver extends net.minecraft.entity.player.EntityPlayerMP {
        Diver() { super(null,null,null,null); }
        ItemStack held;
        public ItemStack getHeldItem() { return held; }
        public boolean canPlayerEdit(int x,int y,int z,int side,ItemStack stack) { return true; }
    }

    private static void checkHeading(EntityMBODrowned mob) {
        double yaw = Math.toRadians(mob.renderYawOffset);
        double lateral = mob.motionX * Math.cos(yaw) + mob.motionZ * Math.sin(yaw);
        double forward = mob.motionZ * Math.cos(yaw) - mob.motionX * Math.sin(yaw);
        if (Math.abs(lateral) > 1e-6 || forward < -1e-6 || mob.rotationYawHead != mob.renderYawOffset)
            throw new AssertionError("Drowned swimming sideways or backwards");
    }

    public static void main(String[] args) throws Exception {
        java.lang.reflect.Field uf=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        uf.setAccessible(true);
        sun.misc.Unsafe unsafe=(sun.misc.Unsafe)uf.get(null);
        java.lang.reflect.Field loader=cpw.mods.fml.common.Loader.class.getDeclaredField("instance");
        loader.setAccessible(true);
        loader.set(null,unsafe.allocateInstance(cpw.mods.fml.common.Loader.class));
        java.lang.reflect.Field mods=cpw.mods.fml.common.Loader.class.getDeclaredField("namedMods");
        mods.setAccessible(true);
        mods.set(loader.get(null),new java.util.HashMap<>());
        net.minecraft.init.Bootstrap.func_151354_b();

        Sea sea=(Sea)unsafe.allocateInstance(Sea.class);
        java.lang.reflect.Field provider=World.class.getDeclaredField("provider");
        provider.setAccessible(true);
        provider.set(sea,new net.minecraft.world.WorldProviderSurface());
        java.lang.reflect.Field rand=World.class.getDeclaredField("rand");
        rand.setAccessible(true);
        rand.set(sea,new java.util.Random(42));
        sea.difficultySetting=net.minecraft.world.EnumDifficulty.NORMAL;
        EntityMBODrowned mob=new EntityMBODrowned(sea);
        mob.getDataWatcher().updateObject(21,(byte)1);
        for(int i=0;i<8;i++) mob.animateSpear();
        if(!mob.aiming() || mob.aimProgress(1)<.999F || mob.strikeProgress(1)!=0) throw new AssertionError("Lift");
        mob.getDataWatcher().updateObject(21,(byte)2);
        for(int i=0;i<3;i++) mob.animateSpear();
        if(mob.strikeProgress(1)<.999F || mob.spearReleased()) throw new AssertionError("Strike");
        mob.getDataWatcher().updateObject(21,(byte)3);
        for(int i=0;i<6;i++) mob.animateSpear();
        if(!mob.spearReleased() || mob.aimProgress(1)!=0) throw new AssertionError("Recovery");
        mob.getDataWatcher().updateObject(21,(byte)0);
        for(int i=0;i<4;i++) mob.animateSpear();
        if(mob.spearReleased() || mob.strikeProgress(1)!=0) throw new AssertionError("Idle");
        mob.getRNG().setSeed(42);
        mob.onSpawnWithEgg(null);
        for(int i=0;i<5;i++) {
            mob.setCurrentItemOrArmor(i,new ItemStack(i==0 ? Items.iron_sword : Items.iron_helmet));
            if(mob.getEquipmentInSlot(i)!=null) throw new AssertionError("Equipment in slot "+i);
        }
        mob.setPosition(0,41,0);
        for(int i=0;i<400;i++) {
            mob.motionY=mob.motionY*.8-.02;
            mob.motionX*=.8;
            mob.motionZ*=.8;
            mob.swim(null,false);
            checkHeading(mob);
            mob.setPosition(0,mob.posY+mob.motionY,0);
            if(mob.posY>=61 || mob.posY<41 || i==40 && mob.posY<=41.1) throw new AssertionError("Depth "+mob.posY);
        }
        mob.setPosition(0,62,0);
        mob.swim(null,false);
        if(mob.motionY>=0) throw new AssertionError("Surface");
        EntityMBODrowned target=new EntityMBODrowned(sea);
        target.setPosition(8,62,0);
        mob.rotationYaw=90;
        mob.motionX=-.15;
        mob.motionZ=.03;
        for(int tick=0;tick<14;tick++) {
            float start=mob.rotationYaw;
            mob.swim(target,false);
            if(Math.abs(mob.rotationYaw-start)>18.01) throw new AssertionError("Abrupt turn");
            checkHeading(mob);
        }
        if(mob.motionX<.1) throw new AssertionError("Did not turn toward target");
        mob.hurtTime=5;
        mob.motionX=-.4;
        mob.swim(target,false);
        if(mob.motionX!=-.4) throw new AssertionError("Lost knockback");
        mob.hurtTime=0;
        mob.motionX=mob.motionZ=0;
        mob.rotationYaw=170;
        for(int tick=0;tick<12;tick++) mob.swim(target,true);
        if(Math.abs(net.minecraft.util.MathHelper.wrapAngleTo180_float(mob.renderYawOffset+90))>.01
                || mob.motionX!=0 || mob.motionZ!=0) throw new AssertionError("Spear aim");
        // Supply Forge's item delegate without bootstrapping the MF2 registry.
        Item spearItem=(Item)unsafe.allocateInstance(minefantasy.mf2.item.weapon.ItemSpearMF.class);
        java.lang.reflect.Field delegate=Item.class.getDeclaredField("delegate");
        unsafe.putObject(spearItem,unsafe.objectFieldOffset(delegate),
                new cpw.mods.fml.common.registry.RegistryDelegate.Delegate<Item>(spearItem,Item.class));
        ItemStack weapon=new ItemStack(spearItem);
        weapon.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        weapon.getTagCompound().setString("material","Copper");
        mob.getLastActiveItems()[0]=weapon;
        ru.givler.mbo.client.render.monster.SpearPoseSmoke.checkGrip(mob, false);
        mob.isSwingInProgress=true;
        ru.givler.mbo.client.render.monster.SpearPoseSmoke.checkGrip(mob, false);
        mob.isSwingInProgress=false;
        mob.getDataWatcher().updateObject(21,(byte)1);
        mob.animateSpear();
        ru.givler.mbo.client.render.monster.SpearPoseSmoke.checkGrip(mob, true);
        mob.getDataWatcher().updateObject(21,(byte)0);
        mob.animateSpear();
        mob.animateSpear();
        ru.givler.mbo.client.render.monster.SpearPoseSmoke.checkGrip(mob, false);
        EntityDrownedSpear spear=new EntityDrownedSpear(sea,mob,target);
        if(spear.motionX<1 || spear.weapon()==weapon || spear.weapon().getItem()!=spearItem
                || !ItemStack.areItemStackTagsEqual(weapon,spear.weapon())) throw new AssertionError("Throw");
        ru.givler.mbo.client.render.monster.SpearPoseSmoke.check(mob);
        if (!EntityDrownedSpear.impactSound(null,true).endsWith(".metal")
                || !EntityDrownedSpear.impactSound(Blocks.stone.getMaterial(),false).endsWith(".stone")
                || !EntityDrownedSpear.impactSound(Blocks.planks.getMaterial(),false).endsWith(".wood"))
            throw new AssertionError("Spear impact");
        ru.givler.mbo.registry.BlockBaseSmoke.check(sea);
        BlockSeaPickle wet=new BlockSeaPickle(), dry=new BlockSeaPickle(false);
        MboBlocks.seaPickle=wet;
        MboBlocks.coralBlock=Blocks.stone;
        for(int i=0;i<4;i++) {
            sea.meta=i;
            if(wet.getLightValue(sea,0,41,0)!=6+3*i || dry.getLightValue(sea,0,41,0)!=0
                    || wet.quantityDropped(i,0,sea.rand)!=i+1) throw new AssertionError("Pickle state");
            double width=wet.getCollisionBoundingBoxFromPool(sea,0,41,0).maxX;
            if(width!=(i==0?10:i==1?13:14)/16D) throw new AssertionError("Pickle shape");
        }
        Diver diver=(Diver)unsafe.allocateInstance(Diver.class);
        diver.capabilities=new net.minecraft.entity.player.PlayerCapabilities();
        BlockSeaPickle.PickleItem pickle=new BlockSeaPickle.PickleItem(wet);
        if (pickle.getSpriteNumber()!=0 || !new ru.givler.mbo.client.render.fauna.RenderSeaPickle()
                .shouldRender3DInInventory(wet.getRenderType())) throw new AssertionError("Pickle inventory model");
        for (BlockSeaPickle colony:new BlockSeaPickle[]{wet,dry}) {
            sea.colony=colony;
            sea.meta=0;
            diver.held=new ItemStack(pickle,4);
            for (int i=0;i<4;i++) {
                int y=i==1 ? 40 : 41;
                if (pickle.func_150936_a(sea,0,y,0,1,diver,diver.held)!=(i<3) || sea.meta!=i
                        || pickle.onItemUse(diver.held,diver,sea,0,y,0,1,0,0,0)!=(i<3)
                        || sea.meta!=Math.min(3,i+1) || diver.held.stackSize!=4-sea.meta)
                    throw new AssertionError("Pickle stacking "+i);
            }
            sea.meta=0;
            sea.rejectWrite=true;
            if (pickle.onItemUse(diver.held,diver,sea,0,41,0,1,0,0,0) || diver.held.stackSize!=1)
                throw new AssertionError("Rejected pickle placement");
            sea.rejectWrite=false;
            diver.capabilities.isCreativeMode=true;
            if (!pickle.onItemUse(diver.held,diver,sea,0,40,0,1,0,0,0) || diver.held.stackSize!=1 || sea.meta!=1)
                throw new AssertionError("Creative pickle placement");
            diver.capabilities.isCreativeMode=false;
        }
        sea.colony=null;
        diver.held=new ItemStack(Items.dye,16,15);
        sea.meta=0;
        if(dry.onBlockActivated(sea,0,41,0,diver,1,0,0,0)) throw new AssertionError("Dry growth");
        for(int i=0;i<8;i++) wet.onBlockActivated(sea,0,41,0,diver,1,0,0,0);
        if(sea.meta!=3 || sea.spread==0 || diver.held.stackSize!=8) throw new AssertionError("Bone meal");
        ru.givler.mbo.block.fauna.BlockCoralPlant fan=new ru.givler.mbo.block.fauna.BlockCoralPlant("tube_coral_fan");
        sea.meta=0;
        if (!fan.canPlaceBlockAt(sea,0,41,0) || fan.canPlaceBlockAt(sea,0,48,0)) throw new AssertionError("Fan support");
        for (int side=2;side<=5;side++) {
            sea.wall=side;
            if (!fan.canPlaceBlockOnSide(sea,0,48,0,side) || fan.canPlaceBlockOnSide(sea,0,48,0,side^1)
                    || fan.onBlockPlaced(sea,0,48,0,side,0,0,0,0)!=side) throw new AssertionError("Fan orientation");
        }
        ru.givler.mbo.client.sound.UnderwaterAudioSmoke.check();
        System.out.println("Ocean life checks passed");
    }
}
