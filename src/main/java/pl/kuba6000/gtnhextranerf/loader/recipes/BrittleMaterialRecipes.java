package pl.kuba6000.gtnhextranerf.loader.recipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.ToolDictNames;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import pl.kuba6000.gtnhextranerf.audit.AuditScope;
import pl.kuba6000.gtnhextranerf.items.Tubes;
import pl.kuba6000.gtnhextranerf.materials.MaterialParts;
import pl.kuba6000.gtnhextranerf.recipes.RecipeContext;
import pl.kuba6000.gtnhextranerf.recipes.RecipeModule;
import pl.kuba6000.gtnhextranerf.recipes.RecipeRegistry;
import pl.kuba6000.gtnhextranerf.recipes.RecipeValidationException;
import pl.kuba6000.gtnhextranerf.recipes.crafting.CraftingRecipeBuilder;
import pl.kuba6000.gtnhextranerf.recipes.machine.MachineRecipes;
import pl.kuba6000.gtnhextranerf.recipes.machine.RecipeChange;

/**
 * Brittle metals cannot be extruded into rods, tubes, pipes or wire, and shatter under a hammer. They have to be cast
 * or
 * turned on a lathe. Must run after {@link MetalShapingRecipes}.
 */
public final class BrittleMaterialRecipes implements RecipeModule {

    private static final String[] MATERIALS = { "TungstenCarbide", "SiliconCarbide", "TantalumCarbide",
        "ZirconiumCarbide", "TungstenTitaniumCarbide", "CastIron", "Chrome", "Bismuth", "Antimony", "Manganese",
        "Neodymium", "Iridium", "Samarium", "HSSS", "Ruridit", "YttriumBariumCuprate", "Osmiridium", "NaquadahAlloy",
        "Osmium", "Europium", "Americium", "Neutronium" };
    /** There is no molten magnet, so magnets are cast from the plain metal and magnetized afterwards. */
    private static final String[] MAGNETS = { "Neodymium", "Samarium" };

    private static final ItemList[] EXTRUDED_FROM_INGOTS = { ItemList.Shape_Extruder_Rod, ItemList.Shape_Extruder_Ring,
        ItemList.Shape_Extruder_Pipe_Tiny, ItemList.Shape_Extruder_Pipe_Small, ItemList.Shape_Extruder_Pipe_Medium,
        ItemList.Shape_Extruder_Pipe_Large, ItemList.Shape_Extruder_Pipe_Huge };

    @Override
    public void register(RecipeRegistry registry) {
        registry.register(AuditScope.MAKE_MATERIALS_BRITTLE, BrittleMaterialRecipes::makeBrittle);
    }

    private static void makeBrittle(RecipeContext recipes) {
        Map<String, ItemStack> dusts = dustByMaterial();
        MachineRecipes extruder = recipes.machine(RecipeMaps.extruderRecipes);
        List<GTRecipe> shapes = new ArrayList<>();
        for (ItemList shape : EXTRUDED_FROM_INGOTS) shapes.addAll(extruded(extruder, shape, dusts));
        ShapedParts.remove(recipes, extruder, shapes, RecipeMaps.fluidSolidifierRecipes);
        ShapedParts.remove(
            recipes,
            extruder,
            extruded(extruder, ItemList.Shape_Extruder_Wire, dusts),
            RecipeMaps.wiremillRecipes);

        dusts.forEach((material, dust) -> {
            shatter(recipes, material, OrePrefixes.stick, OrePrefixes.stickLong, 2, dust, 1);
            // Neutronium cannot be hammered into plates
            if (!"Neutronium".equals(material))
                shatter(recipes, material, OrePrefixes.ingot, OrePrefixes.plate, 3, dust, 3);
            // Only materials below IV have this recipe
            recipes.crafting()
                .removeAll(
                    CraftingRecipeBuilder.shaped()
                        .pattern("ShS")
                        .ingredient('S', OrePrefixes.stick.getName() + material)
                        .ingredient('h', ToolDictNames.craftingToolHardHammer.name())
                        .output(part(OrePrefixes.stickLong, material, 1))
                        .build());
        });
    }

    /** Magnetic metals shatter into plain dust. */
    private static Map<String, ItemStack> dustByMaterial() {
        Map<String, ItemStack> dusts = new HashMap<>();
        for (String material : MATERIALS) dusts.put(material, part(OrePrefixes.dust, material, 1));
        for (String metal : MAGNETS) dusts.put(metal + "Magnetic", dusts.get(metal));
        return dusts;
    }

    private static List<GTRecipe> extruded(MachineRecipes extruder, ItemList shape, Map<String, ItemStack> brittle) {
        // Demagnetizing an ingot also uses a shape, but not one of these
        return extruder.select(recipe -> {
            if (!Tubes.usesShape(recipe, shape)) return false;
            for (ItemStack input : recipe.mInputs)
                if (brittle.containsKey(MaterialParts.materialName(input, OrePrefixes.ingot))) return true;
            return false;
        });
    }

    private static void shatter(RecipeContext recipes, String material, OrePrefixes form, OrePrefixes forged,
        int consumed, ItemStack dust, int amount) {
        MachineRecipes hammer = recipes.machine(RecipeMaps.hammerRecipes);
        List<GTRecipe> forging = hammer.select(
            recipe -> recipe.mInputs.length == 1 && recipe.mInputs[0] != null
                && recipe.mInputs[0].stackSize == consumed
                && recipe.mOutputs.length == 1
                && material.equals(MaterialParts.materialName(recipe.mInputs[0], form))
                && MaterialParts.isForm(recipe.mOutputs[0], forged));
        if (forging.isEmpty())
            throw new RecipeValidationException("Missing forging recipe for " + form + " of " + material);
        ItemStack shards = dust.copy();
        shards.stackSize = amount;
        for (GTRecipe recipe : forging) hammer.modifyKnownOne(
            recipe,
            RecipeChange.builder()
                .itemOutputs(shards)
                .build());
    }

    private static ItemStack part(OrePrefixes form, String material, int amount) {
        ItemStack part = GTOreDictUnificator.getFirstOre(form.getName() + material, amount);
        if (part == null) throw new RecipeValidationException("Missing " + form + " of " + material);
        return part;
    }
}
