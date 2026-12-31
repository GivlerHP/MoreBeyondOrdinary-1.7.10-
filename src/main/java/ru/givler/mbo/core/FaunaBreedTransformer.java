package ru.givler.mbo.core;
import net.minecraft.launchwrapper.IClassTransformer;
import cpw.mods.fml.common.asm.transformers.deobf.FMLDeobfuscatingRemapper;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Forge 1.7.10 provides no event carrying both parents or the completed shearing list. */
public final class FaunaBreedTransformer implements IClassTransformer,Opcodes {
  private static final String HOOK="ru/givler/mbo/entity/fauna/Breeds";
  public byte[] transform(String name,String target,byte[] bytes){
    if(bytes==null||target==null)return bytes;
    if(target.equals("net.minecraft.item.ItemEgg"))return eggSpawn(bytes,1);
    if(target.equals("net.minecraft.dispenser.BehaviorProjectileDispense"))return eggSpawn(bytes,2);
    if(target.equals("net.minecraft.entity.projectile.EntityEgg"))return eggSpawn(bytes,0);
    if(!target.startsWith("net.minecraft.entity.passive.Entity"))return bytes;
    String kind=target.substring(target.lastIndexOf('.')+1);
    if(!kind.matches("Entity(Pig|Cow|Chicken|Sheep|Ocelot|Wolf)"))return bytes;
    ClassNode node=new ClassNode();new ClassReader(bytes).accept(node,0);
    boolean changed=false;
    for(MethodNode m:node.methods){
      if((m.access&(ACC_STATIC|ACC_BRIDGE|ACC_SYNTHETIC))!=0)continue;
      String desc=m.desc.contains("Lnet/minecraft/")?m.desc:FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(m.desc);
      boolean breed=desc.startsWith("(Lnet/minecraft/entity/EntityAgeable;)L");
      boolean shear=kind.equals("EntitySheep")&&m.name.equals("onSheared");
      boolean spawn=kind.equals("EntitySheep")&&desc.equals("(Lnet/minecraft/entity/IEntityLivingData;)Lnet/minecraft/entity/IEntityLivingData;");
      if(!breed&&!shear&&!spawn)continue;
      for(AbstractInsnNode ins:m.instructions.toArray())if(ins instanceof MethodInsnNode&&HOOK.equals(((MethodInsnNode)ins).owner))return bytes;
      for(AbstractInsnNode ins:m.instructions.toArray())if(ins.getOpcode()==ARETURN){
        InsnList code=new InsnList();
        if(!spawn)code.add(new InsnNode(DUP));
        code.add(new VarInsnNode(ALOAD,0));
        if(breed)code.add(new VarInsnNode(ALOAD,1));
        code.add(new MethodInsnNode(INVOKESTATIC,HOOK,breed?"inherit":shear?"shear":"naturalWool",
            breed?"(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V":shear?"(Ljava/lang/Object;Ljava/lang/Object;)V":"(Ljava/lang/Object;)V",false));
        m.instructions.insertBefore(ins,code);changed=true;
      }
    }
    if(!changed)return bytes;
    ClassWriter out=new ClassWriter(ClassWriter.COMPUTE_MAXS);node.accept(out);return out.toByteArray();
  }

  // Stack before spawnEntityInWorld is [world, entity]. Preserve both vanilla arguments.
  private static byte[] eggSpawn(byte[] bytes,int source){
    ClassNode node=new ClassNode();new ClassReader(bytes).accept(node,0);
    String hook="ru/givler/mbo/entity/fauna/Poultry";
    for(MethodNode m:node.methods){
      if((m.access & ACC_STATIC)!=0)continue;
      Type[] args=Type.getArgumentTypes(m.desc);
      if(source>args.length)continue;
      for(AbstractInsnNode ins:m.instructions.toArray()){
        if(!(ins instanceof MethodInsnNode))continue;
        MethodInsnNode call=(MethodInsnNode)ins;
        if(hook.equals(call.owner))return bytes;
        String desc=call.desc.contains("Lnet/minecraft/")?call.desc:FMLDeobfuscatingRemapper.INSTANCE.mapMethodDesc(call.desc);
        if(!desc.equals("(Lnet/minecraft/entity/Entity;)Z")||call.getOpcode()!=INVOKEVIRTUAL)continue;
        InsnList code=new InsnList();
        code.add(new InsnNode(DUP));
        code.add(new VarInsnNode(ALOAD,source));
        code.add(new MethodInsnNode(INVOKESTATIC,hook,"transfer","(Ljava/lang/Object;Ljava/lang/Object;)V",false));
        m.instructions.insertBefore(ins,code);
        ClassWriter out=new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(out);return out.toByteArray();
      }
    }
    return bytes;
  }
}
