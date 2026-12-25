package pl.kuba6000.gtnhextranerf.loader.recipes;

import static pl.kuba6000.gtnhextranerf.loader.recipes.ShapedParts.outputs;
import static pl.kuba6000.gtnhextranerf.loader.recipes.ShapedParts.remove;
import static pl.kuba6000.gtnhextranerf.loader.recipes.ShapedParts.removeCraftable;
import static pl.kuba6000.gtnhextranerf.loader.recipes.ShapedParts.requireMade;
import static pl.kuba6000.gtnhextranerf.loader.recipes.ShapedParts.shaped;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;
import pl.kuba6000.gtnhextranerf.audit.AuditScope;
import pl.kuba6000.gtnhextranerf.items.Tubes;
import pl.kuba6000.gtnhextranerf.materials.MaterialParts;
import pl.kuba6000.gtnhextranerf.recipes.RecipeContext;
import pl.kuba6000.gtnhextranerf.recipes.RecipeModule;
import pl.kuba6000.gtnhextranerf.recipes.RecipeRegistry;
import pl.kuba6000.gtnhextranerf.recipes.RecipeValidationException;
import pl.kuba6000.gtnhextranerf.recipes.machine.MachineRecipes;
import pl.kuba6000.gtnhextranerf.recipes.machine.RecipeChange;
import pl.kuba6000.gtnhextranerf.recipes.machine.RecipeMatch;

/**
 * Limits the Extruder to slow, lossless rods, tubes and pipes, and gives the Fluid Solidifier casting waste. Smaller
 * parts are cut, turned or assembled. Must run after every module that adds casting recipes.
 */
public final class MetalShapingRecipes implements RecipeModule {

    /** Extruding takes 1.5 times as long as melting and casting the same amount of metal. */
    private static final int LONG_ROD_TICKS = 25 * GTRecipeBuilder.SECONDS;

    private enum Pipe {

        // Two tiny pipes come out of one recipe
        TINY(OrePrefixes.pipeTiny, ItemList.Shape_Extruder_Pipe_Tiny, ItemList.Shape_Mold_Pipe_Tiny, 50),
        SMALL(OrePrefixes.pipeSmall, ItemList.Shape_Extruder_Pipe_Small, ItemList.Shape_Mold_Pipe_Small, 100),
        MEDIUM(OrePrefixes.pipeMedium, ItemList.Shape_Extruder_Pipe_Medium, ItemList.Shape_Mold_Pipe_Medium, 260),
        LARGE(OrePrefixes.pipeLarge, ItemList.Shape_Extruder_Pipe_Large, ItemList.Shape_Mold_Pipe_Large, 520),
        HUGE(OrePrefixes.pipeHuge, ItemList.Shape_Extruder_Pipe_Huge, ItemList.Shape_Mold_Pipe_Huge, 1020);

        private final OrePrefixes form;
        private final ItemList extruderShape;
        private final ItemList mold;
        private final int extrudingTicks;

        Pipe(OrePrefixes form, ItemList extruderShape, ItemList mold, int extrudingTicks) {
            this.form = form;
            this.extruderShape = extruderShape;
            this.mold = mold;
            this.extrudingTicks = extrudingTicks;
        }
    }

    @Override
    public void register(RecipeRegistry registry) {
        registry.register(AuditScope.REPLACE_SHAPED_RODS_WITH_LONG_RODS, MetalShapingRecipes::cutRods);
        // Tube cutting is derived from long rod cutting, so the rods have to be complete first
        registry.register(AuditScope.REPLACE_SHAPED_RINGS_WITH_TUBES, MetalShapingRecipes::cutRings);
        registry.register(AuditScope.REMOVE_SHAPED_ROTORS, MetalShapingRecipes::assembleRotors);
        registry.register(AuditScope.REMOVE_EXTRUDED_GEARS, MetalShapingRecipes::castGears);
        registry.register(AuditScope.REMOVE_SHAPED_TURBINE_BLADES, MetalShapingRecipes::pressTurbineBlades);
        registry.register(AuditScope.REMOVE_EXTRUDED_SHEETS_AND_BLOCKS, MetalShapingRecipes::formSheetsAndBlocks);
        registry.register(AuditScope.ADD_CASTING_WASTE, MetalShapingRecipes::wasteMetalInMolds);
        registry.register(AuditScope.SLOW_EXTRUDED_PIPES, MetalShapingRecipes::slowPipes);
    }

    private static void cutRods(RecipeContext recipes) {
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        MachineRecipes solidifier = recipes.machine(RecipeMaps.fluidSolidifierRecipes);
        List<GTRecipe> extrudedRods = shaped(extruder, ItemList.Shape_Extruder_Rod, OrePrefixes.stick);
        List<GTRecipe> castRods = shaped(solidifier, ItemList.Shape_Mold_Rod, OrePrefixes.stick);
        List<GTRecipe> extrudedBolts = cuttableBolts(extruder, ItemList.Shape_Extruder_Bolt);
        List<GTRecipe> castBolts = cuttableBolts(solidifier, ItemList.Shape_Mold_Bolt);
        List<GTRecipe> castScrews = shaped(solidifier, ItemList.Shape_Mold_Screw, OrePrefixes.screw);

        MachineRecipes cutter = recipes.machine(RecipeMaps.cutterRecipes);
        addMissingRodCuts(cutter, extrudedRods);
        addMissingBoltCuts(cutter, outputs(extrudedBolts, castBolts));
        for (ItemStack screw : outputs(castScrews)) addMissingLatheRecipe(recipes, screw);

        for (GTRecipe recipe : extrudedRods) {
            ItemStack rod = recipe.mOutputs[0];
            if (rod.stackSize != 2) throw new RecipeValidationException("Unexpected extruded rod amount: " + rod);
            extruder.modifyKnownOne(
                recipe,
                RecipeChange.builder()
                    .itemOutputs(part(rod, OrePrefixes.stick, OrePrefixes.stickLong, 1))
                    .duration(Math.max(recipe.mDuration, LONG_ROD_TICKS))
                    .build());
        }
        requireMade(
            recipes,
            outputs(castRods).stream()
                .map(rod -> part(rod, OrePrefixes.stick, OrePrefixes.stickLong, 1))
                .collect(Collectors.toList()),
            RecipeMaps.extruderRecipes,
            RecipeMaps.fluidSolidifierRecipes);
        remove(recipes, extruder, extrudedBolts, RecipeMaps.cutterRecipes);
        remove(recipes, solidifier, castRods, RecipeMaps.cutterRecipes);
        remove(recipes, solidifier, castBolts, RecipeMaps.cutterRecipes);
        remove(recipes, solidifier, castScrews, RecipeMaps.latheRecipes);
    }

    /**
     * GregTech has no cutting recipe for some long rods, because their rods could always be extruded. Its extruding
     * time
     * is twice the material's mass, which gives the native cutting time and coolant use.
     */
    private static void addMissingRodCuts(MachineRecipes cutter, List<GTRecipe> extrudedRods) {
        Map<GTUtility.ItemId, List<GTRecipe>> cuts = byOnlyItemInput(cutter);
        Set<GTUtility.ItemId> added = new HashSet<>();
        for (GTRecipe extruded : extrudedRods) {
            ItemStack rod = extruded.mOutputs[0];
            ItemStack longRod = part(rod, OrePrefixes.stick, OrePrefixes.stickLong, 1);
            if (!making(cuts, longRod, rod).isEmpty() || !added.add(MaterialParts.id(rod))) continue;
            int mass = Math.max(1, extruded.mDuration / 2);
            // Extruding needs at least MV, while cutting ordinary materials needs only LV
            int eut = extruded.mEUt < TierEU.RECIPE_EV ? 4 : extruded.mEUt;
            int work = (int) Math.min(Integer.MAX_VALUE, (long) mass * eut);
            cut(cutter, longRod, rod, Materials.Lubricant.getFluid(coolant(work / 1280, 250)), mass, eut);
            cut(
                cutter,
                longRod,
                rod,
                Materials.DimensionallyShiftedSuperfluid.getFluid(coolant(work / 4000, 10)),
                Math.max(1, mass * 2 / 5),
                eut);
        }
    }

    private static int coolant(int amount, int maximum) {
        return Math.max(1, Math.min(maximum, amount));
    }

    private static void cut(MachineRecipes cutter, ItemStack longRod, ItemStack rod, FluidStack coolant, int duration,
        int eut) {
        ItemStack output = GTUtility.copyAmount(2, rod);
        cutter.addOne(
            GTRecipeBuilder.builder()
                .itemInputs(longRod)
                .itemOutputs(output)
                .fluidInputs(coolant)
                .duration(duration)
                .eut(eut),
            RecipeMatch.builder()
                .itemInputs(longRod)
                .itemOutputs(output)
                .fluidInputs(coolant)
                .build());
    }

    /** Rhugnor has bolts but no rods, so its bolts keep their original recipes. */
    private static List<GTRecipe> cuttableBolts(MachineRecipes machine, ItemList shape) {
        return shaped(machine, shape, OrePrefixes.bolt).stream()
            .filter(recipe -> MaterialParts.find(recipe.mOutputs[0], OrePrefixes.bolt, OrePrefixes.stick, 1) != null)
            .collect(Collectors.toList());
    }

    private static void addMissingBoltCuts(MachineRecipes cutter, Collection<ItemStack> bolts) {
        Map<GTUtility.ItemId, List<GTRecipe>> cuts = byOnlyItemInput(cutter);
        for (ItemStack bolt : bolts) {
            ItemStack rod = part(bolt, OrePrefixes.bolt, OrePrefixes.stick, 1);
            if (!making(cuts, rod, bolt).isEmpty()) continue;
            ItemStack longRod = part(bolt, OrePrefixes.bolt, OrePrefixes.stickLong, 1);
            for (GTRecipe cut : templates(making(cuts, longRod, rod), bolt))
                copyCut(cutter, cut, rod, GTUtility.copyAmount(4, bolt), 2);
        }
    }

    private static void addMissingLatheRecipe(RecipeContext recipes, ItemStack screw) {
        MachineRecipes lathe = recipes.machine(RecipeMaps.latheRecipes);
        ItemStack bolt = part(screw, OrePrefixes.screw, OrePrefixes.bolt, 1);
        ItemStack output = GTUtility.copyAmount(1, screw);
        if (!lathe.select(recipe -> hasOnlyItemInput(recipe, bolt) && same(recipe.mOutputs[0], screw))
            .isEmpty()) return;
        lathe.addOne(
            GTRecipeBuilder.builder()
                .itemInputs(bolt)
                .itemOutputs(output)
                .duration(GTRecipeBuilder.SECONDS)
                .eut(4),
            RecipeMatch.builder()
                .itemInputs(bolt)
                .itemOutputs(output)
                .build());
    }

    private static void cutRings(RecipeContext recipes) {
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        MachineRecipes solidifier = recipes.machine(RecipeMaps.fluidSolidifierRecipes);
        List<GTRecipe> extruded = shaped(extruder, ItemList.Shape_Extruder_Ring, OrePrefixes.ring);
        List<GTRecipe> cast = shaped(solidifier, ItemList.Shape_Mold_Ring, OrePrefixes.ring);

        MachineRecipes cutter = recipes.machine(RecipeMaps.cutterRecipes);
        Map<GTUtility.ItemId, List<GTRecipe>> cuts = byOnlyItemInput(cutter);
        Map<RecipeMap<?>, Map<GTUtility.ItemId, List<GTRecipe>>> recycling = new HashMap<>();
        for (RecipeMap<?> map : new RecipeMap<?>[] { RecipeMaps.maceratorRecipes, RecipeMaps.fluidExtractionRecipes })
            recycling.put(map, byOnlyItemInput(recipes.machine(map)));
        for (ItemStack ring : outputs(extruded, cast)) {
            ItemStack tube = Tubes.forRing(ring);
            ItemStack longRod = part(ring, OrePrefixes.ring, OrePrefixes.stickLong, 1);
            ItemStack rod = part(ring, OrePrefixes.ring, OrePrefixes.stick, 1);
            // Three cuts instead of one
            for (GTRecipe cut : templates(making(cuts, longRod, rod), ring))
                copyCut(cutter, cut, tube, GTUtility.copyAmount(4, ring), 3);
            // A tube holds as much metal as a long rod
            recycling.forEach((map, recyclers) -> {
                for (GTRecipe recycler : recyclers.getOrDefault(MaterialParts.id(longRod), new ArrayList<>()))
                    recipes.machine(map)
                        .addCopyOne(
                            recycler,
                            RecipeChange.builder()
                                .itemInputs(tube)
                                .build(),
                            recipe -> hasOnlyItemInput(recipe, tube));
            });
        }

        for (GTRecipe recipe : extruded) {
            ItemStack ring = recipe.mOutputs[0];
            if (ring.stackSize != 4) throw new RecipeValidationException("Unexpected extruded ring amount: " + ring);
            extruder.modifyKnownOne(
                recipe,
                RecipeChange.builder()
                    .itemOutputs(Tubes.forRing(ring))
                    .duration(Math.max(recipe.mDuration, LONG_ROD_TICKS))
                    .build());
        }
        for (GTRecipe recipe : cast) {
            ItemStack ring = recipe.mOutputs[0];
            requireAmount(recipe, GTRecipeBuilder.QUARTER_INGOTS);
            // The same casting time as the native long rod
            solidifier.modifyKnownOne(
                recipe,
                wasteful(
                    recipe.mFluidInputs[0],
                    GTRecipeBuilder.INGOTS,
                    Tubes.forRing(ring),
                    dust -> MaterialParts.find(ring, OrePrefixes.ring, dust.form, dust.amount))
                        .duration(recipe.mDuration * 3)
                        .build());
        }
    }

    private static void assembleRotors(RecipeContext recipes) {
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        MachineRecipes solidifier = recipes.machine(RecipeMaps.fluidSolidifierRecipes);
        remove(
            recipes,
            extruder,
            shaped(extruder, ItemList.Shape_Extruder_Rotor, OrePrefixes.rotor),
            RecipeMaps.assemblerRecipes);
        remove(
            recipes,
            solidifier,
            shaped(solidifier, ItemList.Shape_Mold_Rotor, OrePrefixes.rotor),
            RecipeMaps.assemblerRecipes);
    }

    private static void castGears(RecipeContext recipes) {
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        // A few metals, such as Annealed Copper, cannot be cast at all
        removeCraftable(
            recipes,
            extruder,
            shaped(extruder, ItemList.Shape_Extruder_Gear, OrePrefixes.gearGt),
            RecipeMaps.fluidSolidifierRecipes);
        removeCraftable(
            recipes,
            extruder,
            shaped(extruder, ItemList.Shape_Extruder_Small_Gear, OrePrefixes.gearGtSmall),
            RecipeMaps.fluidSolidifierRecipes);
    }

    private static void pressTurbineBlades(RecipeContext recipes) {
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        MachineRecipes solidifier = recipes.machine(RecipeMaps.fluidSolidifierRecipes);
        remove(
            recipes,
            extruder,
            shaped(extruder, ItemList.Shape_Extruder_Turbine_Blade, OrePrefixes.turbineBlade),
            RecipeMaps.formingPressRecipes);
        remove(
            recipes,
            solidifier,
            shaped(solidifier, ItemList.Shape_Mold_Turbine_Blade, OrePrefixes.turbineBlade),
            RecipeMaps.formingPressRecipes);
    }

    private static void formSheetsAndBlocks(RecipeContext recipes) {
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        MachineRecipes solidifier = recipes.machine(RecipeMaps.fluidSolidifierRecipes);
        // Glass panes and ceramic plates have no bending recipe
        remove(
            recipes,
            extruder,
            shaped(extruder, ItemList.Shape_Extruder_Plate, OrePrefixes.plate),
            RecipeMaps.benderRecipes,
            RecipeMaps.alloySmelterRecipes,
            RecipeMaps.formingPressRecipes);
        remove(
            recipes,
            extruder,
            shaped(extruder, ItemList.Shape_Extruder_Casing, OrePrefixes.itemCasing),
            RecipeMaps.cutterRecipes);
        remove(
            recipes,
            solidifier,
            shaped(solidifier, ItemList.Shape_Mold_Casing, OrePrefixes.itemCasing),
            RecipeMaps.cutterRecipes);
        remove(
            recipes,
            extruder,
            shaped(extruder, ItemList.Shape_Extruder_Block, OrePrefixes.block),
            RecipeMaps.compressorRecipes,
            RecipeMaps.alloySmelterRecipes,
            RecipeMaps.fluidSolidifierRecipes);
    }

    private static void wasteMetalInMolds(RecipeContext recipes) {
        MachineRecipes solidifier = recipes.machine(RecipeMaps.fluidSolidifierRecipes);
        wasteMetal(solidifier, ItemList.Shape_Mold_Rod_Long, OrePrefixes.stickLong);
        wasteMetal(solidifier, ItemList.Shape_Mold_Gear, OrePrefixes.gearGt);
        wasteMetal(solidifier, ItemList.Shape_Mold_Gear_Small, OrePrefixes.gearGtSmall);
        for (Pipe pipe : Pipe.values()) wasteMetal(solidifier, pipe.mold, pipe.form);
    }

    private static void wasteMetal(MachineRecipes solidifier, ItemList mold, OrePrefixes form) {
        for (GTRecipe recipe : shaped(solidifier, mold, form)) {
            ItemStack output = recipe.mOutputs[0];
            solidifier.modifyKnownOne(
                recipe,
                wasteful(
                    recipe.mFluidInputs[0],
                    recipe.mFluidInputs[0].amount,
                    output,
                    dust -> MaterialParts.find(output, form, dust.form, dust.amount)).build());
        }
    }

    private static void slowPipes(RecipeContext recipes) {
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        for (Pipe pipe : Pipe.values()) for (GTRecipe recipe : shaped(extruder, pipe.extruderShape, pipe.form)) {
            int ticks = pipe.extrudingTicks * recipe.mOutputs[0].stackSize;
            extruder.modifyKnownOne(
                recipe,
                RecipeChange.builder()
                    .duration(Math.max(recipe.mDuration, ticks))
                    .build());
        }
    }

    /** Metal left in the mold: a quarter of the casting, rounded down to whole tiny dust piles. */
    private static RecipeChange.Builder wasteful(FluidStack metal, int castAmount, ItemStack output, WasteDust dust) {
        Waste waste = Waste.of(castAmount);
        RecipeChange.Builder change = RecipeChange.builder()
            .fluidInputAmount(metal, castAmount + waste.metal);
        ItemStack returned = dust.of(waste);
        return returned == null ? change.itemOutputs(output) : change.itemOutputs(output, returned);
    }

    @FunctionalInterface
    private interface WasteDust {

        /** Null when the material has no dust, in which case the extra metal is lost. */
        ItemStack of(Waste waste);
    }

    private static final class Waste {

        private final int metal;
        private final OrePrefixes form;
        private final int amount;

        private Waste(int metal, OrePrefixes form, int unit) {
            this.metal = metal;
            this.form = form;
            amount = metal / unit;
        }

        private static Waste of(int castAmount) {
            int quarter = castAmount / 4;
            if (quarter >= GTRecipeBuilder.INGOTS && quarter % GTRecipeBuilder.INGOTS == 0)
                return new Waste(quarter, OrePrefixes.dust, GTRecipeBuilder.INGOTS);
            if (quarter >= GTRecipeBuilder.QUARTER_INGOTS && quarter % GTRecipeBuilder.QUARTER_INGOTS == 0)
                return new Waste(quarter, OrePrefixes.dustSmall, GTRecipeBuilder.QUARTER_INGOTS);
            int tiny = quarter / GTRecipeBuilder.NUGGETS;
            if (tiny == 0) throw new RecipeValidationException("Casting is too small for waste: " + castAmount);
            return new Waste(tiny * GTRecipeBuilder.NUGGETS, OrePrefixes.dustTiny, GTRecipeBuilder.NUGGETS);
        }
    }

    private static void copyCut(MachineRecipes cutter, GTRecipe cut, ItemStack input, ItemStack output, int cuts) {
        FluidStack coolant = cut.mFluidInputs[0];
        cutter.addCopyOne(
            cut,
            RecipeChange.builder()
                .itemInputs(input)
                .itemOutputs(output)
                .fluidInputAmount(coolant, coolant.amount * cuts)
                .duration(cut.mDuration * cuts)
                .build(),
            recipe -> hasOnlyItemInput(recipe, input) && same(recipe.mOutputs[0], output)
                && recipe.mFluidInputs[0].isFluidEqual(coolant));
    }

    private static void requireAmount(GTRecipe recipe, int amount) {
        if (recipe.mFluidInputs.length != 1 || recipe.mFluidInputs[0].amount != amount)
            throw new RecipeValidationException("Unexpected casting amount for " + recipe.mOutputs[0].getDisplayName());
    }

    private static Map<GTUtility.ItemId, List<GTRecipe>> byOnlyItemInput(MachineRecipes machine) {
        Map<GTUtility.ItemId, List<GTRecipe>> recipes = new HashMap<>();
        for (GTRecipe recipe : machine.select(recipe -> recipe.mInputs.length == 1 && recipe.mInputs[0] != null))
            recipes.computeIfAbsent(MaterialParts.id(recipe.mInputs[0]), id -> new ArrayList<>())
                .add(recipe);
        return recipes;
    }

    private static List<GTRecipe> making(Map<GTUtility.ItemId, List<GTRecipe>> byInput, ItemStack input,
        ItemStack output) {
        return byInput.getOrDefault(MaterialParts.id(input), new ArrayList<>())
            .stream()
            .filter(recipe -> recipe.mOutputs.length > 0 && same(recipe.mOutputs[0], output))
            .collect(Collectors.toList());
    }

    private static List<GTRecipe> templates(List<GTRecipe> cuts, ItemStack part) {
        if (cuts.isEmpty())
            throw new RecipeValidationException("No cutting recipe to follow for " + part.getDisplayName());
        return cuts;
    }

    private static ItemStack part(ItemStack stack, OrePrefixes form, OrePrefixes wanted, int amount) {
        ItemStack found = MaterialParts.find(stack, form, wanted, amount);
        if (found == null) throw new RecipeValidationException("Missing " + wanted + " for " + stack.getDisplayName());
        return found;
    }

    private static boolean hasOnlyItemInput(GTRecipe recipe, ItemStack input) {
        return recipe.mInputs.length == 1 && recipe.mInputs[0] != null && same(recipe.mInputs[0], input);
    }

    private static boolean same(ItemStack first, ItemStack second) {
        return first != null && first.getItem() == second.getItem() && first.getItemDamage() == second.getItemDamage();
    }
}
