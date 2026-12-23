package cartigo.mixin;

import cartigo.StyleScreen;
import cartigo.TotemCounter;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class NameTagMixin {
    @Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
    private void cartigo$pops(Entity entity, CallbackInfoReturnable<Component> cir) {
        if (!StyleScreen.counterOn() || !(entity instanceof Player) || cir.getReturnValue() == null) return;
        int pops = TotemCounter.count(entity.getUUID());
        if (pops > 0) {
            cir.setReturnValue(cir.getReturnValue().copy().append(Component.literal(TotemCounter.label(pops))));
        }
    }
}
