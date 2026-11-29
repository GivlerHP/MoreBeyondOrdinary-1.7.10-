package ru.givler.mbo.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.item.Item;
import ru.givler.mbo.item.skin.EquipmentSkinDefinition;
import ru.givler.mbo.item.skin.EquipmentSkinDefinition.Pose;

public final class EquipmentSkinRegistry {
    public static final EquipmentSkinDefinition MACE_BASE = new EquipmentSkinDefinition("mace_base", weapon("ItemMaceMF"),
            // MF2's held quad mirrors U: the lower-left handle is on the +X side.
            // From the grip, the standard mace points toward -X and +Y.
            new Pose(0.80F, 0.20F, -0.03125F, 0, 0, 45, 1.0F),
            new Pose(0.80F, 0.20F, -0.03125F, 0, 0, 45, 1.0F),
            new Pose(0, 0.45F, 0, -15, 30, -32, 0.82F),
            new Pose(0, 0.4F, 0, 0, 20, -35, 1.0F));
    public static final EquipmentSkinDefinition HAMMER_BASE = new EquipmentSkinDefinition("hammer_base", weapon("ItemWarhammerMF"),
            new Pose(0.80F, 0.20F, -0.03125F, 0, -90, 45, 1.0F),
            new Pose(0.80F, 0.20F, -0.03125F, 0, -90, 45, 1.0F),
            new Pose(0, 0.42F, 0, -15, -62, -32, 0.95F),
            new Pose(0, 0.4F, 0, 0, -70, -35, 1.0F));
    public static final EquipmentSkinDefinition AXE_BASE = new EquipmentSkinDefinition("axe_base", weapon("ItemWaraxeMF"),
            new Pose(0.80F, 0.20F, -0.03125F, 0, -90, 45, 1.0F),
            new Pose(0.80F, 0.20F, -0.03125F, 0, -90, 45, 1.0F),
            new Pose(0, 0.42F, 0, -15, -62, -32, 1.03F),
            new Pose(0, 0.4F, 0, 0, -70, -35, 1.0F));
    public static final EquipmentSkinDefinition HAMMER = new EquipmentSkinDefinition("hammer", weapon("ItemWarhammerMF"),
            new Pose(0.80F, 0.20F, -0.03125F, 0, -90, 45, 1.0F),
            new Pose(0.80F, 0.20F, -0.03125F, 0, -90, 45, 1.0F),
            new Pose(0, 0.42F, 0, -15, -62, -32, 0.95F),
            new Pose(0, 0.4F, 0, 0, -70, -35, 1.0F));
    public static final EquipmentSkinDefinition DRAGONSLAYER = new EquipmentSkinDefinition("dragonslayer", weapon("ItemGreatswordMF"),
            new Pose(0.80F, 0.20F, -0.03125F, 0, 0, 45, 1.0F),
            new Pose(0.80F, 0.20F, -0.03125F, 0, 0, 45, 1.0F),
            new Pose(-0.14F, 0.24F, 0, -15, 25, -36, 0.64F),
            new Pose(0, 0.4F, 0, 0, 20, -35, 1.0F));
    public static final EquipmentSkinDefinition MAGICIAN_BASE = new EquipmentSkinDefinition(
            "armor_magician_base", 0b0111, new Pose(0, 0, 0, 0, 198, 0, 0.56F));
    public static final List<EquipmentSkinDefinition> ALL = availableSkins();

    private static List<EquipmentSkinDefinition> availableSkins() {
        List<EquipmentSkinDefinition> skins = new ArrayList<>();
        for (EquipmentSkinDefinition skin : new EquipmentSkinDefinition[]{
                MACE_BASE, HAMMER_BASE, AXE_BASE, HAMMER, DRAGONSLAYER, MAGICIAN_BASE}) {
            if (skin.weaponType != null) skins.add(skin);
        }
        return Collections.unmodifiableList(skins);
    }

    private static Class<? extends Item> weapon(String name) {
        try {
            return Class.forName("minefantasy.mf2.item.weapon." + name, false,
                    EquipmentSkinRegistry.class.getClassLoader()).asSubclass(Item.class);
        } catch (ClassNotFoundException | LinkageError missing) {
            return null;
        }
    }

    private EquipmentSkinRegistry() {}

    public static EquipmentSkinDefinition find(String id) {
        for (EquipmentSkinDefinition skin : ALL) if (skin.id.equals(id)) return skin;
        return null;
    }

    public static String canonicalId(String id) {
        return "mace_test".equals(id) ? MACE_BASE.id : id;
    }
}
