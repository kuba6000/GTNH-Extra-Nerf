package pl.kuba6000.gtnhextranerf.materials;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import gregtech.api.enums.OrePrefixes;
import gregtech.api.objects.ItemData;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/**
 * Relates parts of one material across GregTech, BartWorks and GT++. GregTech's own association is preferred, because a
 * material name may itself start like a longer prefix. Shared OreDictionary names cover the other two systems.
 */
public final class MaterialParts {

    private MaterialParts() {}

    /**
     * Material names under which the item is registered as this form, in a stable order. GregTech groups
     * interchangeable
     * materials under names such as ringAnyRubber, which do not identify one material.
     */
    private static List<String> materialNames(ItemStack part, OrePrefixes form) {
        String prefix = form.getName();
        List<String> names = new ArrayList<>();
        for (int id : OreDictionary.getOreIDs(part)) {
            String name = OreDictionary.getOreName(id);
            if (name.startsWith(prefix) && name.length() > prefix.length() && !name.startsWith("Any", prefix.length()))
                names.add(name.substring(prefix.length()));
        }
        Collections.sort(names);
        return names;
    }

    /** The material's registered name, or null when the item is not this form of any material. */
    public static String materialName(ItemStack part, OrePrefixes form) {
        if (part == null) return null;
        ItemData data = GTOreDictUnificator.getItemData(part);
        if (data != null && data.mPrefix != null && data.hasValidMaterialData()) {
            // The names alone would take a long rod of Titanium for a rod of "LongTitanium"
            return data.mPrefix == form ? data.mMaterial.mMaterial.mName : null;
        }
        List<String> names = materialNames(part, form);
        return names.isEmpty() ? null : names.get(0);
    }

    public static boolean isForm(ItemStack part, OrePrefixes form) {
        return materialName(part, form) != null;
    }

    /** Finds another form of the same material, or null when the material has none. */
    public static ItemStack find(ItemStack part, OrePrefixes form, OrePrefixes wanted, int amount) {
        ItemData data = GTOreDictUnificator.getItemData(part);
        if (isAssociated(data, form)) {
            ItemStack found = GTOreDictUnificator.get(wanted, data.mMaterial.mMaterial, amount);
            if (found != null) return found;
        }
        for (String material : materialNames(part, form)) {
            ItemStack found = GTOreDictUnificator.getFirstOre(wanted.getName() + material, amount);
            if (found != null) return found;
        }
        return null;
    }

    /** Identifies an item regardless of its amount and NBT. */
    public static GTUtility.ItemId id(ItemStack stack) {
        return GTUtility.ItemId.create(stack.getItem(), stack.getItemDamage(), null);
    }

    private static boolean isAssociated(ItemData data, OrePrefixes form) {
        return data != null && data.mPrefix == form && data.hasValidMaterialData();
    }
}
