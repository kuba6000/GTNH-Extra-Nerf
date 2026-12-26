package pl.kuba6000.gtnhextranerf.integration;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import cpw.mods.fml.common.registry.GameRegistry;
import ic2.api.item.ElectricItem;
import pl.kuba6000.gtnhextranerf.nether.LavaProximity;
import pl.kuba6000.gtnhextranerf.nether.NetherHeat;

@GameTestHolder("gtnhextranerftests")
public final class NetherHeatScenarios {

    private static final int CHUNK_RADIUS = 5;

    private NetherHeatScenarios() {}

    static ItemStack charged(String mod, String name, int eu) {
        ItemStack piece = new ItemStack(GameRegistry.findItem(mod, name));
        if (ElectricItem.manager.charge(piece, eu, Integer.MAX_VALUE, true, false) != eu)
            throw new AssertionError("Could not charge " + name);
        return piece;
    }

    /** Generated terrain exercises the section counters that the search relies on. */
    @GameTest(timeoutTicks = 1200)
    public static void searchFindsTheNearestNetherLava(GameTestHelper helper) {
        WorldServer nether = loadNether();
        Random random = new Random(42);
        int found = 0;
        for (int i = 0; i < 300; i++) {
            int x = random.nextInt(97) - 48, y = random.nextInt(126) + 1, z = random.nextInt(97) - 48;
            int expected = bruteForce(nether, x, y, z);
            int actual = LavaProximity.nearestSquared(nether, x, y, z);
            if (expected != actual)
                throw new AssertionError("At " + x + " " + y + " " + z + " expected " + expected + ", got " + actual);
            if (expected != LavaProximity.NONE) found++;
        }
        if (found == 0) throw new AssertionError("The sampled Nether has no lava");
        helper.succeed();
    }

    static WorldServer loadNether() {
        WorldServer nether = MinecraftServer.getServer()
            .worldServerForDimension(NetherHeat.NETHER);
        for (int x = -CHUNK_RADIUS; x <= CHUNK_RADIUS; x++)
            for (int z = -CHUNK_RADIUS; z <= CHUNK_RADIUS; z++) nether.theChunkProviderServer.loadChunk(x, z);
        return nether;
    }

    static int bruteForce(WorldServer world, int x, int y, int z) {
        int range = LavaProximity.RANGE, nearest = LavaProximity.NONE;
        for (int dx = -range; dx <= range; dx++)
            for (int dy = -range; dy <= range; dy++) for (int dz = -range; dz <= range; dz++) {
                int square = dx * dx + dy * dy + dz * dz;
                if (square > range * range || square >= nearest) continue;
                Block block = world.getBlock(x + dx, y + dy, z + dz);
                if (block == Blocks.lava || block == Blocks.flowing_lava) nearest = square;
            }
        return nearest;
    }
}
