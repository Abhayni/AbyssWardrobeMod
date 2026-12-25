package com.abysslauncher.wardrobe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Essential-style in-game Friends & Invites overlay (keybind: [H]).
 * Reads `<gameDir>/abyss_cosmetics/friends_cache.json` exported by Abyss Launcher.
 */
public class AbyssFriendsScreen extends Screen {
    private static final class FriendEntry {
        final String username;
        final String abyssId;
        final String status;
        FriendEntry(String u, String id, String s) {
            this.username = u; this.abyssId = id; this.status = s;
        }
    }

    private final Screen parent;
    private final List<FriendEntry> friends = new ArrayList<>();
    private String myAbyssId = "Not synced";
    private boolean backgroundRenderedThisFrame = false;

    public AbyssFriendsScreen(Screen parent) {
        super(Text.literal("Abyss Friends"));
        this.parent = parent;
    }

    private void loadFriends() {
        friends.clear();
        if (this.client == null) return;
        Path p = this.client.runDirectory.toPath().resolve("abyss_cosmetics").resolve("friends_cache.json");
        if (!Files.isRegularFile(p)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("abyssId")) myAbyssId = root.get("abyssId").getAsString();
            if (root.has("friends") && root.get("friends").isJsonArray()) {
                JsonArray arr = root.getAsJsonArray("friends");
                for (JsonElement el : arr) {
                    if (!el.isJsonObject()) continue;
                    JsonObject f = el.getAsJsonObject();
                    String u = f.has("username") ? f.get("username").getAsString() : "Player";
                    String id = f.has("abyssId") ? f.get("abyssId").getAsString() : "";
                    String st = f.has("status") ? f.get("status").getAsString() : "offline";
                    friends.add(new FriendEntry(u, id, st));
                }
            }
        } catch (Throwable ignored) {}
    }

    @Override
    protected void init() {
        this.clearChildren();
        loadFriends();
        int panelW = Math.min(380, this.width - 40);
        int panelH = Math.min(250, this.height - 40);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        addDrawableChild(ButtonWidget.builder(Text.literal("Refresh"), b -> { loadFriends(); init(); })
            .dimensions(left + 14, top + panelH - 28, 76, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Copy My ID"), b -> {
            if (this.client != null) {
                this.client.keyboard.setClipboard(myAbyssId);
                if (this.client.player != null) {
                    this.client.player.sendMessage(Text.literal("§6[Abyss] §aCopied ID: §f" + myAbyssId), true);
                }
            }
        }).dimensions(left + 96, top + panelH - 28, 92, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> this.close())
            .dimensions(left + panelW - 86, top + panelH - 28, 72, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.backgroundRenderedThisFrame) return;
        this.backgroundRenderedThisFrame = true;
        try {
            super.renderBackground(context, mouseX, mouseY, delta);
        } catch (IllegalStateException | UnsupportedOperationException | NullPointerException ex) {
            context.fill(0, 0, this.width, this.height, 0xA80C0607);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        try {
            this.renderBackground(context, mouseX, mouseY, delta);
            int panelW = Math.min(380, this.width - 40);
            int panelH = Math.min(250, this.height - 40);
            int left = (this.width - panelW) / 2;
            int top = (this.height - panelH) / 2;

            context.fill(left, top, left + panelW, top + panelH, 0xE212090B);
            context.fill(left, top, left + panelW, top + 1, 0xCCFF6B2B);
            context.fill(left, top + panelH - 1, left + panelW, top + panelH, 0x88FF6B2B);
            context.fill(left, top, left + 1, top + panelH, 0x99FF6B2B);
            context.fill(left + panelW - 1, top, left + panelW, top + panelH, 0x99FF6B2B);

            context.drawTextWithShadow(this.textRenderer, Text.literal("§6✦ Abyss Friends §7— [H]"), left + 14, top + 12, 0xFFFFFFFF);
            context.drawTextWithShadow(this.textRenderer, Text.literal("§7My ID: §f" + myAbyssId), left + 14, top + 27, 0xFFE2E8F0);

            int y = top + 48;
            if (friends.isEmpty()) {
                context.drawTextWithShadow(this.textRenderer, Text.literal("§7No friends cached yet."), left + 14, y, 0xFF94A3B8);
                context.drawTextWithShadow(this.textRenderer, Text.literal("§7Add friends in Abyss Launcher → Friends!"), left + 14, y + 14, 0xFF64748B);
            } else {
                for (int i = 0; i < Math.min(friends.size(), 8); i++) {
                    FriendEntry f = friends.get(i);
                    String dot = "in_game".equals(f.status) ? "§6● " : "online".equals(f.status) ? "§a● " : "§8● ";
                    context.fill(left + 12, y - 2, left + panelW - 12, y + 16, 0x66000000);
                    context.drawTextWithShadow(this.textRenderer, Text.literal(dot + "§f" + f.username + " §8" + f.abyssId), left + 18, y + 2, 0xFFFFFFFF);
                    y += 21;
                }
            }

            super.render(context, mouseX, mouseY, delta);
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }
}
