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
 * Abyss Essentials — Party System Screen (keybind: [P]).
 * Supports party creation, invite copy, privacy toggle, leave party, and local party chat.
 */
public class AbyssPartyScreen extends Screen {
    private final Screen parent;
    private boolean inParty = false;
    private String partyName = "Abyss Party";
    private String privacy = "INVITE ONLY"; // INVITE ONLY | FRIENDS | PRIVATE
    private final List<String> members = new ArrayList<>();
    private final List<String> partyChat = new ArrayList<>();
    private TextFieldWidget chatInput;
    private boolean backgroundRenderedThisFrame = false;

    public AbyssPartyScreen(Screen parent) {
        super(Text.literal("Abyss Party"));
        this.parent = parent;
    }

    private Path cacheFile() {
        return this.client != null ? this.client.runDirectory.toPath().resolve("abyss_cosmetics").resolve("party_cache.json") : null;
    }

    private void loadState() {
        members.clear();
        partyChat.clear();
        Path p = cacheFile();
        if (p == null || !Files.isRegularFile(p)) return;
        try {
            JsonObject obj = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
            inParty = obj.has("inParty") && obj.get("inParty").getAsBoolean();
            if (obj.has("partyName")) partyName = obj.get("partyName").getAsString();
            if (obj.has("privacy")) privacy = obj.get("privacy").getAsString();
            if (obj.has("members") && obj.get("members").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("members")) members.add(el.getAsString());
            }
            if (obj.has("chat") && obj.get("chat").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("chat")) partyChat.add(el.getAsString());
            }
        } catch (Throwable ignored) {}
    }

    private void saveState() {
        Path p = cacheFile();
        if (p == null) return;
        try {
            Files.createDirectories(p.getParent());
            JsonObject obj = new JsonObject();
            obj.addProperty("inParty", inParty);
            obj.addProperty("partyName", partyName);
            obj.addProperty("privacy", privacy);
            JsonArray mArr = new JsonArray();
            for (String m : members) mArr.add(m);
            obj.add("members", mArr);
            JsonArray cArr = new JsonArray();
            for (String c : partyChat) cArr.add(c);
            obj.add("chat", cArr);
            Files.writeString(p, obj.toString(), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {}
    }

    @Override
    protected void init() {
        this.clearChildren();
        loadState();
        int panelW = Math.min(430, this.width - 36);
        int panelH = Math.min(265, this.height - 36);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;
        String me = (this.client != null && this.client.getSession() != null)
            ? this.client.getSession().getUsername() : "Player";

        if (!inParty) {
            addDrawableChild(ButtonWidget.builder(Text.literal("§6+ Create Party"), b -> {
                inParty = true;
                partyName = me + "'s Party";
                members.clear();
                members.add("★ " + me + " (Leader)");
                partyChat.add("§e[Party] §7Created " + partyName);
                saveState();
                init();
            }).dimensions(left + panelW / 2 - 70, top + 110, 140, 22).build());
        } else {
            addDrawableChild(ButtonWidget.builder(Text.literal("Privacy: §6" + privacy), b -> {
                privacy = switch (privacy) {
                    case "INVITE ONLY" -> "FRIENDS";
                    case "FRIENDS" -> "PRIVATE";
                    default -> "INVITE ONLY";
                };
                saveState();
                init();
            }).dimensions(left + 14, top + 34, 150, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Copy Invite"), b -> {
                if (this.client != null) {
                    String inv = "[Abyss Party Invite] Join " + partyName + " (" + privacy + ")";
                    this.client.keyboard.setClipboard(inv);
                    if (this.client.player != null) {
                        this.client.player.sendMessage(Text.literal("§6[Abyss Party] §aInvite copied to clipboard!"), true);
                    }
                }
            }).dimensions(left + 170, top + 34, 96, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("§cLeave"), b -> {
                inParty = false;
                members.clear();
                partyChat.clear();
                saveState();
                init();
            }).dimensions(left + panelW - 76, top + 34, 62, 20).build());

            chatInput = new TextFieldWidget(this.textRenderer, left + 14, top + panelH - 54, panelW - 92, 18, Text.literal("Party Chat"));
            chatInput.setMaxLength(120);
            chatInput.setPlaceholder(Text.literal("Message party..."));
            addDrawableChild(chatInput);

            addDrawableChild(ButtonWidget.builder(Text.literal("Send"), b -> {
                String msg = chatInput.getText().trim();
                if (!msg.isEmpty()) {
                    partyChat.add("§6" + me + ": §f" + msg);
                    while (partyChat.size() > 25) partyChat.remove(0);
                    chatInput.setText("");
                    saveState();
                }
            }).dimensions(left + panelW - 72, top + panelH - 54, 58, 18).build());
        }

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
            int panelW = Math.min(430, this.width - 36);
            int panelH = Math.min(265, this.height - 36);
            int left = (this.width - panelW) / 2;
            int top = (this.height - panelH) / 2;

            context.fill(left, top, left + panelW, top + panelH, 0xE612090B);
            context.fill(left, top, left + panelW, top + 1, 0xCCFF6B2B);
            context.fill(left, top + panelH - 1, left + panelW, top + panelH, 0x88FF6B2B);
            context.fill(left, top, left + 1, top + panelH, 0x99FF6B2B);
            context.fill(left + panelW - 1, top, left + panelW, top + panelH, 0x99FF6B2B);

            context.drawTextWithShadow(this.textRenderer, Text.literal("§6✦ Abyss Party §7— [P]"), left + 14, top + 13, 0xFFFFFFFF);
            if (!inParty) {
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7You are not in a party yet."), left + panelW / 2, top + 84, 0xFFCBD5E1);
            } else {
                // Members panel
                context.fill(left + 12, top + 60, left + 164, top + panelH - 60, 0x66000000);
                context.drawTextWithShadow(this.textRenderer, Text.literal("§6Members (" + members.size() + ")"), left + 18, top + 66, 0xFFFFFFFF);
                for (int i = 0; i < Math.min(members.size(), 7); i++) {
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§f" + members.get(i)), left + 18, top + 82 + i * 14, 0xFFE2E8F0);
                }

                // Party chat panel
                context.fill(left + 170, top + 60, left + panelW - 12, top + panelH - 60, 0x66000000);
                context.drawTextWithShadow(this.textRenderer, Text.literal("§6Party Chat"), left + 176, top + 66, 0xFFFFFFFF);
                int start = Math.max(0, partyChat.size() - 8);
                for (int i = start; i < partyChat.size(); i++) {
                    context.drawTextWithShadow(this.textRenderer, Text.literal(partyChat.get(i)), left + 176, top + 82 + (i - start) * 14, 0xFFFFFFFF);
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
