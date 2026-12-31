package ru.givler.mbo.api.entity;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import ru.givler.mbo.config.MobSpawnConfig;
import ru.givler.mbo.entity.fauna.*;
import ru.givler.mbo.entity.magic.EntityMagicDecoy;
import ru.givler.mbo.entity.magic.EntitySpiritHorse;
import ru.givler.mbo.entity.monster.*;

/**
 * MBO mobs by stable species ids. The ids match the MBO spawn config keys and do not depend on
 * class names or EntityList names, which MBO may change. A variant sharing a class
 * (snow fox) has its own id: {@link #getSpecies} returns it, {@link #getEntityClass} returns the
 * base species class.
 *
 * <p>New species: a constant + a row in {@link #TYPES}; a variant also needs a branch in {@link #getSpecies}.
 */
public final class MboEntities {
    private MboEntities() {}

    public static final String DOLPHIN = "dolphin", NAUTILUS = "nautilus";
    public static final String DUCK="duck", BROWN_BEAR="brown_bear", BLACK_BEAR="black_bear";
    public static final String STONE_GOLEM = "stone_golem", RABBIT = "rabbit", COD = "cod", SALMON = "salmon",
            TROPICAL_FISH = "tropical_fish", PUFFERFISH = "pufferfish", POLAR_BEAR = "polar_bear",
            TURTLE = "turtle", FROG = "frog", TADPOLE = "tadpole", GOAT = "goat", PANDA = "panda",
            FOX = "fox", SNOW_FOX = "snow_fox", AXOLOTL = "axolotl", GLOW_SQUID = "glow_squid",
            GUARDIAN = "guardian", ELDER_GUARDIAN = "elder_guardian", CAMEL = "camel",
            CAMEL_HUSK = "camel_husk", ZOMBIE_HORSE = "zombie_horse", SKELETON_HORSE = "skeleton_horse",
            HUSK = "husk", PARCHED = "parched", STRAY = "stray", BOGGED = "bogged",
            SPIRIT_HORSE = "spirit_horse", MAGIC_DECOY = "magic_decoy";

    private static final Map<String, Class<? extends Entity>> TYPES = new LinkedHashMap<String, Class<? extends Entity>>();
    static {
        TYPES.put(STONE_GOLEM, EntityStoneGolem.class);
        TYPES.put(RABBIT, EntityRabbit.class);
        TYPES.put(COD, EntityMBOCod.class);
        TYPES.put(SALMON, EntityMBOSalmon.class);
        TYPES.put(TROPICAL_FISH, EntityMBOTropicalFish.class);
        TYPES.put(PUFFERFISH, EntityMBOPufferfish.class);
        TYPES.put(DUCK, ru.givler.mbo.entity.fauna.EntityMBODuck.class);
        TYPES.put(BROWN_BEAR, ru.givler.mbo.entity.fauna.EntityMBOBrownBear.class);
        TYPES.put(BLACK_BEAR, ru.givler.mbo.entity.fauna.EntityMBOBlackBear.class);
        TYPES.put(POLAR_BEAR, EntityMBOPolarBear.class);
        TYPES.put(TURTLE, EntityMBOTurtle.class);
        TYPES.put(FROG, EntityMBOFrog.class);
        TYPES.put(TADPOLE, EntityMBOTadpole.class);
        TYPES.put(GOAT, EntityMBOGoat.class);
        TYPES.put(PANDA, EntityMBOPanda.class);
        TYPES.put(FOX, EntityMBOFox.class);
        TYPES.put(SNOW_FOX, EntityMBOFox.class);
        TYPES.put(AXOLOTL, EntityMBOAxolotl.class);
        TYPES.put(DOLPHIN, EntityMBODolphin.class);
        TYPES.put(NAUTILUS, EntityMBONautilus.class);
        TYPES.put(GLOW_SQUID, EntityMBOGlowSquid.class);
        TYPES.put(GUARDIAN, EntityMBOGuardian.class);
        TYPES.put(ELDER_GUARDIAN, EntityMBOElderGuardian.class);
        TYPES.put(CAMEL, EntityMBOCamel.class);
        TYPES.put(CAMEL_HUSK, EntityMBOCamelHusk.class);
        TYPES.put(ZOMBIE_HORSE, EntityMBOZombieHorse.class);
        TYPES.put(SKELETON_HORSE, EntityMBOSkeletonHorse.class);
        TYPES.put(HUSK, EntityMBOHusk.class);
        TYPES.put(PARCHED, EntityMBOParched.class);
        TYPES.put(STRAY, EntityMBOStray.class);
        TYPES.put(BOGGED, EntityMBOBogged.class);
        TYPES.put(SPIRIT_HORSE, EntitySpiritHorse.class);
        TYPES.put(MAGIC_DECOY, EntityMagicDecoy.class);
    }

    /** All species ids (variants included) in declaration order. */
    public static Iterable<String> ids() {
        return Collections.unmodifiableSet(TYPES.keySet());
    }

    /** The species class, or null for an unknown id. */
    public static Class<? extends Entity> getEntityClass(String id) {
        return TYPES.get(id);
    }

    /** The EntityList name (for spawners, /summon, NBT "id"), or null. */
    public static String getEntityName(String id) {
        Class<? extends Entity> type = TYPES.get(id);
        return type == null ? null : (String) EntityList.classToStringMapping.get(type);
    }

    /** Creates an entity of the species (without spawning it into the world), or null. */
    public static Entity create(String id, World world) {
        String name = getEntityName(id);
        return name == null ? null : EntityList.createEntityByName(name, world);
    }

    /** The entity's species id with its variant, or null if it is not an MBO mob. Species subclasses are recognised. */
    public static String getSpecies(Entity entity) {
        if (entity == null) return null;
        if (entity instanceof EntityMBOFox) return ((EntityMBOFox) entity).snowy() ? SNOW_FOX : FOX;
        String best = null;
        Class<?> bestType = null;
        for (Map.Entry<String, Class<? extends Entity>> e : TYPES.entrySet()) {
            Class<?> type = e.getValue();
            if (type.isInstance(entity) && (bestType == null || bestType.isAssignableFrom(type))) {
                best = e.getKey();
                bestType = type;
            }
        }
        return best;
    }

    /** true if the entity is of this species (or a subclass); for FOX a snow fox matches too. */
    public static boolean is(Entity entity, String id) {
        Class<? extends Entity> type = TYPES.get(id);
        if (type == null || !type.isInstance(entity)) return false;
        if (POLAR_BEAR.equals(id)) return entity.getClass()==EntityMBOPolarBear.class;
        return !SNOW_FOX.equals(id) || ((EntityMBOFox) entity).snowy();
    }

    /** A rideable camel (regular or cadaver). */
    public static boolean isCamel(Entity entity) {
        return entity instanceof EntityMBOCamel;
    }

    /** The species spawn weight in a biome from the MBO config; 0 = does not spawn. */
    public static int getSpawnWeight(String id, BiomeGenBase biome) {
        return MobSpawnConfig.spawnWeight(id, biome);
    }

    /** Whether the MBO config allows the species to spawn at this spot (height, light, block below). */
    public static boolean allowsSpawnAt(String id, World world, int x, int y, int z) {
        return MobSpawnConfig.allowsPosition(id, world, x, y, z);
    }
}
