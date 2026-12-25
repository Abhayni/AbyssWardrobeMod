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
 * Essential-style in-game Friends, Online/Offline status, Chat & World Invite overlay (keybind: [H]).
 * Reads `<gameDir>/abyss_cosmetics/friends_cache.json` and stores local chat notes in `chat_cache.json`.
 */
public class AbyssFriendsScreen extends Screen {
    private static final class FriendEntry {
        final String username;
        final String abyssId;
        final String status;
        FriendEntry(String u, String id, String s) {
            this.username = u; this.abyssId = id; this.status = s;
        }
        boolean isOnline() {
            return "online".equalsIgnoreCase(status) || "in_game".equalsIgnoreCase(status);
        }
    }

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
    private String myAbyssId = "Not synced";
    private String activeTab = "friends"; // friends | chat
    private TextFieldWidget chatInput;
    private boolean backgroundRenderedThisFrame = false;

    public AbyssFriendsScreen(Screen parent) {
        super(Text.literal("Abyss Friends"));
        this.parent = parent;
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
                JsonArray arr = root.getAsJsonArray("friends");
                for (JsonElement el : arr) {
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
            for (JsonElement el : arr) {
                chatLines.add(el.getAsString());
            }
        } catch (Throwable ignored) {}
    }

    private void saveChatLine(String line) {
        chatLines.add(line);
        while (chatLines.size() > 30) chatLines.remove(0);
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
        loadFriends();
        loadChat();
        int panelW = Math.min(410, this.width - 36);
        int panelH = Math.min(265, this.height - 36);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        // Tabs
        int tabW = 86;
        addDrawableChild(ButtonWidget.builder(
            Text.literal(("friends".equals(activeTab) ? "§6" : "") + "Friends"),
            b -> { activeTab = "friends"; init(); }
        ).dimensions(left + panelW - 186, top + 9, tabW, 18).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal(("chat".equals(activeTab) ? "§6" : "") + "Chat"),
            b -> { activeTab = "chat"; init(); }
        ).dimensions(left + panelW - 96, top + 9, tabW, 18).build());

        if ("chat".equals(activeTab)) {
            chatInput = new TextFieldWidget(this.textRenderer, left + 14, top + panelH - 54, panelW - 92, 18, Text.literal("Message"));
            chatInput.setMaxLength(120);
            chatInput.setPlaceholder(Text.literal("Type message..."));
            addDrawableChild(chatInput);

            addDrawableChild(ButtonWidget.builder(Text.literal("Send"), b -> {
                String msg = chatInput.getText().trim();
                if (!msg.isEmpty()) {
                    String me = (this.client != null && this.client.getSession() != null)
                        ? this.client.getSession().getUsername() : "You";
                    saveChatLine("§6" + me + ": §f" + msg);
                    chatInput.setText("");
                }
            }).dimensions(left + panelW - 72, top + panelH - 54, 58, 18).build());
        }

        // Bottom controls
        addDrawableChild(ButtonWidget.builder(Text.literal("Copy Invite"), b -> {
            if (this.client != null) {
                String invite = buildInviteText();
                this.client.keyboard.setClipboard(invite);
                saveChatLine("§e[Invite] §7Copied: " + invite);
                if (this.client.player != null) {
                    this.client.player.sendMessage(Text.literal("§6[Abyss] §aWorld/Server invite copied!"), true);
                }
            }
        }).dimensions(left + 14, top + panelH - 28, 86, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Copy ID"), b -> {
            if (this.client != null) {
                this.client.keyboard.setClipboard(myAbyssId);
                if (this.client.player != null) {
                    this.client.player.sendMessage(Text.literal("§6[Abyss] §aCopied ID: §f" + myAbyssId), true);
                }
            }
        }).dimensions(left + 106, top + panelH - 28, 66, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Refresh"), b -> { loadFriends(); loadChat(); init(); })
            .dimensions(left + 178, top + panelH - 28, 66, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> this.close())
            .dimensions(left + panelW - 76, top + panelH - 28, 62, 20).build());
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
            int panelH = Math.min(265, this.height - 36);
            int left = (this.width - panelW) / 2;
            int top = (this.height - panelH) / 2;

            context.fill(left, top, left + panelW, top + panelH, 0xE612090B);
            context.fill(left, top, left + panelW, top + 1, 0xCCFF6B2B);
            context.fill(left, top + panelH - 1, left + panelW, top + panelH, 0x88FF6B2B);
            context.fill(left, top, left + 1, top + panelH, 0x99FF6B2B);
            context.fill(left + panelW - 1, top, left + panelW, top + panelH, 0x99FF6B2B);

            context.drawTextWithShadow(this.textRenderer, Text.literal("§6✦ Abyss Friends §7— [H]"), left + 14, top + 13, 0xFFFFFFFF);
            context.drawTextWithShadow(
                this.textRenderer,
                Text.literal("§a" + cachedOnline + " Online §7• §8" + cachedOffline + " Offline §7• §f" + myAbyssId),
                left + 14, top + 30, 0xFFE2E8F0
            );

            int y = top + 48;
            if ("friends".equals(activeTab)) {
                if (friends.isEmpty()) {
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§7No friends synced yet."), left + 14, y + 6, 0xFF94A3B8);
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§7Add friends in Abyss Launcher → Friends!"), left + 14, y + 22, 0xFF64748B);
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§eTip: Click 'Copy Invite' to share your world/server."), left + 14, y + 42, 0xFFFDE047);
                } else {
                    for (int i = 0; i < Math.min(friends.size(), 8); i++) {
                        FriendEntry f = friends.get(i);
                        String dot = "in_game".equals(f.status) ? "§6● " : "online".equals(f.status) ? "§a● " : "§8● ";
                        context.fill(left + 12, y - 2, left + panelW - 12, y + 16, 0x66000000);
                        context.drawTextWithShadow(this.textRenderer, Text.literal(dot + "§f" + f.username + " §8" + f.abyssId), left + 18, y + 2, 0xFFFFFFFF);
                        y += 21;
                    }
                }
            } else {
                context.fill(left + 12, y - 2, left + panelW - 12, top + panelH - 60, 0x66000000);
                int start = Math.max(0, chatLines.size() - 9);
                for (int i = start; i < chatLines.size(); i++) {
                    context.drawTextWithShadow(this.textRenderer, Text.literal(chatLines.get(i)), left + 18, y + 4 + (i - start) * 14, 0xFFFFFFFF);
                }
                if (chatLines.isEmpty()) {
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§7No messages yet. Say hi or send an Invite!"), left + 18, y + 8, 0xFF94A3B8);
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
