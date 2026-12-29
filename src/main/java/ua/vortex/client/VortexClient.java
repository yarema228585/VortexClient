package ua.vortex.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;

public final class VortexClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ViewSettings.load();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(LocalSkin::load);
        Practice.register();
        VortexHud.register();
        Spotify.register();
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.vortex_client.menu", InputConstants.KEY_RSHIFT, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.level != null && client.player != null
                        && client.gui.screen() == null && client.gui.overlay() == null) {
                    client.gui.setScreen(new VortexMenu(menu));
                }
            }
        });
        System.getLogger("Vortex Client").log(System.Logger.Level.INFO, "Vortex Client initialized");
    }
}
