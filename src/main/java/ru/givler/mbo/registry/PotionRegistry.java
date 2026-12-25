package ru.givler.mbo.registry;

import net.minecraft.potion.Potion;
import ru.givler.mbo.api.content.MboPotions;
import ru.givler.mbo.potion.*;

public class PotionRegistry {

    /** Creates MBO potions into {@link MboPotions}, the only holder of the references. */
    public static void register() {

        MboPotions.meleeDamage = new MeleeDamage(nextFreeId(), false, 0xFF0000);
        MboPotions.vampirism = new Vampirism(nextFreeId(), false, 0x800000);
        MboPotions.dodge = new Dodge(nextFreeId(), false, 0x9ACD32);
        MboPotions.hex = new Hex(nextFreeId(), false, 0x4B0082);
        MboPotions.phoenix = new Phoenix(nextFreeId(), false, 0xD2691E);
        MboPotions.sixthSense = new SixthSense(nextFreeId(), false, 0x6B8E23);
        MboPotions.magnetism = new Magnetism(nextFreeId(), false, 0x8A2BE2);
        MboPotions.bashStun = new BashStun(nextFreeId(), true, 0x8B4513);
        MboPotions.applyStun = new ApplyStun(nextFreeId(), false, 0xA52A2A);
        MboPotions.vulnerability = new Vulnerability(nextFreeId(), true, 0x708090);
        MboPotions.dodgeHit = new DodgeHit(nextFreeId(), true, 0x808000);
        MboPotions.disarm = new Disarm(nextFreeId(), true, 0xF8F8FF);
        MboPotions.thorns = new Thorns(nextFreeId(), false, 0x00BFFF);
        MboPotions.curse = new Curse(nextFreeId(), true, 0x5B1E31);
        MboPotions.luck = new Luck(nextFreeId(), false, 0x3CB371);
        MboPotions.stamina = new Stamina(nextFreeId(), false, 0x44FF88);
        MboPotions.looting = new Looting(nextFreeId(), false, 0x6B4F2A);

        MboPotions.frost = new Frost(nextFreeId(), true, 0x38ddec);
        MboPotions.transience = new Transience(nextFreeId(), false, 0xffe89b);
        MboPotions.fireskin = new Fireskin(nextFreeId(), false, 0xff2f02);
        MboPotions.iceShroud = new IceShroud(nextFreeId(), false, 0x52f1ff);
        MboPotions.staticAura = new StaticAura(nextFreeId(), false, 0x0070ff);
        MboPotions.decay = new Decay(nextFreeId(), true, 0x3c006c);
        MboPotions.arcaneJammer = new ArcaneJammer(nextFreeId(), true, 0xcf4aa2);
        MboPotions.mindTrick = new MindTrick(nextFreeId(), true, 0x601683);
        MboPotions.mindControl = new MindControl(nextFreeId(), true, 0x320b44);
        MboPotions.fontOfMana = new FontOfMana(nextFreeId(), false, 0xffe5bb);
        MboPotions.fear = new Fear(nextFreeId(), true, 0xbd0100);
        MboPotions.denseFog = new DenseFog(nextFreeId(), false, 0xA8B1B0);
        MboPotions.attackHaste = new CombatStatPotion(nextFreeId(), "potion.attack_haste", 0xE4B84A);
        MboPotions.longReach = new CombatStatPotion(nextFreeId(), "potion.long_reach", 0x59CACA);
        MboPotions.attackSlowness = new CombatStatPotion(nextFreeId(), "potion.attack_slowness", 0x765B82, true);
        MboPotions.shortReach = new CombatStatPotion(nextFreeId(), "potion.short_reach", 0x80534B, true);
        MboPotions.dolphinsGrace = new PotionBasic(nextFreeId(), false, 0x88a3be).setPotionName("potion.dolphins_grace");
    }

    /** Finds a free expanded potion slot; spell effects never claim fixed numeric IDs. */
    private static int nextFreeId() {
        for (int id = 24; id < Potion.potionTypes.length; id++) {
            if (Potion.potionTypes[id] == null) return id;
        }
        throw new IllegalStateException("No free potion IDs remain for MBO");
    }

}

