package com.abysslauncher.wardrobe;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class AbyssWardrobeClient implements ClientModInitializer {
    private static KeyBinding openWardrobeKey;
    private static final KeyBinding.Category ABYSS_CATEGORY =
        KeyBinding.Category.create(Identifier.tryParse("abysswardrobe:main"));

    @Override
    public void onInitializeClient() {
        WardrobeManager.init();

        openWardrobeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Wardrobe (Skins & Capes)",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_K,
            ABYSS_CATEGORY
        ));

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                registrationHelper.register(new AbyssCosmeticsFeatureRenderer(playerRenderer));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openWardrobeKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new AbyssWardrobeScreen(client.currentScreen));
                }
            }
            AbyssCosmeticParticles.tick(client);
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            AbyssCosmeticsSync.loadLocalManifest(client.runDirectory.toPath());
            if (WardrobeManager.getConfig().autoSyncLauncher) {
                WardrobeManager.reloadFromLauncher();
            }
            if (client.player != null) {
                AbyssCosmeticsSync.refreshRemoteAsync(client.player.getName().getString());
            }
        });
    }
}
