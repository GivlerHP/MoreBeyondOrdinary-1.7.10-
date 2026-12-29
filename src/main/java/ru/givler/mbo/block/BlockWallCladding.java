package ru.givler.mbo.block;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import ru.givler.mbo.registry.CreativeTabRegistry;
import ru.givler.mbo.waterlogging.WaterloggedFlowQueue;
import ru.givler.mbo.waterlogging.WaterloggedGeometry;

public class BlockWallCladding extends Block {
    public static final double THICKNESS = 3D / 16D;
    private static final int DISCONNECTED = 8;
    private static final int[] STRIPS = {7, 448, 73, 292};
    private static final double[] EDGES = {0, THICKNESS, 1 - THICKNESS, 1};
    public static int renderId;
    public final Block source;
    private final int sourceMeta;

    public BlockWallCladding(Block source) {
        this(source, 0);
    }

    protected BlockWallCladding(Block source, int sourceMeta) {
        super(source.getMaterial());
        this.source = source;
        this.sourceMeta = sourceMeta;
        setStepSound(source.stepSound);
        slipperiness = source.slipperiness;
        setLightOpacity(0);
        useNeighborBrightness = true;
        setCreativeTab(CreativeTabRegistry.tabMBOblocks);
        String tool = source.getHarvestTool(sourceMeta);
        setHarvestLevel(tool == null ? "pickaxe" : tool, Math.max(0, source.getHarvestLevel(sourceMeta)));
    }

    public int getSourceMetadata() { return sourceMeta; }
    public ItemStack ingredient() { return new ItemStack(source, 1, sourceMeta); }
    @Override public int getRenderType() { return renderId; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public int damageDropped(int meta) { return 0; }
    @Override public float getBlockHardness(World world, int x, int y, int z) {
        return source.getBlockHardness(world, x, y, z);
    }
    @Override public float getExplosionResistance(Entity entity) { return source.getExplosionResistance(entity); }

    public static boolean connectionsDisabled(int meta) { return (meta & DISCONNECTED) != 0; }

    public boolean toggleConnections(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if (!world.setBlockMetadataWithNotify(x, y, z, meta ^ DISCONNECTED, 3)) return false;
        onNeighborBlockChange(world, x, y, z, this);
        return true;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        world.markBlockRangeForRenderUpdate(x - 1, y, z - 1, x + 1, y, z + 1);
        if (!world.isRemote) {
            WaterloggedGeometry.invalidate();
            WaterloggedFlowQueue.scheduleAround(world, x, y, z);
        }
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side,
                             float hitX, float hitY, float hitZ, int meta) {
        if (side >= 2 && side <= 5) return (side ^ 1) - 2;
        float dx = hitX - .5F, dz = hitZ - .5F;
        if (Math.abs(dx) > Math.abs(dz)) return dx < 0 ? 2 : 3;
        return dz < 0 ? 0 : 1;
    }

    public static int shapeMask(IBlockAccess world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        int facing = meta & 3;
        int base = STRIPS[facing];
        if (connectionsDisabled(meta)) return base;
        ForgeDirection front = ForgeDirection.getOrientation((facing + 2) ^ 1);
        int nx = x + front.offsetX, nz = z + front.offsetZ;
        if (!(world.getBlock(nx, y, nz) instanceof BlockWallCladding)) return base;
        int neighbor = world.getBlockMetadata(nx, y, nz);
        return shapeMask(meta, neighbor);
    }

    static int shapeMask(int meta, int neighbor) {
        int facing = meta & 3;
        int base = STRIPS[facing];
        if (connectionsDisabled(meta) || connectionsDisabled(neighbor)) return base;
        int other = neighbor & 3;
        if ((other < 2) != (facing < 2)) return base | STRIPS[other];
        if (other == (facing ^ 1)) return base | STRIPS[facing < 2 ? 2 : 0];
        return base;
    }

    public static int adjacentCell(int cell, int side) {
        switch (side) {
            case 2: return cell >= 3 ? cell - 3 : -1;
            case 3: return cell < 6 ? cell + 3 : -1;
            case 4: return cell % 3 > 0 ? cell - 1 : -1;
            case 5: return cell % 3 < 2 ? cell + 1 : -1;
            default: return -1;
        }
    }

    public static AxisAlignedBB cellBounds(int cell, int x, int y, int z) {
        int column = cell % 3, row = cell / 3;
        return AxisAlignedBB.getBoundingBox(x + EDGES[column], y, z + EDGES[row],
                x + EDGES[column + 1], y + 1, z + EDGES[row + 1]);
    }

    @Override
    public boolean isSideSolid(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        if (side.ordinal() < 2 || side.ordinal() > 5) return false;
        int edge = STRIPS[side.ordinal() - 2];
        return (shapeMask(world, x, y, z) & edge) == edge;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        int facing = world.getBlockMetadata(x, y, z) & 3;
        int mask = shapeMask(world, x, y, z);
        if (mask != STRIPS[facing]) setBlockBounds(0, 0, 0, 1, 1, 1);
        else setStripBounds(facing);
    }

    private void setStripBounds(int facing) {
        float edge = (float) THICKNESS;
        setBlockBounds(facing == 3 ? 1 - edge : 0, 0, facing == 1 ? 1 - edge : 0,
                facing == 2 ? edge : 1, 1, facing == 0 ? edge : 1);
    }

    @Override public void setBlockBoundsForItemRender() { setStripBounds(0); }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB query,
                                        List boxes, Entity entity) {
        int mask = shapeMask(world, x, y, z);
        for (int remaining = mask; remaining != 0; remaining &= remaining - 1) {
            AxisAlignedBB box = cellBounds(Integer.numberOfTrailingZeros(remaining), x, y, z);
            if (query.intersectsWith(box)) boxes.add(box);
        }
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World world, int x, int y, int z, Vec3 start, Vec3 end) {
        MovingObjectPosition nearest = null;
        int mask = shapeMask(world, x, y, z);
        for (int remaining = mask; remaining != 0; remaining &= remaining - 1) {
            int cell = Integer.numberOfTrailingZeros(remaining);
            MovingObjectPosition hit = cellBounds(cell, x, y, z).calculateIntercept(start, end);
            if (hit == null) continue;
            int adjacent = adjacentCell(cell, hit.sideHit);
            if (adjacent >= 0 && (mask & 1 << adjacent) != 0) continue;
            if (nearest == null || hit.hitVec.squareDistanceTo(start) < nearest.hitVec.squareDistanceTo(start)) {
                nearest = new MovingObjectPosition(x, y, z, hit.sideHit, hit.hitVec);
            }
        }
        return nearest;
    }

    @Override @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) { return source.getIcon(side, sourceMeta); }

    @Override @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) { }

    public static class ItemWallCladding extends ItemBlock {
        public ItemWallCladding(Block block) { super(block); }

        @Override public String getItemStackDisplayName(ItemStack stack) {
            BlockWallCladding cladding = (BlockWallCladding) field_150939_a;
            String name = cladding.getUnlocalizedName() + ".name";
            if (StatCollector.canTranslate(name)) return StatCollector.translateToLocal(name);
            return StatCollector.translateToLocalFormatted("tile.mbo.wallCladding.format",
                    cladding.ingredient().getDisplayName());
        }
    }
}
