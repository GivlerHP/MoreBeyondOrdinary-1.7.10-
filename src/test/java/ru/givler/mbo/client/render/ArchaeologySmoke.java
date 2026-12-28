package ru.givler.mbo.client.render;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.Pbuffer;
import org.lwjgl.opengl.PixelFormat;
import ru.givler.mbo.block.BlockSuspiciousSediment.Find;

public final class ArchaeologySmoke {
    private static void send(Find server,Find client,int progress) {
        server.progress=progress;
        client.onDataPacket(null,(S35PacketUpdateTileEntity)server.getDescriptionPacket());
    }

    public static void check(World world) throws Exception {
        TileEntity.addMapping(Find.class,"mbo:find");
        Find server=new Find(),client=new Find();
        server.loot=new ItemStack(Items.emerald);
        server.face=ForgeDirection.UP.ordinal();
        client.setWorldObj(world);
        boolean remote=world.isRemote;
        world.isRemote=true;
        try {
            if (client.shouldRefresh(Blocks.sand,Blocks.sand,1,2,world,0,0,0)
                    || !client.shouldRefresh(Blocks.sand,Blocks.gravel,1,0,world,0,0,0))
                throw new AssertionError("Find tile lifetime");
            for (int step=1;step<=9;step++) {
                send(server,client,step);
                if (client.visibleLoot().getItem()!=Items.emerald || client.face!=server.face
                        || client.visibleProgress(0)!=step-1) throw new AssertionError("Find packet");
                for (int tick=0;tick<10;tick++) {
                    float start=client.visibleProgress(0), mid=client.visibleProgress(.5F);
                    if (tick==3) send(server,client,step);
                    client.updateEntity();
                    float end=client.visibleProgress(0);
                    if (tick<7 && !(start<mid && mid<end)) throw new AssertionError("Stalled find");
                    if (end>step || (tick>=6 && end!=step)) throw new AssertionError("Stroke timing");
                }
            }
            for (int step:new int[]{7,5,3,1,0}) {
                send(server,client,step);
                for (int i=0;i<4;i++) {
                    if (client.visibleProgress(.5F)<=step || client.visibleLoot()==null)
                        throw new AssertionError("Abrupt retreat");
                    client.updateEntity();
                }
            }
            if (client.visibleLoot()!=null || client.loot!=null || server.loot==null)
                throw new AssertionError("Hidden loot leaked or lost");
        } finally { world.isRemote=remote; }
        if (Boolean.getBoolean("mbo.oysterPixels")) checkPixels();
    }

    private static void checkPixels() throws Exception {
        Pbuffer surface=new Pbuffer(128,128,new PixelFormat(8,24,0),null,null);
        try {
            surface.makeCurrent();
            GL11.glViewport(0,0,128,128);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            GL11.glOrtho(-.5,.5,-.5,.5,-2,2);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            ByteBuffer pixels=BufferUtils.createByteBuffer(128*128);
            FloatBuffer transform=BufferUtils.createFloatBuffer(16);
            for (ForgeDirection face:ForgeDirection.VALID_DIRECTIONS) {
                int previous=-1;
                for (int step:new int[]{0,1,3,6,9}) {
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT);
                    GL11.glLoadIdentity();
                    RenderArchaeologyBrush.positionFind(face,step);
                    GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX,transform);
                    if (Math.abs(transform.get(4))>.0001F || Math.abs(transform.get(5)-.5F)>.0001F
                            || Math.abs(transform.get(6))>.0001F)
                        throw new AssertionError("Find must stay upright on "+face);
                    // View the brushed face obliquely. A straight-on camera
                    // sees only the thin edge of an upright item on top.
                    GL11.glLoadIdentity();
                    GL11.glRotatef(40F,0,1,0);
                    GL11.glPushMatrix();
                    GL11.glTranslatef(0,0,.5F);
                    GL11.glColor3f(0,0,0);
                    GL11.glRectf(-.5F,-.5F,.5F,.5F);
                    GL11.glPopMatrix();
                    GL11.glRotatef(90F*face.offsetY,1,0,0);
                    GL11.glRotatef(face.offsetZ<0 ? 180F : -90F*face.offsetX,0,1,0);
                    RenderArchaeologyBrush.positionFind(face,step);
                    GL11.glColor3f(1,1,1);
                    ItemRenderer.renderItemIn2D(Tessellator.instance,1,0,0,1,16,16,.0625F);
                    GL11.glReadPixels(0,0,128,128,GL11.GL_RED,GL11.GL_UNSIGNED_BYTE,pixels);
                    int visible=0;
                    for (int i=0;i<pixels.capacity();i++) if (pixels.get(i)!=0) visible++;
                    if (GL11.glGetError()!=0 || visible<=previous || (step==0 && visible!=0))
                        throw new AssertionError(face+" step="+step+" visible="+visible+" previous="+previous);
                    previous=visible;
                }
            }
            System.out.println("Archaeology: progressive exposure on all six faces OK");
        } finally { surface.destroy(); }
    }
}
