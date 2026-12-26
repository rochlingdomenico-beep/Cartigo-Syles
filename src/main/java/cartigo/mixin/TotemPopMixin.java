package cartigo.mixin;

import cartigo.TotemCounter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class TotemPopMixin {
    // TAIL laeuft erst auf dem Spiel-Thread, also genau einmal pro Paket
    @Inject(method = "handleEntityEvent", at = @At("TAIL"))
    private void cartigo$count(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = packet.getEntity(mc.level);
        if (entity != null && packet.getEventId() == 3) cartigo.KillEffects.death(entity);
        if (!(entity instanceof Player player)) return;
        TotemCounter.tick(mc.level);
        if (packet.getEventId() == 35) TotemCounter.pop(player.getUUID());   // Totem
        if (packet.getEventId() == 3) TotemCounter.death(player.getUUID());   // Tod
    }
}
