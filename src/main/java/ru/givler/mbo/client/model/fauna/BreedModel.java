package ru.givler.mbo.client.model.fauna;

import com.google.gson.Gson;
import java.io.*;
import java.util.*;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.*;
import net.minecraft.util.MathHelper;
import org.lwjgl.opengl.GL11;
import ru.givler.mbo.entity.fauna.*;
import ru.givler.mbo.client.model.TrapPoseModel;
import ru.givler.mbo.integration.minefantasy2.FaunaMineFantasy;

/** Baked Excalibur cuboids, grouped by joint. Positions are in sixteenths above the foot plane. */
public final class BreedModel extends ModelBase implements TrapPoseModel {
  public static ModelBase saddle(){return new FarmPose.Saddle();}
  private static final class Joint {
    String name;
    float[] pivot,vertices;
    transient ModelRenderer part;
  }
  private static final class Mesh extends ModelBox {
    final List<TexturedQuad> faces=new ArrayList<>();
    Mesh(ModelRenderer owner,Joint j){
      super(owner,0,0,0,0,0,1,1,1,0);
      float[] v=j.vertices;
      for(int i=0;i<v.length;i+=20){
        PositionTextureVertex[] points=new PositionTextureVertex[4];
        for(int k=0;k<4;k++){
          int offset=i+5*k;
          points[k]=new PositionTextureVertex(v[offset]-j.pivot[0],v[offset+1]-j.pivot[1],
              v[offset+2]-j.pivot[2],v[offset+3],v[offset+4]);
        }
        faces.add(new TexturedQuad(points));
      }
    }
    @Override public void render(Tessellator t,float scale){for(TexturedQuad face:faces)face.draw(t,scale);}
  }
  private final Joint[] adult,baby,coldAdult,warmAdult,coldBaby;
  private final ModelRenderer[] horns=new ModelRenderer[2];
  private final ModelSheep1 fleece;
  private float partial;
  public BreedModel(String name){
    boolean wool=name.equals("fleece");
    fleece=wool?new FarmPose.Wool():null;
    adult=wool?null:load(name);
    baby=load(wool?"sheep_baby_wool":name+"_baby");
    boolean pig=name.equals("pig"), cattle=name.equals("cow");
    coldAdult=cattle?load("cow_cold"):pig||name.equals("chicken")?variant(adult,name+"_cold"):adult;
    warmAdult=cattle||pig?variant(adult,name+"_warm"):adult;
    coldBaby=pig?variant(baby,"pig_baby_cold"):baby;
    if(name.equals("sheep")){
      for(int n=0;n<2;n++){
        ModelRenderer horn=horns[n]=new ModelRenderer(this,0,8);
        for(int side:new int[]{-1,1}){
          float x=side==1?3:-5;
          horn.addBox(x,-5,-4,2,2,4);
          horn.addBox(x,-4,-1,2,3,2);
          if(n==0)horn.addBox(x,-2,-3,2,2,3);
        }
      }
    }
  }
  // Only replace the joints that differ in the breed's Excalibur model.
  private Joint[] variant(Joint[] base,String name){
    Joint[] result=base.clone();
    for(Joint replacement:load(name)){
      int i=0;
      while(i<result.length && !result[i].name.equals(replacement.name)) i++;
      if(i==result.length) throw new IllegalArgumentException(name+": "+replacement.name);
      result[i]=replacement;
    }
    return result;
  }
  private Joint[] load(String name){
    try(InputStream in=BreedModel.class.getResourceAsStream("/assets/mbo/models/fauna/breeds/"+name+".json")){
      Joint[] joints=new Gson().fromJson(new InputStreamReader(in,"UTF-8"),Joint[].class);
      for(Joint j:joints){
        // Open the folded wing from its upper edge, keeping the resting mesh intact.
        if ((name.equals("duck") || name.equals("chicken")) && j.name.contains("wing")) j.pivot[1] -= 2;
        j.part=new ModelRenderer(this);
        j.part.cubeList.add(new Mesh(j.part,j));
        j.vertices=null;
      }
      return joints;
    }catch(IOException ex){throw new IllegalStateException(name,ex);}
  }
  @Override public void setLivingAnimations(EntityLivingBase mob,float phase,float amount,float tick){
    partial=tick;
    if(fleece!=null)fleece.setLivingAnimations(mob,phase,amount,tick);
  }
  @Override public void render(Entity entity,float phase,float amount,float age,float yaw,float pitch,float scale){
    boolean child=((EntityAnimal)entity).isChild();
    if(fleece!=null&&!child){
      fleece.isChild=false;
      fleece.render(entity,phase,amount,age,yaw,pitch,scale);
      return;
    }
    EntityAnimal animal = (EntityAnimal)entity;
    int paw = FaunaMineFantasy.trappedPaw(animal);
    float pull = paw==0 ? 0 : FaunaMineFantasy.struggle(animal,partial);
    float feed = animal instanceof EntityCow ? FarmPose.forage(animal,partial,amount,217,64)
        : animal instanceof EntityPig ? FarmPose.forage(animal,partial,amount,193,42)
        : animal instanceof EntityChicken ? FarmPose.forage(animal,partial,amount,103,29) : 0;
    float walk=MathHelper.cos(phase*.6662F)*1.4F*amount;
    EntityMBODuck duck = entity instanceof EntityMBODuck ? (EntityMBODuck)entity : null;
    boolean sitting = !child && (duck!=null || animal instanceof EntityChicken) && animal.isSneaking();
    if (sitting) feed=0;
    float spread = duck == null ? 0 : duck.extension(partial);
    if (spread > 0) {
      GL11.glPushMatrix();
      GL11.glTranslatef(0,17*scale,0);
      GL11.glRotatef(duck.bank(partial)*57.29578F,0,0,1);
      GL11.glRotatef(-duck.tilt(partial)*57.29578F,1,0,0);
      GL11.glTranslatef(0,-17*scale,0);
      yaw *= 1-spread;
      pitch *= 1-spread;
    }
    int climate=coldAdult==adult?0:Breeds.get(animal);
    Joint[] joints=child ? (climate==1?coldBaby:baby)
        : climate==1?coldAdult:climate==2?warmAdult:adult;
    for(Joint j:joints){
      ModelRenderer p=j.part;
      p.setRotationPoint(j.pivot[0],j.pivot[1],j.pivot[2]);
      String id=j.name;
      if (sitting) {
        if (id.contains("leg")) continue;
        p.rotationPointY += 3F + .15F*MathHelper.sin((animal.ticksExisted+partial)*.12F);
      }
      p.rotateAngleX=p.rotateAngleY=p.rotateAngleZ=0;
      if(id.equals("head")||id.equals("bill")||id.equals("chin")){
        p.rotateAngleY=yaw*.017453292F;
        p.rotateAngleX=pitch*.017453292F;
        FarmPose.head(p,animal,partial,phase,amount,feed);
        if(entity instanceof EntitySheep){
          EntitySheep sheep=(EntitySheep)entity;
          p.rotationPointY+=sheep.func_70894_j(partial)*(child?4:9);
          p.rotateAngleX=sheep.func_70890_k(partial);
          int breed=Breeds.get(entity);
          if(!child && breed>0 && breed<=2 && Breeds.coat(entity,2)==0){
            ModelRenderer h=horns[breed-1];
            h.setRotationPoint(p.rotationPointX,p.rotationPointY,p.rotationPointZ);
            h.rotateAngleX=p.rotateAngleX;h.rotateAngleY=p.rotateAngleY;h.render(scale);
          }
        }
        if(entity instanceof EntityMBODuck){
          p.rotationPointZ -= spread*1.5F;
          p.rotateAngleX += duck.tilt(partial)*.7F;
          int d=duck.dabbling();
          p.rotateAngleX+=Math.min(1,Math.min(d,28-d)/6F)*1.45F;
          p.rotationPointY+=Math.min(1,Math.min(d,28-d)/6F)*(child?2:4);
        }
      }else if(id.contains("leg")){
        boolean back=id.contains("hind")||id.equals("leg1")||id.equals("leg2");
        FarmPose.leg(p,back,walk,paw,pull);
        if (duck != null) p.rotateAngleX = p.rotateAngleX*(1-spread) + 1.25F*duck.tuck(partial);
      }else if(id.contains("wing")){
        float flap=entity instanceof EntityChicken?age:entity.onGround||entity.isInWater()?0:MathHelper.sin(age*1.6F);
        if (spread > 0) {
          GL11.glPushMatrix();
          GL11.glTranslatef(p.rotationPointX*scale,p.rotationPointY*scale,p.rotationPointZ*scale);
          GL11.glRotatef((p.rotationPointX<0?1:-1)*spread*(84F+51F*duck.wingBeat(partial)),0,0,1);
          GL11.glScalef(1,1+spread,1);
          p.setRotationPoint(0,0,0);
          p.render(scale);
          GL11.glPopMatrix();
          continue;
        }
        if (duck != null){
          int bath=duck.bathing();
          if (bath > 0) {
            float t = bath - partial;
            flap = (.7F + .55F * MathHelper.sin(t * 2.8F)) * Math.min(1F, Math.min(t, 22F-t)/3F);
          }
        }
        if (paw != 0) flap = pull*(1.2F+.55F*MathHelper.sin((animal.ticksExisted+partial)*1.6F));
        p.rotateAngleZ=(p.rotationPointX<0?1:-1)*flap;
      }else if(id.equals("body")){
        p.rotationPointY -= pull*.5F;
      }
      p.render(scale);
    }
    if (spread > 0) GL11.glPopMatrix();
  }
}
