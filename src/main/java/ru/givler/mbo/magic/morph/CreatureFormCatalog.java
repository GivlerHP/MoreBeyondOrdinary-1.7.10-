package ru.givler.mbo.magic.morph;

import cpw.mods.fml.common.registry.EntityRegistry;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ObjIntConsumer;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.world.World;
import ru.givler.mbo.entity.fauna.EntityMBOAxolotl;
import ru.givler.mbo.entity.fauna.EntityMBOFox;
import ru.givler.mbo.entity.fauna.EntityMBOFrog;
import ru.givler.mbo.entity.fauna.EntityMBOSalmon;
import ru.givler.mbo.entity.fauna.EntityMBOTropicalFish;
import ru.givler.mbo.entity.fauna.EntityRabbit;

public final class CreatureFormCatalog {
  private CreatureFormCatalog() {}

  private static final class Registered {
    static final Map<String, Form> FORMS = build();
  }

  public static Map<String, Form> forms() {
    return Registered.FORMS;
  }

  public static EntityLivingBase create(String id, World world) {
    Form form = forms().get(id);
    if (form == null) return null;
    EntityLivingBase entity = (EntityLivingBase) EntityList.createEntityByName(form.baseId, world);
    if (entity != null && form.appearance != null) form.appearance.accept(entity, form.value);
    return entity;
  }

  private static Map<String, Form> build() {
    Map<String, Form> forms = new LinkedHashMap<>();
    CreatureForms.creatures().forEach((id, type) -> {
      EntityRegistry.EntityRegistration registration = EntityRegistry.instance().lookupModSpawn(type, false);
      String shortName = registration == null ? id : registration.getEntityName();
      int count = forms.size();
      variants(forms, id, shortName, type);
      if (forms.size() == count) forms.put(id, new Form(id, shortName, null, null, 0, null));
    });
    return Collections.unmodifiableMap(forms);
  }

  private static void variants(Map<String, Form> forms, String id, String shortName,
                               Class<? extends EntityLivingBase> type) {
    if (type == EntityMBOFox.class) {
      series(forms, id, shortName, "fox", EntityMBOFox.class,
          (fox, value) -> fox.setSnowy(value == 1), "red", "snow");
    } else if (type == EntityRabbit.class) {
      series(forms, id, shortName, "rabbit", EntityRabbit.class, EntityRabbit::setRabbitType,
          "brown", "white", "black", "spotted", "gold", "salt");
    } else if (type == EntityMBOAxolotl.class) {
      series(forms, id, shortName, "axolotl", EntityMBOAxolotl.class, EntityMBOAxolotl::variant,
          EntityMBOAxolotl.VARIANTS);
    } else if (type == EntityMBOFrog.class) {
      series(forms, id, shortName, "frog", EntityMBOFrog.class, EntityMBOFrog::setVariant,
          "temperate", "warm", "cold");
    } else if (type == EntityMBOSalmon.class) {
      series(forms, id, shortName, "salmon", EntityMBOSalmon.class, EntityMBOSalmon::setVariant,
          "small", "medium", "large");
    } else if (type == EntityMBOTropicalFish.class) {
      for (int i = 0; i < EntityMBOTropicalFish.commonVariantCount(); i++) {
        add(forms, id, shortName, "tropical_" + (i + 1), "mbo.creatureForm.variant.tropical",
            Integer.toString(i + 1), i,
            (entity, value) -> ((EntityMBOTropicalFish) entity).setVariant(EntityMBOTropicalFish.commonVariant(value)));
      }
    } else if (type == EntitySkeleton.class) {
      series(forms, id, shortName, "skeleton", EntitySkeleton.class, EntitySkeleton::setSkeletonType,
          "normal", "wither");
    } else if (type == EntityZombie.class) {
      String[] names = {"normal", "villager", "baby", "baby_villager"};
      for (int value = 0; value < names.length; value++) {
        String name = names[value];
        add(forms, id, shortName, name, "mbo.creatureForm.variant.zombie." + name, null, value, (entity, flags) -> {
          EntityZombie zombie = (EntityZombie) entity;
          zombie.setVillager((flags & 1) != 0);
          zombie.setChild((flags & 2) != 0);
        });
      }
    } else if (type == EntityOcelot.class) {
      series(forms, id, shortName, "ocelot", EntityOcelot.class, EntityOcelot::setTameSkin,
          "wild", "black", "red", "siamese");
    } else if (type == EntitySheep.class) {
      series(forms, id, shortName, "sheep", EntitySheep.class, EntitySheep::setFleeceColor,
          "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
          "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
    } else if (type == EntityHorse.class) {
      series(forms, id, shortName, "horse", EntityHorse.class, EntityHorse::setHorseType,
          "horse", "donkey", "mule", "zombie", "skeleton");
      series(forms, id, shortName, "horse", EntityHorse.class, EntityHorse::setHorseVariant,
          "white", "creamy", "chestnut", "brown", "black", "gray", "dark_brown");
    } else if (type == EntityVillager.class) {
      series(forms, id, shortName, "villager", EntityVillager.class, EntityVillager::setProfession,
          "farmer", "librarian", "priest", "smith", "butcher");
    } else if ("minefantasy.mf2.entity.mob.EntityDragon".equals(type.getName())) {
      MineFantasy.addDragons(forms, id, shortName);
    } else if ("thaumcraft.common.entities.monster.EntityPech".equals(type.getName())) {
      Thaumcraft.addPech(forms, id, shortName);
    } else if ("thaumcraft.common.entities.monster.EntityWisp".equals(type.getName())) {
      Thaumcraft.addWisps(forms, id, shortName);
    }
  }

  private static <T extends EntityLivingBase> void series(Map<String, Form> forms, String id,
      String shortName, String group, Class<T> type, ObjIntConsumer<T> appearance, String... names) {
    for (int i = 0; i < names.length; i++) {
      add(forms, id, shortName, names[i], "mbo.creatureForm.variant." + group + "." + names[i],
          null, i, (entity, value) -> appearance.accept(type.cast(entity), value));
    }
  }

  private static void add(Map<String, Form> forms, String id, String shortName, String suffix,
                          String translation, String argument, int value, ObjIntConsumer<EntityLivingBase> appearance) {
    forms.put(id + "#" + suffix, new Form(id, shortName, translation, argument, value, appearance));
  }

  private static final class MineFantasy {
    static void addDragons(Map<String, Form> forms, String id, String shortName) {
      for (int tier = 0; tier <= 4; tier++) {
        int breeds = tier == 4 ? 1 : 4;
        for (int breed = 0; breed < breeds; breed++) {
          minefantasy.mf2.entity.mob.DragonBreed dragon = minefantasy.mf2.entity.mob.DragonBreed.getBreed(tier, breed);
          add(forms, id, shortName, dragon.breedName + "_" + tier,
              tier == 1 ? "mbo.creatureForm.variant.dragon.normal" : "entity." + dragon.name + ".name",
              "entity.dragonbreed." + dragon.breedName + ".name", tier * 4 + breed, (entity, value) -> {
                minefantasy.mf2.entity.mob.EntityDragon model = (minefantasy.mf2.entity.mob.EntityDragon) entity;
                model.setTier(value / 4);
                model.setBreed(value % 4);
                model.setTerrestrial(true);
              });
        }
      }
    }
  }

  private static final class Thaumcraft {
    static void addWisps(Map<String, Form> forms, String id, String shortName) {
      for (String aspect : thaumcraft.api.aspects.Aspect.aspects.keySet()) {
        add(forms, id, shortName, aspect, "mbo.creatureForm.variant.wisp", "tc.aspect." + aspect, 0,
            (entity, value) -> ((thaumcraft.common.entities.monster.EntityWisp) entity).setType(aspect));
      }
    }

    static void addPech(Map<String, Form> forms, String id, String shortName) {
      String[] names = {"forager", "mage", "stalker"};
      for (int i = 0; i < names.length; i++) {
        String key = "entity.Thaumcraft.Pech" + (i == 0 ? "" : "." + i) + ".name";
        add(forms, id, shortName, names[i], key, null, i,
            (entity, value) -> ((thaumcraft.common.entities.monster.EntityPech) entity).setPechType(value));
      }
    }
  }

  public static final class Form {
    public final String baseId;
    public final String shortName;
    public final String translation;
    public final String argument;
    private final int value;
    private final ObjIntConsumer<EntityLivingBase> appearance;

    private Form(String baseId, String shortName, String translation, String argument,
                 int value, ObjIntConsumer<EntityLivingBase> appearance) {
      this.baseId = baseId;
      this.shortName = shortName;
      this.translation = translation;
      this.argument = argument;
      this.value = value;
      this.appearance = appearance;
    }
  }
}
