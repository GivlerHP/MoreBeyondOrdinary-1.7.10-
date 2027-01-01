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
        net.minecraft.tileentity.TileEntity other;
        @Override public void playSoundEffect(double x,double y,double z,String s,float volume,float pitch) {}
        @Override public void addBlockEvent(int x,int y,int z,net.minecraft.block.Block b,int id,int value) {}
        int facing;
        BlockDecoratedPot.Vessel tile;
        @Override public long getTotalWorldTime(){return 123;}
        @Override public net.minecraft.tileentity.TileEntity getTileEntity(int x,int y,int z){return other == null ? tile : other;}
        @Override public int getBlockMetadata(int x,int y,int z){return facing;}
    }

    public static void main(String[] args) throws Exception {
        java.lang.reflect.Field side=cpw.mods.fml.relauncher.FMLRelaunchLog.class.getDeclaredField("side");
        side.setAccessible(true);
        side.set(null,cpw.mods.fml.relauncher.Side.SERVER);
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
        checkGrain();
        checkPickupSync(unsafe,pot);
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

    static final class Collector extends net.minecraft.entity.player.EntityPlayerMP {
        Collector() { super(null,null,null,null); }
        @Override public boolean isSneaking() { return true; }
        @Override public boolean canPlayerEdit(int x,int y,int z,int side,ItemStack held) { return true; }
    }

    private static void checkPickupSync(sun.misc.Unsafe unsafe, BlockDecoratedPot pot) throws Exception {
        Collector player=(Collector)unsafe.allocateInstance(Collector.class);
        player.inventory=new net.minecraft.entity.player.InventoryPlayer(player);
        player.capabilities=new net.minecraft.entity.player.PlayerCapabilities();
        player.inventory.currentItem=8;
        Container view=new Container() {
            {
                for (int i=0;i<9;i++) addSlotToContainer(new net.minecraft.inventory.Slot(player.inventory,i,0,0));
            }
            public boolean canInteractWith(EntityPlayer p) { return true; }
        };
        player.inventoryContainer=player.openContainer=view;
        TestWorld w=(TestWorld)unsafe.allocateInstance(TestWorld.class);
        w.tile=new BlockDecoratedPot.Vessel();
        w.tile.deposit(new ItemStack(Items.wheat,64));
        player.inventory.mainInventory[0]=new ItemStack(Items.wheat,63);
        view.detectAndSendChanges();
        pot.onBlockActivated(w,0,0,0,player,1,0,0,0);
        if (((ItemStack)view.inventoryItemStacks.get(0)).stackSize!=64
                || ((ItemStack)view.inventoryItemStacks.get(1)).stackSize!=63)
            throw new AssertionError("Pot did not flush both slots during use");

        ru.givler.mbo.tileentity.TileClutch eggs=new ru.givler.mbo.tileentity.TileClutch();
        ru.givler.mbo.block.fauna.BlockClutch nest=new ru.givler.mbo.block.fauna.BlockClutch(true);
        java.lang.reflect.Field block=net.minecraft.tileentity.TileEntity.class.getDeclaredField("blockType");
        block.setAccessible(true);
        block.set(eggs,nest);
        w.other=eggs;
        eggs.lay(new ItemStack(Items.egg));
        eggs.lay(new ItemStack(Items.egg));
        player.inventory.mainInventory[2]=new ItemStack(Items.egg,15);
        view.detectAndSendChanges();
        nest.onBlockActivated(w,0,0,0,player,1,0,0,0);
        if (((ItemStack)view.inventoryItemStacks.get(2)).stackSize!=16
                || ((ItemStack)view.inventoryItemStacks.get(3)).stackSize!=1 || eggs.count()!=0)
            throw new AssertionError("Nest did not flush both slots during use");
        System.out.println("Pot and egg pickup flushed non-selected slots during right click");
    }

    private static void checkGrain() {
        BlockDecoratedPot.Vessel pot=new BlockDecoratedPot.Vessel();
        if (pot.deposit(new ItemStack(Items.brick))!=0 || pot.deposit(new ItemStack(Items.wheat,64))!=64
                || pot.deposit(new ItemStack(Items.wheat,54))!=54 || pot.count()!=118
                || pot.isItemValidForSlot(2,new ItemStack(Items.wheat_seeds)))
            throw new AssertionError("One crop per vessel");
        BlockDecoratedPot.Vessel client=new BlockDecoratedPot.Vessel();
        client.onDataPacket(null,(net.minecraft.network.play.server.S35PacketUpdateTileEntity)pot.getDescriptionPacket());
        if (client.count()!=118 || client.first().getItem()!=Items.wheat) throw new AssertionError("Wheat 118");
        net.minecraft.entity.player.InventoryPlayer bag=new net.minecraft.entity.player.InventoryPlayer(null);
        if (!pot.withdraw(bag,false) || bag.getCurrentItem()!=null || pot.count()!=117
                || !pot.withdraw(bag,true) || pot.count()!=53 || !pot.withdraw(bag,true) || pot.count()!=0)
            throw new AssertionError("Single, stack and tail transfers");
        int total=0;
        for (ItemStack s:bag.mainInventory) if (s!=null) total+=s.stackSize;
        if (total!=118) throw new AssertionError("Inventory conservation");
        client.onDataPacket(null,(net.minecraft.network.play.server.S35PacketUpdateTileEntity)pot.getDescriptionPacket());
        if (client.first()!=null) throw new AssertionError("Stale client icon");
        for (int i=0;i<8;i++) pot.deposit(new ItemStack(Items.melon_seeds,64));
        if (pot.count()!=512 || pot.deposit(new ItemStack(Items.melon_seeds))!=0)
            throw new AssertionError("Full vessel");
        NBTTagCompound tag=new NBTTagCompound();
        pot.writeToNBT(tag);
        client.readFromNBT(tag);
        if (client.count()!=512 || client.decrStackSize(0,1).stackSize!=1
                || client.deposit(new ItemStack(Items.melon_seeds,64))!=1)
            throw new AssertionError("Multi-stack save and hopper transfer");
        ItemStack special=new ItemStack(Items.melon_seeds);
        special.setStackDisplayName("Special");
        client.decrStackSize(0,64);
        if (client.deposit(special)!=0 || client.isItemValidForSlot(0,special))
            throw new AssertionError("NBT mismatch");
        // Exercise Growthcraft's ore name even in the minimal Forge test installation.
        net.minecraftforge.oredict.OreDictionary.registerOre("cropRice",new ItemStack(Items.flint));
        if (!BlockDecoratedPot.Vessel.grain(new ItemStack(Items.flint)))
            throw new AssertionError("Rice ore registration");
        System.out.println("Pot grain storage: 118, single/stack withdrawal, sync, 512 save, hopper and NBT passed");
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
