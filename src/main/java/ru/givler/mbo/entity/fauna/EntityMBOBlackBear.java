package ru.givler.mbo.entity.fauna;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.world.World;

public final class EntityMBOBlackBear extends EntityMBOPolarBear {
  public EntityMBOBlackBear(World world){ super(world); }
  @Override protected String habitat(){return "black_bear";}
  @Override protected EntityMBOPolarBear cub(){return new EntityMBOBlackBear(worldObj);}
  @Override protected void applyEntityAttributes(){
    super.applyEntityAttributes();
    getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(24);
    getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.30);
  }
  @Override protected void dropFewItems(boolean hit,int looting){}
}
