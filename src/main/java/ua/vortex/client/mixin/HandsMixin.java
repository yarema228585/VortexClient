package ua.vortex.client.mixin;

import static ua.vortex.client.ViewSettings.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class HandsMixin {
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void vortexOffset(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state,
            float frame, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
            PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        boolean main = hand == InteractionHand.MAIN_HAND;
        pose.translate((main ? MAIN_X : OFF_X).factor(), (main ? MAIN_Y : OFF_Y).factor(),
                (main ? MAIN_Z : OFF_Z).factor());
    }

    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void vortexScale(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state,
            float frame, float pitch, InteractionHand hand, float swing, ItemStack item, float equip,
            PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo ci) {
        float s = SCALE.factor();
        if (s != 1f) pose.scale(s, s, s);
    }
}
