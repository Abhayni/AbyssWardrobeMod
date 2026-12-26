package com.abysslauncher.wardrobe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

public class AbyssWardrobeScreen extends Screen {
    private final Screen parent;
    private String activeTab = "capes"; // capes | 3d | skins | options
    private int previewAngle = 210;
    private int capePage = 0;
    private boolean backgroundRenderedThisFrame = false;

    public AbyssWardrobeScreen(Screen parent) {
        super(Text.literal("Abyss Wardrobe"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        int panelW = Math.min(460, this.width - 40);
        int panelH = Math.min(270, this.height - 40);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;
        int rightColX = left + 150;
        int rightColW = panelW - 166;

        // Top Tabs
        int tabW = (rightColW - 12) / 4;
        addDrawableChild(ButtonWidget.builder(
            Text.literal(("capes".equals(activeTab) ? "§6" : "") + "Capes"),
            b -> { activeTab = "capes"; init(); }
        ).dimensions(rightColX, top + 34, tabW, 20).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal(("3d".equals(activeTab) ? "§6" : "") + "3D"),
            b -> { activeTab = "3d"; init(); }
        ).dimensions(rightColX + (tabW + 4), top + 34, tabW, 20).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal(("skins".equals(activeTab) ? "§6" : "") + "Skins"),
            b -> { activeTab = "skins"; init(); }
        ).dimensions(rightColX + (tabW + 4) * 2, top + 34, tabW, 20).build());

        addDrawableChild(ButtonWidget.builder(
            Text.literal(("options".equals(activeTab) ? "§6" : "") + "Options"),
            b -> { activeTab = "options"; init(); }
        ).dimensions(rightColX + (tabW + 4) * 3, top + 34, tabW, 20).build());

        // Turn character buttons
        addDrawableChild(ButtonWidget.builder(Text.literal("◀"), b -> previewAngle -= 30)
            .dimensions(left + 18, top + panelH - 52, 26, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("▶"), b -> previewAngle += 30)
            .dimensions(left + 106, top + panelH - 52, 26, 20).build());

        WardrobeManager.WardrobeConfig cfg = WardrobeManager.getConfig();
        int y = top + 64;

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

            int colW = (rightColW - 6) / 2;
            for (int idx = startIdx; idx < endIdx; idx++) {
                int i = idx - startIdx;
                final String capeId = capes.get(idx);
                boolean active = capeId.equals(cfg.selectedCape);
                int cx = rightColX + (i % 2) * (colW + 6);
                int cy = y + (i / 2) * 24;
                addDrawableChild(ButtonWidget.builder(
                    Text.literal((active ? "§6✔ " : "") + WardrobeManager.prettyCapeName(capeId)),
                    b -> {
                        cfg.selectedCape = capeId;
                        cfg.capeEnabled = !"none".equals(capeId);
                        WardrobeManager.saveConfig();
                        WardrobeManager.reloadTextures();
                        init();
                    }
                ).dimensions(cx, cy, colW, 20).build());
            }
            // Page navigation row
            int navY = y + 4 * 24 + 4;
            int pgBtnW = 64;
            addDrawableChild(ButtonWidget.builder(Text.literal("◀ Prev"), b -> {
                if (capePage > 0) { capePage--; init(); }
            }).dimensions(rightColX, navY, pgBtnW, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Next ▶"), b -> {
                if (capePage + 1 < totalPages) { capePage++; init(); }
            }).dimensions(rightColX + rightColW - pgBtnW, navY, pgBtnW, 20).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Page " + (capePage + 1) + "/" + totalPages), b -> {})
                .dimensions(rightColX + pgBtnW + 4, navY, rightColW - pgBtnW * 2 - 8, 20).build());
        } else if ("3d".equals(activeTab)) {
            addDrawableChild(ButtonWidget.builder(
                Text.literal("3D Flapping Wings: " + (cfg.wingsEnabled ? "§aON" : "§cOFF")),
                b -> { cfg.wingsEnabled = !cfg.wingsEnabled; WardrobeManager.saveConfig(); init(); }
            ).dimensions(rightColX, y, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                Text.literal("Halo / Crown / Horns: " + (cfg.headCosmeticsEnabled ? "§aON" : "§cOFF")),
                b -> { cfg.headCosmeticsEnabled = !cfg.headCosmeticsEnabled; WardrobeManager.saveConfig(); init(); }
            ).dimensions(rightColX, y + 25, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                Text.literal("Phoenix / Companion Pet: " + (cfg.petEnabled ? "§aON" : "§cOFF")),
                b -> { cfg.petEnabled = !cfg.petEnabled; WardrobeManager.saveConfig(); init(); }
            ).dimensions(rightColX, y + 50, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                Text.literal("Back Twin Katanas: " + (cfg.backEnabled ? "§aON" : "§cOFF")),
                b -> { cfg.backEnabled = !cfg.backEnabled; WardrobeManager.saveConfig(); init(); }
            ).dimensions(rightColX, y + 75, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                Text.literal("Lava Trail & Aura Particles: " + (cfg.particlesEnabled ? "§aON" : "§cOFF")),
                b -> { cfg.particlesEnabled = !cfg.particlesEnabled; WardrobeManager.saveConfig(); init(); }
            ).dimensions(rightColX, y + 100, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Reload 3D Sync"), b -> {
                if (this.client != null) {
                    AbyssCosmeticsSync.loadLocalManifest(this.client.runDirectory.toPath());
                    if (this.client.player != null) {
                        AbyssCosmeticsSync.refreshRemoteAsync(this.client.player.getName().getString());
                    }
                }
                init();
            }).dimensions(rightColX, y + 128, rightColW, 20).build());
        } else if ("skins".equals(activeTab)) {
            List<String> skins = new ArrayList<>();
            skins.add("launcher");
            skins.add("default");
            for (String custom : WardrobeManager.listCustomSkins()) skins.add("file:" + custom);

            int colW = (rightColW - 6) / 2;
            for (int i = 0; i < Math.min(skins.size(), 8); i++) {
                final String skinId = skins.get(i);
                boolean active = skinId.equals(cfg.selectedSkin);
                int cx = rightColX + (i % 2) * (colW + 6);
                int cy = y + (i / 2) * 24;
                addDrawableChild(ButtonWidget.builder(
                    Text.literal((active ? "§6✔ " : "") + WardrobeManager.prettySkinName(skinId)),
                    b -> {
                        cfg.selectedSkin = skinId;
                        cfg.skinEnabled = !"default".equals(skinId);
                        WardrobeManager.saveConfig();
                        WardrobeManager.reloadTextures();
                        init();
                    }
                ).dimensions(cx, cy, colW, 20).build());
            }

            addDrawableChild(ButtonWidget.builder(Text.literal("Open Skins Folder"), b -> {
                Util.getOperatingSystem().open(WardrobeManager.getSkinsDir().toFile());
            }).dimensions(rightColX, top + panelH - 58, colW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Reload Skins"), b -> {
                WardrobeManager.reloadFromLauncher();
                init();
            }).dimensions(rightColX + colW + 6, top + panelH - 58, colW, 20).build());
        } else {
            addDrawableChild(ButtonWidget.builder(
                Text.literal("Show Abyss Cape: " + (cfg.capeEnabled ? "§aON" : "§cOFF")),
                b -> {
                    cfg.capeEnabled = !cfg.capeEnabled;
                    WardrobeManager.saveConfig();
                    WardrobeManager.reloadTextures();
                    init();
                }
            ).dimensions(rightColX, y, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                Text.literal("Show Custom Skin: " + (cfg.skinEnabled ? "§aON" : "§cOFF")),
                b -> {
                    cfg.skinEnabled = !cfg.skinEnabled;
                    WardrobeManager.saveConfig();
                    WardrobeManager.reloadTextures();
                    init();
                }
            ).dimensions(rightColX, y + 26, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                Text.literal("Skin Model: §6" + cfg.skinModel.toUpperCase()),
                b -> {
                    cfg.skinModel = switch (cfg.skinModel) {
                        case "auto" -> "wide";
                        case "wide" -> "slim";
                        default -> "auto";
                    };
                    WardrobeManager.saveConfig();
                    init();
                }
            ).dimensions(rightColX, y + 52, rightColW, 20).build());

            addDrawableChild(ButtonWidget.builder(
                Text.literal("Auto-Sync Launcher: " + (cfg.autoSyncLauncher ? "§aON" : "§cOFF")),
                b -> {
                    cfg.autoSyncLauncher = !cfg.autoSyncLauncher;
                    WardrobeManager.saveConfig();
                    init();
                }
            ).dimensions(rightColX, y + 78, rightColW, 20).build());

            int halfW = (rightColW - 6) / 2;
            addDrawableChild(ButtonWidget.builder(Text.literal("Sync From Launcher"), b -> {
                WardrobeManager.reloadFromLauncher();
                if (this.client != null) AbyssCosmeticsSync.loadLocalManifest(this.client.runDirectory.toPath());
                init();
            }).dimensions(rightColX, y + 108, halfW, 20).build());

            addDrawableChild(ButtonWidget.builder(Text.literal("Open Folder"), b -> {
                Util.getOperatingSystem().open(WardrobeManager.getWardrobeDir().toFile());
            }).dimensions(rightColX + halfW + 6, y + 108, halfW, 20).build());
        }

        // Done footer
        addDrawableChild(ButtonWidget.builder(Text.literal("Done"), b -> this.close())
            .dimensions(left + panelW - 96, top + panelH - 28, 82, 20).build());
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        if (this.backgroundRenderedThisFrame) {
            return;
        }
        this.backgroundRenderedThisFrame = true;
        try {
            super.renderBackground(context, mouseX, mouseY, delta);
        } catch (IllegalStateException | UnsupportedOperationException | NullPointerException ex) {
            // Safe cosmic backdrop fallback if blur already ran this frame (e.g. from another mod
            // or Screen#renderWithTooltip) or is unsupported on the Android GPU/GLES backend.
            context.fill(0, 0, this.width, this.height, 0xA8040812);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        try {
            this.renderBackground(context, mouseX, mouseY, delta);

            int panelW = Math.min(460, this.width - 40);
            int panelH = Math.min(270, this.height - 40);
            int left = (this.width - panelW) / 2;
            int top = (this.height - panelH) / 2;

            // Cosmic glass panel + electric cyan border
            context.fill(left, top, left + panelW, top + panelH, 0xDF0A1220);
            context.fill(left, top, left + panelW, top + 1, 0xAA22D3EE);
            context.fill(left, top + panelH - 1, left + panelW, top + panelH, 0x6622D3EE);
            context.fill(left, top, left + 1, top + panelH, 0x8822D3EE);
            context.fill(left + panelW - 1, top, left + panelW, top + panelH, 0x8822D3EE);

            // Left preview pedestal box
            context.fill(left + 12, top + 34, left + 138, top + panelH - 28, 0x88040812);
            context.fill(left + 12, top + panelH - 29, left + 138, top + panelH - 28, 0x8822D3EE);

            // Title & Subtitle
            context.drawTextWithShadow(this.textRenderer, Text.literal("§b✦ Abyss Wardrobe §7— Skins & Capes"), left + 14, top + 13, 0xFFFFFFFF);
            context.drawTextWithShadow(this.textRenderer, Text.literal("§7Key: [K]  •  Client-side live swap"), left + 14, top + panelH - 20, 0xFF94A3B8);

            // Live 3D player entity preview (shows live cape & skin immediately!)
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
                        left + 16, top + 38, left + 134, top + panelH - 58,
                        52, 0.0625f,
                        left + 75, top + 100,
                        this.client.player
                    );
                } finally {
                    this.client.player.bodyYaw = prevBodyYaw;
                    this.client.player.setYaw(prevYaw);
                    this.client.player.headYaw = prevHeadYaw;
                    this.client.player.setPitch(prevPitch);
                }
            }

            super.render(context, mouseX, mouseY, delta);
        } finally {
            this.backgroundRenderedThisFrame = false;
        }
    }

    @Override
    public void close() {
        if (this.client != null) {
            this.client.setScreen(this.parent);
        }
    }
}
