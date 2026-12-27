package pl.kuba6000.gtnhextranerf.integration;

import java.util.Arrays;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings.GameType;
import net.minecraft.world.storage.SaveHandler;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.MultiplayerScenario;
import com.gtnewhorizons.horizonqa.api.MultiplayerTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import pl.kuba6000.gtnhextranerf.nether.NetherHeat;

/** Alice stands beside lava, Bob 40 blocks away from her without any. */
@GameTestHolder("gtnhextranerfmultiplayertests")
public final class NetherHeatMultiplayerScenarios {

    private static final int Y = 100;
    private static final int HALF = NetherHeat.LIMIT / 2;
    private static final int QUARTER = NetherHeat.LIMIT / 4;

    private NetherHeatMultiplayerScenarios() {}

    @GameTest(timeoutTicks = 6000)
    public static void everyPlayerHasTheirOwnHeat(GameTestHelper helper) {
        helper.assumeTrue(MultiplayerTest.isEnabled(), "Requires a multiplayer run");
        MultiplayerScenario scenario = MultiplayerTest.scenario(helper);
        EntityPlayerMP alice = scenario.client(0), bob = scenario.client(1);
        String a = alice.getCommandSenderName(), b = bob.getCommandSenderName();
        int[] start = new int[1];
        int[] saved = new int[1];
        scenario.server("enter the Nether", () -> {
            check(
                MinecraftServer.getServer()
                    .isDedicatedServer(),
                "Requires a dedicated server");
            WorldServer nether = NetherHeatScenarios.loadNether();
            for (WorldServer world : MinecraftServer.getServer().worldServers) {
                world.getGameRules()
                    .setOrCreateGameRule("doMobSpawning", "false");
                world.getGameRules()
                    .setOrCreateGameRule("naturalRegeneration", "false");
                world.getGameRules()
                    .setOrCreateGameRule("keepInventory", "false");
            }
            buildRoom(nether, 8);
            buildRoom(nether, 48);
            nether.setBlock(8, Y - 1, 9, Blocks.lava, 0, 2);
            for (String name : new String[] { a, b }) {
                player(name).setGameType(GameType.SURVIVAL);
                player(name).setHealth(20);
            }
            travel(a, NetherHeat.NETHER, 8.5, Y, 8.5);
            travel(b, NetherHeat.NETHER, 48.5, Y, 8.5);
            for (String name : new String[] { a, b }) stepTo(name, player(name).posX, 15.5);
        })
            .awaitServer("AngerMod's spawn protection ends", 2400, () -> {
                check(!player(a).capabilities.disableDamage, "Alice is protected");
                check(!player(b).capabilities.disableDamage, "Bob is protected");
            })
            .server("back to the middle", () -> {
                stepTo(a, 8.5, 8.5);
                stepTo(b, 48.5, 8.5);
                NetherHeat.setHeat(player(a), 0);
                NetherHeat.setHeat(player(b), 0);
                start[0] = ticks();
            })
            .awaitServer("ten seconds pass", 600, () -> check(ticks() - start[0] >= 200, "Waiting"))
            .server("both players heat up at their own rate", () -> {
                checkSeconds(start[0], NetherHeat.heat(player(a)), 2 * NetherHeat.AMBIENT_HEAT);
                checkSeconds(start[0], NetherHeat.heat(player(b)), NetherHeat.AMBIENT_HEAT);
                NetherHeat.setHeat(player(a), HALF);
                NetherHeat.setHeat(player(b), QUARTER);
            })
            .await(alice, "gtnhextranerf:heat_sees", (HALF + 1) + " " + (HALF + 1000) + " SCORCHING -1")
            .await(bob, "gtnhextranerf:heat_sees", (QUARTER + 1) + " " + (QUARTER + 1000) + " AMBIENT -1")
            .act(alice, "gtnhextranerf:heat_capture", "alice_half")
            .act(bob, "gtnhextranerf:heat_capture", "bob_quarter")
            .server("only Alice overheats", () -> {
                NetherHeat.setHeat(player(a), NetherHeat.LIMIT);
                player(a).setHealth(20);
                player(b).setHealth(20);
                start[0] = ticks();
            })
            .awaitServer("five seconds pass", 600, () -> check(ticks() - start[0] >= 100, "Waiting"))
            .server("half a heart per second, Alice only", () -> {
                float lost = 20 - player(a).getHealth();
                check(lost >= 4 && lost <= 6, "Alice lost " + lost + " health in five seconds");
                check(player(b).getHealth() == 20, "Bob must not be hurt");
            })
            .act(alice, "gtnhextranerf:heat_capture", "alice_overheating")
            .act(bob, "gtnhextranerf:heat_capture", "bob_unhurt")
            .server("Bob puts on a Quantum suit", () -> {
                String[] parts = { "Boots", "Legs", "Chestplate", "Helmet" };
                for (int slot = 0; slot < 4; slot++) player(b).inventory.armorInventory[slot] = NetherHeatScenarios
                    .charged("IC2", "itemArmorQuantum" + parts[slot], 20000);
                saved[0] = NetherHeat.heat(player(b));
            })
            .await(bob, "gtnhextranerf:heat_sees", (QUARTER + 1) + " " + HALF + " SHIELDED -1")
            .server("Alice leaves the Nether", () -> {
                check(NetherHeat.heat(player(b)) - saved[0] <= NetherHeat.AMBIENT_HEAT, "Quantum must stop the heat");
                Arrays.fill(player(b).inventory.armorInventory, null);
                player(a).worldObj.setBlockToAir(8, Y - 1, 9);
                // The login platform
                travel(a, 0, 0.5, 64, -4.5);
                player(a).setHealth(20);
                NetherHeat.setHeat(player(a), HALF);
                saved[0] = NetherHeat.heat(player(b));
                start[0] = ticks();
            })
            .awaitServer("ten seconds pass again", 600, () -> check(ticks() - start[0] >= 200, "Waiting"))
            .server("Alice cools down while Bob heats up", () -> {
                checkSeconds(start[0], HALF - NetherHeat.heat(player(a)), NetherHeat.COOLING);
                checkSeconds(start[0], NetherHeat.heat(player(b)) - saved[0], NetherHeat.AMBIENT_HEAT);
            })
            .await(alice, "gtnhextranerf:heat_sees", "1 " + (HALF - 1) + " AMBIENT 0")
            .await(bob, "gtnhextranerf:heat_sees", (QUARTER + 1) + " " + HALF + " AMBIENT -1")
            .act(alice, "gtnhextranerf:heat_capture", "alice_overworld")
            .server("the server saves the heat to the player file", () -> {
                EntityPlayerMP player = player(b);
                MinecraftServer.getServer()
                    .getConfigurationManager()
                    .saveAllPlayerData();
                int stored = ((SaveHandler) MinecraftServer.getServer()
                    .worldServerForDimension(0)
                    .getSaveHandler()).getPlayerNBT(player)
                        .getCompoundTag("ForgeData")
                        .getInteger("gtnhextranerf.netherHeat");
                check(stored == NetherHeat.heat(player), "Saved " + stored + " of " + NetherHeat.heat(player));
            })
            .server("Bob is about to die of heat", () -> {
                NetherHeat.setHeat(player(b), NetherHeat.LIMIT);
                player(b).setHealth(1);
            })
            .awaitServer("Bob dies", 200, () -> check(!player(b).isEntityAlive(), "Bob is alive"))
            .act(bob, "gtnhextranerf:heat_respawn")
            .awaitServer("Bob respawns", 200, () -> check(player(b).isEntityAlive(), "Bob is dead"))
            .server("death resets only Bob", () -> {
                check(NetherHeat.heat(player(b)) == 0, "Bob kept " + NetherHeat.heat(player(b)));
                check(NetherHeat.heat(player(a)) > 0, "Alice must keep her heat");
            })
            .await(bob, "gtnhextranerf:heat_sees", "0 0 AMBIENT 0")
            .succeed();
    }

    private static void buildRoom(WorldServer nether, int centerX) {
        for (int x = centerX - 9; x <= centerX + 9; x++)
            for (int y = Y - 9; y <= Y + 9; y++) for (int z = -1; z <= 17; z++) {
                boolean inside = Math.abs(x - centerX) < 3 && z > 5 && z < 17 && y >= Y && y < Y + 4;
                nether.setBlock(x, y, z, inside ? Blocks.air : Blocks.netherrack, 0, 2);
            }
    }

    private static void travel(String name, int dimension, double x, double y, double z) {
        WorldServer target = MinecraftServer.getServer()
            .worldServerForDimension(dimension);
        MinecraftServer.getServer()
            .getConfigurationManager()
            .transferPlayerToDimension(player(name), dimension, new Teleporter(target) {

                @Override
                public void placeInPortal(Entity entity, double fromX, double fromY, double fromZ, float yaw) {
                    entity.setLocationAndAngles(x, y, z, 0, 0);
                }
            });
    }

    private static void stepTo(String name, double x, double z) {
        player(name).playerNetServerHandler.setPlayerLocation(x, Y, z, 0, 0);
    }

    private static EntityPlayerMP player(String name) {
        return MinecraftServer.getServer()
            .getConfigurationManager()
            .func_152612_a(name);
    }

    private static int ticks() {
        return MinecraftServer.getServer()
            .getTickCounter();
    }

    /** The first and the last second may be cut off. */
    private static void checkSeconds(int start, int change, int perSecond) {
        int ticks = ticks() - start;
        check(
            change % perSecond == 0 && Math.abs(change / perSecond - ticks / 20) <= 1,
            change + " heat in " + ticks + " ticks at " + perSecond + " per second");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
