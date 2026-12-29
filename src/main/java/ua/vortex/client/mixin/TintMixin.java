package ua.vortex.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.vortex.client.Practice;
import ua.vortex.client.ViewSettings;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.MobCategory;

@Mixin(LivingEntityRenderer.class)
abstract class TintMixin {
    @Inject(method="getModelTint",at=@At("RETURN"),cancellable=true)
    private void vortexTint(LivingEntityRenderState state,CallbackInfoReturnable<Integer> cir) {
        if (ViewSettings.CHAMS.get()!=0 && Practice.solo() && state.entityType!=null
                && state.entityType.getCategory()==MobCategory.MONSTER) cir.setReturnValue(ua.vortex.client.VortexHud.accent());
    }
}
