package pl.kuba6000.gtnhextranerf.integration;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.TestPos;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import pl.kuba6000.gtnhextranerf.items.Tubes;
import pl.kuba6000.gtnhextranerf.materials.MaterialParts;
import pl.kuba6000.gtnhextranerf.progression.MachineProgression;
import pl.kuba6000.gtnhextranerf.progression.ProgressionTier;

/** Checks the published metal shaping recipes for every material and runs casting and cutting in real machines. */
@GameTestHolder("gtnhextranerfrecipes")
public final class MetalShapingScenarios {

    private MetalShapingScenarios() {}

    @GameTest(timeoutTicks = 200)
    public static void titaniumRecipes(GameTestHelper helper) {
        Materials metal = Materials.Titanium;
        ItemStack tube = Tubes.forRing(part(OrePrefixes.ring, metal, 1));
        check("Titanium Tube".equals(tube.getDisplayName()), "Unexpected tube name " + tube.getDisplayName());

        extrudes(ItemList.Shape_Extruder_Rod, metal, 1, 500, part(OrePrefixes.stickLong, metal, 1));
        extrudes(ItemList.Shape_Extruder_Ring, metal, 1, 500, tube);
        extrudes(ItemList.Shape_Extruder_Pipe_Tiny, metal, 1, 100, part(OrePrefixes.pipeTiny, metal, 2));
        extrudes(ItemList.Shape_Extruder_Pipe_Small, metal, 1, 100, part(OrePrefixes.pipeSmall, metal, 1));
        extrudes(ItemList.Shape_Extruder_Pipe_Medium, metal, 3, 260, part(OrePrefixes.pipeMedium, metal, 1));
        extrudes(ItemList.Shape_Extruder_Pipe_Large, metal, 6, 520, part(OrePrefixes.pipeLarge, metal, 1));
        extrudes(ItemList.Shape_Extruder_Pipe_Huge, metal, 12, 1020, part(OrePrefixes.pipeHuge, metal, 1));
        for (ItemList shape : new ItemList[] { ItemList.Shape_Extruder_Bolt, ItemList.Shape_Extruder_Rotor,
            ItemList.Shape_Extruder_Gear, ItemList.Shape_Extruder_Small_Gear, ItemList.Shape_Extruder_Turbine_Blade,
            ItemList.Shape_Extruder_Plate, ItemList.Shape_Extruder_Casing, ItemList.Shape_Extruder_Block })
            check(extruding(shape, metal) == null, "The Extruder still makes metal with " + shape);

        ItemStack smallDust = part(OrePrefixes.dustSmall, metal, 1);
        casts(
            ItemList.Shape_Mold_Rod,
            metal,
            88,
            150,
            part(OrePrefixes.stick, metal, 1),
            part(OrePrefixes.dustTiny, metal, 1));
        casts(ItemList.Shape_Mold_Rod_Long, metal, 180, 300, part(OrePrefixes.stickLong, metal, 1), smallDust);
        casts(ItemList.Shape_Mold_Ring, metal, 180, 300, tube, smallDust);
        casts(
            ItemList.Shape_Mold_Pipe_Tiny,
            metal,
            88,
            20,
            part(OrePrefixes.pipeTiny, metal, 1),
            part(OrePrefixes.dustTiny, metal, 1));
        casts(ItemList.Shape_Mold_Pipe_Small, metal, 180, 40, part(OrePrefixes.pipeSmall, metal, 1), smallDust);
        casts(
            ItemList.Shape_Mold_Pipe_Medium,
            metal,
            540,
            80,
            part(OrePrefixes.pipeMedium, metal, 1),
            part(OrePrefixes.dustSmall, metal, 3));
        casts(
            ItemList.Shape_Mold_Pipe_Large,
            metal,
            1080,
            160,
            part(OrePrefixes.pipeLarge, metal, 1),
            part(OrePrefixes.dustSmall, metal, 6));
        casts(
            ItemList.Shape_Mold_Pipe_Huge,
            metal,
            2160,
            320,
            part(OrePrefixes.pipeHuge, metal, 1),
            part(OrePrefixes.dust, metal, 3));
        casts(
            ItemList.Shape_Mold_Gear,
            metal,
            720,
            128,
            part(OrePrefixes.gearGt, metal, 1),
            part(OrePrefixes.dust, metal, 1));
        casts(ItemList.Shape_Mold_Gear_Small, metal, 180, 16, part(OrePrefixes.gearGtSmall, metal, 1), smallDust);
        casts(ItemList.Shape_Mold_Plate, metal, 144, 32, part(OrePrefixes.plate, metal, 1));
        casts(ItemList.Shape_Mold_Ingot, metal, 144, 32, part(OrePrefixes.ingot, metal, 1));
        for (ItemList mold : new ItemList[] { ItemList.Shape_Mold_Bolt, ItemList.Shape_Mold_Screw,
            ItemList.Shape_Mold_Rotor, ItemList.Shape_Mold_Turbine_Blade, ItemList.Shape_Mold_Casing })
            check(casting(mold, metal, 16000) == null, "The Fluid Solidifier still casts metal with " + mold);

        ItemStack[] tubeInput = { tube };
        produces(RecipeMaps.maceratorRecipes, tubeInput, null, part(OrePrefixes.dust, metal, 1));
        GTRecipe melted = find(RecipeMaps.fluidExtractionRecipes, tubeInput, null);
        check(
            melted != null && melted.mFluidOutputs[0].isFluidEqual(metal.getMolten(1))
                && melted.mFluidOutputs[0].amount == 144,
            "A tube does not melt back into one ingot of metal");
        helper.succeed();
    }

    @GameTest(timeoutTicks = 200)
    public static void brittleMetalsAreCastInsteadOfForged(GameTestHelper helper) {
        for (Materials metal : new Materials[] { Materials.Chrome, Materials.CastIron, Materials.Neodymium,
            Materials.NeodymiumMagnetic, Materials.SamariumMagnetic, Materials.HSSS, Materials.Neutronium }) {
            for (ItemList shape : new ItemList[] { ItemList.Shape_Extruder_Rod, ItemList.Shape_Extruder_Ring,
                ItemList.Shape_Extruder_Pipe_Medium, ItemList.Shape_Extruder_Wire })
                check(extruding(shape, metal) == null, "The Extruder accepts brittle " + metal + " for " + shape);
            Materials plain = metal == Materials.NeodymiumMagnetic ? Materials.Neodymium
                : metal == Materials.SamariumMagnetic ? Materials.Samarium : metal;
            produces(
                RecipeMaps.hammerRecipes,
                new ItemStack[] { part(OrePrefixes.stick, metal, 2) },
                null,
                part(OrePrefixes.dust, plain, 1));
            if (metal != Materials.Neutronium) produces(
                RecipeMaps.hammerRecipes,
                new ItemStack[] { part(OrePrefixes.ingot, metal, 3) },
                null,
                part(OrePrefixes.dust, plain, 3));
            requireNoHandForging(helper.getWorld(), metal, true);
            check(casting(ItemList.Shape_Mold_Rod, plain, 88) != null, plain + " cannot be cast into rods");
            check(casting(ItemList.Shape_Mold_Rod_Long, plain, 180) != null, plain + " cannot be cast into long rods");
        }
        requireNoHandForging(helper.getWorld(), Materials.Titanium, false);
        check(
            find(RecipeMaps.latheRecipes, new ItemStack[] { part(OrePrefixes.ingot, Materials.Chrome, 1) }, null)
                != null,
            "Chrome lost its Lathe fallback");
        check(
            extruding(ItemList.Shape_Extruder_File, Materials.Chrome) != null,
            "The Extruder no longer makes brittle tool heads");
        for (Materials metal : new Materials[] { Materials.Neodymium, Materials.Samarium }) check(
            find(RecipeMaps.polarizerRecipes, new ItemStack[] { part(OrePrefixes.stickLong, metal, 1) }, null) != null,
            metal + " long rods cannot be magnetized");
        casts(
            ItemList.Shape_Mold_Pipe_Medium,
            Materials.CastIron,
            540,
            80,
            part(OrePrefixes.pipeMedium, Materials.CastIron, 1),
            part(OrePrefixes.dustSmall, Materials.CastIron, 3));
        helper.succeed();
    }

    private static void requireNoHandForging(WorldServer world, Materials metal, boolean removed) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        grid.setInventorySlotContents(0, part(OrePrefixes.stick, metal, 1));
        grid.setInventorySlotContents(1, GTOreDictUnificator.getFirstOre("craftingToolHardHammer", 1));
        grid.setInventorySlotContents(2, part(OrePrefixes.stick, metal, 1));
        ItemStack result = CraftingManager.getInstance()
            .findMatchingRecipe(grid, world);
        check((result == null) == removed, metal + " rods forge by hand into " + result);
    }

    /** Follows every rod and ring back from its shape to the finished part. */
    @GameTest(timeoutTicks = 200)
    public static void everyMaterialKeepsItsParts(GameTestHelper helper) {
        Set<GTUtility.ItemId> cut = outputs(RecipeMaps.cutterRecipes);
        Set<GTUtility.ItemId> shownInNei = outputs(RecipeMaps.cutterFakeRecipes);
        Set<GTUtility.ItemId> turned = outputs(RecipeMaps.latheRecipes);
        List<String> missing = new ArrayList<>();
        int rods = 0, tubes = 0;
        for (RecipeMap<?> map : new RecipeMap<?>[] { RecipeMaps.extruderRecipes, RecipeMaps.fluidSolidifierRecipes })
            for (GTRecipe recipe : map.getAllRecipes()) {
                ItemStack output = recipe.mOutputs.length == 0 ? null : recipe.mOutputs[0];
                if (output == null) continue;
                if (Tubes.usesShape(recipe, ItemList.Shape_Extruder_Rod)
                    || Tubes.usesShape(recipe, ItemList.Shape_Mold_Rod_Long)) {
                    if (!MaterialParts.isForm(output, OrePrefixes.stickLong)) continue;
                    rods++;
                    requirePart(cut, output, OrePrefixes.stick, missing);
                    requirePart(shownInNei, output, OrePrefixes.stick, missing);
                    if (MaterialParts.find(output, OrePrefixes.stickLong, OrePrefixes.bolt, 1) != null)
                        requirePart(cut, output, OrePrefixes.bolt, missing);
                    if (MaterialParts.find(output, OrePrefixes.stickLong, OrePrefixes.screw, 1) != null)
                        requirePart(turned, output, OrePrefixes.screw, missing);
                } else if (Tubes.usesShape(recipe, ItemList.Shape_Extruder_Ring)
                    || Tubes.usesShape(recipe, ItemList.Shape_Mold_Ring)) {
                        tubes++;
                        GTRecipe cutting = find(
                            RecipeMaps.cutterRecipes,
                            new ItemStack[] { output },
                            Materials.Lubricant.getFluid(8000));
                        check(
                            cutting != null && cutting.mOutputs[0].stackSize == 4
                                && MaterialParts.isForm(cutting.mOutputs[0], OrePrefixes.ring),
                            output.getDisplayName() + " cannot be cut into rings");
                        check(
                            shownInNei.contains(MaterialParts.id(cutting.mOutputs[0])),
                            "NEI does not show how to cut " + output.getDisplayName());
                    }
            }
        helper.recordDiagnostic(rods + " long rod recipes, " + tubes + " tube recipes, missing parts: " + missing);
        check(rods > 600 && tubes > 600, "Too few shaped parts: " + rods + " rods, " + tubes + " tubes");
        check(missing.isEmpty(), "Parts without a machine recipe: " + missing);
        helper.succeed();
    }

    @GameTest(template = "gtnhextranerftests:native_fixture", timeoutTicks = 1200)
    public static void castingReturnsWasteAndTubesAreCut(GameTestHelper helper) {
        WorldServer world = helper.getWorld();
        for (ProgressionTier tier : ProgressionTier.values()) MachineProgression.certify(world, tier);
        TestPos pos = helper.absolute("workbench");
        ItemStack ring = part(OrePrefixes.ring, Materials.Steel, 4);
        ItemStack tube = Tubes.forRing(ring);
        List<ItemStack> cast = work(
            world,
            pos,
            ItemList.Machine_MV_FluidSolidifier,
            ItemList.Shape_Mold_Ring.get(1),
            Materials.Steel.getMolten(180),
            2);
        requireItems(cast, tube, part(OrePrefixes.dustSmall, Materials.Steel, 1));
        List<ItemStack> rings = work(
            world,
            pos,
            ItemList.Machine_MV_Cutter,
            tube,
            Materials.Lubricant.getFluid(1000),
            1);
        requireItems(rings, ring);
        helper.succeed();
    }

    private static List<ItemStack> work(WorldServer world, TestPos pos, ItemList machineItem, ItemStack input,
        FluidStack fluid, int expectedStacks) {
        BaseMetaTileEntity tile = TransformerIntegrationTests
            .placeAt(world, machineItem.get(1), pos.x(), pos.y(), pos.z());
        try {
            MTEBasicMachine machine = (MTEBasicMachine) tile.getMetaTileEntity();
            machine.setInventorySlotContents(machine.getInputSlot(), input.copy());
            machine.setFillableStack(fluid.copy());
            List<ItemStack> outputs = new ArrayList<>();
            for (int i = 0; i < 6000 && outputs.size() < expectedStacks; i++) {
                tile.setStoredEU(tile.getEUCapacity());
                tile.updateEntityProfiled();
                outputs.clear();
                for (int slot = 0; slot < machine.mOutputItems.length; slot++) {
                    ItemStack output = machine.getStackInSlot(machine.getOutputSlot() + slot);
                    if (output != null) outputs.add(output.copy());
                }
            }
            return outputs;
        } finally {
            world.setBlockToAir(pos.x(), pos.y(), pos.z());
        }
    }

    private static void requireItems(Collection<ItemStack> actual, ItemStack... expected) {
        check(actual.size() == expected.length, "Expected " + expected.length + " outputs, got " + actual);
        for (ItemStack item : expected) check(
            actual.stream()
                .anyMatch(output -> ItemStack.areItemStacksEqual(output, item)),
            "Missing " + item.getDisplayName() + " in " + actual);
    }

    private static void requirePart(Set<GTUtility.ItemId> made, ItemStack longRod, OrePrefixes form,
        List<String> missing) {
        ItemStack part = MaterialParts.find(longRod, OrePrefixes.stickLong, form, 1);
        if (part == null || !made.contains(MaterialParts.id(part)))
            missing.add(form + " of " + longRod.getDisplayName());
    }

    private static Set<GTUtility.ItemId> outputs(RecipeMap<?> map) {
        Set<GTUtility.ItemId> outputs = new HashSet<>();
        for (GTRecipe recipe : map.getAllRecipes())
            for (ItemStack output : recipe.mOutputs) if (output != null) outputs.add(MaterialParts.id(output));
        return outputs;
    }

    private static void extrudes(ItemList shape, Materials metal, int ingots, int ticks, ItemStack output) {
        GTRecipe recipe = extruding(shape, metal);
        check(recipe != null, "No Extruder recipe for " + output.getDisplayName());
        requireOutputs(recipe, output);
        check(
            recipe.mDuration == ticks && ingots(recipe) == ingots,
            output.getDisplayName() + " takes " + recipe.mDuration + " ticks and " + ingots(recipe) + " ingots");
    }

    private static int ingots(GTRecipe recipe) {
        int amount = 0;
        for (ItemStack input : recipe.mInputs) amount += input.stackSize;
        return amount;
    }

    private static GTRecipe extruding(ItemList shape, Materials metal) {
        return find(
            RecipeMaps.extruderRecipes,
            new ItemStack[] { part(OrePrefixes.ingot, metal, 64), shape.get(1) },
            null);
    }

    private static void casts(ItemList mold, Materials metal, int amount, int ticks, ItemStack... outputs) {
        check(casting(mold, metal, amount - 1) == null, mold + " accepts less than " + amount + " mB");
        GTRecipe recipe = casting(mold, metal, amount);
        check(recipe != null, "No casting recipe for " + outputs[0].getDisplayName());
        requireOutputs(recipe, outputs);
        check(
            recipe.mDuration == ticks && recipe.mFluidInputs[0].amount == amount,
            outputs[0].getDisplayName() + " is cast in " + recipe.mDuration + " ticks");
    }

    private static GTRecipe casting(ItemList mold, Materials metal, int amount) {
        return find(RecipeMaps.fluidSolidifierRecipes, new ItemStack[] { mold.get(1) }, metal.getMolten(amount));
    }

    private static void produces(RecipeMap<?> map, ItemStack[] inputs, FluidStack fluid, ItemStack output) {
        GTRecipe recipe = find(map, inputs, fluid);
        check(recipe != null, map.unlocalizedName + " does not make " + output.getDisplayName());
        requireOutputs(recipe, output);
    }

    private static void requireOutputs(GTRecipe recipe, ItemStack... expected) {
        check(recipe.mOutputs.length == expected.length, "Unexpected output count for " + expected[0].getDisplayName());
        for (int i = 0; i < expected.length; i++) check(
            ItemStack.areItemStacksEqual(recipe.mOutputs[i], expected[i]),
            "Expected " + expected[i] + ", got " + recipe.mOutputs[i]);
    }

    private static GTRecipe find(RecipeMap<?> map, ItemStack[] inputs, FluidStack fluid) {
        return map.findRecipeQuery()
            .items(inputs)
            .fluids(fluid == null ? new FluidStack[0] : new FluidStack[] { fluid })
            .voltage(Long.MAX_VALUE)
            .find();
    }

    private static ItemStack part(OrePrefixes form, Materials material, int amount) {
        ItemStack part = GTOreDictUnificator.get(form, material, amount);
        check(part != null, "Missing " + form + " of " + material.mName);
        return part;
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
