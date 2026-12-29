package ua.vortex.client.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.vortex.client.Practice;
import ua.vortex.client.ViewSettings;
import ua.vortex.client.VortexHud;

@Mixin(Entity.class)
abstract class OutlineMixin {
    @Inject(method="getTeamColor",at=@At("RETURN"),cancellable=true)
    private void vortexOutline(CallbackInfoReturnable<Integer> cir) {
        Entity entity=(Entity)(Object)this;
        if (ViewSettings.MONSTERS.get()!=0 && entity instanceof Enemy
                && entity.level().isClientSide() && Practice.solo()) cir.setReturnValue(VortexHud.accent() & 0xffffff);
    }
}
