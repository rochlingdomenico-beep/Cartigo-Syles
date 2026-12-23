package cartigo;

import cartigo.mixin.GameRendererAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

public class CartigoStyles implements ClientModInitializer {
    private static boolean openMenu;

    @Override
    public void onInitializeClient() {
        DropGuard.load();
        ItemScale.load();
        StyleScreen.load();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("cartigo_styles", "drop_guard"),
            (graphics, tickCounter) -> DropGuard.drawHotbar(graphics));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("cartigo").executes(ctx -> {
                openMenu = true; // erst oeffnen, wenn der Chat zu ist
                return 1;
            })));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) Auction.message(message.getString());
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            Auction.tick(client);
            TotemCounter.tick(client.level);
            if (StyleScreen.filterOn() && client.level != null && client.gameRenderer.currentPostEffect() == null) {
                ((GameRendererAccessor) client.gameRenderer).cartigo$setPostEffect(StyleScreen.FILTER);
            }
            if (openMenu) {
                openMenu = false;
                client.setScreen(new StyleScreen(null));
            }
        });
    }
}
