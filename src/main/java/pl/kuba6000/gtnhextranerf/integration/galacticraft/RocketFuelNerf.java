package pl.kuba6000.gtnhextranerf.integration.galacticraft;

import java.util.Arrays;
import java.util.List;

import micdoodle8.mods.galacticraft.api.entity.IFuelable;
import micdoodle8.mods.galacticraft.api.recipe.RocketFuels;
import micdoodle8.mods.galacticraft.core.entities.EntityTier1Rocket;
import micdoodle8.mods.galacticraft.planets.mars.entities.EntityCargoRocket;
import micdoodle8.mods.galacticraft.planets.mars.entities.EntityTier2Rocket;
import pl.kuba6000.gtnhextranerf.audit.AuditManager;
import pl.kuba6000.gtnhextranerf.audit.AuditScope;

/** Stops Cetane-Boosted Diesel from fueling rockets. Higher rocket tiers never accepted it. */
public final class RocketFuelNerf {

    public static final String CETANE_BOOSTED_DIESEL = "nitrofuel";

    private static final List<Class<? extends IFuelable>> ROCKETS = Arrays
        .asList(EntityTier1Rocket.class, EntityTier2Rocket.class, EntityCargoRocket.class);

    private RocketFuelNerf() {}

    /** Must run after Galacticraft registers its fuels in post-initialization. */
    public static void apply() {
        AuditManager.run(AuditScope.REMOVE_CBD_ROCKET_FUEL, audit -> {
            for (Class<? extends IFuelable> rocket : ROCKETS) {
                if (!RocketFuels.removeFuel(rocket, CETANE_BOOSTED_DIESEL)) throw new IllegalStateException(
                    rocket.getSimpleName() + " does not accept " + CETANE_BOOSTED_DIESEL);
                audit.recipeRemoved();
            }
        });
    }
}
