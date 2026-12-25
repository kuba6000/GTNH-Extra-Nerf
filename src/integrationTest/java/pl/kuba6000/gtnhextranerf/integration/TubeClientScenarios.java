package pl.kuba6000.gtnhextranerf.integration;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.IIcon;
import net.minecraft.world.WorldSettings;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;
import com.gtnewhorizons.horizonqa.api.client.ClientTest;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import pl.kuba6000.gtnhextranerf.items.Tubes;

/** Checks the client side of tubes, which are registered later than ordinary items. */
@GameTestHolder(value = "gtnhextranerftests", clientOnly = true)
public final class TubeClientScenarios {

    private static final Materials[] MATERIALS = { Materials.Titanium, Materials.Steel, Materials.Copper,
        Materials.Gold, Materials.Chrome, Materials.Neodymium, Materials.TungstenSteel, Materials.Naquadah,
        Materials.Rubber };

    private TubeClientScenarios() {}

    @GameTest(template = "native_fixture", timeoutTicks = 1800)
    public static void tubesHaveIconsAndNames(GameTestHelper helper) {
        ClientTest.scenario(helper)
            .defaultTimeoutTicks(400)
            .server("give tubes beside their rings", () -> {
                EntityPlayerMP player = (EntityPlayerMP) MinecraftServer.getServer()
                    .getConfigurationManager().playerEntityList.get(0);
                ItemStack[] saved = new ItemStack[player.inventory.getSizeInventory()];
                for (int slot = 0; slot < saved.length; slot++) {
                    saved[slot] = player.inventory.getStackInSlot(slot);
                    player.inventory.setInventorySlotContents(slot, null);
                }
                WorldSettings.GameType mode = player.theItemInWorldManager.getGameType();
                player.setGameType(WorldSettings.GameType.SURVIVAL);
                helper.afterTest(() -> {
                    player.setGameType(mode);
                    for (int slot = 0; slot < saved.length; slot++)
                        player.inventory.setInventorySlotContents(slot, saved[slot]);
                    player.sendContainerToPlayer(player.inventoryContainer);
                });
                for (int index = 0; index < MATERIALS.length; index++) {
                    ItemStack ring = GTOreDictUnificator.get(OrePrefixes.ring, MATERIALS[index], 1);
                    player.inventory.setInventorySlotContents(9 + index, Tubes.forRing(ring));
                    player.inventory.setInventorySlotContents(18 + index, ring);
                }
                player.sendContainerToPlayer(player.inventoryContainer);
            })
            .awaitClient("tubes reach the client with a stitched icon", client -> {
                Minecraft mc = Minecraft.getMinecraft();
                TextureAtlasSprite missing = ((TextureMap) mc.getTextureManager()
                    .getTexture(TextureMap.locationItemsTexture)).getAtlasSprite("missingno");
                for (int index = 0; index < MATERIALS.length; index++) {
                    ItemStack tube = mc.thePlayer.inventory.getStackInSlot(9 + index);
                    check(tube != null, "missing tube " + MATERIALS[index]);
                    IIcon icon = tube.getIconIndex();
                    check(icon != null && icon != missing, "missing icon for " + MATERIALS[index]);
                    check(
                        tube.getDisplayName()
                            .equals(MATERIALS[index].getLocalizedName() + " Tube"),
                        "unexpected name " + tube.getDisplayName());
                }
                mc.displayGuiScreen(new GuiInventory(mc.thePlayer));
            })
            .awaitScreen(GuiInventory.class)
            .capture("tubes-in-inventory")
            .succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
