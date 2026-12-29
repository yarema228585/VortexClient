package ua.vortex.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.vortex.client.Practice;
import ua.vortex.client.ViewSettings;

@Mixin(net.minecraft.client.Camera.class)
abstract class ZoomMixin {
    @Inject(method="calculateFov",at=@At("RETURN"),cancellable=true)
    private void vortexZoom(float partial,CallbackInfoReturnable<Float> cir) {
        if (Practice.zooming()) cir.setReturnValue(Math.min(cir.getReturnValueF(),ViewSettings.ZOOMFOV.get()));
    }
}
