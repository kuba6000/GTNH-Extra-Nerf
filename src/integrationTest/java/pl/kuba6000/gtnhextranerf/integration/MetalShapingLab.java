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

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.gtnewhorizons.horizonqa.HorizonQAProperties;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.ManualSession;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;
import com.mojang.authlib.GameProfile;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchSolidifier;
import pl.kuba6000.gtnhextranerf.Config;
import pl.kuba6000.gtnhextranerf.items.Tubes;
import pl.kuba6000.gtnhextranerf.progression.MachineProgression;
import pl.kuba6000.gtnhextranerf.progression.ProgressionTier;
import pl.kuba6000.gtnhextranerf.telemetry.ConsentPrompt;

/** Walkable workshop with powered machines and supplies for trying the Extruder and Fluid Solidifier changes. */
@GameTestHolder(value = "gtnhextranerfmetallab", clientOnly = true)
public final class MetalShapingLab {

    private static final Logger LOG = LogManager.getLogger("MetalShapingLab");
    private static final int FLOOR = 99;
    private static final int GROUND = FLOOR + 1;
    private static final int X = 3000;
    private static final int Z = 100;
    private static final int STEP = 5;
    private static final int MULTI_Z = Z + 10;
    private static final int MIN_X = X - 6;
    private static final int MAX_X = X + 7 * STEP + 6;
    private static final int MIN_Z = Z - 8;
    private static final int MAX_Z = MULTI_Z + 13;
    private static final double SPAWN_X = X + 3.5 * STEP + 0.5;

    private MetalShapingLab() {}

    @ManualSession.Setup
    public static void prepare(ManualSession session) {
        EntityPlayerMP viewer = session.player();
        double x = viewer.posX, y = viewer.posY, z = viewer.posZ;
        session.onClose(() -> {
            viewer.closeScreen();
            viewer.setPositionAndUpdate(x, y, z);
        });
        Workshop workshop = new Workshop(session.world(), viewer);
        session.onTick(workshop::tick);
        LOG.info("METAL_LAB_READY clientAutomationEnabled={}", HorizonQAProperties.clientAutomationEnabled());
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 3600)
    public static void workshopRunsAsLabelled(GameTestHelper helper) {
        Workshop[] workshop = new Workshop[1];
        int[] waited = new int[1];
        IronBathScenarios.prepareClientView(helper)
            .server("build the workshop", () -> {
                EntityPlayerMP viewer = (EntityPlayerMP) MinecraftServer.getServer()
                    .getConfigurationManager().playerEntityList.get(0);
                WorldServer world = helper.getWorld();
                double x = viewer.posX, y = viewer.posY, z = viewer.posZ;
                WorldSettings.GameType mode = viewer.theItemInWorldManager.getGameType();
                helper.afterTest(() -> {
                    viewer.setGameType(mode);
                    viewer.setPositionAndUpdate(x, y, z);
                    clear(world);
                });
                Workshop built = workshop[0] = new Workshop(world, viewer);
                helper.onEachTick("workshop supplies", built::tick);
                built.load(0, ingot(Materials.Steel, 64), ItemList.Shape_Extruder_Ring.get(1));
                built.load(1, ItemList.Shape_Mold_Gear.get(1));
                built.load(2, ItemList.Shape_Mold_Ring.get(1));
                built.load(3, tube(Materials.Steel, 64));
                built.load(4, part(OrePrefixes.stick, Materials.Chrome, 64));
                built.load(5, tube(Materials.Steel, 64));
                built.load(6, tube(Materials.Steel, 64));
                for (BaseMetaTileEntity controller : built.multis) controller.enableWorking();
                viewer.capabilities.isFlying = true;
                viewer.sendPlayerAbilities();
                viewer.playerNetServerHandler.setPlayerLocation(SPAWN_X, GROUND + 7, Z - 7, 0, 25);
            })
            .awaitClient("chunks have been drawn", client -> check(++waited[0] > 160, "Waiting for chunk rendering"))
            .capture("workshop")
            .withinTicks(3000)
            .awaitServer("every machine has produced its parts", () -> workshop[0].checkProducts())
            .server("walk up to the signs", () -> {
                EntityPlayerMP viewer = (EntityPlayerMP) MinecraftServer.getServer()
                    .getConfigurationManager().playerEntityList.get(0);
                viewer.playerNetServerHandler.setPlayerLocation(X + STEP + 0.5, GROUND, Z - 4, 0, 5);
            })
            .awaitClient("the signs have been drawn", client -> check(++waited[0] > 220, "Waiting for rendering"))
            .capture("signs")
            .client(
                "release the pointer",
                client -> Minecraft.getMinecraft()
                    .displayGuiScreen(null))
            .succeed();
    }

    private static void clear(WorldServer world) {
        for (int x = MIN_X; x <= MAX_X; x++)
            for (int z = MIN_Z; z <= MAX_Z; z++) for (int y = FLOOR; y <= GROUND + 8; y++) {
                if (world.isAirBlock(x, y, z)) continue;
                world.removeTileEntity(x, y, z);
                world.setBlock(x, y, z, Blocks.air, 0, 2);
            }
    }

    private static ItemStack part(OrePrefixes form, Materials material, int amount) {
        ItemStack part = GTOreDictUnificator.get(form, material, amount);
        check(part != null, "Missing " + form + " of " + material.mName);
        return part;
    }

    private static ItemStack ingot(Materials material, int amount) {
        return part(OrePrefixes.ingot, material, amount);
    }

    private static ItemStack tube(Materials material, int amount) {
        ItemStack tube = Tubes.forRing(part(OrePrefixes.ring, material, 1));
        tube.stackSize = amount;
        return tube;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Workshop {

        private final WorldServer world;
        private final FakePlayer placer;
        private final List<BaseMetaTileEntity> singles = new ArrayList<>();
        private final List<FluidStack> fluids = new ArrayList<>();
        private final List<BaseMetaTileEntity> multis = new ArrayList<>();
        private final List<IInventory> multiOutputs = new ArrayList<>();
        private BaseMetaTileEntity metalHatch;
        private IInventory ingotBus;

        private Workshop(WorldServer world, EntityPlayerMP viewer) {
            this.world = world;
            placer = FakePlayerFactory.get(world, new GameProfile(UUID.randomUUID(), "MetalWorkshop"));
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
            }
            buildSingles();
            buildMassSolidifier();
            buildIndustrialExtruder();
            viewer.setGameType(WorldSettings.GameType.CREATIVE);
            viewer.setSpawnChunk(new ChunkCoordinates((int) SPAWN_X, GROUND, Z - 5), true);
            viewer.playerNetServerHandler.setPlayerLocation(SPAWN_X, GROUND, Z - 5.5, 0, 0);
        }

        private void buildSingles() {
            single(
                ItemList.Machine_HV_Extruder,
                null,
                new String[] { "1 EXTRUDER", "Rod, ring, pipes", "Chrome, Nd: none", "Bolt, gear: none" },
                ingot(Materials.Steel, 64),
                ingot(Materials.Titanium, 64),
                ingot(Materials.Chrome, 64),
                ingot(Materials.Neodymium, 64),
                part(OrePrefixes.ingot, Materials.NeodymiumMagnetic, 64),
                ItemList.Shape_Extruder_Rod.get(1),
                ItemList.Shape_Extruder_Ring.get(1),
                ItemList.Shape_Extruder_Pipe_Tiny.get(1),
                ItemList.Shape_Extruder_Pipe_Small.get(1),
                ItemList.Shape_Extruder_Pipe_Medium.get(1),
                ItemList.Shape_Extruder_Pipe_Large.get(1),
                ItemList.Shape_Extruder_Pipe_Huge.get(1),
                ItemList.Shape_Extruder_Wire.get(1),
                ItemList.Shape_Extruder_Bolt.get(1),
                ItemList.Shape_Extruder_Gear.get(1),
                ItemList.Shape_Extruder_Small_Gear.get(1),
                ItemList.Shape_Extruder_Rotor.get(1),
                ItemList.Shape_Extruder_Turbine_Blade.get(1),
                ItemList.Shape_Extruder_Plate.get(1),
                ItemList.Shape_Extruder_Casing.get(1),
                ItemList.Shape_Extruder_Block.get(1));
            ItemStack[] molds = { ItemList.Shape_Mold_Ring.get(1), ItemList.Shape_Mold_Rod.get(1),
                ItemList.Shape_Mold_Rod_Long.get(1), ItemList.Shape_Mold_Gear.get(1),
                ItemList.Shape_Mold_Gear_Small.get(1), ItemList.Shape_Mold_Pipe_Tiny.get(1),
                ItemList.Shape_Mold_Pipe_Small.get(1), ItemList.Shape_Mold_Pipe_Medium.get(1),
                ItemList.Shape_Mold_Pipe_Large.get(1), ItemList.Shape_Mold_Pipe_Huge.get(1),
                ItemList.Shape_Mold_Plate.get(1), ItemList.Shape_Mold_Bolt.get(1), ItemList.Shape_Mold_Screw.get(1),
                ItemList.Shape_Mold_Rotor.get(1), ItemList.Shape_Mold_Turbine_Blade.get(1),
                ItemList.Shape_Mold_Casing.get(1) };
            single(
                ItemList.Machine_HV_FluidSolidifier,
                Materials.Steel.getMolten(1),
                new String[] { "2 SOLIDIFIER", "Endless Steel", "Part + dust", "in two slots" },
                molds);
            single(
                ItemList.Machine_HV_FluidSolidifier,
                Materials.Chrome.getMolten(1),
                new String[] { "3 SOLIDIFIER", "Endless Chrome", "Brittle metals", "can be cast" },
                molds);
            single(
                ItemList.Machine_HV_Cutter,
                Materials.Lubricant.getFluid(1),
                new String[] { "4 CUTTER", "Tube > 4 rings", "Long rod > 2 rods", "Rod > 4 bolts" },
                tube(Materials.Steel, 64),
                tube(Materials.Chrome, 64),
                part(OrePrefixes.stickLong, Materials.Steel, 64),
                part(OrePrefixes.stickLong, Materials.Chrome, 64),
                part(OrePrefixes.stick, Materials.Steel, 64));
            single(
                ItemList.Machine_HV_Hammer,
                null,
                new String[] { "5 FORGE HAMMER", "Chrome shatters", "into dust", "Steel does not" },
                part(OrePrefixes.stick, Materials.Chrome, 64),
                ingot(Materials.Chrome, 64),
                part(OrePrefixes.stick, Materials.NeodymiumMagnetic, 64),
                part(OrePrefixes.stick, Materials.Steel, 64),
                ingot(Materials.Steel, 64));
            single(
                ItemList.Machine_HV_Macerator,
                null,
                new String[] { "6 MACERATOR", "Tube > 1 dust", "Nothing gained", "" },
                tube(Materials.Steel, 64),
                tube(Materials.Chrome, 64));
            single(
                ItemList.Machine_HV_FluidExtractor,
                null,
                new String[] { "7 EXTRACTOR", "Tube > 144 L", "Nothing gained", "" },
                tube(Materials.Steel, 64),
                tube(Materials.Chrome, 64));
            int x = X + 7 * STEP;
            world.setBlock(x, GROUND, Z, Blocks.crafting_table);
            chest(
                x + 1,
                Z,
                MetaGeneratedTool01.INSTANCE
                    .getToolWithStats(IDMetaTool01.HARDHAMMER.ID, 1, Materials.Steel, Materials.Wood, null),
                part(OrePrefixes.stick, Materials.Steel, 64),
                part(OrePrefixes.stick, Materials.CastIron, 64));
            sign(x - 1, Z, "8 CRAFTING", "Rod hammer rod", "Steel: long rod", "Cast Iron: none");
        }

        private void single(ItemList machine, FluidStack supply, String[] text, ItemStack... supplies) {
            int x = X + singles.size() * STEP;
            BaseMetaTileEntity tile = place(machine.get(1), x, GROUND, Z);
            MTEBasicMachine basic = (MTEBasicMachine) tile.getMetaTileEntity();
            basic.setMainFacing(ForgeDirection.NORTH);
            tile.setFrontFacing(ForgeDirection.SOUTH);
            singles.add(tile);
            fluids.add(supply);
            chest(x + 1, Z, supplies);
            sign(x - 1, Z, text);
        }

        private void buildMassSolidifier() {
            int x = X + 2 * STEP;
            BaseMetaTileEntity controller = controller(ItemList.Machine_Mass_Solidifier.get(1), x, GROUND);
            place(ItemList.Hatch_AutoMaintenance.get(1), x + 1, GROUND, MULTI_Z);
            power(x + 2, GROUND, MULTI_Z);
            metalHatch = place(GregtechItemList.Hatch_Solidifier_I.get(1), x - 1, GROUND, MULTI_Z);
            ((MTEHatchSolidifier) metalHatch.getMetaTileEntity()).setMold(ItemList.Shape_Mold_Ring.get(1));
            multiOutputs.add(place(ItemList.Hatch_Output_Bus_HV.get(1), x - 2, GROUND, MULTI_Z));
            form(controller, "Mass Solidifier");
            sign(x + 4, MULTI_Z - 1, "9 MASS SOLID.", "Endless Steel", "Turn it on", "Fill output bus");
        }

        private void buildIndustrialExtruder() {
            int x = X + 4 * STEP;
            BaseMetaTileEntity controller = controller(ItemList.IndustrialExtruder.get(1), x, GROUND + 1);
            place(ItemList.Hatch_AutoMaintenance.get(1), x + 1, GROUND + 1, MULTI_Z);
            power(x + 2, GROUND + 1, MULTI_Z);
            place(ItemList.Hatch_Muffler_HV.get(1), x + 3, GROUND + 1, MULTI_Z);
            ingotBus = place(ItemList.Hatch_Input_Bus_HV.get(1), x + 6, GROUND + 1, MULTI_Z + 1);
            ingotBus.setInventorySlotContents(0, ItemList.Shape_Extruder_Ring.get(1));
            multiOutputs.add(place(ItemList.Hatch_Output_Bus_HV.get(1), x + 8, GROUND + 1, MULTI_Z + 1));
            form(controller, "Industrial Extruder");
            sign(x - 1, MULTI_Z - 1, "10 IND EXTRUDER", "Endless ingots", "Turn it on", "Steel > tubes");
        }

        private BaseMetaTileEntity controller(ItemStack stack, int x, int y) {
            BaseMetaTileEntity controller = place(stack, x, y, MULTI_Z);
            ((IConstructable) controller.getMetaTileEntity()).construct(stack, false);
            multis.add(controller);
            return controller;
        }

        private void form(BaseMetaTileEntity controller, String name) {
            MTEMultiBlockBase machine = (MTEMultiBlockBase) controller.getMetaTileEntity();
            check(machine.checkStructure(true, controller), name + " did not form");
            machine.fixAllIssues();
            controller.disableWorking();
        }

        private void power(int x, int y, int z) {
            MTEHatchEnergyDebug hatch = (MTEHatchEnergyDebug) place(ItemList.DebugEnergyHatch.get(1), x, y, z)
                .getMetaTileEntity();
            hatch.setVoltageTier(3);
            hatch.setAmperage(2);
            hatch.setRefillInterval(1);
        }

        private void load(int index, ItemStack... inputs) {
            MTEBasicMachine machine = (MTEBasicMachine) singles.get(index)
                .getMetaTileEntity();
            for (int slot = 0; slot < inputs.length; slot++)
                machine.setInventorySlotContents(machine.getInputSlot() + slot, inputs[slot]);
        }

        /** Keeps machines powered and tanks full. Machines process everything themselves. */
        private void tick() {
            for (int index = 0; index < singles.size(); index++) {
                BaseMetaTileEntity tile = singles.get(index);
                if (tile.isInvalid() || !(tile.getMetaTileEntity() instanceof MTEBasicMachine)) continue;
                tile.setStoredEU(tile.getEUCapacity());
                MTEBasicMachine machine = (MTEBasicMachine) tile.getMetaTileEntity();
                FluidStack supply = fluids.get(index), held = machine.getFillableStack();
                if (supply != null && (held == null || held.isFluidEqual(supply)))
                    machine.setFillableStack(new FluidStack(supply, machine.getCapacity()));
            }
            if (!metalHatch.isInvalid() && metalHatch.getMetaTileEntity() instanceof MTEHatchInput) {
                MTEHatchInput hatch = (MTEHatchInput) metalHatch.getMetaTileEntity();
                hatch.mFluid = Materials.Steel.getMolten(hatch.getCapacity());
            }
            ItemStack ingots = ingotBus.getStackInSlot(1);
            if (ingots == null || ingots.stackSize < 64)
                ingotBus.setInventorySlotContents(1, ingot(Materials.Steel, 64));
        }

        private void checkProducts() {
            made(0, tube(Materials.Steel, 1));
            made(1, part(OrePrefixes.gearGt, Materials.Steel, 1), part(OrePrefixes.dust, Materials.Steel, 1));
            made(2, tube(Materials.Chrome, 1), part(OrePrefixes.dustSmall, Materials.Chrome, 1));
            made(3, part(OrePrefixes.ring, Materials.Steel, 1));
            made(4, part(OrePrefixes.dust, Materials.Chrome, 1));
            made(5, part(OrePrefixes.dust, Materials.Steel, 1));
            FluidStack melted = ((MTEBasicMachine) singles.get(6)
                .getMetaTileEntity()).getDrainableStack();
            check(melted != null && melted.amount >= 144, "Extractor has " + melted);
            has(multiOutputs.get(0), "Mass Solidifier", tube(Materials.Steel, 1));
            has(multiOutputs.get(0), "Mass Solidifier", part(OrePrefixes.dustSmall, Materials.Steel, 1));
            has(multiOutputs.get(1), "Industrial Extruder", tube(Materials.Steel, 1));
        }

        private void made(int index, ItemStack... products) {
            for (ItemStack product : products) has(singles.get(index), "Station " + (index + 1), product);
        }

        private static void has(IInventory inventory, String name, ItemStack product) {
            for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
                ItemStack stack = inventory.getStackInSlot(slot);
                if (stack != null && stack.isItemEqual(product)) return;
            }
            throw new AssertionError(name + " has not made " + product.getDisplayName());
        }

        private BaseMetaTileEntity place(ItemStack stack, int x, int y, int z) {
            world.setBlockToAir(x, y, z);
            check(
                Block.getBlockFromItem(stack.getItem()) != null && ((ItemBlock) stack.getItem())
                    .placeBlockAt(stack, placer, world, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0),
                "Could not place " + stack.getDisplayName());
            BaseMetaTileEntity tile = (BaseMetaTileEntity) world.getTileEntity(x, y, z);
            tile.setFrontFacing(ForgeDirection.NORTH);
            return tile;
        }

        private void chest(int x, int z, ItemStack... supplies) {
            world.setBlock(x, GROUND, z, Blocks.chest, 2, 3);
            TileEntityChest chest = (TileEntityChest) world.getTileEntity(x, GROUND, z);
            for (int slot = 0; slot < supplies.length; slot++) {
                check(supplies[slot] != null && supplies[slot].getItem() != null, "Missing supply " + slot);
                chest.setInventorySlotContents(slot, supplies[slot].copy());
            }
        }

        private void sign(int x, int z, String... lines) {
            world.setBlock(x, GROUND, z, Blocks.stonebrick, 0, 3);
            world.setBlock(x, GROUND + 1, z, Blocks.standing_sign, 8, 3);
            TileEntitySign sign = (TileEntitySign) world.getTileEntity(x, GROUND + 1, z);
            System.arraycopy(lines, 0, sign.signText, 0, lines.length);
            world.markBlockForUpdate(x, GROUND + 1, z);
        }
    }
}
