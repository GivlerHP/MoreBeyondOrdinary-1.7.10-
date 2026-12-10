package ru.givler.mbo.item.amulets;

import ru.givler.mbo.api.content.MboPotions;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.item.ItemAmuletBase;
import ru.givler.mbo.registry.CreativeTabRegistry;

public class ItemStrengthAmulet extends ItemAmuletBase {

    public ItemStrengthAmulet(String name, String texture) {
        this.setUnlocalizedName(name);
        this.setTextureName(MoreBeyondOrdinary.MODID + ":" + texture);
        this.setCreativeTab(CreativeTabRegistry.tabMBOitems);
        this.setMaxStackSize(1);
        this.setMaxDamage(8);
        GameRegistry.registerItem(this, name);
    }

    @Override
    public void activate(EntityPlayer player, ItemStack stack) {
        player.addPotionEffect(new PotionEffect(MboPotions.meleeDamage.id, 200, 0));
        player.addPotionEffect(new PotionEffect(MboPotions.vulnerability.id, 200, 0));
    }

    @Override
    public void onWornTick(ItemStack itemstack, EntityLivingBase player) {
    }

    @Override
    public int getCooldownTicks() {
        return 20 * 40;
    }

    @Override
    public int getExperienceCost() {
        return 2;
    }
}


