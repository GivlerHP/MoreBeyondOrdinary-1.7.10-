package ru.givler.mbo.entity.fauna;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.world.World;

public final class EntityMBOBrownBear extends EntityMBOPolarBear {
  public EntityMBOBrownBear(World world){ super(world); }
  @Override protected String habitat(){return "brown_bear";}
  @Override protected EntityMBOPolarBear cub(){return new EntityMBOBrownBear(worldObj);}
  @Override protected void applyEntityAttributes(){
    super.applyEntityAttributes();
    getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(36);
    getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(.24);
  }
  @Override protected void dropFewItems(boolean hit,int looting){}
}
