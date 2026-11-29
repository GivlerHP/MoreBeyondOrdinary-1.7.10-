package ru.givler.mbo.integration.thaumcraft;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;
import ru.givler.mbo.integration.wood.WoodFamily;
import ru.givler.mbo.integration.thaumcraft.item.focus.*;
import ru.givler.mbo.integration.thaumcraft.item.staff.*;
import ru.givler.mbo.integration.thaumcraft.registry.TMEntityRegistry;
import ru.givler.mbo.integration.thaumcraft.config.ThaumcraftConfig;

import net.minecraftforge.common.config.Configuration;

import cpw.mods.fml.common.FMLCommonHandler;
import net.minecraftforge.common.MinecraftForge;
import ru.givler.mbo.integration.thaumcraft.handler.DarkMoonCastQueue;
import ru.givler.mbo.integration.thaumcraft.handler.MBOThaumDamageConverter;

public final class ThaumcraftCompat {
    private ThaumcraftCompat() {}

    public static WoodFamily greatwoodFamily, silverwoodFamily;

    public static Item FocusHealing, FocusCleansing, FocusVisShard, FocusDarkMatter, FocusDarkLightning;
    public static Item StaffFire, StaffNature, StaffFrost, StaffLantern, StaffLight, StaffChillSorrow, StaffNaturalMoon,
            StaffLightningDragon, StaffDarkMoon, StaffDemonic;

    public static boolean isLoaded() { return Loader.isModLoaded("Thaumcraft"); }

    public static void preInit(FMLPreInitializationEvent event) {
        if (isLoaded()) Loaded.preInit(event);
    }

    public static void registerHandlers() {
        if (isLoaded()) Loaded.registerHandlers();
    }

    public static void init() {
        if (isLoaded()) Loaded.registerContent();
    }

    public static void postInit() {
        if (isLoaded()) ThaumcraftAspects.register();
    }

    private static final class Loaded {
        static void preInit(FMLPreInitializationEvent event) {
            ThaumcraftConfig.config = new Configuration(event.getSuggestedConfigurationFile());
            ThaumcraftConfig.initConfig();
            TMFocusUpgrades.initFocusUpgrades();
        }

        static void registerHandlers() {
            FMLCommonHandler.instance().bus().register(new DarkMoonCastQueue());
            MinecraftForge.EVENT_BUS.register(new MBOThaumDamageConverter());
        }

        static void registerContent() {
            GameRegistry.addShapelessRecipe(
                new net.minecraft.item.ItemStack(ru.givler.mbo.registry.DecorBlockRegistry.ModelSilverMirror),
                new net.minecraft.item.ItemStack(ru.givler.mbo.registry.DecorBlockRegistry.ModelMirror),
                new net.minecraft.item.ItemStack(thaumcraft.common.config.ConfigBlocks.blockMirror, 1, 0));

            greatwoodFamily = new WoodFamily("ThaumGreatwood",
                    thaumcraft.common.config.ConfigBlocks.blockWoodenDevice, 6,
                    thaumcraft.common.Thaumcraft.tabTC);
            silverwoodFamily = new WoodFamily("ThaumSilverwood",
                    thaumcraft.common.config.ConfigBlocks.blockWoodenDevice, 7,
                    thaumcraft.common.Thaumcraft.tabTC);

            TMEntityRegistry.initEntities();

            FocusHealing = new ItemFocusMHealing();
            FocusCleansing = new ItemFocusCleansing();

            FocusDarkLightning = new ItemFocusDarkLightning();

            FocusVisShard = new ItemFocusVisShard();
            FocusDarkMatter = new ItemFocusDarkMatter();

            StaffFire = new ItemStaffFire();
            StaffNature = new ItemStaffNature();
            StaffFrost = new ItemStaffFrost();
            StaffLantern = new ItemStaffLantern();
            StaffLight = new ItemStaffLight();
            StaffChillSorrow = new ItemStaffChillSorrow();
            StaffNaturalMoon = new ItemStaffNaturalMoon();
            StaffLightningDragon = new ItemStaffLightningDragon();
            StaffDarkMoon = new ItemStaffDarkMoon();
            StaffDemonic = new ItemStaffDemonic();

            GameRegistry.registerItem(FocusHealing, "focusMHealing");
            GameRegistry.registerItem(FocusCleansing, "focusCleansing");
            GameRegistry.registerItem(FocusDarkLightning, "focusDarkLightning");
            GameRegistry.registerItem(FocusVisShard, "focusVisShard");
            GameRegistry.registerItem(FocusDarkMatter, "focusDarkMatter");

            GameRegistry.registerItem(StaffFire, "staffFire");
            GameRegistry.registerItem(StaffNature, "staffNature");
            GameRegistry.registerItem(StaffFrost, "staffFrost");
            GameRegistry.registerItem(StaffLantern, "staffLantern");
            GameRegistry.registerItem(StaffLight, "staffLight");
            GameRegistry.registerItem(StaffChillSorrow, "staffChillSorrow");
            GameRegistry.registerItem(StaffNaturalMoon, "staffNaturalMoon");
            GameRegistry.registerItem(StaffLightningDragon, "staffLightningDragon");
            GameRegistry.registerItem(StaffDarkMoon, "staffDarkMoon");
            GameRegistry.registerItem(StaffDemonic, "staffDemonic");
        }
    }
}
