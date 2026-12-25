package pl.kuba6000.gtnhextranerf.loader.recipes;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import net.minecraft.item.ItemStack;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import pl.kuba6000.gtnhextranerf.items.Tubes;
import pl.kuba6000.gtnhextranerf.materials.MaterialParts;
import pl.kuba6000.gtnhextranerf.recipes.RecipeContext;
import pl.kuba6000.gtnhextranerf.recipes.RecipeValidationException;
import pl.kuba6000.gtnhextranerf.recipes.machine.MachineRecipes;

/** Selects and safely removes the Extruder and Fluid Solidifier recipes that belong to one shape. */
final class ShapedParts {

    private ShapedParts() {}

    /** Recipes that use the shape to make this form of a material. Shapes also make a few unrelated items. */
    static List<GTRecipe> shaped(MachineRecipes machine, ItemList shape, OrePrefixes form) {
        return machine.select(
            recipe -> Tubes.usesShape(recipe, shape) && recipe.mOutputs.length == 1
                && MaterialParts.isForm(recipe.mOutputs[0], form));
    }

    /** Refuses to remove a part's recipe unless one of the other machines makes the same part. */
    static void remove(RecipeContext recipes, MachineRecipes machine, List<GTRecipe> removed,
        RecipeMap<?>... alternatives) {
        requireMade(recipes, outputs(removed), alternatives);
        machine.removeKnown(removed);
    }

    private static void requireMade(RecipeContext recipes, Collection<ItemStack> parts, RecipeMap<?>... machines) {
        List<ItemStack> missing = notMadeBy(recipes, parts, machines);
        if (!missing.isEmpty()) throw new RecipeValidationException("No other machine makes " + names(missing));
    }

    /** Like {@link #remove}, but also accepts parts that can only be crafted by hand. */
    static void removeCraftable(RecipeContext recipes, MachineRecipes machine, List<GTRecipe> removed,
        RecipeMap<?>... alternatives) {
        List<ItemStack> missing = notMadeBy(recipes, outputs(removed), alternatives).stream()
            .filter(
                output -> !recipes.crafting()
                    .makes(output))
            .collect(Collectors.toList());
        if (!missing.isEmpty()) throw new RecipeValidationException("Nothing else makes " + names(missing));
        machine.removeKnown(removed);
    }

    private static List<ItemStack> notMadeBy(RecipeContext recipes, Collection<ItemStack> parts,
        RecipeMap<?>... alternatives) {
        Set<GTUtility.ItemId> available = new HashSet<>();
        for (RecipeMap<?> map : alternatives) for (GTRecipe recipe : recipes.machine(map)
            .select(recipe -> true))
            for (ItemStack output : recipe.mOutputs) if (output != null) available.add(MaterialParts.id(output));
        return parts.stream()
            .filter(output -> !available.contains(MaterialParts.id(output)))
            .collect(Collectors.toList());
    }

    private static String names(List<ItemStack> items) {
        return items.stream()
            .map(ItemStack::getDisplayName)
            .collect(Collectors.joining(", "));
    }

    @SafeVarargs
    static Collection<ItemStack> outputs(List<GTRecipe>... families) {
        Map<GTUtility.ItemId, ItemStack> outputs = new HashMap<>();
        for (List<GTRecipe> family : families) for (GTRecipe recipe : family)
            outputs.putIfAbsent(MaterialParts.id(recipe.mOutputs[0]), recipe.mOutputs[0]);
        return outputs.values();
    }
}
