package ru.givler.mbo.block;

import java.io.InputStream;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.EntityPlayerMP;
import ru.givler.mbo.api.content.MboItems;
import net.minecraft.util.ResourceLocation;
import org.apache.commons.io.IOUtils;
import ru.givler.mbo.block.model.BlockOyster;
import ru.givler.mbo.block.model.ModelHitboxes;
import software.bernie.geckolib3.core.builder.Animation;
import software.bernie.geckolib3.core.keyframe.BoneAnimation;
import software.bernie.geckolib3.file.AnimationFile;
import software.bernie.geckolib3.file.AnimationFileLoader;
import software.bernie.geckolib3.file.GeoModelLoader;
import software.bernie.geckolib3.geo.render.built.GeoModel;
import software.bernie.geckolib3.molang.MolangRegistrar;

final class OysterSmoke {
    private static String resource(String path) throws Exception {
        try (InputStream in=OysterSmoke.class.getResourceAsStream("/assets/mbo/"+path)) {
            if (in==null) throw new AssertionError(path);
            return IOUtils.toString(in,"UTF-8");
        }
    }

    static final class World extends net.minecraft.world.WorldServer {
        World() { super(null,null,"shell",0,null,null); }
        int tick, facing;
        BlockOyster shell;
        @Override public net.minecraft.block.Block getBlock(int x,int y,int z) { return shell; }
        @Override public void markTileEntityChunkModified(int x,int y,int z,net.minecraft.tileentity.TileEntity tile) {}
        @Override public void markBlockForUpdate(int x,int y,int z) {}
        @Override public void func_147453_f(int x,int y,int z,net.minecraft.block.Block b) {}
        @Override public void playSoundEffect(double x,double y,double z,String sound,float volume,float pitch) {}
        BlockOyster.Opening tile;
        @Override public long getTotalWorldTime() { return 100+tick; }
        @Override public int getBlockMetadata(int x,int y,int z) { return 8|facing; }
        @Override public net.minecraft.tileentity.TileEntity getTileEntity(int x,int y,int z) { return tile; }
    }

    private static void display(World w,net.minecraft.item.Item... expected) {
        java.util.List<net.minecraft.item.Item> items=new java.util.ArrayList<>();
        w.shell.getItemDisplay().place(w.tile,0,(stack,x,y,z,tilt,size,reveal) -> {
            if (reveal<=0 || reveal>1 || size<=0 || y<2.25/16) throw new AssertionError("Item placement");
            items.add(stack.getItem());
        });
        if (!items.equals(java.util.Arrays.asList(expected))) throw new AssertionError("Shell display "+items);
    }

    private static void checkLoot(sun.misc.Unsafe unsafe,World w,BlockOyster shell) throws Exception {
        cpw.mods.fml.common.registry.GameRegistry.registerTileEntity(BlockOyster.Opening.class,"mbo:oyster_opening");
        MboItems.oysterMeat=net.minecraft.init.Items.fish;
        MboItems.pearl=net.minecraft.init.Items.diamond;
        MboItems.blackPearl=net.minecraft.init.Items.ender_pearl;
        EntityPlayerMP player=(EntityPlayerMP)unsafe.allocateInstance(EntityPlayerMP.class);
        player.inventory=new net.minecraft.entity.player.InventoryPlayer(player);
        player.capabilities=new net.minecraft.entity.player.PlayerCapabilities();
        int[] sync={0};
        player.inventoryContainer=new net.minecraft.inventory.Container() {
            public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) { return true; }
            public void detectAndSendChanges() { sync[0]++; }
        };
        w.shell=shell;
        if (new BlockOyster(false).getItemDisplay()!=null || shell.getItemDisplay()==null)
            throw new AssertionError("Display is not optional");
        w.facing=0;
        w.tick=0;
        if (w.tile.hasLoot()) throw new AssertionError("Old shells must remain empty");
        java.lang.reflect.Method open=BlockOyster.Opening.class.getDeclaredMethod("open",long.class,java.util.Random.class);
        open.setAccessible(true);
        open.invoke(w.tile,100L,new java.util.Random() {
            @Override public int nextInt(int limit) {
                if (limit==50) return 1;
                if (limit!=12) throw new AssertionError("Pearl chance");
                return 0;
            }
        });
        shell.onBlockActivated(w,0,0,0,player,1,0,0,0);
        display(w);
        if (!w.tile.hasMeat() || !w.tile.hasPearl() || player.getHeldItem()!=null)
            throw new AssertionError("Loot collected during animation");
        net.minecraft.nbt.NBTTagCompound state=new net.minecraft.nbt.NBTTagCompound();
        w.tile.writeToNBT(state);
        w.tile=new BlockOyster.Opening();
        w.tile.setWorldObj(w);
        w.tile.readFromNBT(state);
        w.tick=10;
        display(w,MboItems.oysterMeat,MboItems.pearl);
        for (int i=1;i<36;i++) player.inventory.mainInventory[i]=new ItemStack(net.minecraft.init.Items.stick,64);
        shell.updateTick(w,0,0,0,new java.util.Random());
        shell.onBlockActivated(w,0,0,0,player,1,0,0,0);
        if (w.tile.hasMeat() || !w.tile.hasPearl() || player.getHeldItem().getItem()!=MboItems.oysterMeat)
            throw new AssertionError("Single free slot");
        shell.onBlockActivated(w,0,0,0,player,1,0,0,0);
        if (!w.tile.hasPearl()) throw new AssertionError("Full inventory lost pearl");
        display(w,MboItems.pearl);
        player.inventory.mainInventory[1]=null;
        shell.onBlockActivated(w,0,0,0,player,1,0,0,0);
        if (w.tile.hasLoot() || player.inventory.mainInventory[1].getItem()!=MboItems.pearl
                || shell.onBlockActivated(w,0,0,0,player,1,0,0,0)) throw new AssertionError("Duplicate pickup");
        display(w);
        if (sync[0]!=2) throw new AssertionError("Inventory sync");
        open.invoke(w.tile,100L,new java.util.Random() {
            public int nextInt(int limit) { return 0; }
        });
        w.tile.writeToNBT(state);
        w.tile=new BlockOyster.Opening();
        w.tile.setWorldObj(w);
        w.tile.readFromNBT(state);
        display(w,MboItems.oysterMeat,MboItems.blackPearl);
        player.inventory.mainInventory[0]=player.inventory.mainInventory[2]=null;
        shell.onBlockActivated(w,0,0,0,player,1,0,0,0);
        if (w.tile.hasLoot() || player.inventory.mainInventory[2].getItem()!=MboItems.blackPearl || sync[0]!=3)
            throw new AssertionError("Black pearl pickup");
        open.invoke(w.tile,100L,new java.util.Random(42));
        display(w,MboItems.oysterMeat);
        if (!w.tile.hasMeat() || w.tile.hasPearl()) throw new AssertionError("Ordinary oyster");
        System.out.println("Oyster contents: delayed pickup, persistence, partial pickup and no duplicates OK");
    }

    static void check(sun.misc.Unsafe unsafe) throws Exception {
        AnimationFile clips=AnimationFileLoader.getInstance().loadJson(MolangRegistrar.getParser(),
                resource("animations/oyster_opening.animation.json"));
        Animation opening=clips.getAnimation("animation.oyster.open");
        if (opening.animationLength!=10 || opening.boneAnimations.size()!=1) throw new AssertionError("Opening duration");
        for (String name:new String[]{"oyster","oyster_opening","oyster_shell"}) {
            String path="geo/"+name+".geo.json";
            GeoModel model=GeoModelLoader.getInstance().loadJson(resource(path),new ResourceLocation("mbo",path));
            ru.givler.mbo.client.render.decormodels.OysterMeshSmoke.check(model);
            double angle=model.getBone("lid").get().getRotationX();
            if (name.equals("oyster_shell")) {
                if (angle<.6) throw new AssertionError("Shell angle "+angle);
                for (Animation clip:clips.getAllAnimations()) {
                    BoneAnimation bone=clip.boneAnimations.get(0);
                    int last=bone.rotationKeyFrames.xKeyFrames.size()-1;
                    double end=bone.rotationKeyFrames.xKeyFrames.get(last).getEndValue().get();
                    if (!bone.boneName.equals("lid") || Math.abs(end-angle)>.001)
                        throw new AssertionError("Lid pose "+end+" vs "+angle);
                }
            } else if (angle!=0) throw new AssertionError("Closed pose");
            float top=0;
            for (float[] box:ModelHitboxes.get(name)) top=Math.max(top,box[4]);
            if (name.equals("oyster_shell") ? top<.6F : top>.34F) throw new AssertionError(name+" height "+top);
        }
        BlockOyster shell=new BlockOyster(true);
        if (!shell.getMaterial().isToolNotRequired() || !(shell.createNewTileEntity(null,8) instanceof BlockOyster.Opening)
                || shell.createNewTileEntity(null,0) instanceof BlockOyster.Opening) throw new AssertionError("Decor placement");
        World w=(World)unsafe.allocateInstance(World.class);
        w.tile=new BlockOyster.Opening();
        w.tile.setWorldObj(w);
        net.minecraft.nbt.NBTTagCompound tag=new net.minecraft.nbt.NBTTagCompound();
        tag.setLong("OpenedAt",100);
        w.tile.readFromNBT(tag);
        for (w.facing=0;w.facing<4;w.facing++) {
            float[] last=null;
            double prev=0;
            for (w.tick=0;w.tick<=10;w.tick++) {
                double height=shell.getSelectedBoundingBoxFromPool(w,0,0,0).maxY;
                if ((w.tick==0 && height>.34) || (w.tick<=6 && height<prev) || (w.tick>=7 && height<.6))
                    throw new AssertionError("Bounds tick "+w.tick+" y "+height);
                prev=height;
                float[] outline=shell.getModelOutline(w,0,0,0);
                if (outline.length==0 || java.util.Arrays.equals(outline,last)) throw new AssertionError("Stale outline "+w.tick);
                if (w.tick<10 && java.util.Arrays.equals(outline,shell.getModelOutline(w,0,0,0,.5F)))
                    throw new AssertionError("Frozen between ticks "+w.tick);
                last=outline;
                java.util.List boxes=new java.util.ArrayList();
                shell.addCollisionBoxesToList(w,0,0,0,net.minecraft.util.AxisAlignedBB.getBoundingBox(0,.46,0,1,1,1),boxes,null);
                if (w.tick==0 && !boxes.isEmpty() || w.tick>=6 && boxes.isEmpty()) throw new AssertionError("Collision "+w.tick);
                net.minecraft.util.MovingObjectPosition hit=shell.collisionRayTrace(w,0,0,0,
                        net.minecraft.util.Vec3.createVectorHelper(.5,1,.5),net.minecraft.util.Vec3.createVectorHelper(.5,0,.5));
                if (hit==null || w.tick==0 && hit.hitVec.yCoord>.34 || w.tick>=6 && hit.hitVec.yCoord<.43)
                    throw new AssertionError("Ray "+w.tick);
            }
        }
        checkLoot(unsafe,w,shell);
        System.out.println("Oyster: baked textures and optional display, lid poses, collision, selection and outline for all four facings OK");
    }
}
