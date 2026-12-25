package pl.kuba6000.gtnhextranerf.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.gtnewhorizons.horizonqa.HorizonQAProperties;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.ManualSession;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;
import com.mojang.authlib.GameProfile;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.util.GTOreDictUnificator;
import pl.kuba6000.gtnhextranerf.Config;
import pl.kuba6000.gtnhextranerf.machines.AluminiumElectrolysisCell;
import pl.kuba6000.gtnhextranerf.machines.IronBathFurnace;
import pl.kuba6000.gtnhextranerf.machines.MTEElectrolysisCell;
import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell;
import pl.kuba6000.gtnhextranerf.progression.MachineProgression;
import pl.kuba6000.gtnhextranerf.progression.ProgressionTier;
import pl.kuba6000.gtnhextranerf.telemetry.ConsentPrompt;

/** Walkable laboratory with nine prepared electrolysis cells and a pad for building a tenth. */
@GameTestHolder(value = "gtnhextranerfcelllab", clientOnly = true)
public final class ElectrolysisCellLab {

    private static final Logger LOG = LogManager.getLogger("ElectrolysisCellLab");
    private static final int FLOOR = 99;
    private static final int GROUND = FLOOR + 1;
    private static final int CONTROLLER_Y = GROUND + 1;
    private static final int FIRST_X = 2000;
    private static final int FIRST_Z = 100;
    private static final int COLUMNS = 5;
    private static final int COLUMN_STEP = 13;
    private static final int ROW_STEP = 18;
    private static final int MIN_X = FIRST_X - 9;
    private static final int MAX_X = FIRST_X + (COLUMNS - 1) * COLUMN_STEP + 9;
    private static final int MIN_Z = FIRST_Z - 14;
    private static final int MAX_Z = FIRST_Z + ROW_STEP + 8;
    private static final double SPAWN_X = FIRST_X + (COLUMNS / 2) * COLUMN_STEP + 0.5;
    private static final double SPAWN_Z = FIRST_Z - 8.5;
    private static final int MEASURED_TICKS = 400;
    private static final int MV = 2, HV = 3, EV = 4;

    private ElectrolysisCellLab() {}

    @ManualSession.Setup
    public static void prepare(ManualSession session) {
        EntityPlayerMP viewer = session.player();
        double x = viewer.posX, y = viewer.posY, z = viewer.posZ;
        session.onClose(() -> {
            viewer.closeScreen();
            viewer.setPositionAndUpdate(x, y, z);
        });
        List<Station> stations = build(session.world(), viewer);
        long started = session.world()
            .getTotalWorldTime();
        session.onTick(() -> {
            for (Station station : stations) station.tick();
            if (session.world()
                .getTotalWorldTime() - started != MEASURED_TICKS + 20) return;
            for (Station station : stations) LOG.info("{}: {}", station.setup.title, station.summary());
            LOG.info("CELL_LAB_READY clientAutomationEnabled={}", HorizonQAProperties.clientAutomationEnabled());
        });
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 3600)
    public static void everySetupBehavesAsLabelled(GameTestHelper helper) {
        List<Station> stations = new ArrayList<>();
        int[] waited = new int[1];
        IronBathScenarios.prepareClientView(helper)
            .server("build the laboratory", () -> {
                EntityPlayerMP viewer = player();
                WorldServer world = helper.getWorld();
                double x = viewer.posX, y = viewer.posY, z = viewer.posZ;
                WorldSettings.GameType mode = viewer.theItemInWorldManager.getGameType();
                helper.afterTest(() -> {
                    viewer.setGameType(mode);
                    viewer.setPositionAndUpdate(x, y, z);
                    clear(world);
                });
                stations.addAll(build(world, viewer));
                helper.onEachTick("laboratory supplies and readouts", () -> stations.forEach(Station::tick));
                view(viewer, SPAWN_X, GROUND + 9, FIRST_Z - 13, 25);
            })
            .awaitClient("chunks have been drawn", client -> check(++waited[0] > 160, "Waiting for chunk rendering"))
            .capture("lab-overview")
            .server(
                "stand in front of the even mixture",
                () -> view(player(), station(2).x + 3.5, GROUND, FIRST_Z - 6, 5))
            .withinTicks(1200)
            .awaitServer("the fed cells hold their mixtures at the documented cost", () -> {
                for (int index = 1; index <= 5; index++) {
                    Station station = stations.get(index);
                    check(station.measuredCost > 0, "Waiting for a measurement of " + station.setup.title);
                    double expected = documentedCost(station);
                    check(
                        Math.abs(station.measuredCost / expected - 1) < 0.03,
                        station.setup.title + " measured " + station.measuredCost + ", documented " + expected);
                }
            })
            .capture("lab-readouts")
            .server("check the paused cells, then start them", () -> {
                for (int index = 6; index <= 8; index++) {
                    Station station = stations.get(index);
                    check(
                        station.cell()
                            .temperature() == station.setup.temperature,
                        "Paused cell changed");
                    station.controller.enableWorking();
                }
            })
            .withinTicks(2400)
            .awaitServer("the paused cells show their labelled behaviour", () -> {
                check(
                    stations.get(6)
                        .cell()
                        .status() == ElectrolysisCell.Status.SHORT_CIRCUIT,
                    "Metal has not reached the anodes");
                check(
                    stations.get(7)
                        .cell()
                        .isMolten(),
                    "Frozen bath has not melted");
                check(
                    stations.get(8)
                        .cell()
                        .powder() < stations.get(8).setup.powder,
                    "Powder does not dissolve");
            })
            .server("reset the frozen bath with its button", () -> {
                Station station = stations.get(7);
                helper.getWorld()
                    .setBlockMetadataWithNotify(station.x - 4, GROUND + 1, station.z - 4, 4 | 8, 3);
            })
            .awaitServer("the button restored the setup", () -> {
                Station station = stations.get(7);
                check(
                    !station.cell()
                        .isMolten() && !station.controller.isAllowedToWork(),
                    "Reset did not restore the frozen bath");
            })
            .server("look at the second row", () -> view(player(), SPAWN_X, GROUND + 9, FIRST_Z + 6, 30))
            .awaitClient("the second row has been drawn", client -> check(++waited[0] > 260, "Waiting for rendering"))
            .capture("lab-second-row")
            .client(
                "release the pointer",
                client -> Minecraft.getMinecraft()
                    .displayGuiScreen(null))
            .succeed();
    }

    private static double documentedCost(Station station) {
        double share = station.cell()
            .aluminaFraction();
        double excess = Math.max(0, share - 0.5);
        return ElectrolysisCell.BASE_EU_PER_INGOT * (1 + share + 16 * excess * excess * excess)
            * Math.pow(2, station.setup.electrolysisTier - MV);
    }

    private static Point station(int index) {
        return new Point(FIRST_X + index % COLUMNS * COLUMN_STEP, FIRST_Z + index / COLUMNS * ROW_STEP);
    }

    private static List<Station> build(WorldServer world, EntityPlayerMP viewer) {
        Config.setTelemetryEnabled(false);
        ConsentPrompt.stop();
        viewer.closeScreen();
        for (ProgressionTier tier : ProgressionTier.values()) MachineProgression.certify(world, tier);
        world.setWorldTime(6000);
        world.getGameRules()
            .setOrCreateGameRule("doDaylightCycle", "false");
        for (int x = MIN_X >> 4; x <= MAX_X >> 4; x++)
            for (int z = MIN_Z >> 4; z <= MAX_Z >> 4; z++) world.getChunkProvider()
                .loadChunk(x, z);
        clear(world);
        for (int x = MIN_X; x <= MAX_X; x++) for (int z = MIN_Z; z <= MAX_Z; z++) {
            boolean light = x % 6 == 0 && z % 6 == 0;
            world.setBlock(x, FLOOR, z, light ? Blocks.glowstone : Blocks.stained_hardened_clay, light ? 0 : 9, 2);
            if (x == MIN_X || x == MAX_X || z == MIN_Z || z == MAX_Z)
                world.setBlock(x, GROUND, z, Blocks.iron_bars, 0, 2);
        }
        FakePlayer placer = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "CellLaboratory"));
        List<Station> stations = new ArrayList<>();
        for (Setup setup : setups()) stations.add(new Station(world, placer, station(stations.size()), setup));
        buildPad(world, station(stations.size()));

        viewer.setGameType(WorldSettings.GameType.CREATIVE);
        viewer.setSpawnChunk(new ChunkCoordinates((int) SPAWN_X, GROUND, (int) SPAWN_Z), true);
        viewer.playerNetServerHandler.setPlayerLocation(SPAWN_X, GROUND, SPAWN_Z, 0, 0);
        return stations;
    }

    private static Setup[] setups() {
        return new Setup[] {
            new Setup("01 COLD START", "Empty and cold", "Add 128 cryolite", "to the bus").heating(HV, 2)
                .electrolysis(MV, 8),
            new Setup("02 25% ALUMINA", "Fast, cheap EU", "Eats cryolite", "Auto-fed").fed(180, 540)
                .heating(HV, 2)
                .electrolysis(MV, 8),
            new Setup("03 50% ALUMINA", "Natural balance", "1:1 dust mix", "Auto-fed").fed(360, 360)
                .heating(HV, 2)
                .electrolysis(MV, 8),
            new Setup("04 75% ALUMINA", "Saves cryolite", "Costs more EU", "Auto-fed").fed(540, 180)
                .heating(HV, 2)
                .electrolysis(MV, 8),
            new Setup("05 90% ALUMINA", "Too much alumina", "Wastes EU", "Auto-fed").fed(648, 72)
                .heating(HV, 2)
                .electrolysis(MV, 8),
            new Setup("06 EV, 16 AMPS", "Very fast", "4x EU per ingot", "Auto-fed").fed(360, 360)
                .heating(HV, 4)
                .electrolysis(EV, 16),
            new Setup("07 SHORT CIRCUIT", "Outlet is full", "Turn it on, wait", "Add tank to fix")
                .bath(300, 300, 0, 1270)
                .paused(17400)
                .blockedOutlet()
                .heating(HV, 2)
                .electrolysis(MV, 8),
            new Setup("08 FROZEN BATH", "Turn it on", "Floor hatch", "melts it").bath(200, 400, 0, 900)
                .paused(3000)
                .heating(HV, 2)
                .electrolysis(MV, 8),
            new Setup("09 LOOSE POWDER", "Weak heating", "Turn it on, then", "add floor amps").bath(400, 250, 300, 1120)
                .paused(0)
                .heating(HV, 1)
                .electrolysis(MV, 4) };
    }

    private static void buildPad(WorldServer world, Point point) {
        for (int x = -4; x <= 4; x++)
            for (int z = 0; z < 5; z++) world.setBlock(point.x + x, FLOOR, point.z + z, Blocks.quartz_block, 0, 2);
        ItemStack projector = new ItemStack(
            GameRegistry.findItem("structurelib", "item.structurelib.constructableTrigger"));
        chest(
            world,
            point.x - 3,
            point.z - 4,
            AluminiumElectrolysisCell.controller(),
            projector,
            IronBathFurnace.casing(0, 64),
            IronBathFurnace.casing(0, 64),
            IronBathFurnace.casing(1, 64),
            new ItemStack(GregTechAPI.sBlockCasings2, 32, 0),
            GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Steel, 8),
            ItemList.Casing_Refined_Graphite.get(16),
            new ItemStack(GregTechAPI.sBlockCasings5, 16, 0),
            ItemList.Hatch_Input_Bus_MV.get(1),
            ItemList.Hatch_Output_MV.get(1),
            ItemList.Hatch_AutoMaintenance.get(1),
            ItemList.DebugEnergyHatch.get(4),
            ItemList.Hatch_Energy_MV.get(4),
            ItemList.Super_Tank_HV.get(1),
            dust(Materials.Cryolite, 64),
            dust(Materials.Cryolite, 64),
            dust(Materials.Aluminiumoxide, 64),
            dust(Materials.Aluminiumoxide, 64));
        sign(world, point.x + 3, point.z - 4, "10 BUILD IT", "Parts in chest", "Controller goes", "1 above floor");
    }

    private static void clear(WorldServer world) {
        for (int x = MIN_X; x <= MAX_X; x++)
            for (int z = MIN_Z; z <= MAX_Z; z++) for (int y = FLOOR; y <= CONTROLLER_Y + 4; y++) {
                if (world.isAirBlock(x, y, z)) continue;
                world.removeTileEntity(x, y, z);
                world.setBlock(x, y, z, Blocks.air, 0, 2);
            }
    }

    private static void view(EntityPlayerMP viewer, double x, double y, double z, float pitch) {
        viewer.capabilities.isFlying = true;
        viewer.sendPlayerAbilities();
        viewer.playerNetServerHandler.setPlayerLocation(x, y, z, 0, pitch);
    }

    private static EntityPlayerMP player() {
        return (EntityPlayerMP) MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList.get(0);
    }

    private static ItemStack dust(Materials material, int amount) {
        return GTOreDictUnificator.get(OrePrefixes.dust, material, amount);
    }

    private static void chest(WorldServer world, int x, int z, ItemStack... supplies) {
        world.setBlock(x, GROUND, z, Blocks.chest, 2, 3);
        TileEntityChest chest = (TileEntityChest) world.getTileEntity(x, GROUND, z);
        for (int slot = 0; slot < supplies.length; slot++) {
            check(supplies[slot] != null && supplies[slot].getItem() != null, "Missing supply " + slot);
            chest.setInventorySlotContents(slot, supplies[slot]);
        }
    }

    /** Signs stand one block up so that they stay readable above the chests. */
    private static void sign(WorldServer world, int x, int z, String... lines) {
        if (world.getBlock(x, GROUND + 1, z) != Blocks.standing_sign) {
            world.setBlock(x, GROUND, z, Blocks.stonebrick, 0, 3);
            world.setBlock(x, GROUND + 1, z, Blocks.standing_sign, 8, 3);
        }
        TileEntitySign sign = (TileEntitySign) world.getTileEntity(x, GROUND + 1, z);
        for (int line = 0; line < 4; line++) sign.signText[line] = line < lines.length ? lines[line] : "";
        world.markBlockForUpdate(x, GROUND + 1, z);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Point {

        private final int x;
        private final int z;

        private Point(int x, int z) {
            this.x = x;
            this.z = z;
        }
    }

    private static final class Setup {

        private final String title;
        private final String[] lines;
        private double alumina;
        private double cryolite;
        private double powder;
        private double temperature = ElectrolysisCell.AMBIENT_TEMPERATURE;
        private double aluminium;
        private boolean fed;
        private boolean paused;
        private boolean blocked;
        private int heatingTier;
        private int heatingAmps;
        private int electrolysisTier;
        private int electrolysisAmps;

        private Setup(String title, String... notes) {
            this.title = title;
            lines = new String[] { title, notes[0], notes[1], notes[2] };
        }

        private Setup bath(double alumina, double cryolite, double powder, double temperature) {
            this.alumina = alumina;
            this.cryolite = cryolite;
            this.powder = powder;
            this.temperature = temperature;
            return this;
        }

        private Setup fed(double alumina, double cryolite) {
            fed = true;
            return bath(alumina, cryolite, 0, 1270);
        }

        private Setup paused(double aluminium) {
            this.aluminium = aluminium;
            paused = true;
            return this;
        }

        private Setup blockedOutlet() {
            blocked = true;
            return this;
        }

        private Setup heating(int tier, int amps) {
            heatingTier = tier;
            heatingAmps = amps;
            return this;
        }

        private Setup electrolysis(int tier, int amps) {
            electrolysisTier = tier;
            electrolysisAmps = amps;
            return this;
        }
    }

    private static final class Station {

        private final WorldServer world;
        private final FakePlayer placer;
        private final int x;
        private final int z;
        private final Setup setup;
        private final BaseMetaTileEntity controller;
        private final MTEElectrolysisCell machine;
        private final IInventory input;
        private final MTEHatchOutput output;
        private boolean untouched;
        private boolean pressed;
        private int ticks;
        private double measuredLitres;
        private double measuredEnergy;
        private double measuredCost;
        private double ingotsPerMinute;

        private Station(WorldServer world, FakePlayer placer, Point point, Setup setup) {
            this.world = world;
            this.placer = placer;
            this.setup = setup;
            x = point.x;
            z = point.z;
            controller = place(AluminiumElectrolysisCell.controller(), 0, 0, 0);
            machine = (MTEElectrolysisCell) controller.getMetaTileEntity();
            machine.construct(AluminiumElectrolysisCell.controller(), false);
            input = (IInventory) place(ItemList.Hatch_Input_Bus_HV.get(1), 1, 0, 0).getMetaTileEntity();
            output = (MTEHatchOutput) place(ItemList.Hatch_Output_HV.get(1), 2, 0, 0).getMetaTileEntity();
            place(ItemList.Hatch_AutoMaintenance.get(1), -1, 0, 0);
            power(-1, 0, setup.heatingTier, setup.heatingAmps);
            power(3, 1, setup.electrolysisTier, setup.electrolysisAmps);
            check(machine.checkStructure(true, controller), setup.title + " did not form");
            machine.fixAllIssues();

            ItemStack[] supplies = new ItemStack[setup.blocked ? 13 : 12];
            for (int slot = 0; slot < 12; slot++)
                supplies[slot] = dust(slot < 6 ? Materials.Cryolite : Materials.Aluminiumoxide, 64);
            if (setup.blocked) supplies[12] = ItemList.Super_Tank_HV.get(1);
            chest(world, x - 3, z - 4, supplies);
            sign(world, x + 4, z - 4, setup.lines);
            world.setBlock(x - 4, GROUND, z - 3, Blocks.stonebrick, 0, 3);
            world.setBlock(x - 4, GROUND + 1, z - 3, Blocks.stonebrick, 0, 3);
            world.setBlock(x - 4, GROUND + 1, z - 4, Blocks.stone_button, 4, 3);
            sign(world, x - 5, z - 4, "", "RESET", "<- this cell", "");
            reset();
        }

        private void reset() {
            seed();
            for (int slot = 0; slot < input.getSizeInventory(); slot++) input.setInventorySlotContents(slot, null);
            output.mFluid = setup.blocked ? Materials.Aluminium.getMolten(output.getCapacity()) : null;
            world.setBlockToAir(x + 2, CONTROLLER_Y, z - 1);
            if (!setup.blocked) place(ItemList.Super_Tank_HV.get(1), 2, 0, -1);
            untouched = setup.paused;
            if (setup.paused) controller.disableWorking();
            else controller.enableWorking();
            ticks = 0;
            measuredLitres = litres();
            measuredEnergy = 0;
            measuredCost = 0;
            ingotsPerMinute = 0;
        }

        private void seed() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setDouble("Alumina", setup.alumina);
            tag.setDouble("Cryolite", setup.cryolite);
            tag.setDouble("Powder", setup.powder);
            tag.setDouble("Temperature", setup.temperature);
            tag.setDouble("Aluminium", setup.aluminium);
            cell().load(tag);
        }

        private void tick() {
            boolean down = world.getBlock(x - 4, GROUND + 1, z - 4) == Blocks.stone_button
                && (world.getBlockMetadata(x - 4, GROUND + 1, z - 4) & 8) != 0;
            if (down && !pressed) reset();
            pressed = down;
            // A broken controller leaves only its signs behind
            if (controller.isInvalid() || controller.getMetaTileEntity() != machine) return;
            // A prepared bath waits for the player instead of cooling down
            if (controller.isAllowedToWork()) untouched = false;
            if (untouched) seed();
            measuredEnergy += machine.electrolysisPower();
            if (++ticks % 20 != 0) return;
            if (setup.fed) feed();
            if (ticks % MEASURED_TICKS == 0) measure();
            sign(
                world,
                x + 3,
                z - 4,
                Math.round(cell().temperature()) + " K",
                "Alumina " + Math.round(cell().aluminaFraction() * 100) + "%",
                measuredCost > 0 ? String.format("%.1f ingots/min", ingotsPerMinute) : "- ingots/min",
                measuredCost > 0 ? Math.round(measuredCost) + " EU/ing" : "- EU/ingot");
        }

        private void measure() {
            double litres = litres();
            double ingots = (litres - measuredLitres) / ElectrolysisCell.INGOT_LITRES;
            // Draining the tank by hand spoils one measurement
            boolean valid = ingots > 0.01 && measuredEnergy > 0;
            measuredCost = valid ? measuredEnergy / ingots : 0;
            ingotsPerMinute = valid ? ingots * 1200 / MEASURED_TICKS : 0;
            measuredLitres = litres;
            measuredEnergy = 0;
        }

        private double litres() {
            double litres = cell().aluminiumLitres() + (output.mFluid == null ? 0 : output.mFluid.amount);
            if (world.getTileEntity(x + 2, CONTROLLER_Y, z - 1) instanceof IFluidHandler) {
                FluidTankInfo[] tanks = ((IFluidHandler) world.getTileEntity(x + 2, CONTROLLER_Y, z - 1))
                    .getTankInfo(ForgeDirection.SOUTH);
                if (tanks != null) for (FluidTankInfo tank : tanks) {
                    FluidStack fluid = tank.fluid;
                    if (fluid != null) litres += fluid.amount;
                }
            }
            return litres;
        }

        /** Stands in for a metered feeder. Dust still enters through the input bus. */
        private void feed() {
            top(Materials.Cryolite, setup.cryolite - cell().cryolite());
            top(Materials.Aluminiumoxide, setup.alumina - cell().alumina() - cell().powder());
        }

        private void top(Materials material, double missing) {
            if (missing < 1) return;
            ItemStack dust = dust(material, (int) Math.min(64, missing));
            int free = -1;
            for (int slot = 0; slot < input.getSizeInventory(); slot++) {
                ItemStack stack = input.getStackInSlot(slot);
                if (stack == null) free = free < 0 ? slot : free;
                else if (stack.isItemEqual(dust)) return;
            }
            if (free >= 0) input.setInventorySlotContents(free, dust);
        }

        private ElectrolysisCell cell() {
            return machine.cell();
        }

        private String summary() {
            return cell().status() + ", "
                + Math.round(cell().temperature())
                + " K, "
                + Math.round(ingotsPerMinute * 10) / 10.0
                + " ingots/min, "
                + Math.round(measuredCost)
                + " EU/ingot";
        }

        private void power(int dy, int dz, int tier, int amps) {
            MTEHatchEnergyDebug hatch = (MTEHatchEnergyDebug) place(ItemList.DebugEnergyHatch.get(1), 0, dy, dz)
                .getMetaTileEntity();
            hatch.setVoltageTier(tier);
            hatch.setAmperage(amps);
            hatch.setRefillInterval(1);
        }

        private BaseMetaTileEntity place(ItemStack stack, int dx, int dy, int dz) {
            int px = x + dx, py = CONTROLLER_Y + dy, pz = z + dz;
            world.setBlockToAir(px, py, pz);
            check(
                Block.getBlockFromItem(stack.getItem()) != null && ((ItemBlock) stack.getItem())
                    .placeBlockAt(stack, placer, world, px, py, pz, 1, 0.5f, 0.5f, 0.5f, 0),
                "Could not place " + stack.getDisplayName());
            BaseMetaTileEntity tile = (BaseMetaTileEntity) world.getTileEntity(px, py, pz);
            tile.setFrontFacing(ForgeDirection.NORTH);
            return tile;
        }
    }
}
