package ru.givler.mbo.entity.fauna;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

public final class EntityDuckEgg extends EntityThrowable {
  public EntityDuckEgg(World world){super(world);}
  public EntityDuckEgg(World world,EntityLivingBase owner){super(world,owner);}
  public EntityDuckEgg(World world,EntityLivingBase owner,ItemStack egg){
    this(world,owner);
    if(egg.hasTagCompound() && egg.getTagCompound().hasKey(Breeds.KEY))
      getEntityData().setByte(Breeds.KEY,egg.getTagCompound().getByte(Breeds.KEY));
    if(egg.hasTagCompound() && egg.getTagCompound().getBoolean(EntityMBODuck.DOMESTIC))
      getEntityData().setBoolean(EntityMBODuck.DOMESTIC,true);
  }
  @Override protected void onImpact(MovingObjectPosition hit){
    if(worldObj.isRemote)return;
    if(rand.nextInt(8)==0){
      EntityMBODuck baby=new EntityMBODuck(worldObj);
      baby.getEntityData().setByte(Breeds.KEY,getEntityData().getByte(Breeds.KEY));
      baby.inheritTrust(getEntityData().getBoolean(EntityMBODuck.DOMESTIC));
      baby.setGrowingAge(-24000);
      baby.setLocationAndAngles(posX,posY,posZ,rotationYaw,0);
      worldObj.spawnEntityInWorld(baby);
    }
    setDead();
  }
}
