package ua.vortex.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import ua.vortex.client.ViewSettings;

@Mixin(Minecraft.class)
abstract class HighlightMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void vortexHighlight(Entity target, CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ()) return;
        if (ViewSettings.MONSTERS.get()!=0 && target instanceof net.minecraft.world.entity.monster.Enemy
                && ua.vortex.client.Practice.solo()) {
            var local=Minecraft.getInstance().player;
            int mode=ViewSettings.ESP_MODE.get();
            if (mode==1 && local!=null && !local.hasLineOfSight(target)) return;
            if (mode==2 && (!(target instanceof net.minecraft.world.entity.LivingEntity mob)
                    || mob.getHealth()>mob.getMaxHealth()/2)) return;
            if (local!=null && local.distanceToSqr(target)<=ViewSettings.RANGE.get()*ViewSettings.RANGE.get())
                result.setReturnValue(true);
            return;
        }
        if (ViewSettings.GLOW.get() == 0 || !(target instanceof Player)) return;
        var self = Minecraft.getInstance().player;
        int range = ViewSettings.RANGE.get();
        if (self != null && self != target && !target.isSpectator() && !target.isInvisibleTo(self)
                && self.distanceToSqr(target) <= range * range && self.hasLineOfSight(target)) {
            result.setReturnValue(true);
        }
    }
}
