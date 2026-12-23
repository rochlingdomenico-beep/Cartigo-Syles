package cartigo.mixin;

import cartigo.PvpSettings;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public class ItemInHandMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"))
    private void cartigo$move(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            float swing, ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light,
            CallbackInfo ci) {
        pose.pushPose();
        if (stack.is(Items.SHIELD)) {
            pose.translate(0.0F, PvpSettings.shieldOffset(), 0.0F);
        } else if (stack.is(Items.TOTEM_OF_UNDYING)) {
            pose.translate(0.0F, PvpSettings.totemOffset(), 0.0F);
        }
    }

    @Inject(method = "renderArmWithItem", at = @At("RETURN"))
    private void cartigo$restore(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
            float swing, ItemStack stack, float equip, PoseStack pose, SubmitNodeCollector collector, int light,
            CallbackInfo ci) {
        pose.popPose();
    }
}
