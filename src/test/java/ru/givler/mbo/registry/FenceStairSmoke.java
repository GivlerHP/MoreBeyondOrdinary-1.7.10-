package ru.givler.mbo.registry;

import cpw.mods.fml.common.DummyModContainer;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModMetadata;
import java.lang.reflect.Field;
import java.util.Map;
import minefantasy.mf2.item.tool.crafting.ItemSaw;
import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.PlayerCapabilities;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.*;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.client.state.ClientFenceConnections;
import ru.givler.mbo.core.FenceConnectionHooks;
import ru.givler.mbo.data.world.FenceConnectionData;

/** Exercise actual saw events with a local packet loopback instead of an FML network channel. */
public final class FenceStairSmoke {
    static final class Level extends WorldServer {
        Level() { super(null,null,"stairs",0,null,null); }
        Block stair, owner;
        int dx, dz, meta, sounds;
        boolean protectedOwner;
        @Override public Block getBlock(int x,int y,int z) {
            if (y!=64) return Blocks.air;
            return x==0 && z==0 ? stair : x==dx && z==dz ? owner : Blocks.air;
        }
        @Override public int getBlockMetadata(int x,int y,int z) { return x==0 && z==0 ? meta : 0; }
        @Override public boolean canMineBlock(EntityPlayer p,int x,int y,int z) {
            return !protectedOwner || x!=dx || z!=dz;
        }
        @Override public void markBlockForUpdate(int x,int y,int z) {}
        @Override public void markBlockRangeForRenderUpdate(int a,int b,int c,int d,int e,int f) {}
        @Override public void playSoundEffect(double x,double y,double z,String s,float v,float p) { sounds++; }
    }

    static final class Player extends FakePlayer {
        Player() { super(null,null); }
        @Override public boolean canPlayerEdit(int x,int y,int z,int side,ItemStack tool) { return true; }
        @Override public MovingObjectPosition rayTrace(double distance,float time) { return null; }
        @Override public void swingItem() {}
    }

    public static void broadcast(World world,int x,int y,int z,byte mask) {
        ClientFenceConnections.set(0,x,y,z,mask);
    }

    private static class LocalEvents extends ClassLoader {
        @Override protected Class<?> loadClass(String name,boolean resolve) throws ClassNotFoundException {
            if (!name.equals("ru.givler.mbo.handler.BlockConnectionEvents")
                    && !name.equals(FenceConnectionData.class.getName())) return super.loadClass(name,resolve);
            Class<?> cached=findLoadedClass(name);
            if (cached!=null) return cached;
            try {
                ClassNode node=new ClassNode();
                new ClassReader(name).accept(node,0);
                for (MethodNode method : node.methods) for (AbstractInsnNode op : method.instructions.toArray()) {
                    if (!(op instanceof MethodInsnNode)) continue;
                    MethodInsnNode call=(MethodInsnNode)op;
                    if (call.owner.endsWith("/PacketFenceConnectionDelta") && call.name.equals("broadcast"))
                        call.owner=FenceStairSmoke.class.getName().replace('.','/');
                }
                ClassWriter writer=new ClassWriter(0);
                node.accept(writer);
                byte[] bytes=writer.toByteArray();
                return defineClass(name,bytes,0,bytes.length);
            } catch (java.io.IOException e) { throw new ClassNotFoundException(name,e); }
        }
    }

    private static boolean connects(Level w) {
        w.isRemote=true;
        try {
            FenceConnectionHooks.setOrigin(w.dx,64,w.dz);
            return FenceConnectionHooks.allowsConnection(w.owner,w,0,64,0)
                    && FenceConnectionHooks.isCompatibleNeighbor(w,0,64,0);
        } finally { w.isRemote=false; }
    }

    private static PlayerInteractEvent click(Player player, Level w, int x, int z, int face) {
        return new PlayerInteractEvent(player, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,x,64,z,face,w) {
            @Override public boolean isCancelable() { return true; }
        };
    }

    @SuppressWarnings("unchecked")
    static void verify() throws Exception {
        Field f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); f.setAccessible(true);
        sun.misc.Unsafe unsafe=(sun.misc.Unsafe)f.get(null);
        Level w=(Level)unsafe.allocateInstance(Level.class);
        f=World.class.getDeclaredField("perWorldStorage"); f.setAccessible(true); f.set(w,new MapStorage(null));
        Player p=(Player)unsafe.allocateInstance(Player.class);
        p.worldObj=w;
        p.capabilities=new PlayerCapabilities(); p.capabilities.isCreativeMode=true;
        p.inventory=new InventoryPlayer(p);
        p.inventory.mainInventory[0]=new ItemStack(new ItemSaw("test_saw",net.minecraft.item.Item.ToolMaterial.IRON,0,1));
        f=Loader.class.getDeclaredField("namedMods"); f.setAccessible(true);
        ModMetadata mod=new ModMetadata(); mod.modId="minefantasy2";
        ((Map<String,Object>)f.get(Loader.instance())).put(mod.modId,new DummyModContainer(mod));
        Class<?> handler=new LocalEvents().loadClass("ru.givler.mbo.handler.BlockConnectionEvents");
        Object events=handler.newInstance();
        java.lang.reflect.Method saw=handler.getMethod("interact",PlayerInteractEvent.class);
        int cases=0;
        for (Block owner : new Block[]{Blocks.fence,Blocks.cobblestone_wall})
        for (Block stair : new Block[]{Blocks.oak_stairs,MboBlocks.stairsCrackedStonebrick})
        for (int meta=0;meta<8;meta++) for (int side=2;side<=5;side++) {
            ForgeDirection direction=ForgeDirection.getOrientation(side);
            w.dx=direction.offsetX; w.dz=direction.offsetZ; w.stair=stair; w.owner=owner; w.meta=meta;
            boolean back=stair.isSideSolid(w,0,64,0,direction);
            if (connects(w)!=back) throw new AssertionError("Back "+meta+"/"+side);
            int sounds=w.sounds;
            PlayerInteractEvent first=click(p,w,0,0,1);
            saw.invoke(events,first);
            if (connects(w) || w.sounds!=sounds+(back?1:0)) throw new AssertionError("Stair saw "+meta+"/"+side
                    +" sounds="+w.sounds+" canceled="+first.isCanceled()+" cut="+ClientFenceConnections.get(0,64,0)
                    +" saw="+ru.givler.mbo.integration.minefantasy2.MineFantasyTools.isSaw(p.getCurrentEquippedItem())
                    +" mf="+Loader.isModLoaded("minefantasy2"));
            saw.invoke(events,click(p,w,w.dx,w.dz,direction.getOpposite().ordinal()));
            if (connects(w)!=back || w.sounds!=sounds+(back?2:0)) throw new AssertionError("Restore "+meta+"/"+side);
            if (back) {
                w.protectedOwner=true;
                saw.invoke(events,click(p,w,0,0,1));
                w.protectedOwner=false;
                if (!connects(w)) throw new AssertionError("Protected joint");
                saw.invoke(events,click(p,w,0,0,1));
                handler.getMethod("breakBlock",BlockEvent.BreakEvent.class).invoke(events,
                        new BlockEvent.BreakEvent(0,64,0,w,stair,meta,p));
                if (!connects(w)) throw new AssertionError("Stale cut after break");
            }
            cases++;
        }
        System.out.println("FENCE_STAIRS_OK: "+cases+" face cases, saw, restore, permissions and removal");
    }
}
