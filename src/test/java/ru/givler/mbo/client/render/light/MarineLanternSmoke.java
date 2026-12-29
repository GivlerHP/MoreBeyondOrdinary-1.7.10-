package ru.givler.mbo.client.render.light;

import cpw.mods.fml.common.DummyModContainer;
import cpw.mods.fml.common.LoadController;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModMetadata;
import java.awt.image.BufferedImage;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import javax.imageio.ImageIO;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.block.BlockBasicFence;
import ru.givler.mbo.block.BlockBasicWall;
import ru.givler.mbo.block.Lantern;
import ru.givler.mbo.registry.BlockRegistry;
import ru.givler.mbo.config.ColoredLightConfig;
import ru.givler.mbo.config.ColoredLightSources;
import ru.givler.mbo.lighting.ColoredLightApi;
import ru.givler.mbo.waterlogging.WaterloggedBlockSupport;
import static ru.givler.mbo.client.render.light.PortableLightSmoke.check;

final class MarineLanternSmoke {
    static final class Anchors extends WorldServer {
        Anchors() { super(null,null,"anchors",0,null,null); }
        boolean floor,ceiling;
        Block post;
        int meta;
        @Override public Block getBlock(int x,int y,int z) {
            if (y==39 && post!=null) return post;
            return (floor && y==39 || ceiling && y==41) ? Blocks.stone : Blocks.air;
        }
        @Override public boolean isSideSolid(int x,int y,int z,ForgeDirection face) {
            return floor && y==39 && face==ForgeDirection.UP || ceiling && y==41 && face==ForgeDirection.DOWN;
        }
        @Override public int getBlockMetadata(int x,int y,int z) { return meta; }
    }

    static void checkLantern(int texture,sun.misc.Unsafe unsafe) throws Exception {
        Loader loader=Loader.instance();
        LoadController controller=new LoadController(loader);
        Field field=Loader.class.getDeclaredField("modController");
        field.setAccessible(true);
        field.set(loader,controller);
        ModMetadata mod=new ModMetadata();
        mod.modId="mbo";
        field=LoadController.class.getDeclaredField("activeContainer");
        field.setAccessible(true);
        field.set(controller,new DummyModContainer(mod));
        Lantern lamp=BlockRegistry.registerLantern("marine_lantern",0x8DEAFF);
        Lantern other=BlockRegistry.registerLantern("test_lantern",0xEF7140);
        ItemStack held=new ItemStack(lamp);
        Anchors w=(Anchors)unsafe.allocateInstance(Anchors.class);
        check(!lamp.canPlaceBlockAt(w,0,40,0),"No floating lantern");
        w.ceiling=true;
        check(lamp.canPlaceBlockAt(w,0,40,0) && lamp.onBlockPlaced(w,0,40,0,2,0,0,0,0)==1,"Ceiling anchor");
        w.floor=true;
        for(int side:new int[]{0,1}) {
            w.meta=lamp.onBlockPlaced(w,0,40,0,side,0,0,0,0);
            check(w.meta==1-side,"Anchor selection");
            check(lamp.getCollisionBoundingBoxFromPool(w,0,40,0).maxY==(side==0?41:40.75),"Anchor height");
        }
        w.ceiling=false;
        check(lamp.canPlaceBlockAt(w,0,40,0) && lamp.onBlockPlaced(w,0,40,0,2,0,0,0,0)==0,"Floor anchor");
        w.floor=false;
        for (Block post : new Block[]{Blocks.fence, Blocks.nether_brick_fence, Blocks.cobblestone_wall,
                new BlockBasicFence("test_fence",Blocks.planks,0),
                new BlockBasicWall(Blocks.stone,"test_stone","minecraft:stone")}) {
            w.post=post;
            check(lamp.canPlaceBlockOnSide(w,0,40,0,1),"Lantern on "+post.getUnlocalizedName());
            w.meta=lamp.onBlockPlaced(w,0,40,0,1,.5F,1,.5F,0);
            check(w.meta==0,"Standing on post");
            lamp.onNeighborBlockChange(w,0,40,0,post);
        }
        w.post=Blocks.fence_gate;
        check(!lamp.canPlaceBlockAt(w,0,40,0),"Gate is not a post");
        w.post=null;
        check(!lamp.canPlaceBlockAt(w,0,40,0),"Removed post");
        check(WaterloggedBlockSupport.supportsWaterlogging(lamp)
                && WaterloggedBlockSupport.isWaterPermeableModel(lamp),"Underwater lantern");
        Path dir=Paths.get("build/portable-lights");
        ColoredLightSources.configure(dir.toFile());
        Files.createDirectories(ColoredLightConfig.file().toPath().getParent());
        Files.write(ColoredLightConfig.file().toPath(),"{}".getBytes("UTF-8"));
        check(ColoredLightSources.reload(),"Existing lighting config");
        int expected=ColoredLightApi.emission(0x8DEAFF,15);
        int actual=ColoredLightApi.itemEmission(held,null);
        check(actual==expected,"Held RGB "+Integer.toHexString(actual)+" item="+held.getItem()
                +" level="+lamp.getLightValue()+" block="+Block.blockRegistry.getNameForObject(lamp)
                +" item rule="+ColoredLightSources.item(held)+" block rule="+ColoredLightSources.block(lamp,0));
        for(int meta=0;meta<=1;meta++)
            check(ColoredLightSources.block(lamp,meta).emission(lamp.getLightValue())==expected,"Placed RGB");

        ItemStack second=new ItemStack(other);
        check(ColoredLightApi.itemEmission(second,null)==ColoredLightApi.emission(0xEF7140,15),"Second lantern RGB");
        java.util.List<String> icons=new java.util.ArrayList<>();
        net.minecraft.client.renderer.texture.IIconRegister atlas=name -> {
            icons.add(name);
            TextureAtlasSprite sprite=new TextureAtlasSprite(name){};
            sprite.setIconWidth(16);sprite.setIconHeight(16);
            sprite.initSprite(16,16,0,0,false);
            return sprite;
        };
        lamp.registerBlockIcons(atlas);
        other.registerBlockIcons(atlas);
        check(icons.equals(java.util.Arrays.asList("mbo:portablelights/marine_lantern","mbo:portablelights/test_lantern")),
                "One texture per variant: "+icons);
        BufferedImage src=ImageIO.read(MarineLanternSmoke.class.getResourceAsStream(
                "/assets/mbo/textures/blocks/portablelights/marine_lantern.png"));
        check(src.getWidth()==16 && src.getHeight()==48,"Three animation frames");
        PortableLights.registerLanterns();
        check(PortableCarry.renderer(second)!=null && PortableCarry.renderer(second)!=PortableCarry.renderer(held),
                "Second lantern carry renderer");
        PortableLightRenderer renderer=PortableCarry.renderer(held);
        check(renderer!=null,"Marine carry renderer");
        check(!renderer.isTorch() && renderer.lanternGripHeight()==11.5F/16,"Marine grip");
        BufferedImage sheet=new BufferedImage(768,512,BufferedImage.TYPE_INT_RGB);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER,.1F);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glViewport(0,0,256,256);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(-.55,.55,-.05,1.05,-3,3);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        for (int view=0;view<6;view++) {
            ByteBuffer tex=BufferUtils.createByteBuffer(16*16*4);
            for(int y=0;y<16;y++) for(int x=0;x<16;x++) {
                int c=src.getRGB(x,y+16*(view%3));
                tex.put((byte)(c>>16)).put((byte)(c>>8)).put((byte)c).put((byte)(c>>24));
            }
            tex.flip();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D,0,GL11.GL_RGBA8,16,16,0,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,tex);
            GL11.glClearColor(.09F,.12F,.15F,1);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT|GL11.GL_DEPTH_BUFFER_BIT);
            GL11.glLoadIdentity();
            GL11.glColor4f(1,1,1,1);
            GL11.glTranslatef(0,.5F,0);
            GL11.glRotatef(view==1?0:15,1,0,0);
            GL11.glRotatef((view%3-1)*35,0,1,0);
            GL11.glTranslatef(0,view<3?-.375F:-.5F,0);
            if(view<3) renderer.renderModel(held);
            else {
                Tessellator t=Tessellator.instance;
                t.startDrawingQuads();
                LanternRenderer.emit(t,0,0,0,true,lamp.getIcon(0,1),0xD000B0);
                t.draw();
            }
            ByteBuffer out=BufferUtils.createByteBuffer(256*256*4);
            GL11.glReadPixels(0,0,256,256,GL11.GL_RGBA,GL11.GL_UNSIGNED_BYTE,out);
            int cyan=0,copper=0;
            for(int y=0;y<256;y++)for(int x=0;x<256;x++) {
                int at=(y*256+x)*4,r=out.get(at)&255,g=out.get(at+1)&255,b=out.get(at+2)&255;
                if(b>g && g>75 && b>r+40) cyan++;
                if(g>b && b>r && r>35) copper++;
                sheet.setRGB((view%3)*256+x,(view/3)*256+255-y,r<<16|g<<8|b);
            }
            check(cyan>1000 && copper>1000 && GL11.glGetError()==0,"Lantern view "+view+" pixels "+cyan+"/"+copper);
        }
        ImageIO.write(sheet,"png",dir.resolve("marine-lantern.png").toFile());
        System.out.println("MARINE_LANTERN_OK: two variants, single sprites, held and placed RGB, waterlogging and six views");
    }
}
