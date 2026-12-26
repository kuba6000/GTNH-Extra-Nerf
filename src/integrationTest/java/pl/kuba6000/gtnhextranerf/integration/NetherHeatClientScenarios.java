package pl.kuba6000.gtnhextranerf.integration;

import java.util.Arrays;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityMinecartEmpty;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings.GameType;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enchants.EnchantmentHazmat;
import ic2.api.item.ElectricItem;
import pl.kuba6000.gtnhextranerf.items.MicaArmor;
import pl.kuba6000.gtnhextranerf.nether.NetherHeat;

@GameTestHolder(value = "gtnhextranerftests", clientOnly = true)
public final class NetherHeatClientScenarios {

    private static final int X = 8;
    private static final int Y = 100;
    private static final int Z = 8;

    private NetherHeatClientScenarios() {}

    @GameTest(template = "native_fixture", timeoutTicks = 3600)
    public static void netherHeatsAndTheOverworldCools(GameTestHelper helper) {
        int[] waited = new int[1];
        int[] startTick = new int[1];
        IronBathScenarios.prepareClientView(helper)
            .server("enter the Nether", () -> {
                EntityPlayerMP player = player();
                double x = player.posX, y = player.posY, z = player.posZ;
                GameType mode = player.theItemInWorldManager.getGameType();
                helper.afterTest(() -> {
                    NetherHeat.setHeat(player(), 0);
                    if (player().dimension != 0) travel(0, x, y, z);
                    player().setGameType(mode);
                });
                buildRoom(NetherHeatScenarios.loadNether());
                travel(NetherHeat.NETHER, X + 0.5, Y, Z + 0.5);
                player.setGameType(GameType.SURVIVAL);
            })
            .awaitServer(
                "heat rises on its own",
                () -> check(NetherHeat.heat(player()) > 2 * NetherHeat.AMBIENT_HEAT, "The Nether is not heating"))
            .server("the closest lava doubles the heat, ice stops the ambient half", () -> {
                EntityPlayerMP player = player();
                check(gain(player) == 2 * NetherHeat.AMBIENT_HEAT, "Lava beside the player must double the heat");
                player.inventory.setInventorySlotContents(9, new ItemStack(Blocks.ice, 2));
                check(gain(player) == NetherHeat.AMBIENT_HEAT, "Ice must absorb the ambient heat");
                check(player.inventory.getStackInSlot(9).stackSize == 1, "One ice block must melt per second");
                gain(player);
                check(player.inventory.getStackInSlot(9) == null, "The last ice block must melt");
                player.inventory.setInventorySlotContents(9, new ItemStack(Blocks.packed_ice, 1));
                player.inventory.setInventorySlotContents(10, new ItemStack(Blocks.snow, 3));
                player.inventory.setInventorySlotContents(11, new ItemStack(Items.snowball, 8));
                for (int second = 0; second < 4; second++)
                    check(gain(player) == NetherHeat.AMBIENT_HEAT, "Snowballs, snow and packed ice must cool");
                check(gain(player) == 2 * NetherHeat.AMBIENT_HEAT, "A single snow block is too little to cool");
                check(player.inventory.getStackInSlot(10).stackSize == 1, "The spare snow block must stay");
                MicaArmor[] suit = { MicaArmor.BOOTS, MicaArmor.LEGGINGS, MicaArmor.CHESTPLATE, MicaArmor.HELMET };
                for (int i = 0; i < suit.length; i++) player.inventory.armorInventory[i] = new ItemStack(suit[i]);
                check(gain(player) == NetherHeat.AMBIENT_HEAT, "A full mica suit must halve the heat");
                player.inventory.mainInventory[9] = new ItemStack(Blocks.ice);
                for (int second = 0; second < 2; second++)
                    check(gain(player) == 16, "One ice block must last two seconds in mica");
                player.inventory.armorInventory[0] = null;
                check(gain(player) == 2 * NetherHeat.AMBIENT_HEAT, "An incomplete suit must not help");
                Arrays.fill(player.inventory.armorInventory, null);
                checkPoweredArmor(player);
            })
            .awaitClient("the Quantum helmet reaches the client", client -> {
                ItemStack helmet = Minecraft.getMinecraft().thePlayer.inventory.armorInventory[3];
                check(
                    helmet != null && helmet.getItem() == GameRegistry.findItem("IC2", "itemArmorQuantumHelmet"),
                    "Waiting for Quantum armor");
            })
            .capture("shielded")
            .server("remove Quantum armor", () -> {
                EntityPlayerMP player = player();
                Arrays.fill(player.inventory.armorInventory, null);
                NetherHeat.setHeat(player, NetherHeat.LIMIT / 2);
            })
            .awaitClient("the bar has been drawn", client -> check(++waited[0] > 100, "Waiting for rendering"))
            .capture("half_bar")
            .server("a full bar hurts", () -> {
                EntityPlayerMP player = player();
                float health = player.getHealth();
                NetherHeat.setHeat(player, NetherHeat.LIMIT);
                player.hurtResistantTime = 0;
                NetherHeat.update(player);
                check(player.getHealth() == health - 1, "Overheating must deal half a heart");
                check(NetherHeat.heat(player) == NetherHeat.LIMIT, "Heat must stop at its limit");
                for (String chestplate : new String[] { "advNanoChestPlate", "graviChestPlate" }) {
                    ItemStack worn = NetherHeatScenarios.charged("GraviSuite", chestplate, 20000);
                    player.inventory.armorInventory[2] = worn;
                    player.setHealth(player.getMaxHealth());
                    player.hurtResistantTime = 0;
                    NetherHeat.update(player);
                    check(player.getHealth() == player.getMaxHealth() - 1, chestplate + " must not absorb the heat");
                    check(ElectricItem.manager.getCharge(worn) == 20000, chestplate + " must not lose energy");
                }
                player.inventory.armorInventory[2] = null;
            })
            .awaitClient("the glow has faded in", client -> check(++waited[0] > 160, "Waiting for rendering"))
            .capture("overheating")
            .server("time to overheat", () -> {
                EntityPlayerMP player = player();
                checkTimes(player);
                NetherHeat.setHeat(player, 0);
                player.worldObj.setBlock(X, Y - 1, Z, Blocks.netherrack);
                EntityMinecartEmpty cart = new EntityMinecartEmpty(player.worldObj, X + 0.5, Y + 0.5, Z + 0.5);
                player.worldObj.spawnEntityInWorld(cart);
                player.mountEntity(cart);
                startTick[0] = MinecraftServer.getServer()
                    .getTickCounter();
            })
            .awaitServer("ten seconds pass in a minecart", () -> check(elapsed(startTick) >= 200, "Waiting"))
            .server("riding does not change the heat", () -> {
                EntityPlayerMP player = player();
                check(player.ridingEntity != null, "The player left the minecart");
                checkSeconds(elapsed(startTick), NetherHeat.heat(player), NetherHeat.AMBIENT_HEAT);
                Entity cart = player.ridingEntity;
                player.mountEntity(null);
                cart.setDead();
            })
            .server("leave", () -> {
                travel(0, 0.5, 120, 0.5);
                EntityPlayerMP player = player();
                player.worldObj.setBlock(0, 119, 0, Blocks.stone);
                NetherHeat.setHeat(player, NetherHeat.LIMIT);
                int seconds = 0;
                for (; NetherHeat.heat(player) > 0; seconds++) NetherHeat.update(player);
                check(seconds == 120, "A full bar cooled down in " + seconds + " seconds");
                NetherHeat.setHeat(player, NetherHeat.LIMIT);
                startTick[0] = MinecraftServer.getServer()
                    .getTickCounter();
            })
            .awaitServer("ten seconds pass", () -> check(elapsed(startTick) >= 200, "Waiting"))
            .server(
                "the game cools the player once per second",
                () -> checkSeconds(
                    elapsed(startTick),
                    NetherHeat.LIMIT - NetherHeat.heat(player()),
                    NetherHeat.COOLING))
            .server("leave the End", () -> {
                EntityPlayerMP old = player();
                old.worldObj.setBlockToAir(0, 119, 0);
                int heat = NetherHeat.heat(old);
                NetHandlerPlayServer connection = old.playerNetServerHandler;
                connection.playerEntity = MinecraftServer.getServer()
                    .getConfigurationManager()
                    .respawnPlayer(old, 0, true);
                check(connection.playerEntity != old, "The player entity must be replaced");
                check(heat > 0 && NetherHeat.heat(connection.playerEntity) == heat, "Leaving the End must keep heat");
            })
            .server("respawn", () -> {
                EntityPlayerMP dead = player();
                NetHandlerPlayServer connection = dead.playerNetServerHandler;
                connection.playerEntity = MinecraftServer.getServer()
                    .getConfigurationManager()
                    .respawnPlayer(dead, 0, false);
                check(NetherHeat.heat(connection.playerEntity) == 0, "A respawned player must start cool");
            })
            .succeed();
    }

    /** Counts the seconds until a full bar for every suit and a stack of each coolant, away from lava. */
    private static void checkTimes(EntityPlayerMP player) {
        for (int x = X - 9; x <= X + 9; x++) for (int y = Y - 9; y <= Y + 9; y++)
            for (int z = Z - 9; z <= Z + 9; z++) player.worldObj.setBlock(x, y, z, Blocks.air, 0, 2);
        ItemStack[] armor = player.inventory.armorInventory;
        checkTimes(player, "no suit", 300, 308, 332, 364, 428);
        MicaArmor[] mica = { MicaArmor.BOOTS, MicaArmor.LEGGINGS, MicaArmor.CHESTPLATE, MicaArmor.HELMET };
        for (int slot = 0; slot < mica.length; slot++) armor[slot] = new ItemStack(mica[slot]);
        checkTimes(player, "mica", 600, 616, 664, 728, 856);
        equip(armor, "Nano");
        checkTimes(player, "Nano", 2400, 2464, 2656, 2912, 3424);
        Arrays.fill(armor, null);
    }

    private static void checkTimes(EntityPlayerMP player, String suit, int... expected) {
        ItemStack[] coolants = { null, new ItemStack(Items.snowball, 64), new ItemStack(Blocks.snow, 64),
            new ItemStack(Blocks.ice, 64), new ItemStack(Blocks.packed_ice, 64) };
        for (int i = 0; i < coolants.length; i++) {
            Arrays.fill(player.inventory.mainInventory, null);
            player.inventory.mainInventory[9] = coolants[i];
            NetherHeat.setHeat(player, 0);
            int seconds = 0;
            for (; NetherHeat.heat(player) < NetherHeat.LIMIT; seconds++) {
                NetherHeat.update(player);
                for (ItemStack piece : player.inventory.armorInventory)
                    if (piece != null) ElectricItem.manager.charge(piece, 160, Integer.MAX_VALUE, true, false);
            }
            check(seconds == expected[i], suit + " with coolant " + i + " lasted " + seconds + " seconds");
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void checkPoweredArmor(EntityPlayerMP player) {
        ItemStack[] armor = player.inventory.armorInventory;
        armor[0] = new ItemStack(Items.leather_boots);
        armor[1] = new ItemStack(Items.leather_leggings);
        armor[2] = new ItemStack(Items.leather_chestplate);
        armor[3] = new ItemStack(Items.leather_helmet);
        for (ItemStack piece : armor) piece.addEnchantment(EnchantmentHazmat.INSTANCE, 1);
        check(gain(player) == 64, "Hazmat must not protect against Nether heat");

        equip(armor, "Nano");
        check(gain(player) == 8, "Nano must reduce both sources of heat eightfold");
        for (ItemStack piece : armor)
            check(ElectricItem.manager.getCharge(piece) == 19840, "Expected 160 EU per piece");
        armor[2] = NetherHeatScenarios.charged("GraviSuite", "advNanoChestPlate", 20000);
        player.inventory.mainInventory[9] = new ItemStack(Blocks.ice);
        for (int second = 0; second < 8; second++)
            check(gain(player) == 4, "One ice block must last eight seconds in Nano");
        check(gain(player) == 8, "The ice must run out");

        equip(armor, "Quantum");
        armor[0] = NetherHeatScenarios.charged("IC2", "itemArmorNanoBoots", 160);
        check(gain(player) == 8, "Mixed armor must use the Nano rate");
        check(gain(player) == 64, "A discharged piece must disable the suit");
        check(ElectricItem.manager.getCharge(armor[3]) == 19840, "A disabled suit must not drain power");
        armor[0] = NetherHeatScenarios.charged("IC2", "itemArmorQuantumBoots", 20000);
        player.inventory.mainInventory[9] = new ItemStack(Blocks.ice);
        check(gain(player) == 0, "Quantum must preserve accumulated heat");
        armor[2] = NetherHeatScenarios.charged("GraviSuite", "graviChestPlate", 20000);
        NetherHeat.setHeat(player, NetherHeat.LIMIT);
        player.hurtResistantTime = 0;
        float health = player.getHealth();
        NetherHeat.update(player);
        check(player.getHealth() == health, "GraviChestPlate must prevent overheating damage");
        check(ElectricItem.manager.getCharge(armor[2]) == 19840, "GraviChestPlate must consume energy");
        check(player.inventory.mainInventory[9] != null, "Quantum must leave the ice untouched");
        player.inventory.mainInventory[9] = null;
    }

    private static void equip(ItemStack[] armor, String tier) {
        String[] parts = { "Boots", "Legs", "Chestplate", "Helmet" };
        for (int slot = 0; slot < parts.length; slot++)
            armor[slot] = NetherHeatScenarios.charged("IC2", "itemArmor" + tier + parts[slot], 20000);
    }

    private static int elapsed(int[] startTick) {
        return MinecraftServer.getServer()
            .getTickCounter() - startTick[0];
    }

    /** The first and the last second may be cut off. */
    private static void checkSeconds(int ticks, int change, int perSecond) {
        check(
            change % perSecond == 0 && Math.abs(change / perSecond - ticks / 20) <= 1,
            change + " heat in " + ticks + " ticks at " + perSecond + " per second");
    }

    private static int gain(EntityPlayerMP player) {
        int before = NetherHeat.heat(player);
        NetherHeat.update(player);
        return NetherHeat.heat(player) - before;
    }

    /** A closed room with one contained lava block two blocks from the player. */
    private static void buildRoom(WorldServer nether) {
        for (int x = X - 4; x <= X + 4; x++) for (int y = Y - 2; y <= Y + 5; y++) for (int z = Z - 4; z <= Z + 4; z++) {
            boolean inside = Math.abs(x - X) < 3 && Math.abs(z - Z) < 3 && y >= Y && y < Y + 4;
            nether.setBlock(x, y, z, inside ? Blocks.air : Blocks.netherrack, 0, 2);
        }
        nether.setBlock(X, Y - 1, Z + 1, Blocks.lava, 0, 2);
    }

    private static void travel(int dimension, double x, double y, double z) {
        WorldServer target = MinecraftServer.getServer()
            .worldServerForDimension(dimension);
        MinecraftServer.getServer()
            .getConfigurationManager()
            .transferPlayerToDimension(player(), dimension, new Teleporter(target) {

                @Override
                public void placeInPortal(Entity entity, double fromX, double fromY, double fromZ, float yaw) {
                    entity.setLocationAndAngles(x, y, z, 0, 0);
                }
            });
    }

    private static EntityPlayerMP player() {
        return (EntityPlayerMP) MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList.get(0);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
