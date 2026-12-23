package cartigo.mixin;

import cartigo.DropGuard;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class GameModeMixin {
    @Inject(method = "handleInventoryMouseClick", at = @At("HEAD"), cancellable = true)
    private void cartigo$click(int containerId, int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        AbstractContainerMenu menu = player.containerMenu;
        boolean throwSlot = type == ClickType.THROW && slotId >= 0 && slotId < menu.slots.size()
            && DropGuard.isLocked(menu.getSlot(slotId).getItem());
        boolean throwCursor = slotId == -999 && DropGuard.isLocked(menu.getCarried());
        if (throwSlot || throwCursor) {
            DropGuard.warn("Drop Guard: Item ist gesichert");
            ci.cancel();
        }
    }
}
