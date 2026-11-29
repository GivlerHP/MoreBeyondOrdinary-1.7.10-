package ru.givler.mbo.integration.thaumcraft.client;

import cpw.mods.fml.client.registry.RenderingRegistry;
import net.minecraftforge.client.MinecraftForgeClient;
import ru.givler.mbo.integration.thaumcraft.ThaumcraftCompat;
import ru.givler.mbo.integration.thaumcraft.client.render.ItemStaffRenderer;
import ru.givler.mbo.integration.thaumcraft.client.render.entity.RenderEldritchOrbWhite;
import ru.givler.mbo.integration.thaumcraft.client.render.entity.RenderEntityDarkMoonOrb;
import ru.givler.mbo.integration.thaumcraft.client.render.entity.RenderEntityDiffusion;
import ru.givler.mbo.integration.thaumcraft.client.render.entity.RenderEntityHomingShard;
import ru.givler.mbo.integration.thaumcraft.entity.EntityDarkMatter;
import ru.givler.mbo.integration.thaumcraft.entity.EntityDarkMoonOrb;
import ru.givler.mbo.integration.thaumcraft.entity.EntityDiffusion;
import ru.givler.mbo.integration.thaumcraft.entity.EntityHomingShard;
import ru.givler.mbo.integration.thaumcraft.entity.EntityLightMatter;
import ru.givler.mbo.integration.thaumcraft.entity.EntityPechShard;
import ru.givler.mbo.integration.thaumcraft.entity.EntityPechShatter;
import thaumcraft.client.renderers.entity.RenderEldritchOrb;
import thaumcraft.client.renderers.entity.RenderPechBlast;

public final class ThaumcraftClientCompat {
    private ThaumcraftClientCompat() {}

    public static void registerRenderers() {
        if (ThaumcraftCompat.isLoaded()) Loaded.registerRenderers();
    }

    private static final class Loaded {
        static void registerRenderers() {
            ru.givler.mbo.integration.thaumcraft.client.render.ResearchScrollRenderer scroll =
                    new ru.givler.mbo.integration.thaumcraft.client.render.ResearchScrollRenderer();
            MinecraftForgeClient.registerItemRenderer(thaumcraft.common.config.ConfigItems.itemResearchNotes, scroll);
            ru.givler.mbo.integration.thaumcraft.core.ResearchScrollHooks.bind(
                    thaumcraft.common.config.ConfigItems.itemResearchNotes, scroll);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(scroll);
            ((net.minecraft.client.resources.IReloadableResourceManager)net.minecraft.client.Minecraft.getMinecraft()
                    .getResourceManager()).registerReloadListener(scroll);
            RenderingRegistry.registerEntityRenderingHandler(EntityDarkMatter.class, new RenderEldritchOrb());
            RenderingRegistry.registerEntityRenderingHandler(EntityHomingShard.class, new RenderEntityHomingShard());
            RenderingRegistry.registerEntityRenderingHandler(EntityDiffusion.class, new RenderEntityDiffusion());
            RenderingRegistry.registerEntityRenderingHandler(EntityLightMatter.class, new RenderEldritchOrbWhite());
            RenderingRegistry.registerEntityRenderingHandler(EntityPechShatter.class, new RenderPechBlast());
            RenderingRegistry.registerEntityRenderingHandler(EntityPechShard.class, new RenderPechBlast());
            RenderingRegistry.registerEntityRenderingHandler(EntityDarkMoonOrb.class, new RenderEntityDarkMoonOrb());

            ItemStaffRenderer renderer = new ItemStaffRenderer();
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffFire, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffNature, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffFrost, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffLantern, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffLight, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffChillSorrow, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffNaturalMoon, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffLightningDragon, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffDarkMoon, renderer);
            MinecraftForgeClient.registerItemRenderer(ThaumcraftCompat.StaffDemonic, renderer);
        }
    }
}
