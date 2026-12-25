package pl.kuba6000.gtnhextranerf.integration;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.dreammaster.scripts.IngredientFactory;

import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.items.CombType;
import gregtech.loaders.misc.GTBees;
import tconstruct.library.crafting.Smeltery;

/** Checks that plants and bees supply Alumina, which Electrolyzers cannot turn into aluminium. */
final class AluminiumSourceIntegrationTests {

    private AluminiumSourceIntegrationTests() {}

    static void verify() {
        ItemStack oreberries = IngredientFactory.getModItem("TConstruct", "oreBerries", 9, 4);
        yieldsAlumina(RecipeMaps.maceratorRecipes, 2, new ItemStack[] { oreberries });
        check(find(RecipeMaps.fluidExtractionRecipes, new ItemStack[] { oreberries }) == null, "Oreberries still melt");
        check(Smeltery.getSmelteryResult(oreberries) == null, "Oreberries still melt in the Smeltery");

        ItemStack leaves = IngredientFactory.getModItem("cropsnh", "materialLeaf", 4, 0);
        FluidStack leafAcid = Materials.HydrochloricAcid.getFluid(768);
        yieldsAlumina(
            RecipeMaps.hammerRecipes,
            4,
            new ItemStack[] { leaves, GTUtility.getIntegratedCircuit(1) },
            leafAcid);
        check(
            find(RecipeMaps.hammerRecipes, new ItemStack[] { leaves, GTUtility.getIntegratedCircuit(2) }, leafAcid)
                == null,
            "Bauxia Leaves still yield aluminium dust");

        ItemStack[] combs = { GTBees.combs.getStackForType(CombType.ALUMINIUM, 4) };
        FluidStack combAcid = Materials.HydrochloricAcid.getFluid(384);
        yieldsAlumina(RecipeMaps.chemicalReactorRecipes, 4, combs, combAcid);
        yieldsAlumina(RecipeMaps.multiblockChemicalReactorRecipes, 4, combs, combAcid);

        ItemStack[] alumina = { Materials.Aluminiumoxide.getDust(64) };
        check(find(RecipeMaps.electrolyzerRecipes, alumina) == null, "Electrolyzers still split Alumina");
        check(find(RecipeMaps.electrolyzerNonCellRecipes, alumina) == null, "Large Electrolyzers still split Alumina");
    }

    private static void yieldsAlumina(RecipeMap<?> map, int amount, ItemStack[] inputs, FluidStack... fluids) {
        GTRecipe recipe = find(map, inputs, fluids);
        check(recipe != null, map.unlocalizedName + " lost its Alumina recipe");
        check(
            recipe.mOutputs.length == 1 && recipe.mOutputs[0].isItemEqual(Materials.Aluminiumoxide.getDust(1))
                && recipe.mOutputs[0].stackSize == amount,
            map.unlocalizedName + " must yield " + amount + " Alumina Dust");
    }

    private static GTRecipe find(RecipeMap<?> map, ItemStack[] inputs, FluidStack... fluids) {
        return map.findRecipeQuery()
            .items(inputs)
            .fluids(fluids)
            .find();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
