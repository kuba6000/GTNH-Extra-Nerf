package pl.kuba6000.gtnhextranerf.recipes.crafting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

import gregtech.api.util.GTUtility;
import pl.kuba6000.gtnhextranerf.materials.MaterialParts;
import pl.kuba6000.gtnhextranerf.recipes.RecipeEditor;
import pl.kuba6000.gtnhextranerf.recipes.RecipeValidationException;

public final class CraftingRecipes {

    private final RecipeEditor<CraftingRecipe> editor;

    public CraftingRecipes(RecipeEditor<CraftingRecipe> editor) {
        this.editor = editor;
    }

    public void replaceOne(CraftingDefinition original, CraftingDefinition replacement) {
        CraftingRecipe recipe = replacement.create();
        if (!replacement.target()
            .test(recipe)) {
            throw new RecipeValidationException("Crafting replacement does not match its expected signature");
        }
        editor.replaceOne(original.target(), recipe);
    }

    public void outputAmount(CraftingDefinition definition, int amount) {
        CraftingRecipe original = editor.requireExactlyOne(definition.target());
        editor.replaceOne(recipe -> recipe == original, original.withOutputAmount(amount));
    }

    public void removeOne(CraftingDefinition definition) {
        editor.removeExactly(definition.target(), 1);
    }

    /** Removes every recipe that matches a definition, for families in which only some members have one. */
    public void removeAll(Collection<CraftingDefinition> definitions) {
        // Looking targets up by output keeps this to one pass over tens of thousands of recipes
        Map<GTUtility.ItemId, List<CraftingTarget>> targets = new HashMap<>();
        for (CraftingDefinition definition : definitions)
            targets.computeIfAbsent(MaterialParts.id(definition.output()), id -> new ArrayList<>())
                .add(definition.target());
        editor.removeKnown(editor.select(recipe -> {
            ItemStack output = recipe.output();
            if (output == null || output.getItem() == null) return false;
            for (CraftingTarget target : targets.getOrDefault(MaterialParts.id(output), Collections.emptyList()))
                if (target.test(recipe)) return true;
            return false;
        }));
    }

    public boolean makes(ItemStack output) {
        return !editor.select(
            recipe -> recipe.output() != null && recipe.output()
                .isItemEqual(output))
            .isEmpty();
    }

    public void addOne(CraftingDefinition definition) {
        editor.addOne(definition.create(), definition.target());
    }

    public void expectOutputCount(ItemStack output, int count) {
        try {
            editor.expectExactly(
                recipe -> recipe.output() != null && recipe.output()
                    .isItemEqual(output),
                count);
        } catch (RecipeValidationException failure) {
            throw new RecipeValidationException(
                "Unexpected production recipes for " + output + ": " + failure.getMessage());
        }
    }
}
