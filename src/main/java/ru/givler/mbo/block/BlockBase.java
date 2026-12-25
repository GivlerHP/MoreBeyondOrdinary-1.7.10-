package ru.givler.mbo.block;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.Random;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import ru.givler.mbo.MoreBeyondOrdinary;
import ru.givler.mbo.registry.CreativeTabRegistry;

/** Use create or plain to configure a block before registering it. */
public class BlockBase extends Block {
    private enum Drops { DEFAULT, CUSTOM, NONE, SILK_ONLY }

    private final String name;
    private String endTexture;
    @SideOnly(Side.CLIENT) private IIcon endIcon;
    private boolean registered;
    private Drops drops = Drops.DEFAULT;
    private Item dropItem;
    private int dropCount, dropMeta;

    /** Vanilla defaults for blocks with their own material and placement rules. */
    protected BlockBase(Material material, String name) {
        super(material);
        this.name = name;
        setBlockName(name);
    }

    /** Retain automatic registration for existing callers. */
    public BlockBase(Material material, String name, String texture) {
        this(material, name, texture, true);
    }

    public BlockBase(Material material, String name, String texture, boolean register) {
        this(material, name);
        setLightLevel(0);
        setLightOpacity(material.isOpaque() && isOpaqueCube() ? 255 : 0);
        setHardness(1);
        setCreativeTab(CreativeTabRegistry.tabMBOblocks);
        setResistance(10);
        setHarvestLevel("pick_axe", 1);
        setStepSound(soundTypeStone);
        setBlockTextureName(texturePath(texture));
        if (register) register();
    }

    /** MBO building defaults, with deferred registration. */
    public static BlockBase create(Material material, String name, String texture) {
        return new BlockBase(material, name, texture, false);
    }

    /** Vanilla defaults, with deferred registration. */
    public static BlockBase plain(Material material, String name, String texture) {
        BlockBase block = new BlockBase(material, name);
        block.setBlockTextureName(texturePath(texture));
        return block;
    }

    private static String texturePath(String path) {
        return path.indexOf(':') >= 0 ? path : MoreBeyondOrdinary.MODID + ":" + path;
    }

    public BlockBase withTopBottomTexture(String path) {
        endTexture = texturePath(path);
        return this;
    }

    @Override @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister atlas) {
        super.registerBlockIcons(atlas);
        if (endTexture != null) endIcon = atlas.registerIcon(endTexture);
    }

    @Override @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return endIcon != null && (side == 0 || side == 1) ? endIcon : super.getIcon(side, meta);
    }

    public final BlockBase register() { return register(name); }

    /** Some saved block IDs differ from their language keys. */
    public final BlockBase register(String id) {
        if (registered) throw new IllegalStateException("Already registered: " + name);
        GameRegistry.registerBlock(this, id);
        registered = true;
        return this;
    }

    public BlockBase withHardness(float value) { setHardness(value); return this; }
    public BlockBase withResistance(float value) { setResistance(value); return this; }
    public BlockBase withSlipperiness(float value) { slipperiness = value; return this; }
    public BlockBase withSound(SoundType sound) { setStepSound(sound); return this; }
    public BlockBase withTool(String tool, int level) { setHarvestLevel(tool, level); return this; }
    public BlockBase withTab(CreativeTabs tab) { setCreativeTab(tab); return this; }
    /** Fraction of maximum brightness, as in setLightLevel. */
    public BlockBase withLight(float value) { setLightLevel(value); return this; }
    public BlockBase withOpacity(int value) { setLightOpacity(value); return this; }
    public BlockBase withBounds(float x0, float y0, float z0, float x1, float y1, float z1) {
        setBlockBounds(x0, y0, z0, x1, y1, z1);
        return this;
    }

    public BlockBase withDrop(Item item) { return withDrop(item, 1, 0); }

    /** Normal harvest yields this item. Silk Touch follows the vanilla rule. */
    public BlockBase withDrop(Item item, int count, int meta) {
        if (item == null || count < 1) throw new IllegalArgumentException("Invalid block drop");
        drops = Drops.CUSTOM;
        dropItem = item;
        dropCount = count;
        dropMeta = meta;
        return this;
    }

    public BlockBase withNoDrop() { drops = Drops.NONE; return this; }
    public BlockBase withSilkTouchOnly() { drops = Drops.SILK_ONLY; return this; }

    @Override protected boolean canSilkHarvest() {
        return drops == Drops.SILK_ONLY || (drops != Drops.NONE && super.canSilkHarvest());
    }

    @Override public int quantityDropped(Random random) {
        if (drops == Drops.DEFAULT) return super.quantityDropped(random);
        return drops == Drops.CUSTOM ? dropCount : 0;
    }

    @Override public Item getItemDropped(int meta, Random random, int fortune) {
        if (drops == Drops.DEFAULT) return super.getItemDropped(meta, random, fortune);
        return drops == Drops.CUSTOM ? dropItem : null;
    }

    @Override public int damageDropped(int meta) {
        return drops == Drops.CUSTOM ? dropMeta : super.damageDropped(meta);
    }
}
