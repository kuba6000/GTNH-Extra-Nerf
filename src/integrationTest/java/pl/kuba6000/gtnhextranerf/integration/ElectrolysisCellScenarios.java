package pl.kuba6000.gtnhextranerf.integration;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.input.Keyboard;

import com.cleanroommc.modularui.screen.GuiContainerWrapper;
import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;
import com.gtnewhorizons.horizonqa.api.client.ClickTarget;
import com.gtnewhorizons.horizonqa.api.client.ClientScenario;
import com.gtnewhorizons.horizonqa.api.client.ClientTarget;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchEnergyDebug;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.data.GTCoilTracker;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import pl.kuba6000.gtnhextranerf.machines.AluminiumElectrolysisCell;
import pl.kuba6000.gtnhextranerf.machines.ElectrolysisCellStructure;
import pl.kuba6000.gtnhextranerf.machines.MTEElectrolysisCell;
import pl.kuba6000.gtnhextranerf.machines.aluminium.ElectrolysisCell;
import pl.kuba6000.gtnhextranerf.progression.MachineProgression;
import pl.kuba6000.gtnhextranerf.progression.ProgressionTier;

/** Builds the real multiblock and checks each power circuit, feed admission, tapping, persistence and the GUI. */
@GameTestHolder(value = "gtnhextranerfcelltests", clientOnly = true)
public final class ElectrolysisCellScenarios {

    private static final int X = 6144;
    private static final int Y = 100;
    private static final int Z = 6144;

    private ElectrolysisCellScenarios() {}

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 1200)
    public static void coldStartToTappedAluminium(GameTestHelper helper) {
        Fixture fixture = new Fixture(helper, 0);
        ElectrolysisCell cell = fixture.machine.cell();
        // Alumina in the first slot must not block the starting charge
        fixture.input.setInventorySlotContents(0, dust(Materials.Aluminiumoxide, 64));
        fixture.input.setInventorySlotContents(1, dust(Materials.Cryolite, 64));
        fixture.input.setInventorySlotContents(2, dust(Materials.Cryolite, 64));
        fixture.input.setInventorySlotContents(3, dust(Materials.Cryolite, 64));
        fixture.controller.enableWorking();
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(cell.cryolite() > 0, "Waiting for the starting charge"))
            .thenExecute(() -> {
                check(cell.cryolite() == 128, "Cold cell took " + cell.cryolite() + " cryolite");
                check(count(fixture.input, Materials.Aluminiumoxide) == 64, "Cold cell took alumina");
                check(count(fixture.input, Materials.Cryolite) == 64, "Cold cell took more than the starting charge");
                fixture.fill(fixture.heating);
                fixture.fill(fixture.electrolysis);
            })
            .thenIdle(10)
            .thenExecute(() -> {
                check(cell.temperature() > 300, "Floor hatch did not heat the bath");
                check(fixture.heating.getStoredEU() < fixture.heating.getEUCapacity(), "Floor hatch was not drained");
                check(
                    fixture.electrolysis.getStoredEU() == fixture.electrolysis.getEUCapacity(),
                    "Solid bath drained the anode beam");
                fixture.seed(100, 200, 0, 1300);
            })
            .thenIdle(5)
            .thenExecute(() -> {
                check(count(fixture.input, Materials.Aluminiumoxide) == 0, "Molten bath left alumina in the bus");
                check(cell.powder() > 0, "Alumina dissolved instantly");
                check(fixture.electrolysis.getStoredEU() < fixture.electrolysis.getEUCapacity(), "No electrolysis");
            })
            .thenWaitUntil(() -> {
                fixture.fill(fixture.heating);
                fixture.fill(fixture.electrolysis);
                FluidStack tapped = fixture.output.getFluid();
                helper.assertTrue(tapped != null && tapped.amount >= 72, "Waiting for aluminium");
            })
            .thenExecute(() -> {
                check(
                    fixture.output.getFluid()
                        .isFluidEqual(Materials.Aluminium.getMolten(1)),
                    "Outlet holds another fluid");
                check(fixture.machine.electrolysisPower() == 1024, "Beam drew " + fixture.machine.electrolysisPower());
            })
            .thenSucceed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 400)
    public static void beamPowerAloneLetsTheBathFreezeAndNbtKeepsIt(GameTestHelper helper) {
        Fixture fixture = new Fixture(helper, 64);
        ElectrolysisCell cell = fixture.machine.cell();
        fixture.seed(150, 150, 40, 1101);
        fixture.controller.enableWorking();
        helper.startSequence()
            .thenWaitUntil(() -> {
                fixture.fill(fixture.electrolysis);
                helper.assertTrue(!cell.isMolten(), "Waiting for the bath to freeze");
            })
            .thenIdle(2)
            .thenExecute(() -> {
                check(fixture.machine.heatingPower() == 0, "Beam energy heated the bath");
                check(fixture.machine.electrolysisPower() == 0, "Solid bath kept electrolysing");
                NBTTagCompound saved = new NBTTagCompound();
                fixture.machine.saveNBTData(saved);
                double alumina = cell.alumina(), cryolite = cell.cryolite(), powder = cell.powder();
                fixture.seed(0, 0, 0, 300);
                fixture.machine.loadNBTData(saved);
                check(
                    cell.alumina() == alumina && cell.cryolite() == cryolite && cell.powder() == powder,
                    "Reload changed the frozen bath");
                NBTTagCompound dropped = new NBTTagCompound();
                fixture.machine.setItemNBT(dropped);
                check(!dropped.hasKey("ElectrolysisCell"), "Dropped controller carries the bath");
            })
            .thenSucceed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 600)
    public static void bootstrapRecipesExistAndCellRunsOnLvHatches(GameTestHelper helper) {
        ItemStack alumina = dust(Materials.Aluminiumoxide, 1), cryolite = dust(Materials.Cryolite, 1);
        List<GTRecipe> bootstrap = new ArrayList<>();
        for (GTRecipe recipe : RecipeMaps.blastFurnaceRecipes.getAllRecipes())
            if (uses(recipe, alumina) && uses(recipe, cryolite)) bootstrap.add(recipe);
        check(
            bootstrap.size() == 1 && bootstrap.get(0).mDuration == 20 * 60 * 20,
            "Expected one 20 minute blast furnace recipe for the first aluminium");
        check(
            RecipeMaps.assemblerRecipes.getAllRecipes()
                .stream()
                .anyMatch(
                    recipe -> recipe.mOutputs.length == 1
                        && GTUtility.areStacksEqual(recipe.mOutputs[0], AluminiumElectrolysisCell.controller())),
            "Controller has no assembler recipe");
        Fixture fixture = new Fixture(helper, 320);
        fixture.useLvHatches();
        fixture.seed(100, 200, 0, 1300);
        fixture.controller.enableWorking();
        helper.startSequence()
            .thenWaitUntil(() -> {
                fixture.fill(fixture.heating);
                fixture.fill(fixture.electrolysis);
                FluidStack tapped = fixture.output.getFluid();
                helper.assertTrue(tapped != null && tapped.amount > 0, "Waiting for aluminium");
            })
            .thenExecute(
                () -> check(
                    fixture.output.getFluid()
                        .isFluidEqual(Materials.Aluminium.getMolten(1)),
                    "Outlet holds another fluid"))
            .thenSucceed();
    }

    private static boolean uses(GTRecipe recipe, ItemStack ingredient) {
        for (ItemStack input : recipe.mInputs) if (GTUtility.areStacksEqual(input, ingredient)) return true;
        return false;
    }

    @GameTest(template = "gtnhextranerftests:native_fixture")
    public static void bathWaitsForTheFirstStructureCheck(GameTestHelper helper) {
        Fixture fixture = new Fixture(helper, 448);
        fixture.seed(150, 150, 0, 1200);
        fixture.world.setBlockToAir(fixture.originX - 1, Y, Z);
        check(!fixture.forms(), "Cell formed without a maintenance hatch");
        for (int tick = 1; tick <= 50; tick++) fixture.machine.onPostTick(fixture.controller, tick);
        ElectrolysisCell cell = fixture.machine.cell();
        check(cell.temperature() == 1200, "Bath cooled before the first structure check");
        for (int tick = 51; tick <= 150; tick++) fixture.machine.onPostTick(fixture.controller, tick);
        check(cell.temperature() < 1200, "Broken cell never cools");
        helper.succeed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 200)
    public static void intermittentPowerKeepsTheCoilsLit(GameTestHelper helper) {
        Fixture fixture = new Fixture(helper, 384);
        fixture.seed(150, 150, 0, 1200);
        fixture.controller.enableWorking();
        fixture.fill(fixture.heating);
        int[] ticks = new int[1];
        int[] unpowered = new int[1];
        helper.startSequence()
            .thenWaitUntil(() -> helper.assertTrue(fixture.coilsGlow(), "Waiting for the coils"))
            .thenWaitUntil(() -> {
                if (fixture.machine.heatingPower() == 0) unpowered[0]++;
                check(fixture.coilsGlow(), "Coils flickered between energy packets");
                check(fixture.controller.isActive(), "Controller flickered between energy packets");
                fixture.heating.setStoredEU(ticks[0] % 2 == 0 ? 512 : 0);
                helper.assertTrue(++ticks[0] > 60, "Watching the coils");
            })
            .thenExecute(() -> {
                check(unpowered[0] > 20, "Supply was not intermittent");
                fixture.controller.disableWorking();
            })
            .thenIdle(2)
            .thenExecute(() -> check(!fixture.coilsGlow(), "Coils glow while switched off"))
            .thenSucceed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 200)
    public static void revokedCertificateClearsReadoutsAndCoils(GameTestHelper helper) {
        Fixture fixture = new Fixture(helper, 512);
        fixture.seed(150, 150, 0, 1200);
        fixture.controller.enableWorking();
        helper.startSequence()
            .thenWaitUntil(() -> {
                fixture.fill(fixture.heating);
                fixture.fill(fixture.electrolysis);
                helper.assertTrue(
                    fixture.coilsGlow() && fixture.machine.electrolysisPower() > 0,
                    "Waiting for a running cell");
            })
            .thenExecute(() -> {
                // Restored within the step because certificates are shared by the whole world
                MachineProgression.revoke(fixture.world, ProgressionTier.HV);
                try {
                    check(MachineProgression.isLocked(fixture.machine), "Cell kept running without its certificate");
                    fixture.controller.updateEntity();
                    check(fixture.machine.heatingPower() == 0, "Locked cell shows heating power");
                    check(fixture.machine.electrolysisPower() == 0, "Locked cell shows electrolysis power");
                    check(!fixture.coilsGlow(), "Locked cell keeps its coils lit");
                } finally {
                    MachineProgression.certify(fixture.world, ProgressionTier.HV);
                }
            })
            .thenSucceed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture")
    public static void beamsNeedHatchesOfOneTier(GameTestHelper helper) {
        Fixture fixture = new Fixture(helper, 128);
        FakePlayer placer = FakePlayerFactory.getMinecraft(fixture.world);
        fixture.place(placer, ItemList.Hatch_Energy_HV.get(1), 1, 3, 1, ForgeDirection.NORTH);
        check(fixture.forms(), "Cell rejected two HV hatches in the beams");
        fixture.place(placer, ItemList.Hatch_Energy_MV.get(1), 1, 3, 1, ForgeDirection.NORTH);
        check(!fixture.forms(), "Cell formed with MV and HV hatches in the beams");
        ItemStack beam = new ItemStack(GregTechAPI.sBlockCasings2, 1, 0);
        for (int x = 0; x < 2; x++)
            fixture.world.setBlock(fixture.originX + x, Y + 3, Z + 1, Block.getBlockFromItem(beam.getItem()), 0, 3);
        check(!fixture.forms(), "Cell formed without an electrolysis hatch");
        helper.succeed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 1200)
    public static void structureAndGuiAreReadable(GameTestHelper helper) {
        Fixture[] fixture = new Fixture[1];
        int[] waited = new int[1];
        IronBathScenarios.prepareClientView(helper)
            .server("build a running cell in front of the player", () -> {
                Fixture f = fixture[0] = new Fixture(helper, 192);
                EntityPlayerMP viewer = player();
                double x = viewer.posX, y = viewer.posY, z = viewer.posZ;
                WorldSettings.GameType mode = viewer.theItemInWorldManager.getGameType();
                helper.afterTest(() -> {
                    viewer.closeScreen();
                    viewer.setGameType(mode);
                    viewer.setPositionAndUpdate(x, y, z);
                });
                viewer.setGameType(WorldSettings.GameType.CREATIVE);
                viewer.capabilities.isFlying = true;
                viewer.sendPlayerAbilities();
                viewer.playerNetServerHandler.setPlayerLocation(f.originX + 5.5, Y + 5, Z - 5.5, 35, 35);
                f.useEndlessPower();
                f.blockOutlet();
                f.seed(360, 180, 80, 1300, 6000);
                f.controller.enableWorking();
            })
            .awaitClient(
                "the cell has reached the client",
                client -> check(
                    Minecraft.getMinecraft().theWorld.getTileEntity(X + 192, Y, Z) instanceof BaseMetaTileEntity,
                    "Controller is not loaded on the client"))
            .awaitServer("the cell is running", () -> {
                check(fixture[0].machine.electrolysisPower() > 0, "Cell is idle");
                check(fixture[0].coilsGlow(), "Coils are dark while heating");
            })
            .awaitClient("chunks have been drawn", client -> check(++waited[0] > 100, "Waiting for chunk rendering"))
            .capture("electrolysis-cell-structure")
            .server("look at the floor from below", () -> {
                Fixture f = fixture[0];
                f.world.setBlock(f.originX, Y - 7, Z - 3, Blocks.stonebrick, 0, 3);
                player().playerNetServerHandler.setPlayerLocation(f.originX + 0.5, Y - 6, Z - 2.5, 0, -50);
            })
            .awaitClient("the floor is in view", client -> check(++waited[0] > 160, "Waiting for the view"))
            .capture("electrolysis-cell-floor")
            .server("open the controller", () -> {
                Fixture f = fixture[0];
                f.world.setBlockToAir(f.originX, Y - 7, Z - 3);
                // Without a floor the player falls out of reach and the panel closes
                f.world.setBlock(f.originX, Y, Z - 2, Blocks.stonebrick, 0, 3);
                player().setPositionAndUpdate(f.originX + 0.5, Y + 1, Z - 1.5);
                check(f.machine.onRightclick(f.controller, player()), "Controller rejected GUI opening");
            })
            .awaitScreen(GuiContainerWrapper.class)
            .capture("electrolysis-cell-gui")
            .server("let the metal reach the anodes", () -> fixture[0].seed(360, 180, 0, 1300, 18432))
            .awaitServer("the short circuit wastes full power", () -> {
                Fixture f = fixture[0];
                check(
                    f.machine.cell()
                        .status() == ElectrolysisCell.Status.SHORT_CIRCUIT,
                    "Metal does not touch the anodes");
                check(f.machine.electrolysisPower() == 1024, "Short circuit drew " + f.machine.electrolysisPower());
            })
            .awaitClient("the panel has synchronized", client -> check(++waited[0] > 200, "Waiting for the panel"))
            .capture("electrolysis-cell-short-circuit")
            .server("freeze the bath", () -> {
                fixture[0].controller.disableWorking();
                fixture[0].seed(360, 180, 80, 900, 3000);
            })
            .awaitServer("the coils go dark", () -> check(!fixture[0].coilsGlow(), "Coils glow without power"))
            .awaitClient("the panel shows the frozen bath", client -> check(++waited[0] > 240, "Waiting for the panel"))
            .capture("electrolysis-cell-frozen")
            .escape()
            .succeed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 3000)
    public static void surfaceRenderingAndProfile(GameTestHelper helper) {
        Fixture[] fixture = new Fixture[1];
        List<IronBathSurfaceScenarios.SurfaceProfile> profiles = new ArrayList<>();
        ClientScenario scenario = IronBathScenarios.prepareClientView(helper)
            .server("look down into a molten cell", () -> {
                Fixture f = fixture[0] = new Fixture(helper, 256);
                EntityPlayerMP viewer = player();
                double x = viewer.posX, y = viewer.posY, z = viewer.posZ;
                WorldSettings.GameType mode = viewer.theItemInWorldManager.getGameType();
                helper.afterTest(() -> {
                    viewer.setGameType(mode);
                    viewer.setPositionAndUpdate(x, y, z);
                });
                viewer.setGameType(WorldSettings.GameType.CREATIVE);
                viewer.capabilities.isFlying = true;
                viewer.sendPlayerAbilities();
                viewer.playerNetServerHandler.setPlayerLocation(f.originX + 0.5, Y + 3, Z - 2.5, 0, 40);
                f.show(360, 180, 1300, 3000);
            })
            .awaitClient("the molten surface synchronizes", client -> assertSurface(fixture[0]));
        scenario.serverSequence()
            .thenIdle(100);
        scenario.capture("cell-surface-molten");
        for (int count : new int[] { 1, 16, 64 }) {
            IronBathSurfaceScenarios.SurfaceProfile[] profile = new IronBathSurfaceScenarios.SurfaceProfile[1];
            scenario.client("prepare " + count + " visible cell surfaces", client -> {
                profile[0] = new IronBathSurfaceScenarios.SurfaceProfile(
                    count,
                    clientMachine(fixture[0]),
                    8,
                    3,
                    -1,
                    -1);
                profiles.add(profile[0]);
                client.afterTest(profile[0]::close);
            });
            for (int batch = 0; batch < 8; batch++)
                scenario.client("warm cell surface " + count + " " + batch, client -> profile[0].draw(false));
            for (int batch = 0; batch < 8; batch++)
                scenario.client("measure cell surface " + count + " " + batch, client -> profile[0].draw(true));
            scenario.awaitClient("collect cell GPU samples " + count, client -> profile[0].collect());
        }
        scenario
            .client(
                "retain raw measurements",
                client -> IronBathSurfaceScenarios.writeProfiles(profiles, "cell-surface-rendering-profile"))
            .server("lower the bath", () -> fixture[0].show(40, 90, 1300, 0))
            .awaitClient("the surface drops", client -> assertSurface(fixture[0]))
            .capture("cell-surface-low")
            .server("freeze the bath", () -> fixture[0].show(360, 180, 900, 3000))
            .awaitClient("the surface solidifies", client -> assertSurface(fixture[0]))
            .capture("cell-surface-frozen")
            .server("break the pot", () -> {
                Fixture f = fixture[0];
                f.world.setBlockToAir(f.originX + 4, Y, Z);
                check(!f.forms(), "Broken pot still forms");
                f.machine.onPostTick(f.controller, 10);
            })
            .awaitClient(
                "breaking the pot clears the surface",
                client -> check(surface(clientMachine(fixture[0])) == 0, "Surface outlived the structure"))
            .succeed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 6000)
    public static void guidePagesRender(GameTestHelper helper) {
        ClientScenario scenario = IronBathScenarios.prepareClientView(helper)
            .resizeWindow(1280, 1000)
            .client("open the guide for the first time", client -> openGuidePage("index.md"))
            .awaitClient("the welcome screen covers it", client -> check(showsScreen("GuideWelcomeScreen"), "No guide"))
            .key(Keyboard.KEY_SPACE, ' ')
            .awaitClient("the welcome screen closes", client -> check(showsScreen("GuideScreen"), "Welcome stays"));
        String[] paths = { "index.md", "electrolysis-cell/index.md", "electrolysis-cell/mixture.md",
            "electrolysis-cell/operation.md", "iron-bath/index.md", "iron-bath/chemistry.md",
            "iron-bath/operation.md" };
        // Screens needed to reach the end of each page
        int[] scrolls = { 0, 3, 2, 1, 2, 2, 4 };
        for (int index = 0; index < paths.length; index++) {
            String path = paths[index];
            String page = path.replace(".md", "")
                .replace('/', '-');
            int[] waited = new int[1];
            scenario.client("open the " + page + " guide page", client -> openGuidePage(path))
                .awaitClient("the " + page + " page is open", client -> {
                    check(showsScreen("GuideScreen"), "Guide is not open");
                    check(++waited[0] > 40, "Waiting for the page layout");
                })
                .capture("guide-" + page + "-0");
            for (int part = 1; part <= scrolls[index]; part++) {
                for (int notch = 0; notch < 18; notch++) scenario.scroll(guideText(), -120);
                scenario.capture("guide-" + page + "-" + part);
            }
        }
        scenario.client(
            "close the guide",
            client -> Minecraft.getMinecraft()
                .displayGuiScreen(null))
            .succeed();
    }

    private static boolean showsScreen(String name) {
        GuiScreen screen = Minecraft.getMinecraft().currentScreen;
        return screen != null && screen.getClass()
            .getSimpleName()
            .equals(name);
    }

    /** GuideNH is present only in the pack, so its public API is reached by name. */
    private static void openGuidePage(String path) {
        try {
            Class<?> anchor = Class.forName("com.hfstudio.guidenh.guide.PageAnchor");
            Class.forName("com.hfstudio.guidenh.guide.GuidesCommon")
                .getMethod("openGuide", EntityPlayer.class, ResourceLocation.class, anchor)
                .invoke(
                    null,
                    Minecraft.getMinecraft().thePlayer,
                    new ResourceLocation("gtnhextranerf", "guidenh"),
                    anchor.getMethod("page", ResourceLocation.class)
                        .invoke(null, new ResourceLocation("gtnhextranerf", path)));
        } catch (ReflectiveOperationException failure) {
            throw new AssertionError("Could not open the guide", failure);
        }
    }

    private static ClientTarget guideText() {
        return ClientTarget.of("guide text", window -> {
            GuiScreen screen = window.screen(GuiScreen.class);
            return new ClickTarget(screen, new Rectangle(screen.width / 2, screen.height - 30, 2, 2), () -> true);
        });
    }

    private static MTEElectrolysisCell clientMachine(Fixture fixture) {
        TileEntity tile = Minecraft.getMinecraft().theWorld.getTileEntity(fixture.originX, Y, Z);
        check(
            tile instanceof BaseMetaTileEntity
                && ((BaseMetaTileEntity) tile).getMetaTileEntity() instanceof MTEElectrolysisCell,
            "The controller has not reached the client");
        return (MTEElectrolysisCell) ((BaseMetaTileEntity) tile).getMetaTileEntity();
    }

    private static void assertSurface(Fixture fixture) {
        float expected = fixture.machine.cell()
            .surface()
            .fill();
        float shown = surface(clientMachine(fixture));
        check(expected == shown, "Client shows " + shown + " instead of " + expected);
    }

    private static float surface(MTEElectrolysisCell machine) {
        ByteBuf packet = Unpooled.buffer();
        machine.writeToStream(packet);
        return packet.getFloat(packet.writerIndex() - 6);
    }

    private static EntityPlayerMP player() {
        return (EntityPlayerMP) MinecraftServer.getServer()
            .getConfigurationManager().playerEntityList.get(0);
    }

    private static int count(IInventory inventory, Materials material) {
        // The bus merges and sorts its stacks
        ItemStack sample = dust(material, 1);
        int amount = 0;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack != null && stack.isItemEqual(sample)) amount += stack.stackSize;
        }
        return amount;
    }

    private static ItemStack dust(Materials material, int amount) {
        return GTOreDictUnificator.get(OrePrefixes.dust, material, amount);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Fixture {

        private final int originX;
        private final WorldServer world;
        private final BaseMetaTileEntity controller;
        private final MTEElectrolysisCell machine;
        private final IInventory input;
        private MTEHatchOutput output;
        private BaseMetaTileEntity heating;
        private BaseMetaTileEntity electrolysis;

        private Fixture(GameTestHelper helper, int offset) {
            originX = X + offset;
            world = helper.getWorld();
            for (ProgressionTier tier : new ProgressionTier[] { ProgressionTier.STEAM, ProgressionTier.LV,
                ProgressionTier.MV, ProgressionTier.HV }) MachineProgression.certify(world, tier);
            FixtureWorld.loadAround(world, originX, Z);
            helper.afterTest(this::clear);
            clear();
            FakePlayer placer = FakePlayerFactory.getMinecraft(world);
            controller = place(placer, AluminiumElectrolysisCell.controller(), 0, 0, 0, ForgeDirection.NORTH);
            machine = (MTEElectrolysisCell) controller.getMetaTileEntity();
            machine.construct(AluminiumElectrolysisCell.controller(), false);
            input = (IInventory) place(placer, ItemList.Hatch_Input_Bus_HV.get(1), 1, 0, 0, ForgeDirection.NORTH)
                .getMetaTileEntity();
            output = (MTEHatchOutput) place(placer, ItemList.Hatch_Output_HV.get(1), 2, 0, 0, ForgeDirection.NORTH)
                .getMetaTileEntity();
            place(placer, ItemList.Hatch_Maintenance.get(1), -1, 0, 0, ForgeDirection.NORTH);
            heating = place(placer, ItemList.Hatch_Energy_HV.get(1), 0, -1, 0, ForgeDirection.NORTH);
            electrolysis = place(placer, ItemList.Hatch_Energy_HV.get(1), 0, 3, 1, ForgeDirection.NORTH);
            check(forms(), "Electrolysis cell did not form");
            machine.fixAllIssues();
        }

        private void useLvHatches() {
            FakePlayer placer = FakePlayerFactory.getMinecraft(world);
            place(placer, ItemList.Hatch_Input_Bus_LV.get(1), 1, 0, 0, ForgeDirection.NORTH);
            output = (MTEHatchOutput) place(placer, ItemList.Hatch_Output_LV.get(1), 2, 0, 0, ForgeDirection.NORTH)
                .getMetaTileEntity();
            heating = place(placer, ItemList.Hatch_Energy_LV.get(1), 0, -1, 0, ForgeDirection.NORTH);
            electrolysis = place(placer, ItemList.Hatch_Energy_LV.get(1), 0, 3, 1, ForgeDirection.NORTH);
            check(forms(), "Cell did not form with LV hatches");
            machine.fixAllIssues();
        }

        private void useEndlessPower() {
            for (ProgressionTier tier : ProgressionTier.values()) MachineProgression.certify(world, tier);
            FakePlayer placer = FakePlayerFactory.getMinecraft(world);
            for (int[] position : new int[][] { { -1, 0 }, { 3, 1 } }) {
                BaseMetaTileEntity tile = place(
                    placer,
                    ItemList.DebugEnergyHatch.get(1),
                    0,
                    position[0],
                    position[1],
                    ForgeDirection.NORTH);
                MTEHatchEnergyDebug hatch = (MTEHatchEnergyDebug) tile.getMetaTileEntity();
                hatch.setVoltageTier(3);
                hatch.setAmperage(2);
                hatch.setRefillInterval(1);
                tile.setStoredEU(Long.MAX_VALUE);
            }
            check(forms(), "Cell did not form with debug hatches");
            machine.fixAllIssues();
        }

        private void blockOutlet() {
            output.mFluid = Materials.Aluminium.getMolten(output.getCapacity());
        }

        private boolean forms() {
            return machine.checkStructure(true, controller);
        }

        private void fill(BaseMetaTileEntity hatch) {
            hatch.setStoredEU(hatch.getEUCapacity());
            check(hatch.getStoredEU() > 0, "Energy hatch refused power");
        }

        private boolean coilsGlow() {
            return GTCoilTracker.isCoilActive(world, originX, Y - 1, Z + 1);
        }

        /** Holds a stopped bath still and publishes its surface. */
        private void show(double alumina, double cryolite, double temperature, double aluminium) {
            controller.disableWorking();
            seed(alumina, cryolite, 0, temperature, aluminium);
            machine.onPostTick(controller, 10);
        }

        private void seed(double alumina, double cryolite, double powder, double temperature) {
            seed(alumina, cryolite, powder, temperature, 0);
        }

        private void seed(double alumina, double cryolite, double powder, double temperature, double aluminium) {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setDouble("Alumina", alumina);
            tag.setDouble("Cryolite", cryolite);
            tag.setDouble("Powder", powder);
            tag.setDouble("Temperature", temperature);
            tag.setDouble("Aluminium", aluminium);
            machine.cell()
                .load(tag);
        }

        private BaseMetaTileEntity place(FakePlayer placer, ItemStack stack, int x, int y, int z,
            ForgeDirection front) {
            world.setBlockToAir(originX + x, Y + y, Z + z);
            check(
                ((ItemBlock) stack.getItem())
                    .placeBlockAt(stack, placer, world, originX + x, Y + y, Z + z, 1, 0.5f, 0.5f, 0.5f, 0),
                "Could not place " + stack.getDisplayName());
            BaseMetaTileEntity tile = (BaseMetaTileEntity) world.getTileEntity(originX + x, Y + y, Z + z);
            tile.setFrontFacing(front);
            return tile;
        }

        private void clear() {
            world.setBlockToAir(originX, Y, Z - 2);
            for (int x = -ElectrolysisCellStructure.OFFSET_X; x < ElectrolysisCellStructure.WIDTH; x++)
                for (int y = -1; y <= ElectrolysisCellStructure.OFFSET_Y; y++)
                    for (int z = 0; z < ElectrolysisCellStructure.DEPTH; z++)
                        world.setBlockToAir(originX + x, Y + y, Z + z);
        }
    }
}
