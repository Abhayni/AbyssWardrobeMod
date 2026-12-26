package com.abysslauncher.wardrobe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Abyss Essentials — Redesigned Local Screenshot Gallery (keybind: [I]).
 * Card rows with file icon badge, size pill, cyan Open / crimson Del buttons & unified nav bar.
 */
public class AbyssScreenshotsScreen extends Screen {
    private record BtnDraw(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style) {}

    private final Screen parent;
    private final List<BtnDraw> buttons = new ArrayList<>();
    private final List<Path> files = new ArrayList<>();
    private int page = 0;
    private boolean backgroundRenderedThisFrame = false;

    public AbyssScreenshotsScreen(Screen parent) {
        super(Text.literal("Abyss Screenshots"));
        this.parent = parent;
    }

    private void addBtn(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(""), action).dimensions(x, y, w, h).build());
        buttons.add(new BtnDraw(x, y, w, h, label, style));
    }

    private Path screenshotsDir() {
        return this.client != null ? this.client.runDirectory.toPath().resolve("screenshots") : null;
    }

    private void loadScreenshots() {
        files.clear();
        Path dir = screenshotsDir();
        if (dir == null || !Files.isDirectory(dir)) return;
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
             .sorted(Comparator.comparing((Path p) -> p.toFile().lastModified()).reversed())
             .forEach(files::add);
        } catch (Throwable ignored) {}
    }

    @Override
    protected void init() {
        this.clearChildren();
        buttons.clear();
        loadScreenshots();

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

        int perPage = 6;
        int totalPages = Math.max(1, (files.size() + perPage - 1) / perPage);
        if (page >= totalPages) page = totalPages - 1;
        int start = page * perPage;
        int end = Math.min(files.size(), start + perPage);

        for (int i = start; i < end; i++) {
            final Path f = files.get(i);
            int ry = top + 64 + (i - start) * 30;
            addBtn(left + w - 118, ry + 4, 48, 18, "Open", AbyssUi.BtnStyle.CYAN,
                b -> Util.getOperatingSystem().open(f.toFile()));
            addBtn(left + w - 64, ry + 4, 46, 18, "Del", AbyssUi.BtnStyle.DANGER, b -> {
                try { Files.deleteIfExists(f); } catch (Throwable ignored) {}
                init();
            });
        }

        int fy = top + h - 25;
        addBtn(left + 12, fy, 92, 19, "Open Folder", AbyssUi.BtnStyle.PRIMARY, b -> {
            Path dir = screenshotsDir();
            if (dir != null) {
                try { Files.createDirectories(dir); } catch (Throwable ignored) {}
                Util.getOperatingSystem().open(dir.toFile());
            }
        });
        addBtn(left + 110, fy, 68, 19, "Refresh", AbyssUi.BtnStyle.SECONDARY, b -> init());

        if (totalPages > 1) {
            addBtn(left + 190, fy, 24, 19, "◀", AbyssUi.BtnStyle.SECONDARY, b -> { if (page > 0) { page--; init(); } });
            addBtn(left + 258, fy, 24, 19, "▶", AbyssUi.BtnStyle.SECONDARY, b -> { if (page + 1 < totalPages) { page++; init(); } });
        }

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
                "§6Abyss Screenshots",
                "§7" + files.size() + " Captured PNG(s) • Press [F2] in-game to snap!",
                "KEY: I");

            int y = top + 64;
            if (files.isEmpty()) {
                AbyssUi.drawCard(context, left + 16, y + 6, w - 32, h - 116, false, AbyssUi.ACCENT_CYAN);
                context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§b✦ No Screenshots Yet"), left + w / 2, y + 48, AbyssUi.ACCENT_CYAN);
                context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§7Press [F2] inside Minecraft and manage shots here!"), left + w / 2, y + 66, AbyssUi.TEXT_MUTED);
            } else {
                int perPage = 6;
                int start = page * perPage;
                int end = Math.min(files.size(), start + perPage);
                for (int i = start; i < end; i++) {
                    Path f = files.get(i);
                    int ry = y + (i - start) * 30;
                    boolean hov = AbyssUi.hit(mouseX, mouseY, left + 12, ry, w - 24, 26);
                    AbyssUi.drawCard(context, left + 12, ry, w - 24, 26, hov, AbyssUi.ACCENT_CYAN);
                    // Mini icon square
                    context.fill(left + 19, ry + 5, left + 35, ry + 21, 0xFF0A2A38);
                    AbyssUi.drawBorder(context, left + 19, ry + 5, 16, 16, AbyssUi.ACCENT_CYAN);
                    context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§b▣"), left + 27, ry + 9, AbyssUi.ACCENT_CYAN);

                    long kb = Math.max(1L, f.toFile().length() / 1024L);
                    String name = f.getFileName().toString();
                    if (name.length() > 30) name = name.substring(0, 27) + "...";
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§f" + name), left + 42, ry + 5, AbyssUi.TEXT_WHITE);
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§8" + kb + " KB • PNG"), left + 42, ry + 15, AbyssUi.TEXT_MUTED);
                }
            }

            AbyssUi.drawFooterStrip(context, this.textRenderer, left, top, w, h, "");
            if (files.size() > 6) {
                int totalPages = (files.size() + 5) / 6;
                context.drawCenteredTextWithShadow(this.textRenderer,
                    Text.literal("§7" + (page + 1) + "/" + totalPages), left + 236, top + h - 19, AbyssUi.TEXT_SOFT);
            }

            super.render(context, mouseX, mouseY, delta);

            AbyssUi.drawNavBar(context, this.textRenderer, left, top + 33, w, "shots", mouseX, mouseY);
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
