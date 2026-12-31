package ru.givler.mbo.entity.fauna;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import ru.givler.mbo.api.content.MboItems;

public final class Poultry {
    private static final String FED = "MBOFedForEgg", NEST = "MBONestCycle";
    private static final String CYCLE = "MBOEggCycleTicks";
    private static final int MINUTE = 20 * 60;
    private Poultry() {}

    static boolean paused(EntityAnimal bird) {
        long until = bird.getEntityData().getLong("MBOLayingPausedUntil");
        if (until == 0) return false;
        long remaining = until - bird.worldObj.getTotalWorldTime();
        return remaining > 0 && remaining <= 60;
    }
    static int timer(EntityAnimal bird) {
        return bird instanceof EntityChicken ? ((EntityChicken)bird).timeUntilNextEgg : ((EntityMBODuck)bird).egg;
    }
    static void timer(EntityAnimal bird,int ticks) {
        if (bird instanceof EntityChicken) {
            ((EntityChicken)bird).timeUntilNextEgg = ticks;
            bird.getEntityData().setInteger("MBOEggTimer",ticks);
        }
        else ((EntityMBODuck)bird).egg = ticks;
    }
    static int interval(java.util.Random random, boolean nest) {
        return nest ? 5*MINUTE + random.nextInt(3*MINUTE) : 8*MINUTE + random.nextInt(4*MINUTE);
    }
    static int afterFeeding(int left, boolean nest, int cycle) {
        if (!nest) return Math.max(2, left*3/4);
        // The same random roll maps 5–8 minutes to 4–6. Scale only the remaining time.
        int full = Math.max(5*MINUTE, Math.min(8*MINUTE, cycle));
        int fed = 4*MINUTE + (full-5*MINUTE)*2/3;
        return Math.max(2, (int)((long)left*fed/full));
    }
    static void laid(EntityAnimal bird, boolean nest) {
        NBTTagCompound tag = bird.getEntityData();
        tag.removeTag(FED);
        tag.setBoolean(NEST,nest);
        int ticks = interval(bird.getRNG(),nest);
        tag.setInteger(CYCLE,ticks);
        timer(bird,ticks);
    }
    static boolean hungry(EntityAnimal bird) {
        return !bird.worldObj.isRemote && !bird.isChild() && timer(bird)>2
                && !bird.getEntityData().getBoolean(FED) && !paused(bird)
                && (!(bird instanceof EntityChicken) || !((EntityChicken)bird).func_152116_bZ());
    }

    private static void fed(EntityAnimal bird) {
        NBTTagCompound tag = bird.getEntityData();
        timer(bird,afterFeeding(timer(bird),tag.getBoolean(NEST),tag.getInteger(CYCLE)));
        tag.setBoolean(FED,true);
        bird.playSound("random.eat",.7F,1.15F);
    }

    static boolean takeSeed(EntityAnimal bird,net.minecraft.inventory.IInventory trough) {
        ItemStack seed=trough.getStackInSlot(0);
        if (!hungry(bird) || seed==null || seed.stackSize<=0 || !bird.isBreedingItem(seed)
                || trough.decrStackSize(0,1)==null) return false;
        fed(bird);
        return true;
    }

    public static boolean feed(EntityAnimal bird, EntityPlayer player) {
        if (bird.worldObj.isRemote) return true;
        ItemStack seeds = player.getHeldItem();
        if (seeds == null || seeds.stackSize<=0 || !bird.isBreedingItem(seeds) || !hungry(bird)) return false;
        if (!player.capabilities.isCreativeMode && --seeds.stackSize == 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem,null);
        fed(bird);
        return true;
    }

    public static ItemStack egg(EntityAnimal bird) {
        ItemStack stack = bird instanceof EntityMBODuck ? ((EntityMBODuck)bird).laidEgg() : new ItemStack(Items.egg);
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        stack.getTagCompound().setByte(Breeds.KEY,(byte)Breeds.get(bird));
        return stack;
    }

    // Called immediately before vanilla spawns the projectile or a chick.
    public static void transfer(Object spawned, Object source) {
        if (spawned instanceof EntityEgg && source instanceof ItemStack) {
            NBTTagCompound tag = ((ItemStack)source).getTagCompound();
            if (tag != null && tag.hasKey(Breeds.KEY))
                ((EntityEgg)spawned).getEntityData().setByte(Breeds.KEY,tag.getByte(Breeds.KEY));
        } else if (spawned instanceof EntityChicken && source instanceof EntityEgg) {
            NBTTagCompound tag = ((EntityEgg)source).getEntityData();
            if (tag.hasKey(Breeds.KEY)) Breeds.set((EntityChicken)spawned,tag.getByte(Breeds.KEY));
        }
    }

    public static boolean hatch(World world, int x, int y, int z, ItemStack egg) {
        EntityAnimal child;
        NBTTagCompound tag = egg.getTagCompound();
        if (egg.getItem()==MboItems.duckEgg) {
            EntityMBODuck duck = new EntityMBODuck(world);
            duck.inheritTrust(tag!=null && tag.getBoolean(EntityMBODuck.DOMESTIC));
            child = duck;
        } else if (egg.getItem()==Items.egg) child = new EntityChicken(world);
        else return false;
        if (tag!=null && tag.hasKey(Breeds.KEY)) {
            if (child instanceof EntityChicken) Breeds.set(child,tag.getByte(Breeds.KEY));
            else child.getEntityData().setByte(Breeds.KEY,tag.getByte(Breeds.KEY));
        }
        child.setGrowingAge(-24000);
        child.setLocationAndAngles(x+.5,y+.15,z+.5,world.rand.nextFloat()*360,0);
        return world.spawnEntityInWorld(child);
    }
}
