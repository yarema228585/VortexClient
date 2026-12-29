package ua.vortex.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.vortex.client.LocalSkin;

@Mixin(AbstractClientPlayer.class)
abstract class SkinMixin {
    @Inject(method="getSkin",at=@At("RETURN"),cancellable=true)
    private void vortexSkin(CallbackInfoReturnable<PlayerSkin> result) {
        if ((Object)this==Minecraft.getInstance().player)
            result.setReturnValue(LocalSkin.apply(result.getReturnValue()));
    }
}
