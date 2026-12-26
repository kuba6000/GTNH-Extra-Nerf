package pl.kuba6000.gtnhextranerf.nether;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

/** Finds the nearest vanilla lava in loaded chunks around a block. */
public final class LavaProximity {

    /** The neighbouring sections cover every block within this distance. */
    public static final int RANGE = 8;
    /** Returned when no lava lies within {@link #RANGE}. */
    public static final int NONE = Integer.MAX_VALUE;

    /** Starts with the section the player stands in, whose lava rules out most of the others. */
    private static final int[] SECTION_ORDER = { 0, -1, 1 };

    private LavaProximity() {}

    /** Returns the squared distance to the nearest lava, or {@link #NONE}. */
    public static int nearestSquared(World world, int x, int y, int z) {
        int nearest = RANGE * RANGE + 1;
        for (int offsetX : SECTION_ORDER) {
            int chunkX = (x >> 4) + offsetX;
            int gapX = gap(x, chunkX);
            for (int offsetZ : SECTION_ORDER) {
                int chunkZ = (z >> 4) + offsetZ;
                int gapZ = gap(z, chunkZ);
                if (gapX * gapX + gapZ * gapZ >= nearest) continue;
                if (!world.getChunkProvider()
                    .chunkExists(chunkX, chunkZ)) continue;
                Chunk chunk = world.getChunkFromChunkCoords(chunkX, chunkZ);
                ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
                for (int offsetY : SECTION_ORDER) {
                    int sectionY = (y >> 4) + offsetY;
                    if (sectionY < 0 || sectionY >= sections.length) continue;
                    int gapY = gap(y, sectionY);
                    if (gapX * gapX + gapY * gapY + gapZ * gapZ >= nearest) continue;
                    ExtendedBlockStorage section = sections[sectionY];
                    // Lava ticks randomly, so the game's own counter rules out most sections without reading blocks
                    if (section == null || !section.getNeedsRandomTick()) continue;
                    nearest = nearestInSection(
                        section,
                        x - (chunkX << 4),
                        y - (sectionY << 4),
                        z - (chunkZ << 4),
                        nearest);
                }
            }
        }
        return nearest > RANGE * RANGE ? NONE : nearest;
    }

    private static int nearestInSection(ExtendedBlockStorage section, int x, int y, int z, int nearest) {
        for (int blockY = 0; blockY < 16; blockY++) {
            int squareY = (blockY - y) * (blockY - y);
            if (squareY >= nearest) continue;
            for (int blockZ = 0; blockZ < 16; blockZ++) {
                int squareYZ = squareY + (blockZ - z) * (blockZ - z);
                if (squareYZ >= nearest) continue;
                for (int blockX = 0; blockX < 16; blockX++) {
                    int square = squareYZ + (blockX - x) * (blockX - x);
                    if (square < nearest && isLava(section.getBlockByExtId(blockX, blockY, blockZ))) nearest = square;
                }
            }
        }
        return nearest;
    }

    /** Distance along one axis from a coordinate to the closest block of a section. */
    private static int gap(int coordinate, int section) {
        int first = section << 4;
        return Math.max(0, Math.max(first - coordinate, coordinate - first - 15));
    }

    private static boolean isLava(Block block) {
        return block == Blocks.lava || block == Blocks.flowing_lava;
    }
}
