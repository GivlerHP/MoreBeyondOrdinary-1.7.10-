package ru.givler.mbo.block;

import ru.givler.mbo.block.model.BlockDecoratedPot;

import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.recipes.RecipeDecoratedPot;

import java.util.Arrays;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;

public final class DecoratedPotSmoke {
    static TestWorld world;
    static final class TestWorld extends net.minecraft.world.WorldServer {
        TestWorld(){super(null,null,"pot",0,null,null);}
        int facing;
        BlockDecoratedPot.Vessel tile;
        @Override public long getTotalWorldTime(){return 123;}
        @Override public net.minecraft.tileentity.TileEntity getTileEntity(int x,int y,int z){return tile;}
        @Override public int getBlockMetadata(int x,int y,int z){return facing;}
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
        OysterSmoke.check(unsafe);
        ru.givler.mbo.integration.minefantasy2.OysterRecipesSmoke.check();
        ru.givler.mbo.block.model.FlatModelSmoke.check();
        CageMotionSmoke.check(unsafe);
        String json=org.apache.commons.io.IOUtils.toString(DecoratedPotSmoke.class.getResourceAsStream("/assets/mbo/geo/decorated_pot.geo.json"),"UTF-8");
        software.bernie.geckolib3.geo.render.built.GeoModel geo=software.bernie.geckolib3.file.GeoModelLoader.getInstance()
                .loadJson(json,new net.minecraft.util.ResourceLocation("mbo:geo/decorated_pot.geo.json"));
        ru.givler.mbo.client.render.decormodels.PotMeshSmoke.check(geo);
        world=(TestWorld)unsafe.allocateInstance(TestWorld.class);
        ru.givler.mbo.client.render.ArchaeologySmoke.check(world);
        MboBlocks.decoratedPot=new BlockDecoratedPot();
        for (int i=0;i<MboItems.potterySherds.length;i++) MboItems.potterySherds[i]=new Item();
        MboItems.prismarineCrystal=new Item();
        MboItems.prismarineShard=new Item();
        MboItems.turtleScute=new Item();
        MboItems.nautilusShell=new Item();
        MboItems.copperIngot=new Item();
        for (boolean warm:new boolean[]{true,false}) {
            java.util.Random random=new java.util.Random(8675309);
            int sherds=0,gear=0;
            for(int i=0;i<10000;i++) {
                ItemStack find=ArchaeologyLoot.roll(random,warm);
                if(find.getItem()==null || find.stackSize!=1) throw new AssertionError("Missing find");
                int pattern=Arrays.asList(MboItems.potterySherds).indexOf(find.getItem());
                if(pattern>=0) {
                    if(!(warm ? Arrays.asList(0,20,22) : Arrays.asList(3,7,15,16)).contains(pattern))
                        throw new AssertionError("Wrong ruin pattern");
                    sherds++;
                }
                if(find.isItemDamaged()) gear++;
            }
            if(sherds<2300 || sherds>2700 || gear<140 || gear>260) throw new AssertionError("Find distribution");
        }
        for (int width:new int[]{3,4}) for(int dx=0;dx<=width-3;dx++) for(int dy=0;dy<=width-3;dy++) {
            InventoryCrafting grid=new InventoryCrafting(new Container() {
                public boolean canInteractWith(EntityPlayer player) { return true; }
            },width,width);
            int start=dy*width+dx;
            grid.setInventorySlotContents(start+1,new ItemStack(MboItems.potterySherds[0]));
            grid.setInventorySlotContents(start+width,new ItemStack(Items.brick));
            grid.setInventorySlotContents(start+width+2,new ItemStack(MboItems.potterySherds[22]));
            grid.setInventorySlotContents(start+2*width+1,new ItemStack(MboItems.potterySherds[7]));
            ItemStack result=RecipeDecoratedPot.assemble(grid,width);
            if (!Arrays.equals(new int[]{1,0,23,8},BlockDecoratedPot.sides(result.getTagCompound()))) throw new AssertionError("Pattern order");
            grid.setInventorySlotContents(start+width+1,new ItemStack(Items.brick));
            if (RecipeDecoratedPot.assemble(grid,width)!=null) throw new AssertionError("Unexpected extra ingredient");
        }
        if (BlockDecoratedPot.sides(null).length!=4) throw new AssertionError();
        NBTTagCompound tag=new NBTTagCompound();
        tag.setIntArray("Sides",new int[]{-5,24,0,1});
        if (!Arrays.equals(BlockDecoratedPot.sides(tag),new int[]{0,0,0,1})) throw new AssertionError("Unsafe pattern");
        BlockDecoratedPot pot=(BlockDecoratedPot)MboBlocks.decoratedPot;
        if (!pot.usesDynamicModelRender() || !pot.hasModelParts() || pot.quantityDropped(0,0,new java.util.Random())!=0)
            throw new AssertionError("Decor model or drop policy");
        net.minecraft.tileentity.TileEntity.addMapping(BlockDecoratedPot.Vessel.class,"mbo:vessel");
        NBTTagCompound old=new NBTTagCompound();
        old.setString("id","mbo:vessel");
        old.setIntArray("Sides",new int[]{1,2,3,4});
        old.setTag("Item",new ItemStack(Items.brick,17).writeToNBT(new NBTTagCompound()));
        world.tile=(BlockDecoratedPot.Vessel)net.minecraft.tileentity.TileEntity.createAndLoadEntity(old);
        world.tile.setWorldObj(world);
        NBTTagCompound saved=new NBTTagCompound();
        world.tile.writeToNBT(saved);
        if (!"mbo:vessel".equals(saved.getString("id")) || !"decorated_pot".equals(world.tile.getModelName())
                || world.tile.canUpdate() || !world.tile.usesDynamicRender()
                || !Arrays.equals(old.getIntArray("Sides"),saved.getIntArray("Sides"))
                || !old.getCompoundTag("Item").equals(saved.getCompoundTag("Item")))
            throw new AssertionError("Legacy pot state");
        for(int value=0;value<=1;value++) {
            if (!pot.onBlockEventReceived(world,0,0,0,1,value) || world.tile.wobbleStart()!=123
                    || world.tile.positiveWobble()!=(value==1)) throw new AssertionError("Wobble event");
        }
        System.out.println("Legacy vessel contents, sides and wobble events OK");
        for(world.facing=0;world.facing<4;world.facing++) {
            if (pot.getModelOutline(world.facing)==null || pot.getModelOutline(world.facing).length==0) throw new AssertionError("No outline");
            // Body, exposed shoulder, narrow neck, lip and air beside the lip.
            testPart(pot,2,15.9,true);
            testPart(pot,2,16.5,false);
            testPart(pot,4.5,16.5,false);
            testPart(pot,4.9,16.5,true);
            testPart(pot,4.2,18,true);
            testPart(pot,4.05,18,false);
            net.minecraft.util.MovingObjectPosition shoulder=pot.collisionRayTrace(world,-3,5,7,
                    net.minecraft.util.Vec3.createVectorHelper(-2.875,7,7.5),
                    net.minecraft.util.Vec3.createVectorHelper(-2.875,5,7.5));
            if (shoulder==null || shoulder.hitVec.yCoord!=5+16/16D) throw new AssertionError("Shoulder height");
        }
        System.out.println("Pot assembly, offsets, NBT, geo collision, outline and ray tracing OK");
    }

    private static void testPart(BlockDecoratedPot pot,double u,double v,boolean expected) {
        double x=-3+u/16,y=5+v/16;
        boolean hit=pot.collisionRayTrace(world,-3,5,7,net.minecraft.util.Vec3.createVectorHelper(x,y,6),
                net.minecraft.util.Vec3.createVectorHelper(x,y,9))!=null;
        java.util.List<Object> boxes=new java.util.ArrayList<>();
        pot.addCollisionBoxesToList(world,-3,5,7,net.minecraft.util.AxisAlignedBB.getBoundingBox(
                x-.001,y-.001,7.49,x+.001,y+.001,7.51),boxes,null);
        if (hit!=expected || !boxes.isEmpty()!=expected) throw new AssertionError("Bad geo at "+u+","+v);
    }
}
