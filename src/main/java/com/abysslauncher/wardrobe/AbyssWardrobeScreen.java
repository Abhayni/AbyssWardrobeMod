package com.abysslauncher.wardrobe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * Redesigned Abyss Wardrobe 3D (keybind: [K]) — Obsidian + Magma + Electric Cyan UI.
 * Unified nav bar, live 3D player pedestal, sliding ON/OFF toggles, paginated capes & zero vanilla grey buttons.
 */
public class AbyssWardrobeScreen extends Screen {
    private record BtnDraw(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style) {}
    private record ToggleDraw(int x, int y, int w, int h, String label, boolean on) {}

    private final Screen parent;
    private final List<BtnDraw> buttons = new ArrayList<>();
    private final List<ToggleDraw> toggles = new ArrayList<>();
    private String activeTab = "capes"; // capes | 3d | skins | options
    private int previewAngle = 210;
    private int capePage = 0;
    private boolean backgroundRenderedThisFrame = false;

    public AbyssWardrobeScreen(Screen parent) {
        super(Text.literal("Abyss Wardrobe"));
        this.parent = parent;
    }

    private void addBtn(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(""), action).dimensions(x, y, w, h).build());
        buttons.add(new BtnDraw(x, y, w, h, label, style));
    }

    private void addToggle(int x, int y, int w, int h, String label, boolean on, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(""), action).dimensions(x, y, w, h).build());
        toggles.add(new ToggleDraw(x, y, w, h, label, on));
    }

    @Override
    protected void init() {
        this.clearChildren();
        buttons.clear();
        toggles.clear();

        int w = Math.min(476, this.width - 28);
        int h = Math.min(292, this.height - 24);
        int left = (this.width - w) / 2;
        int top = (this.height - h) / 2;

        // Unified Top Nav Bar hitboxes
        int navY = top + 33;
        int count = AbyssUi.NAV_IDS.length;
        int gap = 4;
        int nTabW = (w - 16 - gap * (count - 1)) / count;
        for (int i = 0; i < count; i++) {
            final String nid = AbyssUi.NAV_IDS[i];
            int tx = left + 8 + i * (nTabW + gap);
            addDrawableChild(ButtonWidget.builder(Text.literal(""), b -> AbyssUi.switchTo(this.client, nid, this.parent))
                .dimensions(tx, navY + 3, nTabW, 16).build());
        }

        int rightX = left + 150;
        int rightW = w - 162;
        int subY = top + 62;

        // Sub-Tabs: Capes | 3D | Skins | Options
        int tabW = (rightW - 12) / 4;
        String[] subIds = { "capes", "3d", "skins", "options" };
        String[] subLbl = { "Capes", "3D FX", "Skins", "Options" };
        for (int i = 0; i < subIds.length; i++) {
            final String sid = subIds[i];
            addBtn(rightX + i * (tabW + 4), subY, tabW, 19, subLbl[i],
                sid.equals(activeTab) ? AbyssUi.BtnStyle.ACTIVE : AbyssUi.BtnStyle.SECONDARY,
                b -> { activeTab = sid; init(); });
        }

        // Turn character buttons under preview pedestal
        addBtn(left + 16, top + h - 58, 28, 19, "◀", AbyssUi.BtnStyle.SECONDARY, b -> previewAngle -= 30);
        addBtn(left + 106, top + h - 58, 28, 19, "▶", AbyssUi.BtnStyle.SECONDARY, b -> previewAngle += 30);

        WardrobeManager.WardrobeConfig cfg = WardrobeManager.getConfig();
        int y = top + 88;

        if ("capes".equals(activeTab)) {
            List<String> capes = new ArrayList<>();
            capes.add("launcher");
            for (String c : WardrobeManager.BUILTIN_CAPES) capes.add(c);
            capes.add("none");
            for (String custom : WardrobeManager.listCustomCapes()) capes.add("file:" + custom);

            int perPage = 8;
            int totalPages = Math.max(1, (capes.size() + perPage - 1) / perPage);
            if (capePage >= totalPages) capePage = totalPages - 1;
            if (capePage < 0) capePage = 0;
            int startIdx = capePage * perPage;
            int endIdx = Math.min(capes.size(), startIdx + perPage);

            int colW = (rightW - 6) / 2;
            for (int idx = startIdx; idx < endIdx; idx++) {
                int i = idx - startIdx;
                final String capeId = capes.get(idx);
                boolean active = capeId.equals(cfg.selectedCape);
                int cx = rightX + (i % 2) * (colW + 6);
                int cy = y + (i / 2) * 26;
                addBtn(cx, cy, colW, 22,
                    (active ? "§6✓ " : "") + WardrobeManager.prettyCapeName(capeId),
                    active ? AbyssUi.BtnStyle.ACTIVE : AbyssUi.BtnStyle.SECONDARY,
                    b -> {
                        cfg.selectedCape = capeId;
                        cfg.capeEnabled = !"none".equals(capeId);
                        WardrobeManager.saveConfig();
                        WardrobeManager.reloadTextures();
                        init();
                    });
            }

            int navRowY = y + 4 * 26 + 6;
            addBtn(rightX, navRowY, 64, 19, "◀ Prev", AbyssUi.BtnStyle.SECONDARY, b -> {
                if (capePage > 0) { capePage--; init(); }
            });
            addBtn(rightX + rightW - 64, navRowY, 64, 19, "Next ▶", AbyssUi.BtnStyle.SECONDARY, b -> {
                if (capePage + 1 < totalPages) { capePage++; init(); }
            });
        } else if ("3d".equals(activeTab)) {
            addToggle(rightX, y, rightW, 23, "3D Flapping Wings (17 Styles)", cfg.wingsEnabled,
                b -> { cfg.wingsEnabled = !cfg.wingsEnabled; WardrobeManager.saveConfig(); init(); });
            addToggle(rightX, y + 27, rightW, 23, "Halos, Crowns, Hats & Masks", cfg.headCosmeticsEnabled,
                b -> { cfg.headCosmeticsEnabled = !cfg.headCosmeticsEnabled; WardrobeManager.saveConfig(); init(); });
            addToggle(rightX, y + 54, rightW, 23, "Companion Pets (10 Styles)", cfg.petEnabled,
                b -> { cfg.petEnabled = !cfg.petEnabled; WardrobeManager.saveConfig(); init(); });
            addToggle(rightX, y + 81, rightW, 23, "Back Scythe, Jetpack & Katanas", cfg.backEnabled,
                b -> { cfg.backEnabled = !cfg.backEnabled; WardrobeManager.saveConfig(); init(); });
            addToggle(rightX, y + 108, rightW, 23, "Auras, Footstep Trails & Sparks", cfg.particlesEnabled,
                b -> { cfg.particlesEnabled = !cfg.particlesEnabled; WardrobeManager.saveConfig(); init(); });

            addBtn(rightX, y + 137, rightW, 21, "↻ Reload 3D Sync From Launcher", AbyssUi.BtnStyle.CYAN, b -> {
                if (this.client != null) {
                    AbyssCosmeticsSync.loadLocalManifest(this.client.runDirectory.toPath());
                    if (this.client.player != null) {
                        AbyssCosmeticsSync.refreshRemoteAsync(this.client.player.getName().getString());
                    }
                }
                init();
            });
        } else if ("skins".equals(activeTab)) {
            List<String> skins = new ArrayList<>();
            skins.add("launcher");
            skins.add("default");
            for (String custom : WardrobeManager.listCustomSkins()) skins.add("file:" + custom);

            int colW = (rightW - 6) / 2;
            for (int i = 0; i < Math.min(skins.size(), 8); i++) {
                final String skinId = skins.get(i);
                boolean active = skinId.equals(cfg.selectedSkin);
                int cx = rightX + (i % 2) * (colW + 6);
                int cy = y + (i / 2) * 26;
                addBtn(cx, cy, colW, 22,
                    (active ? "§6✓ " : "") + WardrobeManager.prettySkinName(skinId),
                    active ? AbyssUi.BtnStyle.ACTIVE : AbyssUi.BtnStyle.SECONDARY,
                    b -> {
                        cfg.selectedSkin = skinId;
                        cfg.skinEnabled = !"default".equals(skinId);
                        WardrobeManager.saveConfig();
                        WardrobeManager.reloadTextures();
                        init();
                    });
            }

            addBtn(rightX, top + h - 58, colW, 20, "Open Skins Folder", AbyssUi.BtnStyle.SECONDARY,
                b -> Util.getOperatingSystem().open(WardrobeManager.getSkinsDir().toFile()));
            addBtn(rightX + colW + 6, top + h - 58, colW, 20, "↻ Reload Skins", AbyssUi.BtnStyle.CYAN,
                b -> { WardrobeManager.reloadFromLauncher(); init(); });
        } else {
            addToggle(rightX, y, rightW, 23, "Show Abyss Cape", cfg.capeEnabled, b -> {
                cfg.capeEnabled = !cfg.capeEnabled; WardrobeManager.saveConfig(); WardrobeManager.reloadTextures(); init();
            });
            addToggle(rightX, y + 27, rightW, 23, "Show Custom Skin", cfg.skinEnabled, b -> {
                cfg.skinEnabled = !cfg.skinEnabled; WardrobeManager.saveConfig(); WardrobeManager.reloadTextures(); init();
            });
            addToggle(rightX, y + 54, rightW, 23, "Auto-Sync With Launcher", cfg.autoSyncLauncher, b -> {
                cfg.autoSyncLauncher = !cfg.autoSyncLauncher; WardrobeManager.saveConfig(); init();
            });
            addBtn(rightX, y + 83, rightW, 22, "Skin Model: §6" + cfg.skinModel.toUpperCase(), AbyssUi.BtnStyle.SECONDARY, b -> {
                cfg.skinModel = switch (cfg.skinModel) {
                    case "auto" -> "wide";
                    case "wide" -> "slim";
                    default -> "auto";
                };
                WardrobeManager.saveConfig();
                init();
            });
            int halfW = (rightW - 6) / 2;
            addBtn(rightX, y + 112, halfW, 21, "Sync Launcher", AbyssUi.BtnStyle.PRIMARY, b -> {
                WardrobeManager.reloadFromLauncher();
                if (this.client != null) AbyssCosmeticsSync.loadLocalManifest(this.client.runDirectory.toPath());
                init();
            });
            addBtn(rightX + halfW + 6, y + 112, halfW, 21, "Open Folder", AbyssUi.BtnStyle.SECONDARY,
                b -> Util.getOperatingSystem().open(WardrobeManager.getWardrobeDir().toFile()));
        }

        // Done footer
        addBtn(left + w - 76, top + h - 25, 66, 19, "Done", AbyssUi.BtnStyle.PRIMARY, b -> this.close());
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

            int w = Math.min(476, this.width - 28);
            int h = Math.min(292, this.height - 24);
            int left = (this.width - w) / 2;
            int top = (this.height - h) / 2;

            AbyssUi.drawWindow(context, this.textRenderer, left, top, w, h,
                "§6Abyss Wardrobe 3D",
                "§772 FREE Cosmetics • Live In-Game Swap",
                "KEY: K");

            // Left 3D Preview Pedestal Card
            int px = left + 12, py = top + 62, pw = 128, ph = h - 98;
            context.fill(px, py, px + pw, py + ph, AbyssUi.PANEL_INNER);
            AbyssUi.drawBorder(context, px, py, pw, ph, AbyssUi.BORDER_SUBTLE);
            // Glowing magma floor bar under character
            context.fillGradient(px + 12, py + ph - 32, px + pw - 12, py + ph - 30, AbyssUi.ACCENT_ORANGE, AbyssUi.ACCENT_GOLD);
            context.fill(px + 18, py + ph - 30, px + pw - 18, py + ph - 26, 0x44FF6B2B);

            String pname = (this.client != null && this.client.getSession() != null)
                ? this.client.getSession().getUsername() : "Player";
            AbyssUi.drawBadge(context, this.textRenderer, "§6" + pname, px + 6, py + 6, 0xFF261215, AbyssUi.ACCENT_ORANGE, AbyssUi.ACCENT_GOLD);

            // Live 3D player entity preview
            if (this.client != null && this.client.player != null) {
                float prevBodyYaw = this.client.player.bodyYaw;
                float prevYaw = this.client.player.getYaw();
                float prevPitch = this.client.player.getPitch();
                float prevHeadYaw = this.client.player.headYaw;
                try {
                    this.client.player.bodyYaw = previewAngle;
                    this.client.player.setYaw(previewAngle);
                    this.client.player.headYaw = previewAngle;
                    this.client.player.setPitch(0);

                    InventoryScreen.drawEntity(
                        context,
                        px + 4, py + 20, px + pw - 4, py + ph - 34,
                        50, 0.0625f,
                        px + pw / 2f, py + ph * 0.45f,
                        this.client.player
                    );
                } finally {
                    this.client.player.bodyYaw = prevBodyYaw;
                    this.client.player.setYaw(prevYaw);
                    this.client.player.headYaw = prevHeadYaw;
                    this.client.player.setPitch(prevPitch);
                }
            } else {
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7Join a world for"), px + pw / 2, py + 66, AbyssUi.TEXT_MUTED);
                context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§6live 3D preview"), px + pw / 2, py + 79, AbyssUi.ACCENT_GOLD);
            }

            // Angle indicator pill between ◀ / ▶ buttons
            int angleNorm = ((previewAngle % 360) + 360) % 360;
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§7" + angleNorm + "°"), left + 75, top + h - 52, AbyssUi.TEXT_SOFT);

            // Cape page label
            if ("capes".equals(activeTab)) {
                int countAll = 2 + WardrobeManager.BUILTIN_CAPES.length + WardrobeManager.listCustomCapes().size();
                int totalPages = Math.max(1, (countAll + 7) / 8);
                int rightX = left + 150;
                int rightW = w - 162;
                int navRowY = top + 88 + 4 * 26 + 6;
                context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§7Page §6" + (capePage + 1) + "§7/" + totalPages),
                    rightX + rightW / 2, navRowY + 6, AbyssUi.TEXT_SOFT);
            }

            AbyssUi.drawFooterStrip(context, this.textRenderer, left, top, w, h,
                "§8FREE Forever • Press [K] anytime in-game");

            super.render(context, mouseX, mouseY, delta);

            AbyssUi.drawNavBar(context, this.textRenderer, left, top + 33, w, "wardrobe", mouseX, mouseY);
            for (BtnDraw bd : buttons) {
                boolean hov = AbyssUi.hit(mouseX, mouseY, bd.x, bd.y, bd.w, bd.h);
                AbyssUi.drawButton(context, this.textRenderer, bd.x, bd.y, bd.w, bd.h, bd.label, bd.style, hov);
            }
            for (ToggleDraw td : toggles) {
                boolean hov = AbyssUi.hit(mouseX, mouseY, td.x, td.y, td.w, td.h);
                AbyssUi.drawToggleRow(context, this.textRenderer, td.x, td.y, td.w, td.h, td.label, td.on, hov);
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
