package ru.givler.mbo.client.render.fauna;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.*;
import net.minecraft.util.ResourceLocation;
import ru.givler.mbo.client.model.fauna.BreedModel;
import ru.givler.mbo.entity.fauna.*;
import ru.givler.mbo.api.content.MboItems;

public final class BreedRenderers {
  private BreedRenderers(){}
  public static ResourceLocation skin(String id){
    return new ResourceLocation("mbo","textures/entity/breeds/"+id+".png");
  }
  private static String baby(EntityAnimal animal){return animal.isChild()?"_baby":"";}
  private static ResourceLocation farm(String name,EntityAnimal animal){
    int k=Breeds.get(animal);
    String suffix="";
    // The base chick skin uses vanilla UVs. All three baked chicks use the CEM atlas.
    if(animal.isChild() && name.equals("chicken"))suffix="100";
    else if(k==0){
      int v=Breeds.coat(animal,name.equals("cow")?4:3);
      suffix=Integer.toString(name.equals("pig")?new int[]{100,101,110}[v]:100+10*v);
    }else if(k==2&&!name.equals("chicken")){
      suffix=Integer.toString(100+Breeds.coat(animal,name.equals("pig")?3:2));
    }else if(k==1&&name.equals("chicken")&&!animal.isChild()&&Breeds.coat(animal,3)==0)suffix="101";
    return skin(name+"_"+Breeds.CLIMATE[k]+baby(animal)+suffix);
  }
  public static void register(){
    RenderingRegistry.registerEntityRenderingHandler(EntityPig.class,new RenderPig(new BreedModel("pig"),BreedModel.saddle(),.7F){
      @Override protected ResourceLocation getEntityTexture(EntityPig pig){return farm("pig",pig);}
    });
    RenderingRegistry.registerEntityRenderingHandler(EntityCow.class,new RenderCow(new BreedModel("cow"),.7F){
      @Override protected ResourceLocation getEntityTexture(EntityCow cow){return farm("cow",cow);}
    });
    RenderingRegistry.registerEntityRenderingHandler(EntityChicken.class,new RenderChicken(new BreedModel("chicken"),.3F){
      @Override protected ResourceLocation getEntityTexture(EntityChicken hen){return farm("chicken",hen);}
    });
    RenderingRegistry.registerEntityRenderingHandler(EntitySheep.class,new RenderSheep(new BreedModel("sheep"),new BreedModel("fleece"),.7F){
      @Override protected ResourceLocation getEntityTexture(EntitySheep sheep){
        int n=Breeds.coat(sheep,18);
        return skin("sheep"+baby(sheep)+(n<3?2:n<8?3:4));
      }
      @Override protected int shouldRenderPass(EntitySheep sheep,int pass,float tick){
        int result=super.shouldRenderPass(sheep,pass,tick);
        if(result>0)bindTexture(skin("sheep_wool"+baby(sheep)));
        return result;
      }
    });
    RenderingRegistry.registerEntityRenderingHandler(EntityWolf.class,new RenderWolf(new ModelWolf(),new ModelWolf(),.5F){
      @Override protected ResourceLocation getEntityTexture(EntityWolf wolf){
        int id=Breeds.get(wolf);
        return skin("wolf"+(id==0?"":"_"+Breeds.WOLVES[id])+(wolf.isTamed()?"_tame":wolf.isAngry()?"_angry":""));
      }
      @Override protected int shouldRenderPass(EntityWolf wolf,int pass,float tick){
        int result=super.shouldRenderPass(wolf,pass,tick);
        if(result>0)bindTexture(pass==0?getEntityTexture(wolf):skin("wolf_collar"));
        return result;
      }
    });
    RenderingRegistry.registerEntityRenderingHandler(EntityOcelot.class,new RenderOcelot(new ModelOcelot(),.4F){
      @Override protected ResourceLocation getEntityTexture(EntityOcelot cat){
        return skin(cat.isTamed()?"cat_"+Breeds.CATS[Breeds.get(cat)]:"ocelot");
      }
    });
    RenderingRegistry.registerEntityRenderingHandler(EntityMBODuck.class,new RenderLiving(new BreedModel("duck"),.32F){
      @Override protected ResourceLocation getEntityTexture(Entity entity){return skin("duck"+baby((EntityAnimal)entity));}
    });
    RenderingRegistry.registerEntityRenderingHandler(EntityDuckEgg.class,new RenderSnowball(MboItems.duckEgg));
    RenderingRegistry.registerEntityRenderingHandler(EntityMBOBrownBear.class,new RenderMBOPolarBear());
    RenderingRegistry.registerEntityRenderingHandler(EntityMBOBlackBear.class,new RenderMBOPolarBear());
  }
}
