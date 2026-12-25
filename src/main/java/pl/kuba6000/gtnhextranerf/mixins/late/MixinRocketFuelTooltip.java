package pl.kuba6000.gtnhextranerf.mixins.late;

import net.minecraftforge.fluids.Fluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import micdoodle8.mods.galacticraft.core.event.EventHandlerGC;
import pl.kuba6000.gtnhextranerf.integration.galacticraft.RocketFuelNerf;

@Mixin(value = EventHandlerGC.class, remap = false)
public abstract class MixinRocketFuelTooltip {

    /** Galacticraft picks the rocket tier line by fluid name, so an unknown name gets no line. */
    @WrapOperation(
        method = "onItemTooltipEvent",
        at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fluids/Fluid;getName()Ljava/lang/String;"),
        require = 1,
        allow = 1)
    private String gtnhextranerf$hideCetaneBoostedDiesel(Fluid fluid, Operation<String> original) {
        String name = original.call(fluid);
        return RocketFuelNerf.CETANE_BOOSTED_DIESEL.equals(name) ? "" : name;
    }
}
