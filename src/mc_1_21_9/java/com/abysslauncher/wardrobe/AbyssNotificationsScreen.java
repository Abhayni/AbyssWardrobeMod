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
 * Abyss Essentials — Unified Notification Center (keybind: [N]).
 * Displays friend, party, world invite & system notifications from `notifications_cache.json`.
 */
public class AbyssNotificationsScreen extends Screen {
    private final Screen parent;
    private final List<String> items = new ArrayList<>();
    private boolean muted = false;
    private boolean backgroundRenderedThisFrame = false;

    public AbyssNotificationsScreen(Screen parent) {
        super(Text.literal("Abyss Notifications"));
        this.parent = parent;
    }

    private Path cacheFile() {
        return this.client != null ? this.client.runDirectory.toPath().resolve("abyss_cosmetics").resolve("notifications_cache.json") : null;
    }

    private void loadNotifications() {
        items.clear();
        Path p = cacheFile();
        if (p == null || !Files.isRegularFile(p)) return;
        try {
            JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            if (obj.has("muted")) muted = obj.get("muted").getAsBoolean();
            if (obj.has("items") && obj.get("items").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("items")) {
                    items.add(el.getAsString());
                }
            }
        } catch (Throwable ignored) {}
    }

    private void saveNotifications() {
        Path p = cacheFile();
        if (p == null) return;
        try {
            Files.createDirectories(p.getParent());
            JsonObject obj = new JsonObject();
            obj.addProperty("muted", muted);
            JsonArray arr = new JsonArray();
            for (String s : items) arr.add(s);
            obj.add("items", arr);
            Files.writeString(p, obj.toString(), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }

    @Override
    protected void init() {
        this.clearChildren();
        loadNotifications();
        int panelW = Math.min(410, this.width - 36);
        int panelH = Math.min(255, this.height - 36);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        addDrawableChild(ButtonWidget.builder(Text.literal("Mute: " + (muted ? "§cON" : "§aOFF")), b -> {
            muted = !muted; saveNotifications(); init();
        }).dimensions(left + 14, top + panelH - 28, 84, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Clear All"), b -> {
            items.clear(); saveNotifications(); init();
        }).dimensions(left + 104, top + panelH - 28, 76, 20).build());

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
            int panelW = Math.min(410, this.width - 36);
            int panelH = Math.min(255, this.height - 36);
            int left = (this.width - panelW) / 2;
            int top = (this.height - panelH) / 2;

            context.fill(left, top, left + panelW, top + panelH, 0xE612090B);
            context.fill(left, top, left + panelW, top + 1, 0xCCFF6B2B);
            context.fill(left, top + panelH - 1, left + panelW, top + panelH, 0x88FF6B2B);
            context.fill(left, top, left + 1, top + panelH, 0x99FF6B2B);
            context.fill(left + panelW - 1, top, left + panelW, top + panelH, 0x99FF6B2B);

            context.drawTextWithShadow(this.textRenderer, Text.literal("§6✦ Abyss Notifications §7— [N]"), left + 14, top + 13, 0xFFFFFFFF);
            context.fill(left + 12, top + 34, left + panelW - 12, top + panelH - 38, 0x66000000);

            int y = top + 42;
            if (items.isEmpty()) {
                context.drawTextWithShadow(this.textRenderer, Text.literal("§7All caught up! No unread notifications."), left + 18, y + 6, 0xFF94A3B8);
                context.drawTextWithShadow(this.textRenderer, Text.literal("§a✓ Friend, Party & World alerts appear here."), left + 18, y + 22, 0xFFCBD5E1);
            } else {
                for (int i = 0; i < Math.min(items.size(), 9); i++) {
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§6• §f" + items.get(i)), left + 18, y + i * 16, 0xFFFFFFFF);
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
