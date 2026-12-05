package ru.givler.mbo.integration.carpentersblocks.client.render;

import net.minecraft.block.Block;
import net.minecraft.world.IBlockAccess;

/** Loaded only after Loader confirms that Carpenter's Blocks is present. */
public final class CarpenterOpeningBridge {
    private CarpenterOpeningBridge() {}

    public static boolean isAny(Block block){
        return isDoor(block)||isHatch(block)||isGate(block)||isGarage(block);
    }
    public static boolean isGarage(Block block){return block==com.carpentersblocks.util.registry.BlockRegistry.blockCarpentersGarageDoor;}

    /**
     * Garage door piece: bit 4 = open, bits 8+ = number of pieces above it up to the
     * topmost (host) piece, where the door rolls up to. Null if no tile entity.
     */
    public static Integer garage(IBlockAccess access,int x,int y,int z){
        com.carpentersblocks.tileentity.TEBase te=(com.carpentersblocks.tileentity.TEBase)access.getTileEntity(x,y,z);
        if(te==null)return null;
        int above=0;
        while(above<255 && access.getBlock(x,y+above+1,z)==com.carpentersblocks.util.registry.BlockRegistry.blockCarpentersGarageDoor)above++;
        int meta=com.carpentersblocks.data.GarageDoor.INSTANCE.isOpen(te)?4:0;
        return meta|above<<8;
    }

    private static java.lang.reflect.Field garageData;
    /**
     * Runs the renderer with the piece's closed-state data, without notifying the world.
     * Open pieces render nothing (only the host shows a rolled-up box), but the animation
     * needs the full panel. The tile entity is restored right after.
     */
    public static void renderGarageClosed(IBlockAccess access,int x,int y,int z,Runnable render){
        com.carpentersblocks.tileentity.TEBase te=(com.carpentersblocks.tileentity.TEBase)access.getTileEntity(x,y,z);
        if(te==null){render.run();return;}
        try{
            if(garageData==null){garageData=com.carpentersblocks.tileentity.TEBase.class.getDeclaredField("cbMetadata");garageData.setAccessible(true);}
            int saved=garageData.getInt(te);
            garageData.setInt(te,saved&~0x80);
            try{render.run();}finally{garageData.setInt(te,saved);}
        }catch(ReflectiveOperationException e){throw new IllegalStateException("Carpenter garage door data",e);}
    }
    public static boolean isDoor(Block block){return block==com.carpentersblocks.util.registry.BlockRegistry.blockCarpentersDoor;}
    public static boolean isHatch(Block block){return block==com.carpentersblocks.util.registry.BlockRegistry.blockCarpentersHatch;}
    public static boolean isGate(Block block){return block==com.carpentersblocks.util.registry.BlockRegistry.blockCarpentersGate;}

    /** @return {baseY, synthetic metadata}, or null. */
    public static int[] door(IBlockAccess access,int x,int y,int z){
        com.carpentersblocks.tileentity.TEBase te=(com.carpentersblocks.tileentity.TEBase)access.getTileEntity(x,y,z);
        if(te==null)return null;
        int baseY=com.carpentersblocks.data.Hinge.getPiece(te)==1?y-1:y;
        te=(com.carpentersblocks.tileentity.TEBase)access.getTileEntity(x,baseY,z);
        if(te==null)return null;
        int meta=com.carpentersblocks.data.Hinge.getFacing(te)&3;
        if(com.carpentersblocks.data.Hinge.getState(te)==1)meta|=4;
        if(com.carpentersblocks.data.Hinge.getHinge(te)==1)meta|=16;
        return new int[]{baseY,meta};
    }

    public static Integer hatch(IBlockAccess access,int x,int y,int z){
        com.carpentersblocks.tileentity.TEBase te=(com.carpentersblocks.tileentity.TEBase)access.getTileEntity(x,y,z);
        if(te==null)return null;
        int meta=com.carpentersblocks.data.Hatch.getDir(te)&3;
        if(com.carpentersblocks.data.Hatch.getState(te)==1)meta|=4;
        if(com.carpentersblocks.data.Hatch.getPos(te)==1)meta|=8;
        return meta;
    }

    public static Integer gate(IBlockAccess access,int x,int y,int z){
        com.carpentersblocks.tileentity.TEBase te=(com.carpentersblocks.tileentity.TEBase)access.getTileEntity(x,y,z);
        if(te==null)return null;
        int axis=com.carpentersblocks.data.Gate.getFacing(te);
        int sign=com.carpentersblocks.data.Gate.getDirOpen(te);
        int meta=axis==0?(sign==1?2:0):(sign==1?1:3);
        if(com.carpentersblocks.data.Gate.getState(te)==1)meta|=4;
        return meta;
    }
}
