package com.abysslauncher.wardrobe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Essential-style Obsidian + Magma Friends & Chat screen (keybind: [H]).
 * Unified top nav bar, avatar friend cards, status badges, chat bubbles & zero vanilla grey buttons.
 */
public class AbyssFriendsScreen extends Screen {
    private static final class FriendEntry {
        final String username;
        final String abyssId;
        final String status;
        FriendEntry(String u, String id, String s) {
            this.username = u; this.abyssId = id; this.status = s;
        }
        boolean isOnline() { return "online".equalsIgnoreCase(status) || "in_game".equalsIgnoreCase(status); }
        boolean isInGame() { return "in_game".equalsIgnoreCase(status); }
    }

    private record BtnDraw(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style) {}

    private static volatile int cachedOnline = 0;
    private static volatile int cachedOffline = 0;

    public static int getCachedOnlineCount() { return cachedOnline; }
    public static int getCachedOfflineCount() { return cachedOffline; }

    public static void preloadCounts(Path gameDir) {
        if (gameDir == null) return;
        Path p = gameDir.resolve("abyss_cosmetics").resolve("friends_cache.json");
        if (!Files.isRegularFile(p)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            int on = 0, off = 0;
            if (root.has("friends") && root.get("friends").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("friends")) {
                    if (!el.isJsonObject()) continue;
                    String st = el.getAsJsonObject().has("status") ? el.getAsJsonObject().get("status").getAsString() : "offline";
                    if ("online".equalsIgnoreCase(st) || "in_game".equalsIgnoreCase(st)) on++; else off++;
                }
            }
            cachedOnline = on;
            cachedOffline = off;
        } catch (Throwable ignored) {}
    }

    private final Screen parent;
    private final List<FriendEntry> friends = new ArrayList<>();
    private final List<String> chatLines = new ArrayList<>();
    private final List<BtnDraw> buttons = new ArrayList<>();
    private String myAbyssId = "Not synced";
    private String activeTab = "friends"; // friends | chat
    private int page = 0;
    private TextFieldWidget chatInput;
    private boolean backgroundRenderedThisFrame = false;
    private String toast = "";
    private long toastUntil = 0L;

    public AbyssFriendsScreen(Screen parent) {
        super(Text.literal("Abyss Friends"));
        this.parent = parent;
    }

    private void addBtn(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(""), action).dimensions(x, y, w, h).build());
        buttons.add(new BtnDraw(x, y, w, h, label, style));
    }

    private void flash(String msg) {
        toast = msg;
        toastUntil = System.currentTimeMillis() + 2600L;
    }

    private void loadFriends() {
        friends.clear();
        int on = 0, off = 0;
        if (this.client == null) return;
        Path p = this.client.runDirectory.toPath().resolve("abyss_cosmetics").resolve("friends_cache.json");
        if (!Files.isRegularFile(p)) {
            cachedOnline = 0;
            cachedOffline = 0;
            return;
        }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            if (root.has("abyssId")) myAbyssId = root.get("abyssId").getAsString();
            if (root.has("friends") && root.get("friends").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("friends")) {
                    if (!el.isJsonObject()) continue;
                    JsonObject f = el.getAsJsonObject();
                    String u = f.has("username") ? f.get("username").getAsString() : "Player";
                    String id = f.has("abyssId") ? f.get("abyssId").getAsString() : "";
                    String st = f.has("status") ? f.get("status").getAsString() : "offline";
                    FriendEntry entry = new FriendEntry(u, id, st);
                    friends.add(entry);
                    if (entry.isOnline()) on++; else off++;
                }
            }
            cachedOnline = on;
            cachedOffline = off;
        } catch (Throwable ignored) {}
    }

    private void loadChat() {
        chatLines.clear();
        if (this.client == null) return;
        Path p = this.client.runDirectory.toPath().resolve("abyss_cosmetics").resolve("chat_cache.json");
        if (!Files.isRegularFile(p)) return;
        try {
            JsonArray arr = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonArray();
            for (JsonElement el : arr) chatLines.add(el.getAsString());
        } catch (Throwable ignored) {}
    }

    private void saveChatLine(String line) {
        chatLines.add(line);
        while (chatLines.size() > 40) chatLines.remove(0);
        if (this.client == null) return;
        try {
            Path dir = this.client.runDirectory.toPath().resolve("abyss_cosmetics");
            Files.createDirectories(dir);
            JsonArray arr = new JsonArray();
            for (String s : chatLines) arr.add(s);
            Files.writeString(dir.resolve("chat_cache.json"), arr.toString(), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }

    private String buildInviteText() {
        String addr = "LAN / Singleplayer World";
        if (this.client != null && this.client.getCurrentServerEntry() != null) {
            addr = "Server: " + this.client.getCurrentServerEntry().address;
        }
        return "[Abyss Invite] Join " + addr + " (ID: " + myAbyssId + ")";
    }

    @Override
    protected void init() {
        this.clearChildren();
        buttons.clear();
        loadFriends();
        loadChat();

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

        // Sub-tabs: Friends / Chat
        int subY = top + 62;
        addBtn(left + 12, subY, 92, 19, "Friends (" + friends.size() + ")",
            "friends".equals(activeTab) ? AbyssUi.BtnStyle.ACTIVE : AbyssUi.BtnStyle.SECONDARY,
            b -> { activeTab = "friends"; init(); });
        addBtn(left + 109, subY, 82, 19, "Chat (" + chatLines.size() + ")",
            "chat".equals(activeTab) ? AbyssUi.BtnStyle.ACTIVE : AbyssUi.BtnStyle.SECONDARY,
            b -> { activeTab = "chat"; init(); });

        if ("friends".equals(activeTab)) {
            int perPage = 4;
            int totalPages = Math.max(1, (friends.size() + perPage - 1) / perPage);
            if (page >= totalPages) page = totalPages - 1;
            if (totalPages > 1) {
                addBtn(left + w - 98, subY, 22, 19, "◀", AbyssUi.BtnStyle.SECONDARY, b -> {
                    if (page > 0) { page--; init(); }
                });
                addBtn(left + w - 34, subY, 22, 19, "▶", AbyssUi.BtnStyle.SECONDARY, b -> {
                    if (page + 1 < totalPages) { page++; init(); }
                });
            }
            int start = page * perPage;
            int end = Math.min(friends.size(), start + perPage);
            for (int i = start; i < end; i++) {
                final FriendEntry f = friends.get(i);
                int cy = top + 88 + (i - start) * 38;
                addBtn(left + w - 76, cy + 8, 56, 18, "Invite", AbyssUi.BtnStyle.CYAN, b -> {
                    if (this.client != null) {
                        this.client.keyboard.setClipboard(buildInviteText());
                        saveChatLine("§e[Invite → " + f.username + "] §7Copied invite link!");
                        flash("Invite copied for " + f.username + "!");
                    }
                });
            }
        } else {
            chatInput = new TextFieldWidget(this.textRenderer, left + 14, top + h - 60, w - 96, 20, Text.literal("Message"));
            chatInput.setMaxLength(120);
            chatInput.setPlaceholder(Text.literal("Write a message..."));
            addDrawableChild(chatInput);

            addBtn(left + w - 76, top + h - 60, 64, 20, "Send", AbyssUi.BtnStyle.PRIMARY, b -> {
                String msg = chatInput.getText().trim();
                if (!msg.isEmpty()) {
                    String me = (this.client != null && this.client.getSession() != null)
                        ? this.client.getSession().getUsername() : "You";
                    saveChatLine("§6" + me + ": §f" + msg);
                    chatInput.setText("");
                    init();
                }
            });
        }

        // Footer controls
        int fy = top + h - 25;
        addBtn(left + 10, fy, 88, 19, "Copy Invite", AbyssUi.BtnStyle.PRIMARY, b -> {
            if (this.client != null) {
                String invite = buildInviteText();
                this.client.keyboard.setClipboard(invite);
                saveChatLine("§e[Invite] §7Copied: " + invite);
                flash("World/Server invite copied!");
            }
        });
        addBtn(left + 104, fy, 68, 19, "Copy ID", AbyssUi.BtnStyle.CYAN, b -> {
            if (this.client != null) {
                this.client.keyboard.setClipboard(myAbyssId);
                flash("Copied ID: " + myAbyssId);
            }
        });
        addBtn(left + 178, fy, 68, 19, "Refresh", AbyssUi.BtnStyle.SECONDARY, b -> {
            loadFriends(); loadChat(); flash("Refreshed!"); init();
        });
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
                "§6Abyss Friends & Chat",
                "§a" + cachedOnline + " Online §7• §8" + cachedOffline + " Offline §7• §f" + myAbyssId,
                "KEY: H");

            // Status pills on sub-tab row right side
            int pillX = left + w - 12;
            if ("friends".equals(activeTab) && friends.size() > 4) {
                int totalPages = (friends.size() + 3) / 4;
                context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§7" + (page + 1) + "/" + totalPages), left + w - 55, top + 67, AbyssUi.TEXT_SOFT);
            } else {
                String tag = "LOCAL CACHE";
                int bw = this.textRenderer.getWidth(tag) + 8;
                AbyssUi.drawBadge(context, this.textRenderer, tag, pillX - bw, top + 65,
                    0xFF261215, AbyssUi.BORDER_SUBTLE, AbyssUi.TEXT_MUTED);
            }

            if ("friends".equals(activeTab)) {
                int y = top + 88;
                if (friends.isEmpty()) {
                    AbyssUi.drawCard(context, left + 12, y, w - 24, h - 130, false, AbyssUi.ACCENT_ORANGE);
                    context.drawCenteredTextWithShadow(this.textRenderer,
                        Text.literal("§6✦ No Friends Synced Yet"), left + w / 2, y + 30, AbyssUi.ACCENT_GOLD);
                    context.drawCenteredTextWithShadow(this.textRenderer,
                        Text.literal("§7Add friends in Abyss Launcher → Friends tab."), left + w / 2, y + 48, AbyssUi.TEXT_SOFT);
                    context.drawCenteredTextWithShadow(this.textRenderer,
                        Text.literal("§bTip: Click 'Copy Invite' below to share your world/server!"), left + w / 2, y + 66, AbyssUi.ACCENT_CYAN);
                } else {
                    int perPage = 4;
                    int start = page * perPage;
                    int end = Math.min(friends.size(), start + perPage);
                    for (int i = start; i < end; i++) {
                        FriendEntry f = friends.get(i);
                        int cy = y + (i - start) * 38;
                        boolean hov = AbyssUi.hit(mouseX, mouseY, left + 12, cy, w - 24, 34);
                        int barCol = f.isInGame() ? AbyssUi.ACCENT_ORANGE : (f.isOnline() ? AbyssUi.ACCENT_GREEN : 0xFF475569);
                        AbyssUi.drawCard(context, left + 12, cy, w - 24, 34, hov, barCol);
                        AbyssUi.drawAvatar(context, this.textRenderer, left + 20, cy + 5, 24, f.username, f.isOnline(), f.isInGame());
                        context.drawTextWithShadow(this.textRenderer, Text.literal("§f" + f.username), left + 50, cy + 6, AbyssUi.TEXT_WHITE);
                        context.drawTextWithShadow(this.textRenderer, Text.literal("§8" + f.abyssId), left + 50, cy + 19, AbyssUi.TEXT_MUTED);
                        String stLabel = f.isInGame() ? "IN-GAME" : (f.isOnline() ? "ONLINE" : "OFFLINE");
                        int stBg = f.isInGame() ? 0xFF3B150E : (f.isOnline() ? 0xFF064E3B : 0xFF1E293B);
                        AbyssUi.drawBadge(context, this.textRenderer, stLabel, left + w - 134, cy + 11, stBg, barCol, barCol);
                    }
                }
            } else {
                int bx = left + 12, by = top + 88, bw = w - 24, bh = h - 154;
                context.fill(bx, by, bx + bw, by + bh, AbyssUi.PANEL_INNER);
                AbyssUi.drawBorder(context, bx, by, bw, bh, AbyssUi.BORDER_SUBTLE);
                if (chatLines.isEmpty()) {
                    context.drawCenteredTextWithShadow(this.textRenderer,
                        Text.literal("§7No messages yet. Say hi or share an Invite!"), left + w / 2, by + bh / 2 - 4, AbyssUi.TEXT_MUTED);
                } else {
                    int maxRows = Math.max(1, (bh - 10) / 18);
                    int start = Math.max(0, chatLines.size() - maxRows);
                    for (int i = start; i < chatLines.size(); i++) {
                        int ry = by + 6 + (i - start) * 18;
                        context.fill(bx + 6, ry, bx + bw - 6, ry + 15, (i % 2 == 0) ? 0xFF170D11 : 0xFF130A0D);
                        context.drawTextWithShadow(this.textRenderer, Text.literal(chatLines.get(i)), bx + 11, ry + 4, AbyssUi.TEXT_WHITE);
                    }
                }
            }

            AbyssUi.drawFooterStrip(context, this.textRenderer, left, top, w, h, "");

            // Render TextFieldWidget natively (if on chat tab), then paint custom UI buttons over vanilla boxes
            super.render(context, mouseX, mouseY, delta);

            if ("chat".equals(activeTab) && chatInput != null) {
                AbyssUi.drawBorder(context, chatInput.getX() - 1, chatInput.getY() - 1,
                    chatInput.getWidth() + 2, chatInput.getHeight() + 2,
                    chatInput.isFocused() ? AbyssUi.ACCENT_ORANGE : AbyssUi.BORDER_SUBTLE);
            }

            AbyssUi.drawNavBar(context, this.textRenderer, left, top + 33, w, "friends", mouseX, mouseY);
            for (BtnDraw bd : buttons) {
                boolean hov = AbyssUi.hit(mouseX, mouseY, bd.x, bd.y, bd.w, bd.h);
                AbyssUi.drawButton(context, this.textRenderer, bd.x, bd.y, bd.w, bd.h, bd.label, bd.style, hov);
            }

            if (System.currentTimeMillis() < toastUntil && !toast.isEmpty()) {
                int tw = this.textRenderer.getWidth(toast) + 18;
                int tx = left + (w - tw) / 2;
                int ty = top - 20;
                context.fill(tx, ty, tx + tw, ty + 16, 0xF0170B0F);
                AbyssUi.drawBorder(context, tx, ty, tw, 16, AbyssUi.ACCENT_GREEN);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§a" + toast), tx + tw / 2, ty + 4, AbyssUi.ACCENT_GREEN);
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
