package ru.givler.mbo.block.model;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.tileentity.TileEntityModelCollision;
import ru.givler.mbo.block.BlockDecorModel;
import ru.givler.mbo.tileentity.ModelTileBase;

public final class BlockDecorCage extends BlockDecorModel {
 private static final String MODEL="instruments_of_torture/iron_cage";
 private static final int[] DX={0,-1,0,1}, DZ={1,0,-1,0};
 private final AnimatedModelHitboxes closing;

 public BlockDecorCage() {
  super(Material.iron,"ModelTortureIronCage",MODEL,MODEL);
  withModelOffsetY(.1875F);
  withMultipartCollisionBoxes(closedShape());
  float[][] frame=java.util.Arrays.copyOf(closedShape(),5);
  withAnimatedHitboxes(panelMotion("open",frame));
  closing=panelMotion("close",frame);
 }

 private AnimatedModelHitboxes panelMotion(String action,float[][] frame) {
  return new AnimatedModelHitboxes(MODEL,"animation.iron_cage."+action,getModelOffsetY(),frame,BlockDecorCage::door,null);
 }

 private static final float[] CLOSED_OUTLINE=ModelParts.outline(new double[][]{
     {0,0,0, 1,0,0, 0,2,0, 0,0,1}
 });

 @Override public float[] getModelOutline(net.minecraft.world.IBlockAccess world,int x,int y,int z,float partial) {
  TileEntity raw=world.getTileEntity(x,y,z);
  if (!(raw instanceof ModelTileBase)) return CLOSED_OUTLINE;
  ModelTileBase tile=(ModelTileBase)raw;
  float time=animationTime(tile,partial);
  if (tile.cageOpen ? time<=0 : time>=closing.ticks()) return CLOSED_OUTLINE;
  return motion(tile).outline(time,world.getBlockMetadata(x,y,z)&3);
 }

 // The art uses a zero-depth cutout for the door. Give it one pixel of thickness
 // towards the inside and keep the original hinge. The hollow frame stays fixed.
 private static void door(com.google.gson.JsonArray bones) {
  for (com.google.gson.JsonElement element:bones) {
   com.google.gson.JsonObject bone=element.getAsJsonObject();
   if (!"cage_door".equals(bone.get("name").getAsString())) {
    bone.remove("cubes");
    continue;
   }
   com.google.gson.JsonArray cubes=bone.getAsJsonArray("cubes");
   com.google.gson.JsonObject panel=cubes.get(0).getAsJsonObject();
   com.google.gson.JsonArray size=panel.getAsJsonArray("size");
   com.google.gson.JsonArray thick=new com.google.gson.JsonArray();
   thick.add(size.get(0));
   thick.add(size.get(1));
   thick.add(new com.google.gson.JsonPrimitive(1));
   panel.add("size",thick);
   com.google.gson.JsonArray moving=new com.google.gson.JsonArray();
   moving.add(panel);
   bone.add("cubes",moving);
  }
 }

 @Override public AnimatedModelHitboxes motion(ModelTileBase tile) {
  return tile.cageOpen ? super.motion(tile) : closing;
 }
 @Override public float animationTime(ModelTileBase tile,float partial) {
  int duration=motion(tile).ticks();
  if (tile.cageChangedAt<0 || tile.getWorldObj()==null) return duration;
  return Math.max(0,Math.min(duration,tile.getWorldObj().getTotalWorldTime()-tile.cageChangedAt+partial));
 }

 public static float[][] closedShape() {
  float t=1/32F;
  return new float[][]{{0,0,0,1,t,1},{0,2-t,0,1,2,1},
   {0,t,0,t,2-t,1},{1-t,t,0,1,2-t,1},{0,t,0,1,2-t,t},{0,t,1-t,1,2-t,1}};
 }
 @Override protected float[] rotateBounds(float[] box,int facing) {
  float[] rotated=super.rotateBounds(box,facing);
  // A flush support plane catches falling entities without creating a step.
  // A raised floor below this roof prevents vanilla's automatic step movement.
  if(box[1]==0&&box[4]<=1/32F&&box[0]==0&&box[2]==0&&box[3]==1&&box[5]==1)
   rotated[4]=0;
  return rotated;
 }
 public boolean isOpen(World world,int x,int y,int z) {
  net.minecraft.tileentity.TileEntity tile=world.getTileEntity(x,y,z);
  return tile instanceof ModelTileBase&&((ModelTileBase)tile).cageOpen;
 }
 public float[][] boxesForCell(int dy,int facing) {
  return getMultipartBoxesForCell(0,dy,0,facing);
 }

 @Override protected float collisionTop(float[] b) {
  return b[1]==0 && b[4]<=1/32F && b[0]==0 && b[2]==0 && b[3]==1 && b[5]==1 ? 0 : b[4];
 }

 private static boolean owned(World w,int x,int y,int z,int px,int py,int pz) {
  if (w.getBlock(px,py,pz)!=MboBlocks.modelCollisionPart) return false;
  TileEntity raw=w.getTileEntity(px,py,pz);
  if (!(raw instanceof TileEntityModelCollision)) return false;
  TileEntityModelCollision part=(TileEntityModelCollision)raw;
  return part.getOwnerX()==x && part.getOwnerY()==y && part.getOwnerZ()==z;
 }

 private boolean reserve(World w,int x,int y,int z,int facing) {
  int px=x+DX[facing],pz=z+DZ[facing];
  for (int py=y;py<=y+1;py++)
   if (!w.blockExists(px,py,pz) || (w.getBlock(px,py,pz)!=net.minecraft.init.Blocks.air && !owned(w,x,y,z,px,py,pz))) return false;
  for (int py=y;py<=y+1;py++) {
   if (owned(w,x,y,z,px,py,pz)) continue;
   if (!w.setBlock(px,py,pz,MboBlocks.modelCollisionPart,0,2)) {
    release(w,x,y,z,facing);
    return false;
   }
   TileEntityModelCollision part=(TileEntityModelCollision)w.getTileEntity(px,py,pz);
   part.configure(x,y,z,closing.pose(0,facing).boxes(DX[facing],py-y,DZ[facing]));
   w.markBlockForUpdate(px,py,pz);
  }
  return true;
 }

 private void release(World w,int x,int y,int z,int facing) {
  int px=x+DX[facing],pz=z+DZ[facing];
  for (int py=y;py<=y+1;py++) if (w.blockExists(px,py,pz) && owned(w,x,y,z,px,py,pz)) w.setBlockToAir(px,py,pz);
 }

 @Override public boolean keepsCollisionCell(World w,int x,int y,int z,int dx,int dy,int dz) {
  if (dx==0 && dz==0) return dy==1;
  int facing=w.getBlockMetadata(x,y,z)&3;
  TileEntity raw=w.getTileEntity(x,y,z);
  if (!(raw instanceof ModelTileBase) || dy<0 || dy>1 || dx!=DX[facing] || dz!=DZ[facing]) return false;
  ModelTileBase tile=(ModelTileBase)raw;
  return tile.cageOpen || animationTime(tile,0)<closing.ticks();
 }

 @Override public void breakBlock(World w,int x,int y,int z,Block block,int meta) {
  if (!w.isRemote) release(w,x,y,z,meta&3);
  super.breakBlock(w,x,y,z,block,meta);
 }

 @Override public void updateTick(World w,int x,int y,int z,java.util.Random random) {
  TileEntity raw=w.getTileEntity(x,y,z);
  if (w.isRemote || !(raw instanceof ModelTileBase)) return;
  ModelTileBase tile=(ModelTileBase)raw;
  if (tile.cageOpen) {
   // Restore the swing cells of an open cage saved before moving collision existed.
   reserve(w,x,y,z,w.getBlockMetadata(x,y,z)&3);
   return;
  }
  int remaining=closing.ticks()-(int)animationTime(tile,0);
  if (remaining>0) w.scheduleBlockUpdate(x,y,z,this,remaining);
  else release(w,x,y,z,w.getBlockMetadata(x,y,z)&3);
 }

 public boolean onBlockActivated(World world,int x,int y,int z,EntityPlayer player,int side,float hx,float hy,float hz) {
  int facing=world.getBlockMetadata(x,y,z)&3;
  boolean leaf=owned(world,x,y,z,x+DX[facing],y,z+DZ[facing]) && (hx<0 || hx>1 || hz<0 || hz>1);
  if (!leaf && !canOperateDoor(facing,side,player.posX-x,player.posY-y,player.posZ-z)) return false;
  if (world.isRemote) return true;
  TileEntity raw=world.getTileEntity(x,y,z);
  if (!(raw instanceof ModelTileBase)) return false;
  ModelTileBase tile=(ModelTileBase)raw;
  if (tile.cageOpen && !canClose(world,x,y,z)) return true;
  toggle(world,x,y,z,tile);
  return true;
 }

 public void toggle(World w,int x,int y,int z,ModelTileBase tile) {
  if (!tile.cageOpen && !reserve(w,x,y,z,w.getBlockMetadata(x,y,z)&3)) return;
  int elapsed=(int)animationTime(tile,0);
  int duration=motion(tile).ticks();
  tile.cageOpen=!tile.cageOpen;
  int progress=Math.round((1-elapsed/(float)duration)*motion(tile).ticks());
  tile.cageChangedAt=w.getTotalWorldTime()-progress;
  tile.markDirty();
  w.markBlockForUpdate(x,y,z);
  if (!tile.cageOpen) w.scheduleBlockUpdate(x,y,z,this,Math.max(1,closing.ticks()-progress));
  w.playSoundEffect(x+.5,y+1,z+.5,tile.cageOpen?"mbo:copper.door.open":"mbo:copper.door.close",.7F,1);
 }

 public boolean canClose(World world,int x,int y,int z) {
  float[] b=rotateBounds(new float[]{0,1/32F,31/32F,1,2-1/32F,1},world.getBlockMetadata(x,y,z)&3);
  return world.getEntitiesWithinAABB(EntityLivingBase.class,AxisAlignedBB.getBoundingBox(x+b[0],y+b[1],z+b[2],x+b[3],y+b[4],z+b[5])).isEmpty();
 }
 public static boolean canOperateDoor(int facing,int side,double px,double py,double pz) {
  if(px>0&&px<1&&pz>0&&pz<1&&py>=0&&py<2)return true;
  // The closed door is on local +Z; require its exterior face from outside.
  switch(facing&3) {
   case 1:return side==4&&px<=0;
   case 2:return side==2&&pz<=0;
   case 3:return side==5&&px>=1;
   default:return side==3&&pz>=1;
  }
 }
}
