package ru.givler.mbo.registry;

import cpw.mods.fml.common.event.FMLMissingMappingsEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import ru.givler.mbo.api.content.MboDecor;

/**
 * Remaps registry names that were renamed, so blocks and items saved in existing worlds under
 * the old name are loaded as the new content instead of being dropped.
 */
public final class LegacyRegistryNames {
    private LegacyRegistryNames() {}

    /** Old name (without the "mbo:" prefix) to new name. */
    private static final Map<String, String> RENAMED = new HashMap<>();
    static {
        // The old name had a Cyrillic "С" (U+0421) instead of the Latin "C".
        RENAMED.put("ModelWateringСan", "ModelWateringCan");
    }

    public static void remap(FMLMissingMappingsEvent event) {
        for (FMLMissingMappingsEvent.MissingMapping mapping : event.get()) {
            String oldName = mapping.name.substring(mapping.name.indexOf(':') + 1);
            String newName = RENAMED.get(oldName);
            if (newName == null) continue;
            Block block = GameRegistry.findBlock("mbo", newName);
            if (block == null) continue;
            if (mapping.type == GameRegistry.Type.BLOCK) mapping.remap(block);
            else mapping.remap(Item.getItemFromBlock(block));
        }
    }
}
