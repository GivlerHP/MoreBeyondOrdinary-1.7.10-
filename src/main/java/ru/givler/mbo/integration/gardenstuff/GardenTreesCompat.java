package ru.givler.mbo.integration.gardenstuff;

import cpw.mods.fml.common.Loader;
import java.lang.reflect.Method;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Optional Garden Trees bridge for the shared MBO stripping handler. */
public final class GardenTreesCompat {
    private GardenTreesCompat() {}

    public static ItemStack strippedPost(World world, int x, int y, int z, ItemStack tool) {
        Method lookup = Access.STRIPPED_POST;
        if (lookup == null) return null;
        try {
            return (ItemStack) lookup.invoke(null, world, x, y, z, tool);
        } catch (ReflectiveOperationException failure) {
            throw new IllegalStateException("Garden Trees failed to resolve a stripped post", failure);
        }
    }

    private static final class Access {
        private static final Method STRIPPED_POST = find();

        private static Method find() {
            if (!Loader.isModLoaded("GardenTrees")) return null;
            try {
                return Class.forName("com.jaquadro.minecraft.gardentrees.integration.MBOIntegration")
                        .getMethod("strippedPost", World.class, int.class, int.class, int.class, ItemStack.class);
            } catch (ClassNotFoundException | NoSuchMethodException unavailable) {
                return null;
            }
        }
    }
}
