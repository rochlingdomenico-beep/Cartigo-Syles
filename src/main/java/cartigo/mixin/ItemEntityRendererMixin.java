package cartigo.mixin;

import cartigo.ItemScale;
import cartigo.ScaledState;
import cartigo.StyleScreen;
import net.minecraft.world.entity.item.ItemEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;"
        + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
        + "Lnet/minecraft/client/renderer/state/CameraRenderState;)V";

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;"
        + "Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void cartigo$mark(ItemEntity entity, ItemEntityRenderState state, float partialTick, CallbackInfo ci) {
        ((ScaledState) state).cartigo$setScaled(ItemScale.applies(entity.getItem()));
    }

    @Inject(method = SUBMIT, at = @At("HEAD"))
    private void cartigo$grow(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                              CameraRenderState camera, CallbackInfo ci) {
        pose.pushPose();
        float scale = ((ScaledState) state).cartigo$scaled() ? StyleScreen.itemScale() : 1.0F;
        pose.scale(scale, scale, scale);
    }

    @Inject(method = SUBMIT, at = @At("RETURN"))
    private void cartigo$restore(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                 CameraRenderState camera, CallbackInfo ci) {
        pose.popPose();
    }
}
