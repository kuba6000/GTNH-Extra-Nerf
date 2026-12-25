package pl.kuba6000.gtnhextranerf.items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import bartworks.system.material.BWMetaGeneratedItems;
import bartworks.system.material.Werkstoff;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gtPlusPlus.core.item.base.BaseItemComponent;
import pl.kuba6000.gtnhextranerf.GTNHExtraNerf;
import pl.kuba6000.gtnhextranerf.materials.MaterialParts;
import pl.kuba6000.gtnhextranerf.recipes.RecipeValidationException;

/** One tube for every ring that the Extruder or Fluid Solidifier can make. Each tube is cut into four rings. */
public final class Tubes {

    private static final Map<GTUtility.ItemId, Item> BY_RING = new HashMap<>();

    private Tubes() {}

    /** Must run while this mod is loading, once other mods have registered their ring recipes. */
    public static void register() {
        registerFor(RecipeMaps.extruderRecipes, ItemList.Shape_Extruder_Ring);
        registerFor(RecipeMaps.fluidSolidifierRecipes, ItemList.Shape_Mold_Ring);
    }

    private static void registerFor(RecipeMap<?> map, ItemList shape) {
        for (GTRecipe recipe : map.getAllRecipes()) {
            if (!usesShape(recipe, shape) || recipe.mOutputs.length != 1
                || !MaterialParts.isForm(recipe.mOutputs[0], OrePrefixes.ring)) continue;
            ItemStack ring = recipe.mOutputs[0];
            BY_RING.computeIfAbsent(MaterialParts.id(ring), id -> register(ring));
        }
    }

    private static Item register(ItemStack ring) {
        String materialName = MaterialParts.materialName(ring, OrePrefixes.ring);
        if (materialName == null) throw new RecipeValidationException("Ring without a material: " + ring);
        Item tube = new Tube(material(ring, materialName));
        String name = "tube_" + materialName;
        GameRegistry.registerItem(tube.setUnlocalizedName("gtnhextranerf." + name), name);
        return tube;
    }

    public static boolean usesShape(GTRecipe recipe, ItemList shape) {
        for (ItemStack input : recipe.mInputs) if (shape.isStackEqual(input, false, true)) return true;
        return false;
    }

    public static ItemStack forRing(ItemStack ring) {
        Item tube = BY_RING.get(MaterialParts.id(ring));
        if (tube == null) throw new RecipeValidationException("No tube registered for " + ring.getDisplayName());
        return new ItemStack(tube);
    }

    private static IOreMaterial material(ItemStack ring, String name) {
        if (ring.getItem() instanceof BWMetaGeneratedItems) {
            Werkstoff werkstoff = Werkstoff.werkstoffHashMap.get((short) ring.getItemDamage());
            if (werkstoff != null) return werkstoff.getBridgeMaterial();
        }
        if (ring.getItem() instanceof BaseItemComponent component && component.componentMaterial != null)
            return component.componentMaterial;
        ItemData data = GTOreDictUnificator.getItemData(ring);
        if (data != null && data.hasValidMaterialData()) return data.mMaterial.mMaterial;
        IOreMaterial material = IOreMaterial.findMaterial(name);
        if (material == null) throw new RecipeValidationException("Unknown ring material " + name);
        return material;
    }

    private static final class Tube extends Item {

        private final IOreMaterial material;

        private Tube(IOreMaterial material) {
            this.material = material;
            setTextureName(GTNHExtraNerf.MODID + ":tube");
            setCreativeTab(GregTechAPI.TAB_GREGTECH_MATERIALS);
        }

        @Override
        public String getItemStackDisplayName(ItemStack stack) {
            return OrePrefixes.getLocalizedNameForItem("%material Tube", material);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public int getColorFromItemStack(ItemStack stack, int pass) {
            short[] color = material.getRGBA();
            return (color[0] & 0xFF) << 16 | (color[1] & 0xFF) << 8 | color[2] & 0xFF;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack stack, EntityPlayer player, List<String> tooltip, boolean advanced) {
            material.addTooltips(tooltip);
        }
    }
}
