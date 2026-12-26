package pl.kuba6000.gtnhextranerf.loader.recipes;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.dreammaster.item.NHItemList;

import pl.kuba6000.gtnhextranerf.audit.AuditScope;
import pl.kuba6000.gtnhextranerf.items.MicaArmor;
import pl.kuba6000.gtnhextranerf.recipes.RecipeContext;
import pl.kuba6000.gtnhextranerf.recipes.RecipeModule;
import pl.kuba6000.gtnhextranerf.recipes.RecipeRegistry;
import pl.kuba6000.gtnhextranerf.recipes.crafting.CraftingRecipeBuilder;

/** Lines each leather piece with mica sheets in the shape of ordinary armor. */
public final class MicaArmorRecipes implements RecipeModule {

    @Override
    public void register(RecipeRegistry registry) {
        registry.register(AuditScope.ADD_MICA_ARMOR, recipes -> {
            add(recipes, MicaArmor.HELMET, Items.leather_helmet, "MMM", "MLM");
            add(recipes, MicaArmor.CHESTPLATE, Items.leather_chestplate, "MLM", "MMM", "MMM");
            add(recipes, MicaArmor.LEGGINGS, Items.leather_leggings, "MMM", "MLM", "M M");
            add(recipes, MicaArmor.BOOTS, Items.leather_boots, "MLM", "M M");
        });
    }

    private static void add(RecipeContext recipes, MicaArmor output, Item leather, String... pattern) {
        recipes.crafting()
            .addOne(
                CraftingRecipeBuilder.shaped()
                    .pattern(pattern)
                    .ingredient('M', NHItemList.MicaInsulatorSheet.get(1))
                    .ingredient('L', new ItemStack(leather))
                    .output(new ItemStack(output))
                    .build());
    }
}
