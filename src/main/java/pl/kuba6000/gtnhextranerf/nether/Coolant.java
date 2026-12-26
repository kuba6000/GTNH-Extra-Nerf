package pl.kuba6000.gtnhextranerf.nether;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/** Carried items that melt to absorb the ambient heat of the Nether, weakest first because they are used up first. */
public enum Coolant {

    SNOWBALL(Items.snowball, 8, 1),
    SNOW(Item.getItemFromBlock(Blocks.snow), 2, 1),
    ICE(Item.getItemFromBlock(Blocks.ice), 1, 1),
    /** Compressed from two blocks of ice. */
    PACKED_ICE(Item.getItemFromBlock(Blocks.packed_ice), 1, 2);

    private static final Coolant[] WEAKEST_FIRST = values();

    private final Item item;
    private final int portion;
    private final int seconds;

    Coolant(Item item, int portion, int seconds) {
        this.item = item;
        this.portion = portion;
        this.seconds = seconds;
    }

    /** Returns the melted portion's duration in unarmored seconds, or 0 without a full portion. */
    public static int melt(ItemStack[] inventory) {
        for (Coolant coolant : WEAKEST_FIRST) {
            if (coolant.count(inventory) < coolant.portion) continue;
            coolant.consume(inventory);
            return coolant.seconds;
        }
        return 0;
    }

    private int count(ItemStack[] inventory) {
        int count = 0;
        for (ItemStack stack : inventory) if (stack != null && stack.getItem() == item) count += stack.stackSize;
        return count;
    }

    private void consume(ItemStack[] inventory) {
        int missing = portion;
        for (int slot = 0; missing > 0; slot++) {
            ItemStack stack = inventory[slot];
            if (stack == null || stack.getItem() != item) continue;
            int taken = Math.min(missing, stack.stackSize);
            missing -= taken;
            stack.stackSize -= taken;
            if (stack.stackSize == 0) inventory[slot] = null;
        }
    }
}
