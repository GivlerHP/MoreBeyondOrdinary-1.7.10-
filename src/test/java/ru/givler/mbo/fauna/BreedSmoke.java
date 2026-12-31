package ru.givler.mbo.fauna;

import java.io.InputStream;
import java.util.*;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Item;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.*;
import ru.givler.mbo.core.FaunaBreedTransformer;
import ru.givler.mbo.entity.fauna.Breeds;

final class BreedSmoke {
  static void run() throws Exception {
    Breeds.habitats();
    if (Breeds.nativeBreed("goat", net.minecraft.world.biome.BiomeGenBase.iceMountains)!=1 ||
        Breeds.nativeBreed("goat", net.minecraft.world.biome.BiomeGenBase.extremeHills)!=0)
      throw new AssertionError("goat climate");
    FaunaBreedTransformer transformer = new FaunaBreedTransformer();
    for (String part : new String[]{"item.ItemEgg", "dispenser.BehaviorProjectileDispense",
            "entity.projectile.EntityEgg"}) {
      String name = "net.minecraft." + part;
      try (InputStream in = BreedSmoke.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
        byte[] original = com.google.common.io.ByteStreams.toByteArray(in);
        byte[] patched = transformer.transform(name, name, original);
        if (patched == original || transformer.transform(name, name, patched) != patched)
          throw new AssertionError("Expected one egg lineage hook in " + name);
      }
    }
    for (String family : new String[]{"Sheep","Chicken","Cow","Pig","Wolf","Ocelot"}) {
      String name = "net.minecraft.entity.passive.Entity" + family;
      byte[] bytes;
      try (InputStream in = BreedSmoke.class.getResourceAsStream("/" + name.replace('.', '/') + ".class")) {
        bytes = transformer.transform(name, name, com.google.common.io.ByteStreams.toByteArray(in));
      }
      if (transformer.transform(name, name, bytes) != bytes) throw new AssertionError(name);
      ClassNode node = new ClassNode();
      new ClassReader(bytes).accept(node, 0);
      Set<String> hooks = new HashSet<>();
      for (MethodNode method : node.methods)
        for (AbstractInsnNode inst : method.instructions.toArray())
          if (inst instanceof MethodInsnNode && ((MethodInsnNode) inst).owner.endsWith("/Breeds"))
            hooks.add(((MethodInsnNode) inst).name);
      if (!hooks.contains("inherit") || family.equals("Sheep") &&
          !(hooks.contains("shear") && hooks.contains("naturalWool"))) throw new AssertionError(name + hooks);
    }
    EntitySheep sheep = new EntitySheep(null);
    new Breeds().watch(new net.minecraftforge.event.entity.EntityEvent.EntityConstructing(sheep));
    EntitySheep mate = new EntitySheep(null), child = new EntitySheep(null);
    new Breeds().watch(new net.minecraftforge.event.entity.EntityEvent.EntityConstructing(mate));
    new Breeds().watch(new net.minecraftforge.event.entity.EntityEvent.EntityConstructing(child));
    java.lang.reflect.Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
    field.setAccessible(true);
    sheep.worldObj = (net.minecraft.world.World) ((sun.misc.Unsafe)field.get(null))
        .allocateInstance(net.minecraft.world.WorldServer.class);
    for (int breed=0; breed<3; breed++) {
      Breeds.set(sheep,breed);
      if (Breeds.coat(sheep,18)!=Math.floorMod(sheep.getUniqueID().hashCode(),18))
        throw new AssertionError("coat seed");
      Breeds.set(mate,breed);
      Breeds.inherit(child,sheep,mate);
      if (Breeds.get(child)!=breed) throw new AssertionError("inherit "+breed);
      List<ItemStack> wool = new ArrayList<>();
      for (int i=0; i<3; i++) wool.add(new ItemStack(new Item() {},1,13));
      Breeds.shear(wool,sheep);
      if (wool.size()!=new int[]{3,4,2}[breed] || wool.get(wool.size()-1).getItemDamage()!=13
          || sheep.getEntityData().getByte(Breeds.KEY)!=breed) throw new AssertionError("wool "+breed);
    }
    System.out.println("Breed hooks, wool colours and drops OK");
  }
}
