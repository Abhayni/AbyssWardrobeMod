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
 * Abyss Essentials — Redesigned Unified Notification Center (keybind: [N]).
 * Card-based alert rows, Mute toggle switch, Clear All danger button & unified nav bar.
 */
public class AbyssNotificationsScreen extends Screen {
    private record BtnDraw(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style) {}

    private final Screen parent;
    private final List<BtnDraw> buttons = new ArrayList<>();
    private final List<String> items = new ArrayList<>();
    private boolean muted = false;
    private boolean backgroundRenderedThisFrame = false;

    public AbyssNotificationsScreen(Screen parent) {
        super(Text.literal("Abyss Notifications"));
        this.parent = parent;
    }

    private void addBtn(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(""), action).dimensions(x, y, w, h).build());
        buttons.add(new BtnDraw(x, y, w, h, label, style));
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
                for (JsonElement el : obj.getAsJsonArray("items")) items.add(el.getAsString());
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
        buttons.clear();
        loadNotifications();

        int w = Math.min(460, this.width - 32);
        int h = Math.min(286, this.height - 28);
        int left = (this.width - w) / 2;
        int top = (this.height - h) / 2;

        // Unified Top Nav Bar hitboxes
        int navY = top + 33;
        int count = AbyssUi.NAV_IDS.length;
        int gap = 4;
        int tabW = (w - 16 - gap * (count - 1)) / count;
        for (int i = 0; i < count; i++) {
            final String nid = AbyssUi.NAV_IDS[i];
            int tx = left + 8 + i * (tabW + gap);
            addDrawableChild(ButtonWidget.builder(Text.literal(""), b -> AbyssUi.switchTo(this.client, nid, this.parent))
                .dimensions(tx, navY + 3, tabW, 16).build());
        }

        int fy = top + h - 25;
        addBtn(left + 12, fy, 96, 19, muted ? "Alerts: §cMUTED" : "Alerts: §aON",
            muted ? AbyssUi.BtnStyle.DANGER : AbyssUi.BtnStyle.SUCCESS,
            b -> { muted = !muted; saveNotifications(); init(); });

        addBtn(left + 114, fy, 78, 19, "Clear All", AbyssUi.BtnStyle.SECONDARY,
            b -> { items.clear(); saveNotifications(); init(); });

        addBtn(left + w - 74, fy, 64, 19, "Done", AbyssUi.BtnStyle.SECONDARY, b -> this.close());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.backgroundRenderedThisFrame) return;
        this.backgroundRenderedThisFrame = true;
        try {
            super.renderBackground(context, mouseX, mouseY, delta);
        } catch (IllegalStateException | UnsupportedOperationException | NullPointerException ex) {
            context.fill(0, 0, this.width, this.height, AbyssUi.BACKDROP);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        try {
            this.renderBackground(context, mouseX, mouseY, delta);
            int w = Math.min(460, this.width - 32);
            int h = Math.min(286, this.height - 28);
            int left = (this.width - w) / 2;
            int top = (this.height - h) / 2;

            AbyssUi.drawWindow(context, this.textRenderer, left, top, w, h,
                "§6Abyss Alerts",
                "§7" + items.size() + " Notification(s) §7• " + (muted ? "§cMuted" : "§aActive"),
                "KEY: N");

            int y = top + 64;
            if (items.isEmpty()) {
                AbyssUi.drawCard(context, left + 16, y + 6, w - 32, h - 116, false, AbyssUi.ACCENT_GREEN);
                context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§a✓ All Caught Up!"), left + w / 2, y + 48, AbyssUi.ACCENT_GREEN);
                context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§7Friend requests, party invites & world alerts appear here."), left + w / 2, y + 66, AbyssUi.TEXT_MUTED);
            } else {
                for (int i = 0; i < Math.min(items.size(), 6); i++) {
                    int cy = y + i * 28;
                    boolean hov = AbyssUi.hit(mouseX, mouseY, left + 12, cy, w - 24, 24);
                    int acc = (i % 3 == 0) ? AbyssUi.ACCENT_ORANGE : (i % 3 == 1 ? AbyssUi.ACCENT_CYAN : AbyssUi.ACCENT_PURPLE);
                    AbyssUi.drawCard(context, left + 12, cy, w - 24, 24, hov, acc);
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§f" + items.get(i)), left + 22, cy + 8, AbyssUi.TEXT_WHITE);
                }
            }

            AbyssUi.drawFooterStrip(context, this.textRenderer, left, top, w, h, "");

            super.render(context, mouseX, mouseY, delta);

            AbyssUi.drawNavBar(context, this.textRenderer, left, top + 33, w, "alerts", mouseX, mouseY);
            for (BtnDraw bd : buttons) {
                boolean hov = AbyssUi.hit(mouseX, mouseY, bd.x, bd.y, bd.w, bd.h);
                AbyssUi.drawButton(context, this.textRenderer, bd.x, bd.y, bd.w, bd.h, bd.label, bd.style, hov);
            }
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }
}
