package pl.kuba6000.gtnhextranerf.mixins.early;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.ISpecialArmor.ArmorProperties;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import pl.kuba6000.gtnhextranerf.nether.NetherHeat;

/** GraviSuite chestplates absorb damage that bypasses armor. */
@Mixin(value = ArmorProperties.class, remap = false)
public class MixinOverheatingArmor {

    @Inject(method = "ApplyArmor", at = @At("HEAD"), cancellable = true)
    private static void gtnhextranerf$bypassArmor(EntityLivingBase entity, ItemStack[] inventory, DamageSource source,
        double damage, CallbackInfoReturnable<Float> result) {
        if (source == NetherHeat.OVERHEATING) result.setReturnValue((float) damage);
    }
}
