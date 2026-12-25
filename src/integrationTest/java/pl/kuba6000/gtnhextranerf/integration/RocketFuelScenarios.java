package pl.kuba6000.gtnhextranerf.integration;

import net.minecraft.world.World;

import com.gtnewhorizons.horizonqa.api.GameTestHelper;
import com.gtnewhorizons.horizonqa.api.annotation.GameTest;
import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

import gregtech.api.enums.Materials;
import gtPlusPlus.core.fluids.GTPPFluids;
import micdoodle8.mods.galacticraft.api.entity.IFuelable;
import micdoodle8.mods.galacticraft.api.recipe.RocketFuels;
import micdoodle8.mods.galacticraft.core.entities.EntityBuggy;
import micdoodle8.mods.galacticraft.core.entities.EntityTier1Rocket;
import micdoodle8.mods.galacticraft.planets.mars.entities.EntityCargoRocket;
import micdoodle8.mods.galacticraft.planets.mars.entities.EntityTier2Rocket;

@GameTestHolder("gtnhextranerfrecipes")
public final class RocketFuelScenarios {

    private RocketFuelScenarios() {}

    @GameTest(timeoutTicks = 200)
    public static void rocketsNeedRealRocketFuel(GameTestHelper helper) {
        World world = helper.getWorld();
        for (IFuelable rocket : new IFuelable[] { new EntityTier1Rocket(world), new EntityTier2Rocket(world),
            new EntityCargoRocket(world) }) {
            String name = rocket.getClass()
                .getSimpleName();
            check(!RocketFuels.isCorrectFuel(rocket, Materials.NitroFuel.getFluid(1)), name + " still burns CBD");
            check(RocketFuels.isCorrectFuel(rocket, GTPPFluids.RP1RocketFuel), name + " rejects RP-1");
        }
        check(
            RocketFuels.isCorrectFuel(new EntityBuggy(world), Materials.NitroFuel.getFluid(1)),
            "The Buggy lost its CBD");
        helper.succeed();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
