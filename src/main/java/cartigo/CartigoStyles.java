package cartigo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

public class CartigoStyles implements ClientModInitializer {
    private static boolean openMenu;

    @Override
    public void onInitializeClient() {
        DropGuard.load();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("cartigo_styles", "drop_guard"),
            (graphics, tickCounter) -> DropGuard.drawHotbar(graphics));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
            dispatcher.register(ClientCommandManager.literal("cartigo").executes(ctx -> {
                openMenu = true; // erst oeffnen, wenn der Chat zu ist
                return 1;
            })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openMenu) {
                openMenu = false;
                client.setScreen(new StyleScreen(null));
            }
        });
    }
}
