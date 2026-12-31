package ru.givler.mbo.entity.fauna;

import cpw.mods.fml.common.registry.EntityRegistry;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.*;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import ru.givler.mbo.api.content.MboItems;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.EntityInteractEvent;
import cpw.mods.fml.common.eventhandler.*;
import ru.givler.mbo.config.MobBiomeConfig;
import java.util.*;

/** Permanent server-side lineage, mirrored in the spawn packet. Colours stay independent. */
public final class Breeds {
  public static final String KEY="MBOBreed";
  private static final String MILK="MBOMilkReady";
  public static final String[] CLIMATE={"temperate","cold","warm"};
  public static final String[] WOLVES={"pale","ashen","black","chestnut","rusty","snowy","spotted","striped","woods"};
  public static final String[] CATS={"black","red","siamese","tabby","british_shorthair","calico","persian","ragdoll","white","jellie","all_black"};
  private static final int SLOT=28;
  private static final Map<String,Integer> farm=new HashMap<>(), wolves=new HashMap<>();

  private static final Set<String> snowGoats = new HashSet<>();

  public static void habitats(){
    farm.clear();wolves.clear();
    snowGoats.clear();
    for(String name:MobBiomeConfig.surface("goat_cold")) snowGoats.add(normal(name));
    for(int i=1;i<3;i++) for(String name:MobBiomeConfig.surface("farm_"+CLIMATE[i])) farm.put(normal(name),i);
    for(int i=0;i<WOLVES.length;i++) for(String name:MobBiomeConfig.surface("wolf_"+WOLVES[i])) wolves.put(normal(name),i);
    for(BiomeGenBase b:BiomeGenBase.getBiomeGenArray()){
      if(b==null)continue;
      if(wolves.containsKey(normal(b.biomeName))) addIfMissing(b,EntityWolf.class,3,2,4);
      if(farm.containsKey(normal(b.biomeName)) && b.topBlock==net.minecraft.init.Blocks.grass){
        addIfMissing(b,EntityPig.class,5,2,3);
        addIfMissing(b,EntityCow.class,4,2,3);
        addIfMissing(b,EntitySheep.class,6,2,4);
        addIfMissing(b,EntityChicken.class,5,2,4);
      }
    }
  }
  private static void addIfMissing(BiomeGenBase b,Class<? extends EntityLiving> type,int weight,int min,int max){
    for(Object o:b.getSpawnableList(EnumCreatureType.creature))
      if(((BiomeGenBase.SpawnListEntry)o).entityClass==type)return;
    EntityRegistry.addSpawn(type,weight,min,max,EnumCreatureType.creature,b);
  }
  private static String normal(String s){return s.trim().toLowerCase(Locale.ROOT);}
  public static int nativeBreed(String family,BiomeGenBase b){
    if(family.equals("wolf"))return wolf(b);
    if(family.equals("goat"))return snowGoats.contains(normal(b.biomeName))?1:0;
    return climate(b);
  }
  public static int climate(BiomeGenBase b){return farm.getOrDefault(normal(b.biomeName),0);}
  public static int wolf(BiomeGenBase b){return wolves.getOrDefault(normal(b.biomeName),0);}
  public static boolean livestock(Entity x){
    Class<?> t=x.getClass();
    return t==EntityCow.class||t==EntityPig.class||t==EntityChicken.class||t==EntitySheep.class;
  }
  private static boolean tracked(Entity x){
    return livestock(x)||x.getClass()==EntityWolf.class||x.getClass()==EntityOcelot.class||x instanceof EntityMBOGoat;
  }
  @SubscribeEvent public void watch(EntityEvent.EntityConstructing event){
    if(tracked(event.entity))event.entity.getDataWatcher().addObject(SLOT,(short)0);
  }
  public static int get(Entity x){
    if(x instanceof EntityRabbit){
      int t=((EntityRabbit)x).getRabbitType();
      return t==1||t==3?1:t==4?2:0;
    }
    return tracked(x)?x.getDataWatcher().getWatchableObjectShort(SLOT)&15:0;
  }
  public static void set(Entity x,int n){
    if(x instanceof EntityRabbit){
      ((EntityRabbit)x).setRabbitType(n==1?1:n==2?4:0);
      return;
    }
    if(!tracked(x))return;
    int max=x instanceof EntityWolf?WOLVES.length:x instanceof EntityOcelot?CATS.length:3;
    if(n<0||n>=max)n=0;
    x.getEntityData().setByte(KEY,(byte)n);
    // Spawn packets in 1.7.10 do not carry the server UUID. Sync a stable
    // coat seed alongside the breed so observers agree after chunk reloads.
    int seed=Math.floorMod(x.getUniqueID().hashCode(), 396);
    x.getDataWatcher().updateObject(SLOT,(short)((seed<<4)|n));
  }
  // The journal uses representative coats on its private preview entities.
  public static void setPortrait(Entity x,int breed){
    set(x,breed);
    if(!tracked(x))return;
    int coat=x instanceof EntityCow && breed==0?3:x instanceof EntitySheep?new int[]{0,4,10}[get(x)]:0;
    x.getDataWatcher().updateObject(SLOT,(short)((coat<<4)|get(x)));
  }
  public static int coat(Entity x,int count){return tracked(x)?(x.getDataWatcher().getWatchableObjectShort(SLOT)>>>4)%count:0;}
  @SubscribeEvent public void join(EntityJoinWorldEvent event){
    Entity x=event.entity;
    if(event.world.isRemote||!tracked(x))return;
    if(x.getEntityData().hasKey(KEY)){set(x,x.getEntityData().getByte(KEY));return;}
    if(x instanceof EntityOcelot){
      int skin=((EntityOcelot)x).getTameSkin();
      set(x,skin>0?skin-1:Math.floorMod(x.getUniqueID().hashCode(),CATS.length));return;
    }
    BiomeGenBase b=event.world.getBiomeGenForCoords(MathHelper.floor_double(x.posX),MathHelper.floor_double(x.posZ));
    set(x,nativeBreed(x instanceof EntityWolf?"wolf":x instanceof EntityMBOGoat?"goat":"farm",b));
  }
  // Called at vanilla createChild returns, before the newborn joins the world.
  public static void inherit(Object child,Object first,Object second){
    if(!(child instanceof EntityAnimal)||!(first instanceof EntityAnimal)||!(second instanceof EntityAnimal))return;
    EntityAnimal a=(EntityAnimal)first,b=(EntityAnimal)second,c=(EntityAnimal)child;
    if(!tracked(c)||a.getClass()!=c.getClass()||b.getClass()!=c.getClass()||a.worldObj.isRemote)return;
    set(c,get(a.getRNG().nextBoolean()?a:b));
  }
  public static void shear(Object items,Object owner){
    if(owner.getClass()!=EntitySheep.class)return;
    List<ItemStack> wool=(List<ItemStack>)items;
    if(wool.isEmpty())return;
    int breed=get((Entity)owner);
    if(breed==1)wool.add(wool.get(0).copy());
    if(breed==2 && wool.size()>2)wool.remove(2);
  }
  public static void naturalWool(Object obj){
    if(obj.getClass()!=EntitySheep.class)return;
    EntitySheep s=(EntitySheep)obj;
    if(s.worldObj.isRemote||s.getFleeceColor()==6)return;
    int k=climate(s.worldObj.getBiomeGenForCoords(MathHelper.floor_double(s.posX),MathHelper.floor_double(s.posZ)));
    int r=s.getRNG().nextInt(100);
    int[] ends=k==1?new int[]{65,85,95,100}:k==2?new int[]{40,45,50,65}:new int[]{75,85,90,95};
    s.setFleeceColor(r<ends[0]?0:r<ends[1]?8:r<ends[2]?7:r<ends[3]?15:12);
  }
  private static void drop(LivingDropsEvent event,Item item,int count){
    EntityLivingBase e=event.entityLiving;
    EntityItem stack=new EntityItem(e.worldObj,e.posX,e.posY,e.posZ,new ItemStack(item,count));
    stack.delayBeforeCanPickup=10;
    event.drops.add(stack);
  }

  // Respect MF2's hunting veto and never pay a breed bonus for a juvenile.
  @SubscribeEvent(priority=EventPriority.LOWEST)
  public void produce(LivingDropsEvent event){
    EntityLivingBase animal=event.entityLiving;
    if(animal.worldObj.isRemote||animal.isChild()||!livestock(animal))return;
    boolean cooked=animal.isBurning();
    int k=get(animal);
    if(animal instanceof EntitySheep){
      Item meat=cooked?MboItems.muttonCooked:MboItems.muttonRaw;
      drop(event,meat,1+animal.getRNG().nextInt(2)+(k==2?1:0));
    }else if(k==2){
      if(animal instanceof EntityChicken)drop(event,cooked?Items.cooked_chicken:Items.chicken,1);
      if(animal instanceof EntityCow)drop(event,cooked?Items.cooked_beef:Items.beef,1+animal.getRNG().nextInt(2));
      if(animal instanceof EntityPig)drop(event,cooked?Items.cooked_porkchop:Items.porkchop,1+animal.getRNG().nextInt(2));
    }else if(k==1 && animal instanceof EntityChicken)drop(event,Items.feather,1+animal.getRNG().nextInt(2));
  }

  @SubscribeEvent public void update(LivingEvent.LivingUpdateEvent event){
    EntityLivingBase x=event.entityLiving;
    if(x.worldObj.isRemote||!livestock(x)||get(x)!=0)return;
    EntityAnimal animal=(EntityAnimal)x;
    if(animal instanceof EntityChicken){
      EntityChicken hen=(EntityChicken)x;
      if(!hen.isChild()&&!Poultry.paused(hen)&&hen.timeUntilNextEgg>2&&hen.ticksExisted%3==0)hen.timeUntilNextEgg--;
    }else if((animal instanceof EntitySheep||animal instanceof EntityPig)&&animal.getGrowingAge()>1&&animal.ticksExisted%3==0)
      animal.setGrowingAge(animal.getGrowingAge()-1);
  }
  @SubscribeEvent(priority=EventPriority.LOWEST)
  public void milk(EntityInteractEvent event){
    Entity x=event.target;
    if(x.getClass()!=EntityCow.class && !(x instanceof EntityMBOGoat))return;
    EntityPlayer p=event.entityPlayer;
    ItemStack stack=p.getHeldItem();
    if(stack==null||stack.getItem()!=Items.bucket)return;
    event.setCanceled(true);
    if(x.worldObj.isRemote||((EntityAnimal)x).isChild())return;
    long now=x.worldObj.getTotalWorldTime();
    if(x.getEntityData().getLong(MILK)>now)return;
    if(!p.capabilities.isCreativeMode){
      ItemStack milk=new ItemStack(Items.milk_bucket);
      if(--stack.stackSize==0)p.inventory.setInventorySlotContents(p.inventory.currentItem,milk);
      else if(!p.inventory.addItemStackToInventory(milk))p.dropPlayerItemWithRandomChoice(milk,false);
      x.getEntityData().setLong(MILK,now+(x instanceof EntityCow&&get(x)==0?6000:12000));
    }
    if(x instanceof EntityMBOGoat)x.playSound("mbo:entity.goat.milk",1,1);
  }
}
