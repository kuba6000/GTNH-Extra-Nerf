package pl.kuba6000.gtnhextranerf.integration;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;
import com.gtnewhorizons.horizonqa.api.client.ClientTest;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gtPlusPlus.core.fluids.GTPPFluids;

@GameTestHolder(value = "gtnhextranerftests", clientOnly = true)
public final class RocketFuelTooltipScenarios {

    private RocketFuelTooltipScenarios() {}

    @GameTest(template = "native_fixture", timeoutTicks = 1200)
    public static void onlyRealFuelsShowARocketTier(GameTestHelper helper) {
        ClientTest.scenario(helper)
            .client("read fuel tooltips", client -> {
                String tier = StatCollector.translateToLocalFormatted("tooltip.rocket_fuel_tier", 2);
                check(tooltip(new FluidStack(GTPPFluids.RP1RocketFuel, 1000)).contains(tier), "RP-1 lost its tier");
                check(!tooltip(Materials.NitroFuel.getFluid(1000)).contains(tier), "CBD still shows a rocket tier");
            })
            .succeed();
    }

    private static List<String> tooltip(FluidStack fluid) {
        ItemStack cell = FluidContainerRegistry.fillFluidContainer(fluid, ItemList.Cell_Empty.get(1));
        check(cell != null, "No cell of " + fluid.getLocalizedName());
        return cell.getTooltip(Minecraft.getMinecraft().thePlayer, false);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
