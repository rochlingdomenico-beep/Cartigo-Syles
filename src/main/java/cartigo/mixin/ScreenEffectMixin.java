package cartigo.mixin;

import cartigo.PvpSettings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class ScreenEffectMixin {
    private static PoseStack cartigo$firePose;

    // Feuer tiefer setzen
    @ModifyVariable(method = "renderFire", at = @At("HEAD"), argsOnly = true, require = 0)
    private static PoseStack cartigo$lowerFire(PoseStack pose) {
        pose.pushPose();
        pose.translate(0.0F, PvpSettings.fireOffset(), 0.0F);
        cartigo$firePose = pose;
        return pose;
    }

    @Inject(method = "renderFire", at = @At("RETURN"), require = 0)
    private static void cartigo$restoreFire(CallbackInfo ci) {
        if (cartigo$firePose != null) {
            cartigo$firePose.popPose();
            cartigo$firePose = null;
        }
    }

    // Groesse vom Totem-Pop
    @ModifyArg(method = "renderItemActivationAnimation", require = 0, index = 0,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private static float cartigo$popX(float value) {
        return value * PvpSettings.popScale();
    }

    @ModifyArg(method = "renderItemActivationAnimation", require = 0, index = 1,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private static float cartigo$popY(float value) {
        return value * PvpSettings.popScale();
    }

    @ModifyArg(method = "renderItemActivationAnimation", require = 0, index = 2,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private static float cartigo$popZ(float value) {
        return value * PvpSettings.popScale();
    }
}
