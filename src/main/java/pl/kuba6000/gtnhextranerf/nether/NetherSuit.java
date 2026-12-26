package pl.kuba6000.gtnhextranerf.nether;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;

import ic2.api.item.ElectricItem;
import pl.kuba6000.gtnhextranerf.items.MicaArmor;

/** Nether insulation requires a complete suit, independently of GregTech hazard protection. */
enum NetherSuit {

    NONE(NetherHeat.AMBIENT_HEAT),
    MICA(NetherHeat.AMBIENT_HEAT / 2),
    NANO(NetherHeat.AMBIENT_HEAT / 8),
    QUANTUM(0);

    /** A complete suit uses 32 EU/t. */
    private static final int EU_PER_PIECE_PER_SECOND = 32 / 4 * 20;

    final int ambientHeat;

    NetherSuit(int ambientHeat) {
        this.ambientHeat = ambientHeat;
    }

    static NetherSuit activate(ItemStack[] armor) {
        NetherSuit suit = available(armor);
        if (suit == NANO || suit == QUANTUM) {
            for (ItemStack piece : armor) drain(piece, false);
        }
        return suit;
    }

    /** Check every slot before drawing power. A mixed powered suit works at its weakest tier. */
    static NetherSuit available(ItemStack[] armor) {
        if (armor[0] == null || armor[1] == null || armor[2] == null || armor[3] == null) return NONE;
        if (armor[0].getItem() == MicaArmor.BOOTS && armor[1].getItem() == MicaArmor.LEGGINGS
            && armor[2].getItem() == MicaArmor.CHESTPLATE
            && armor[3].getItem() == MicaArmor.HELMET) return MICA;

        NetherSuit suit = QUANTUM;
        for (int slot = 0; slot < armor.length; slot++) {
            ItemStack piece = armor[slot];
            if (!(piece.getItem() instanceof ItemArmor item) || item.armorType != 3 - slot) return NONE;
            NetherSuit tier = poweredTier(item);
            if (tier == NONE || drain(piece, true) < EU_PER_PIECE_PER_SECOND) return NONE;
            if (tier == NANO) suit = NANO;
        }
        return suit;
    }

    private static NetherSuit poweredTier(Item item) {
        return switch ((String) Item.itemRegistry.getNameForObject(item)) {
            case "IC2:itemArmorNanoBoots", "IC2:itemArmorNanoLegs", "IC2:itemArmorNanoChestplate", "IC2:itemArmorNanoHelmet", "GraviSuite:advNanoChestPlate" -> NANO;
            case "IC2:itemArmorQuantumBoots", "IC2:itemArmorQuantumLegs", "IC2:itemArmorQuantumChestplate", "IC2:itemArmorQuantumHelmet", "GraviSuite:graviChestPlate" -> QUANTUM;
            default -> NONE;
        };
    }

    private static double drain(ItemStack piece, boolean simulate) {
        return ElectricItem.manager.discharge(piece, EU_PER_PIECE_PER_SECOND, Integer.MAX_VALUE, true, false, simulate);
    }
}
