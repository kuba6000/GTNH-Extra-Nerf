package pl.kuba6000.gtnhextranerf.integration;

import java.util.Arrays;
import java.util.Random;

import net.minecraft.world.WorldServer;

import org.apache.logging.log4j.LogManager;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import pl.kuba6000.gtnhextranerf.nether.LavaProximity;

/** Local measurement of the lava search on generated Nether terrain. */
@GameTestHolder("gtnhextranerfheatbench")
public final class NetherHeatBenchmark {

    private static final int POSITIONS = 2000;
    private static final int ROUNDS = 40;
    private static long sink;

    private NetherHeatBenchmark() {}

    @GameTest(timeoutTicks = 6000)
    public static void measure(GameTestHelper helper) {
        WorldServer nether = NetherHeatScenarios.loadNether();
        Random random = new Random(7);
        int[][] points = new int[POSITIONS][];
        // Air positions a player could stand in
        for (int i = 0; i < POSITIONS;) {
            int[] p = { random.nextInt(97) - 48, random.nextInt(120) + 4, random.nextInt(97) - 48 };
            if (nether.isAirBlock(p[0], p[1], p[2])) points[i++] = p;
        }
        int[] levels = new int[4];
        for (int[] p : points) {
            int d = LavaProximity.nearestSquared(nether, p[0], p[1], p[2]);
            levels[d <= 4 ? 3 : d <= 64 ? 2 : d <= 256 ? 1 : 0]++;
        }
        log("levels none/16/8/2: " + Arrays.toString(levels));
        report("search", nether, points, ROUNDS, false);
        report("brute force", nether, points, 3, true);
        log("sink " + sink);
        helper.succeed();
    }

    private static void report(String name, WorldServer world, int[][] points, int rounds, boolean brute) {
        long[] best = new long[points.length];
        Arrays.fill(best, Long.MAX_VALUE);
        long[] all = new long[points.length * (rounds - rounds / 2)];
        int n = 0;
        for (int r = 0; r < rounds; r++) for (int i = 0; i < points.length; i++) {
            int[] p = points[i];
            long start = System.nanoTime();
            sink += brute ? NetherHeatScenarios.bruteForce(world, p[0], p[1], p[2])
                : LavaProximity.nearestSquared(world, p[0], p[1], p[2]);
            long time = System.nanoTime() - start;
            best[i] = Math.min(best[i], time);
            if (r >= rounds / 2) all[n++] = time;
        }
        Arrays.sort(all);
        Arrays.sort(best);
        log(
            String.format(
                "%s ns: mean %.0f, median %d, p99 %d, max %d; slowest position at its best %d",
                name,
                Arrays.stream(all)
                    .average()
                    .orElse(0),
                all[all.length / 2],
                all[all.length * 99 / 100],
                all[all.length - 1],
                best[best.length - 1]));
    }

    private static void log(String line) {
        LogManager.getLogger("NetherHeatBenchmark")
            .info("HEATBENCH " + line);
    }
}
