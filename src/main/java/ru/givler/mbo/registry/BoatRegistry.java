package ru.givler.mbo.registry;

import ru.givler.mbo.api.content.MboItems;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.entity.boat.EntityMBOBoat;
import ru.givler.mbo.entity.boat.EntityMBOChestBoat;
import ru.givler.mbo.entity.boat.EntityMBOBoatSeat;
import ru.givler.mbo.item.ItemMBOBoat;

import java.util.Iterator;

public final class BoatRegistry {

    private BoatRegistry() { }

    /** Pre-init: boat items and entities. */
    public static void register() {
        MboItems.vanillaBoats = register("VanillaBoats", false, 0, 6, CreativeTabRegistry.tabMBOitems);
        MboItems.vanillaChestBoats = register("VanillaChestBoats", true, 0, 6, CreativeTabRegistry.tabMBOitems);
        if (Loader.isModLoaded("BiomesOPlenty")) {
            CreativeTabs tab = biomesoplenty.BiomesOPlenty.tabBiomesOPlenty;
            MboItems.bopBoats = register("BoPBoats", false, 6, 15, tab);
            MboItems.bopChestBoats = register("BoPChestBoats", true, 6, 15, tab);
        }
        EntityRegistry.registerModEntity(EntityMBOBoat.class, "MBOBoat", ModEntityIds.next(),
                MoreBeyondOrdinary.instance, 80, 1, true);
        EntityRegistry.registerModEntity(EntityMBOChestBoat.class, "MBOChestBoat", ModEntityIds.next(),
                MoreBeyondOrdinary.instance, 80, 1, true);
        EntityRegistry.registerModEntity(EntityMBOBoatSeat.class, "MBOBoatSeat", ModEntityIds.next(),
                MoreBeyondOrdinary.instance, 80, 1, false);
    }

    private static ItemMBOBoat register(String name, boolean chest, int first, int count, CreativeTabs tab) {
        ItemMBOBoat item = new ItemMBOBoat(name, chest, first, count, tab);
        GameRegistry.registerItem(item, name);
        return item;
    }

}
