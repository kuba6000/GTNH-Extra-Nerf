package pl.kuba6000.gtnhextranerf.items;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.EnumHelper;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;
import gregtech.api.hazards.Hazard;
import gregtech.api.hazards.IHazardProtector;
import pl.kuba6000.gtnhextranerf.GTNHExtraNerf;

/** Leather armor covered with mica sheets. A complete set counts as heat protection for GregTech. */
public final class MicaArmor extends ItemArmor implements IHazardProtector {

    private static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("GTNH_EXTRA_NERF_MICA", 15, new int[] { 1, 3, 2, 1 }, 15);
    private static final int LEGGINGS_TYPE = 2;

    public static final MicaArmor HELMET = new MicaArmor(0, "helmet");
    public static final MicaArmor CHESTPLATE = new MicaArmor(1, "chestplate");
    public static final MicaArmor LEGGINGS = new MicaArmor(LEGGINGS_TYPE, "leggings");
    public static final MicaArmor BOOTS = new MicaArmor(3, "boots");

    private final String name;

    private MicaArmor(int type, String piece) {
        super(MATERIAL, 0, type);
        name = "mica_" + piece;
        setUnlocalizedName("gtnhextranerf." + name);
        setTextureName(GTNHExtraNerf.MODID + ":" + name);
        setCreativeTab(GregTechAPI.TAB_GREGTECH);
    }

    public static void register() {
        for (MicaArmor piece : new MicaArmor[] { HELMET, CHESTPLATE, LEGGINGS, BOOTS })
            GameRegistry.registerItem(piece, piece.name);
    }

    @Override
    public boolean protectsAgainst(ItemStack stack, Hazard hazard) {
        return hazard == Hazard.HEAT;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return GTNHExtraNerf.MODID + ":textures/models/armor/mica_layer_"
            + (armorType == LEGGINGS_TYPE ? 2 : 1)
            + ".png";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(StatCollector.translateToLocal("gtnhextranerf.mica_armor.tooltip"));
    }
}
