package pl.kuba6000.gtnhextranerf.integration;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;

import org.apache.logging.log4j.LogManager;

import com.gtnewhorizons.horizonqa.api.ManualSession;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import pl.kuba6000.gtnhextranerf.Config;
import pl.kuba6000.gtnhextranerf.items.MicaArmor;
import pl.kuba6000.gtnhextranerf.nether.NetherHeat;
import pl.kuba6000.gtnhextranerf.telemetry.ConsentPrompt;

/** An Overworld platform with a lit portal and coolant for trying the Nether heat by hand. */
@GameTestHolder(value = "gtnhextranerfheatlab", clientOnly = true)
public final class NetherHeatLab {

    private static final int X = 8;
    private static final int Z = 8;
    private static final int GROUND = 100;

    private NetherHeatLab() {}

    @ManualSession.Setup
    public static void prepare(ManualSession session) {
        WorldServer world = session.world();
        EntityPlayerMP viewer = session.player();
        Config.setTelemetryEnabled(false);
        ConsentPrompt.stop();
        viewer.closeScreen();
        FixtureWorld.loadAround(world, X, Z);
        world.setWorldTime(6000);
        world.getGameRules()
            .setOrCreateGameRule("doDaylightCycle", "false");
        world.getGameRules()
            .setOrCreateGameRule("keepInventory", "true");
        for (int x = X - 8; x <= X + 8; x++) for (int z = Z - 8; z <= Z + 8; z++) {
            for (int y = GROUND; y < GROUND + 8; y++) world.setBlock(x, y, z, Blocks.air, 0, 2);
            world.setBlock(x, GROUND - 1, z, Blocks.stonebrick, 0, 2);
        }
        for (int x = 0; x < 4; x++) for (int y = 0; y < 5; y++) if (x == 0 || x == 3 || y == 0 || y == 4)
            world.setBlock(X - 1 + x, GROUND + y, Z + 5, Blocks.obsidian, 0, 2);
        if (!Blocks.portal.func_150000_e(world, X, GROUND + 1, Z + 5))
            throw new IllegalStateException("The portal did not light");
        fillChest(world);
        viewer.setGameType(WorldSettings.GameType.SURVIVAL);
        viewer.setSpawnChunk(new ChunkCoordinates(X, GROUND, Z), true);
        viewer.playerNetServerHandler.setPlayerLocation(X + 0.5, GROUND, Z - 1.5, 0, 0);
        session.onTick(NetherHeatLab::adjustHeat);
        LogManager.getLogger("NetherHeatLab")
            .info("HEAT_LAB_READY");
    }

    private static void fillChest(WorldServer world) {
        world.setBlock(X - 4, GROUND, Z + 2, Blocks.chest, 0, 2);
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(X - 4, GROUND, Z + 2);
        ItemStack[] supplies = { new ItemStack(Items.snowball, 64), new ItemStack(Blocks.snow, 64),
            new ItemStack(Blocks.ice, 64), new ItemStack(Blocks.packed_ice, 64), new ItemStack(MicaArmor.HELMET),
            new ItemStack(MicaArmor.CHESTPLATE), new ItemStack(MicaArmor.LEGGINGS), new ItemStack(MicaArmor.BOOTS),
            new ItemStack(Items.blaze_rod).setStackDisplayName("Heat up (hold)"),
            new ItemStack(Items.ghast_tear).setStackDisplayName("Cool down (hold)"),
            new ItemStack(Items.diamond_pickaxe), new ItemStack(Blocks.stonebrick, 64),
            new ItemStack(Items.flint_and_steel), new ItemStack(Items.cooked_beef, 64) };
        for (int i = 0; i < supplies.length; i++) chest.setInventorySlotContents(i, supplies[i]);
        int slot = supplies.length;
        for (String tier : new String[] { "Nano", "Quantum" }) {
            for (String part : new String[] { "Helmet", "Chestplate", "Legs", "Boots" }) chest
                .setInventorySlotContents(slot++, NetherHeatScenarios.charged("IC2", "itemArmor" + tier + part, 60000));
        }
        chest.setInventorySlotContents(slot++, NetherHeatScenarios.charged("GraviSuite", "advNanoChestPlate", 60000));
        chest.setInventorySlotContents(slot, NetherHeatScenarios.charged("GraviSuite", "graviChestPlate", 60000));
    }

    private static void adjustHeat() {
        for (Object entry : MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList) {
            EntityPlayerMP player = (EntityPlayerMP) entry;
            ItemStack held = player.getHeldItem();
            if (held == null || !held.hasDisplayName()) continue;
            int change = held.getItem() == Items.blaze_rod ? NetherHeat.AMBIENT_HEAT
                : held.getItem() == Items.ghast_tear ? -NetherHeat.AMBIENT_HEAT : 0;
            // The last point is left to the game, which hides the bar when it cools the player completely
            if (change != 0)
                NetherHeat.setHeat(player, Math.max(1, Math.min(NetherHeat.LIMIT, NetherHeat.heat(player) + change)));
        }
    }
}
