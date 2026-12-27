package pl.kuba6000.gtnhextranerf.integration;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** Registers recipe alternatives before GregTech finishes loading and the client actions of multiplayer tests. */
@Mod(
    modid = "extranerftestfixtures",
    version = "1",
    dependencies = "required-after:gtnhextranerf;required-after:horizonqa")
public final class IntegrationFixtures {

    @Mod.EventHandler
    public void prepare(FMLPreInitializationEvent event) {
        MaterialIntegrationTests.prepareAlternatives();
        if (event.getSide()
            .isClient()) NetherHeatClientActions.register();
    }

    @Mod.EventHandler
    public void prepareCutterRecipes(FMLPostInitializationEvent event) {
        CutterCoolantFixture.register();
    }
}
