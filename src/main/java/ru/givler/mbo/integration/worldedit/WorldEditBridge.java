package ru.givler.mbo.integration.worldedit;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import ru.givler.mbo.block.BlockQuarterColumn;
import ru.givler.mbo.data.world.QuarterCubeData;
import ru.givler.mbo.waterlogging.WaterloggedWorldData;

/**
 * Состояние блока, которое MBO хранит не в блоке/тайле, а в данных мира:
 * вода внутри блока (waterlogged) и маска кубиков 1/8.
 *
 * WorldEdit вызывает эти методы через рефлексию (без зависимости от MBO при компиляции),
 * чтобы такие данные копировались, вставлялись и очищались вместе с блоками.
 * Сигнатуры менять нельзя без правки WorldEdit: com.sk89q.worldedit.forge.compat.AriamisExtraData.
 */
public final class WorldEditBridge {

    private WorldEditBridge() {}

    /** Маска сторон воды (биты: 1=-X 2=+X 4=-Y 8=+Y 16=-Z 32=+Z, 64 источник внутри, 128 открытый люк); 0 = сухой */
    public static int getWaterlogMask(World world, int x, int y, int z) {
        return WaterloggedWorldData.get(world).ingressMask(x, y, z) & 0xFF;
    }

    /** Маска кубиков 2x2x2 (бит ячейки: x | z<<1 | y<<2); 0 = нет данных в мире (одиночный кубик или не кубик) */
    public static int getCubeMask(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (!BlockQuarterColumn.isCube(block) || (meta & 8) == 0) return 0;
        return QuarterCubeData.mask(world, x, y, z, meta) & 0xFF;
    }

    /**
     * Приводит данные мира в позиции к указанным значениям. Вызывается после установки блока.
     * Нули очищают старые записи (иначе после //set, //move на месте остаются «призрачные» вода и кубики).
     */
    public static void apply(World world, int x, int y, int z, int waterlogMask, int cubeMask) {
        Block block = world.getBlock(x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        boolean multiCube = BlockQuarterColumn.isCube(block) && (meta & 8) != 0;
        QuarterCubeData.set(world, x, y, z, multiCube ? cubeMask & 0xFF : 0);

        WaterloggedWorldData water = WaterloggedWorldData.get(world);
        if (waterlogMask != 0) {
            water.restoreMask(world, x, y, z, (byte) waterlogMask);
        } else if (water.contains(x, y, z)) {
            water.set(world, x, y, z, false);
        }
    }
}
