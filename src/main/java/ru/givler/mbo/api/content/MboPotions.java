package ru.givler.mbo.api.content;

import net.minecraft.potion.Potion;

/**
 * Potion effects of MoreBeyondOrdinary, like vanilla's {@code Potion.moveSlowdown}: fields are
 * filled during MBO pre-init and are the single place to get MBO potions from, inside MBO and in
 * other mods. Null before MBO pre-init or without MBO. Potion ids are not fixed (MBO takes free
 * slots), so store effects by these references, never by numeric id.
 *
 * <p>Applying an MBO effect so other players see it: {@link ru.givler.mbo.api.player.Effects#apply}.
 */
public final class MboPotions {
    private MboPotions() {}

    /** +20% melee damage per level. */
    public static Potion meleeDamage;
    /** Heals 3% of damage dealt, +1.5% per level. */
    public static Potion vampirism;
    /** 10% chance per level to dodge an attack. */
    public static Potion dodge;
    /** 15% chance per level to apply a random harmful effect on hit. */
    public static Potion hex;
    /** Prevents a lethal hit once and restores 2 HP per level. */
    public static Potion phoenix;
    /** Shows auras of living entities within 20 blocks, +10 per level. */
    public static Potion sixthSense;
    /** Item pickup radius of 3 blocks, +1.5 per level. */
    public static Potion magnetism;
    /** Stun: the entity cannot move, attack or use items. */
    public static Potion bashStun;
    /** 15% chance per level to stun the target for 0.5 s on hit. */
    public static Potion applyStun;
    /** +10% incoming damage per level. */
    public static Potion vulnerability;
    /** Cancels dodge. */
    public static Potion dodgeHit;
    /** Prevents attacking. */
    public static Potion disarm;
    /** Reflects 10% of damage per level back to the attacker. */
    public static Potion thorns;
    /** Reduces max health by 50%. */
    public static Potion curse;
    /** +20% ore drop chance per level. */
    public static Potion luck;
    /** Speeds up MineFantasy stamina regeneration. */
    public static Potion stamina;
    /** Adds (level + 1) to the Looting level of the entity's kills. */
    public static Potion looting;
    /** Frostbite: -50% movement speed and -50% mining speed per level. */
    public static Potion frost;
    /**
     * The entity cannot be hit by blockable damage, cannot deal melee damage, and players
     * cannot place or break blocks.
     */
    public static Potion transience;
    /** Sets melee attackers on fire for 5 s. */
    public static Potion fireskin;
    /** Applies {@link #frost} to melee attackers for 5 s. */
    public static Potion iceShroud;
    /** Hits melee attackers with a 4-damage magic arc. */
    public static Potion staticAura;
    /** -20% movement speed per level and 1 wither damage every 25 ticks, interval halved per level. */
    public static Potion decay;
    /** Blocks spell scroll casting. */
    public static Potion arcaneJammer;
    /** The mob drops its attack target and cannot pick a new one; removed when the mob is attacked. */
    public static Potion mindTrick;
    /**
     * Legacy: removed on the next tick and clears the mob's target. Possession is now a transient
     * server session, the effect only survives in old saves.
     */
    public static Potion mindControl;
    /** Status marker only: shows in the HUD but has no gameplay effect yet. */
    public static Potion fontOfMana;
    /** The creature drops its target and flees from the effect source while within 16 blocks. */
    public static Potion fear;
    /** Surrounds the player with a persistent cloud of fog. */
    public static Potion denseFog;
    /** +10% attack speed per level (AttackDelay). */
    public static Potion attackHaste;
    /** +10% attack reach per level (AttackDelay). */
    public static Potion longReach;
    /** -10% attack speed per level, down to 10% (AttackDelay). */
    public static Potion attackSlowness;
    /** -10% attack reach per level, down to 10% (AttackDelay). */
    public static Potion shortReach;
    public static Potion dolphinsGrace;
}
