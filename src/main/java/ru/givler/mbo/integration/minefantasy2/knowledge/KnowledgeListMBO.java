package ru.givler.mbo.integration.minefantasy2.knowledge;

import ru.givler.mbo.api.content.MboBlocks;
import ru.givler.mbo.api.content.MboItems;
import ru.givler.mbo.recipes.RecipeDecoratedPot;

import minefantasy.mf2.api.knowledge.InformationBase;
import minefantasy.mf2.knowledge.KnowledgeListMF;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.player.EntityPlayer;
import minefantasy.mf2.api.crafting.carpenter.*;
import minefantasy.mf2.api.knowledge.ResearchLogic;
import minefantasy.mf2.api.rpg.SkillList;
import minefantasy.mf2.item.list.ComponentListMF;

public final class KnowledgeListMBO {
    public static InformationBase buildingFittings;

    public static InformationBase archaeology;
    public static ICarpenterRecipe brush, pot;

    public static boolean canBrush(EntityPlayer player) {
        return archaeology != null && ResearchLogic.hasInfoUnlocked(player, archaeology);
    }

    private KnowledgeListMBO() {}

    public static void init() {
        archaeology = new InformationBase("MBOArchaeology", -5, 0, 1, MboItems.archaeologyBrush, KnowledgeListMF.paint_brush)
                .registerStat().setPage(KnowledgeListMF.construction).addSkill(SkillList.construction, 15);
        minefantasy.mf2.api.knowledge.ResearchArtefacts.addArtefact(Items.brick, archaeology);
        minefantasy.mf2.api.knowledge.ResearchArtefacts.addArtefact(MboItems.nautilusShell, archaeology);
        CraftingManagerCarpenter manager = CraftingManagerCarpenter.getInstance();
        brush = manager.addRecipe(new ItemStack(MboItems.archaeologyBrush), SkillList.construction, "MBOArchaeology",
                "dig.wood", 1F, "hammer", 0, 0, 4, "F", "C", "S",
                'F', Items.feather, 'C', ComponentListMF.ingot("copper"), 'S', Items.stick);
        ItemStack brick = new ItemStack(Items.brick);
        pot = new ShapedCarpenterRecipes(3, 3, new ItemStack[]{null,brick,null,brick,null,brick,null,brick,null},
                new ItemStack(MboBlocks.decoratedPot), "hammer", 4, 0, 0, 1F, false, "dig.stone",
                "MBOArchaeology", SkillList.construction) {
            @Override public boolean matches(CarpenterCraftMatrix matrix) { return getCraftingResult(matrix)!=null; }
            @Override public ItemStack getCraftingResult(CarpenterCraftMatrix matrix) {
                return RecipeDecoratedPot.assemble(matrix, ShapelessCarpenterRecipes.globalWidth);
            }
        };
        manager.recipes.add(pot);
        buildingFittings = new InformationBase("MBOBuildingFittings", 2, 0, 0, Blocks.trapdoor,
                KnowledgeListMF.gettingStarted).registerStat().setUnlocked();
    }
}
