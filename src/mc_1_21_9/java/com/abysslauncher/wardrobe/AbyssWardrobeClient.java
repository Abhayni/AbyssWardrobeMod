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
    private static KeyBinding emoteWheelKey;
    private static KeyBinding friendsKey;
    private static KeyBinding zoomKey;
    private static KeyBinding partyKey;
    private static KeyBinding notifKey;
    private static KeyBinding shotsKey;
    private static boolean isZooming = false;
    private static int savedFov = 70;

    private static final KeyBinding.Category ABYSS_CATEGORY =
        KeyBinding.Category.create(Identifier.tryParse("abysswardrobe:main"));

    @Override
    public void onInitializeClient() {
        WardrobeManager.init();

        openWardrobeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Wardrobe (Skins & 3D)", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_K, ABYSS_CATEGORY
        ));
        emoteWheelKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Emote Wheel", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, ABYSS_CATEGORY
        ));
        friendsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Friends Overlay", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, ABYSS_CATEGORY
        ));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Zoom (Hold)", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, ABYSS_CATEGORY
        ));
        partyKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Party", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_P, ABYSS_CATEGORY
        ));
        notifKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Notifications", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, ABYSS_CATEGORY
        ));
        shotsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Abyss Screenshots", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_I, ABYSS_CATEGORY
        ));

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, registrationHelper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer playerRenderer) {
                registrationHelper.register(new AbyssCosmeticsFeatureRenderer(playerRenderer));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openWardrobeKey.wasPressed()) {
                if (client.player != null) client.setScreen(new AbyssWardrobeScreen(client.currentScreen));
            }
            while (emoteWheelKey.wasPressed()) {
                if (client.player != null) client.setScreen(new AbyssEmoteWheelScreen(client.currentScreen));
            }
            while (friendsKey.wasPressed()) {
                if (client.player != null) client.setScreen(new AbyssFriendsScreen(client.currentScreen));
            }
            while (partyKey.wasPressed()) {
                if (client.player != null) client.setScreen(new AbyssPartyScreen(client.currentScreen));
            }
            while (notifKey.wasPressed()) {
                if (client.player != null) client.setScreen(new AbyssNotificationsScreen(client.currentScreen));
            }
            while (shotsKey.wasPressed()) {
                if (client.player != null) client.setScreen(new AbyssScreenshotsScreen(client.currentScreen));
            }
            if (client.options != null) {
                boolean wantZoom = zoomKey.isPressed() && client.currentScreen == null;
                if (wantZoom && !isZooming) {
                    savedFov = client.options.getFov().getValue();
                    client.options.getFov().setValue(Math.max(30, Math.round(savedFov * 0.35f)));
                    isZooming = true;
                } else if (!wantZoom && isZooming) {
                    client.options.getFov().setValue(savedFov);
                    isZooming = false;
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
