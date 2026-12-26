package ru.givler.mbo.integration.thaumcraft.item.focus;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import ru.givler.mbo.integration.thaumcraft.entity.EntityDarkMatter;
import ru.givler.mbo.integration.thaumcraft.entity.EntityDiffusion;
import ru.givler.mbo.registry.CreativeTabRegistry;
import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.wands.FocusUpgradeType;
import thaumcraft.api.wands.ItemFocusBasic;
import thaumcraft.common.Thaumcraft;
import thaumcraft.common.items.wands.ItemWandCasting;

public class ItemFocusDarkMatter extends ItemFocusPartyBasic {

    private IIcon depthIcon;
    private IIcon ornIcon;
    private long soundDelay = 0L;

    private static final AspectList COST = new AspectList().add(Aspect.ENTROPY, 150).add(Aspect.FIRE, 100);
    private static final AspectList COST_SANITY = COST.copy().add(Aspect.ORDER, 50);
    private static final AspectList COST_CORROSIVE = COST.copy().add(Aspect.WATER, 50);

    public ItemFocusDarkMatter () {
        setCreativeTab(CreativeTabRegistry.tabMBOitems);
        setUnlocalizedName("focusDarkMatter");
    }

    @Override
    @SideOnly (Side.CLIENT)
    public void registerIcons (final IIconRegister ir) {
        icon = ir.registerIcon("mbo:focus/focus_darkmatter");
        depthIcon = ir.registerIcon("mbo:focus/focus_darkmatter_depth");
        ornIcon = ir.registerIcon("thaumcraft:focus_warding_orn");
    }

    @Override
    public IIcon getFocusDepthLayerIcon (final ItemStack stack) {
        return depthIcon;
    }

    @Override
    public IIcon getOrnament (final ItemStack stack) {
        return ornIcon;
    }

    @Override
    @SideOnly (Side.CLIENT)
    public boolean requiresMultipleRenderPasses () {
        return true;
    }

    @Override
    @SideOnly (Side.CLIENT)
    public int getRenderPasses (final int meta) {
        return 2;
    }

    @Override
    @SideOnly (Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass (final int meta, final int pass) {
        return pass == 0 ? ornIcon : icon;
    }

    @Override
    public String getSortingHelper (final ItemStack stack) {
        return "ELDRITCH" + super.getSortingHelper(stack);
    }

    @Override
    public int getFocusColor (final ItemStack stack) {
        return 0x000018;
    }

    @Override
    public AspectList getVisCost (final ItemStack stack) {
        AspectList cost = isUpgradedWith(stack, TMFocusUpgrades.sanity) ? COST_SANITY
                : isUpgradedWith(stack, TMFocusUpgrades.corrosive) ? COST_CORROSIVE : COST;

        if (isUpgradedWith(stack, TMFocusUpgrades.diffusion)) {
            cost = cost.copy();
            for (final Aspect aspect : cost.getAspects()) {
                cost.reduce(aspect, (int) (cost.getAmount(aspect) * 0.9));
            }
        }
        return cost;
    }

    @Override
    public int getActivationCooldown (final ItemStack stack) {
        return isUpgradedWith(stack, TMFocusUpgrades.diffusion) ? -1 : 1000;
    }

    @Override
    public boolean isVisCostPerTick (final ItemStack stack) {
        return isUpgradedWith(stack, TMFocusUpgrades.diffusion);
    }

    @Override
    public ItemFocusBasic.WandFocusAnimation getAnimation (final ItemStack stack) {
        return isUpgradedWith(stack, TMFocusUpgrades.diffusion) ? ItemFocusBasic.WandFocusAnimation.CHARGE
                : ItemFocusBasic.WandFocusAnimation.WAVE;
    }

    @Override
    public ItemStack onFocusRightClick (final ItemStack stack, final World world, final EntityPlayer player,
                                        final MovingObjectPosition mop) {
        final ItemWandCasting wand = (ItemWandCasting) stack.getItem();
        final ItemStack focusstack = wand.getFocusItem(stack);
        if (!canActivateFocus(focusstack, world, player, false)) {
            return stack;
        }

        if (isUpgradedWith(wand.getFocusItem(stack), TMFocusUpgrades.diffusion)) {
            player.setItemInUse(stack, 2147483647);
        }
        else {
            if (!world.isRemote && wand.consumeAllVis(stack, player, getVisCost(wand.getFocusItem(stack)), true, false)) {
                final EntityDarkMatter proj = new EntityDarkMatter(world, player, 8F + wand.getFocusPotency(stack),
                        wand.getFocusEnlarge(stack), isUpgradedWith(wand.getFocusItem(stack), TMFocusUpgrades.corrosive));
                world.spawnEntityInWorld(proj);

                if (!isUpgradedWith(wand.getFocusItem(stack), TMFocusUpgrades.sanity) && world.rand.nextInt(20) == 0) {
                    Thaumcraft.addStickyWarpToPlayer(player, 1);
                }

                world.playSoundAtEntity(player, "thaumcraft:egattack", 0.4F, 1.0F + world.rand.nextFloat() * 0.1F);
            }
            player.swingItem();
        }
        return stack;
    }

    @Override
    public String getRequiredResearch(final ItemStack focusstack) {
        return "FOCUSPRIMAL";
    }

    @Override
    public void applyFocusBacklash(final ItemStack focusstack, final World world, final EntityPlayer player) {
        if (world.isRemote) return;
        Thaumcraft.addStickyWarpToPlayer(player, 1);
        player.attackEntityFrom(DamageSource.magic, 5.0F);
        player.addPotionEffect(new PotionEffect(Potion.wither.id, 100, 0));
    }

    @Override
    public void onUsingFocusTick (final ItemStack stack, final EntityPlayer player, final int i) {
        final ItemWandCasting wand = (ItemWandCasting) stack.getItem();

        if (!wand.consumeAllVis(stack, player, getVisCost(wand.getFocusItem(stack)), false, false)) {
            player.stopUsingItem();
            return;
        }

        if (!player.worldObj.isRemote && soundDelay < System.currentTimeMillis()) {
            player.worldObj.playSoundAtEntity(player, "thaumcraft:wind", 0.3F + 0.2F * (float) Math.random(),
                    0.75F + 0.25F * (float) Math.random());
            soundDelay = System.currentTimeMillis() + 750L;
        }

        if (!player.worldObj.isRemote && wand.consumeAllVis(stack, player, getVisCost(wand.getFocusItem(stack)), true, false)) {
            for (int a = 0; a < 2 + wand.getFocusPotency(stack); a++) {
                final EntityDiffusion proj = new EntityDiffusion(player.worldObj, player,
                        isUpgradedWith(wand.getFocusItem(stack), FocusUpgradeType.enlarge) ? 12.0F + wand.getFocusEnlarge(stack)
                                : 9.0F,
                        5F + wand.getFocusPotency(stack), isUpgradedWith(wand.getFocusItem(stack), TMFocusUpgrades.corrosive));

                proj.posX += proj.motionX;
                proj.posY += proj.motionY;
                proj.posZ += proj.motionZ;

                player.worldObj.spawnEntityInWorld(proj);
            }

            if (!isUpgradedWith(wand.getFocusItem(stack), TMFocusUpgrades.sanity) && player.worldObj.rand.nextInt(1000) == 0) {
                Thaumcraft.addStickyWarpToPlayer(player, 1);
            }
        }
    }

    @Override
    public FocusUpgradeType[] getPossibleUpgradesByRank (final ItemStack stack, final int rank) {
        switch (rank) {
            case 1 :
                return new FocusUpgradeType[]{ FocusUpgradeType.frugal, FocusUpgradeType.potency, FocusUpgradeType.enlarge };
            case 2 :
                return new FocusUpgradeType[]{ FocusUpgradeType.frugal, FocusUpgradeType.potency, FocusUpgradeType.enlarge };
            case 3 :
                return new FocusUpgradeType[]{ FocusUpgradeType.frugal, FocusUpgradeType.potency, FocusUpgradeType.enlarge,
                        TMFocusUpgrades.corrosive, TMFocusUpgrades.sanity };
            case 4 :
                return new FocusUpgradeType[]{ FocusUpgradeType.frugal, FocusUpgradeType.potency, FocusUpgradeType.enlarge };
            case 5 :
                return new FocusUpgradeType[]{ FocusUpgradeType.frugal, FocusUpgradeType.potency, FocusUpgradeType.enlarge,
                        TMFocusUpgrades.diffusion };
        }
        return null;
    }

    @Override
    public boolean canApplyUpgrade (final ItemStack stack, final EntityPlayer player, final FocusUpgradeType type,
                                    final int rank) {
        return !type.equals(TMFocusUpgrades.diffusion)
                || ThaumcraftApiHelper.isResearchComplete(player.getCommandSenderName(), "DIFFUSIONUPGRADE");
    }
}
