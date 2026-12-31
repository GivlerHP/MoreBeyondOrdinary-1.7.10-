package ru.givler.mbo.entity.fauna;

import java.util.Random;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class PoultryTimingSmoke {
    private PoultryTimingSmoke() {}

    public static void checkFeeder(World world) {
        EntityMBODuck duck = new EntityMBODuck(null);
        duck.worldObj = world;
        InventoryBasic feeder = new InventoryBasic("grain",false,1);
        feeder.setInventorySlotContents(0,new ItemStack(new ItemSeeds(null,null),2));
        Poultry.timer(duck,9600);
        duck.setGrowingAge(-100);
        if (Poultry.takeSeed(duck,feeder)) throw new AssertionError("Duckling took feed");
        duck.setGrowingAge(0);
        if (!Poultry.takeSeed(duck,feeder) || Poultry.timer(duck)!=7200
                || Poultry.takeSeed(duck,feeder) || feeder.getStackInSlot(0).stackSize!=1)
            throw new AssertionError("One seed per laying cycle");
        Poultry.laid(duck,true);
        if (!Poultry.takeSeed(duck,feeder) || feeder.getStackInSlot(0)!=null
                || Poultry.timer(duck)<4800 || Poultry.timer(duck)>=7200)
            throw new AssertionError("Next clutch must reset feeding");
        Poultry.laid(duck,false);
        if (Poultry.takeSeed(duck,feeder)) throw new AssertionError("Empty feeder");
        System.out.println("PASS poultry feeder timing and seed consumption");
    }

    public static void check() {
        boundary(false, false, 9600, 7200);
        boundary(false, true, 14399, 10799);
        boundary(true, false, 6000, 4800);
        boundary(true, true, 9599, 7199);
        if (Poultry.afterFeeding(3900, true, 7800) != 3000
                || Poultry.afterFeeding(6000, false, 12000) != 4500
                || Poultry.afterFeeding(3, true, 0) != 2)
            throw new AssertionError("Feeding must scale the remaining egg timer");
        System.out.println("PASS Poultry timing");
    }

    private static void boundary(boolean nest, final boolean last, int normal, int fed) {
        int ticks = Poultry.interval(new Random() {
            @Override public int nextInt(int bound) { return last ? bound - 1 : 0; }
        }, nest);
        if (ticks != normal || Poultry.afterFeeding(ticks, nest, ticks) != fed)
            throw new AssertionError("Egg cycle nest=" + nest + " last=" + last + " ticks=" + ticks);
    }
}
