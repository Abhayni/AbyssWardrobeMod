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
 * Abyss Essentials — Redesigned Party System Screen (keybind: [P]).
 * Hero empty-state card, two-pane Members (avatars) + Party Chat, Privacy badge & unified nav bar.
 */
public class AbyssPartyScreen extends Screen {
    private record BtnDraw(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style) {}

    private final Screen parent;
    private final List<BtnDraw> buttons = new ArrayList<>();
    private boolean inParty = false;
    private String partyName = "Abyss Party";
    private String privacy = "INVITE ONLY"; // INVITE ONLY | FRIENDS | PRIVATE
    private final List<String> members = new ArrayList<>();
    private final List<String> partyChat = new ArrayList<>();
    private TextFieldWidget chatInput;
    private boolean backgroundRenderedThisFrame = false;
    private String toast = "";
    private long toastUntil = 0L;

    public AbyssPartyScreen(Screen parent) {
        super(Text.literal("Abyss Party"));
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
        buttons.clear();
        loadState();

        int w = Math.min(460, this.width - 32);
        int h = Math.min(286, this.height - 28);
        int left = (this.width - w) / 2;
        int top = (this.height - h) / 2;
        String me = (this.client != null && this.client.getSession() != null)
            ? this.client.getSession().getUsername() : "Player";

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

        if (!inParty) {
            addBtn(left + w / 2 - 78, top + 168, 156, 24, "✦ Create Party", AbyssUi.BtnStyle.PRIMARY, b -> {
                inParty = true;
                partyName = me + "'s Party";
                members.clear();
                members.add(me);
                partyChat.add("§6[Party] §7Created " + partyName);
                saveState();
                flash("Party created!");
                init();
            });
        } else {
            addBtn(left + 12, top + 62, 150, 20, "Privacy: §6" + privacy, AbyssUi.BtnStyle.SECONDARY, b -> {
                privacy = switch (privacy) {
                    case "INVITE ONLY" -> "FRIENDS";
                    case "FRIENDS" -> "PRIVATE";
                    default -> "INVITE ONLY";
                };
                saveState();
                init();
            });

            addBtn(left + 168, top + 62, 102, 20, "Copy Invite", AbyssUi.BtnStyle.CYAN, b -> {
                if (this.client != null) {
                    String inv = "[Abyss Party Invite] Join " + partyName + " (" + privacy + ")";
                    this.client.keyboard.setClipboard(inv);
                    flash("Party invite copied!");
                }
            });

            addBtn(left + w - 78, top + 62, 66, 20, "Leave", AbyssUi.BtnStyle.DANGER, b -> {
                inParty = false;
                members.clear();
                partyChat.clear();
                saveState();
                flash("Left party.");
                init();
            });

            chatInput = new TextFieldWidget(this.textRenderer, left + 178, top + h - 60, w - 258, 20, Text.literal("Party Chat"));
            chatInput.setMaxLength(120);
            chatInput.setPlaceholder(Text.literal("Message party..."));
            addDrawableChild(chatInput);

            addBtn(left + w - 74, top + h - 60, 62, 20, "Send", AbyssUi.BtnStyle.PRIMARY, b -> {
                String msg = chatInput.getText().trim();
                if (!msg.isEmpty()) {
                    partyChat.add("§6" + me + ": §f" + msg);
                    while (partyChat.size() > 30) partyChat.remove(0);
                    chatInput.setText("");
                    saveState();
                    init();
                }
            });
        }

        addBtn(left + w - 74, top + h - 25, 64, 19, "Done", AbyssUi.BtnStyle.SECONDARY, b -> this.close());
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
                "§6Abyss Party",
                inParty ? "§f" + partyName + " §7• §a" + members.size() + " Member(s) §7• Local Cache" : "§7Squad up with friends & share invites",
                "KEY: P");

            if (!inParty) {
                AbyssUi.drawCard(context, left + 26, top + 76, w - 52, 146, false, AbyssUi.ACCENT_ORANGE);
                // Center badge emblem
                context.fill(left + w / 2 - 20, top + 92, left + w / 2 + 20, top + 126, 0xFF2B120E);
                AbyssUi.drawBorder(context, left + w / 2 - 20, top + 92, 40, 34, AbyssUi.ACCENT_GOLD);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§6✦"), left + w / 2, top + 105, AbyssUi.ACCENT_GOLD);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§fNo Active Party"), left + w / 2, top + 135, AbyssUi.TEXT_WHITE);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Create a party to chat, set privacy & share invites!"), left + w / 2, top + 150, AbyssUi.TEXT_MUTED);
            } else {
                // Members glass card (left)
                int mx = left + 12, my = top + 88, mw = 154, mh = h - 126;
                AbyssUi.drawCard(context, mx, my, mw, mh, false, AbyssUi.ACCENT_GOLD);
                context.drawTextWithShadow(this.textRenderer, Text.literal("§6MEMBERS (" + members.size() + ")"), mx + 10, my + 8, AbyssUi.ACCENT_GOLD);
                context.fill(mx + 8, my + 20, mx + mw - 8, my + 21, AbyssUi.BORDER_SUBTLE);
                for (int i = 0; i < Math.min(members.size(), 5); i++) {
                    String m = members.get(i).replace("★ ", "").replace(" (Leader)", "");
                    int ry = my + 27 + i * 28;
                    AbyssUi.drawAvatar(context, this.textRenderer, mx + 10, ry, 20, m, true, true);
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§f" + m), mx + 35, ry + 2, AbyssUi.TEXT_WHITE);
                    if (i == 0) {
                        context.drawTextWithShadow(this.textRenderer, Text.literal("§6★ Leader"), mx + 35, ry + 12, AbyssUi.ACCENT_GOLD);
                    }
                }

                // Party Chat glass card (right)
                int cx = left + 172, cy = top + 88, cw = w - 184, ch = h - 154;
                context.fill(cx, cy, cx + cw, cy + ch, AbyssUi.PANEL_INNER);
                AbyssUi.drawBorder(context, cx, cy, cw, ch, AbyssUi.BORDER_SUBTLE);
                context.drawTextWithShadow(this.textRenderer, Text.literal("§bPARTY CHAT"), cx + 8, cy + 6, AbyssUi.ACCENT_CYAN);
                int maxRows = Math.max(1, (ch - 22) / 16);
                int start = Math.max(0, partyChat.size() - maxRows);
                for (int i = start; i < partyChat.size(); i++) {
                    int ry = cy + 20 + (i - start) * 16;
                    context.drawTextWithShadow(this.textRenderer, Text.literal(partyChat.get(i)), cx + 8, ry, AbyssUi.TEXT_WHITE);
                }
            }

            AbyssUi.drawFooterStrip(context, this.textRenderer, left, top, w, h, "§8100% Free • Local party cache until Supabase sync");

            super.render(context, mouseX, mouseY, delta);

            if (inParty && chatInput != null) {
                AbyssUi.drawBorder(context, chatInput.getX() - 1, chatInput.getY() - 1,
                    chatInput.getWidth() + 2, chatInput.getHeight() + 2,
                    chatInput.isFocused() ? AbyssUi.ACCENT_ORANGE : AbyssUi.BORDER_SUBTLE);
            }

            AbyssUi.drawNavBar(context, this.textRenderer, left, top + 33, w, "party", mouseX, mouseY);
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
