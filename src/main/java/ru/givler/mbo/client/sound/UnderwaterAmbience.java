package ru.givler.mbo.client.sound;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import java.util.Random;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.MovingSound;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

public final class UnderwaterAmbience {
    private static final String PREFIX="mbo:ambient.underwater.";
    // Resolve once after both mods have populated their restart-only options.
    private Boolean externalAmbience;

    static boolean ownsAmbience(boolean installed,ClassLoader loader) {
        if (!installed) return true;
        try {
            Class<?> options=Class.forName("org.blockartistry.mod.DynSurround.ModOptions",false,loader);
            return !options.getField("enableBiomeSounds").getBoolean(null);
        } catch (ReflectiveOperationException | LinkageError | SecurityException unsupported) {
            // Older Dynamic Surroundings builds already provide an underwater loop.
            return false;
        }
    }

    private final Random random=new Random();
    private EntityPlayer listener;
    private Loop loop;
    private boolean wet;
    private int caveWait, retry;

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase!=TickEvent.Phase.END) return;
        Minecraft mc=Minecraft.getMinecraft();
        if (listener!=mc.thePlayer || mc.theWorld==null) {
            if (loop!=null) mc.getSoundHandler().stopSound(loop);
            loop=null;
            listener=mc.thePlayer;
            wet=false;
            caveWait=240;
            retry=0;
        }
        if (listener==null || mc.theWorld==null || mc.isGamePaused()) return;
        boolean submerged=listener.isEntityAlive() && listener.isInsideOfMaterial(Material.water);
        if (wet!=submerged) {
            wet=submerged;
            if (listener.isEntityAlive()) listener.playSound(PREFIX+(wet?"enter":"exit"),1F,1F);
            if (loop!=null) loop.submerged=wet;
            retry=0;
        }
        // Entry and exit follow MBO's eye-level water check in every configuration.
        if (!wet) return;
        if (externalAmbience==null) externalAmbience=!ownsAmbience(
                cpw.mods.fml.common.Loader.isModLoaded("dsurround"),getClass().getClassLoader());
        if (externalAmbience) return;
        if (--retry<=0) {
            if (loop==null || loop.isDonePlaying() || !mc.getSoundHandler().isSoundPlaying(loop)) {
                loop=new Loop(listener);
                mc.getSoundHandler().playSound(loop);
            }
            retry=40;
        }
        if (--caveWait<=0) {
            caveWait=80;
            if (roofed(listener)) {
                listener.playSound(PREFIX+"cave",.23F,.78F+random.nextFloat()*.15F);
                caveWait=1200+random.nextInt(1600);
                return;
            }
        }
        String addition=addition(random.nextFloat());
        if (addition!=null) listener.playSound(PREFIX+addition,1F,1F);
    }

    static String addition(float roll) {
        if (roll<.0001F) return "loop.additions.ultra_rare";
        if (roll<.001F) return "loop.additions.rare";
        return roll<.01F ? "loop.additions" : null;
    }

    static int fade(int ticks,boolean submerged) {
        return submerged ? Math.min(40,ticks+1) : Math.max(0,ticks-2);
    }

    // Require a substantial stone ceiling. Deep open water alone is not a cave.
    private static boolean roofed(EntityPlayer p) {
        World w=p.worldObj;
        int x=MathHelper.floor_double(p.posX), z=MathHelper.floor_double(p.posZ);
        int y=MathHelper.floor_double(p.posY+p.getEyeHeight());
        int rock=0;
        for (int i=1;i<=18 && y+i<256;i++) {
            Material m=w.getBlock(x,y+i,z).getMaterial();
            if (m==Material.rock || m==Material.ground) {
                if (++rock>=3) return true;
            } else if (m==Material.air) return false;
            else rock=0;
        }
        return false;
    }

    private static final class Loop extends MovingSound {
        final EntityPlayer player;
        boolean submerged=true;
        int ticks;
        Loop(EntityPlayer player) {
            super(new ResourceLocation(PREFIX+"loop"));
            this.player=player;
            repeat=true;
            field_147666_i=net.minecraft.client.audio.ISound.AttenuationType.NONE;
            update();
        }
        public void update() {
            xPosF=(float)player.posX;
            yPosF=(float)player.posY;
            zPosF=(float)player.posZ;
            ticks=fade(ticks,submerged);
            volume=ticks/40F;
            if (volume<=0 || player.isDead) { volume=0; donePlaying=true; }
        }
    }
}
