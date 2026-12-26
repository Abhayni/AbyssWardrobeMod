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
 * Abyss Essentials — Local Screenshot Gallery (keybind: [I]).
 * Lists screenshots in `<gameDir>/screenshots/` with quick Open Folder & Delete actions.
 */
public class AbyssScreenshotsScreen extends Screen {
    private final Screen parent;
    private final List<Path> files = new ArrayList<>();
    private boolean backgroundRenderedThisFrame = false;

    public AbyssScreenshotsScreen(Screen parent) {
        super(Text.literal("Abyss Screenshots"));
        this.parent = parent;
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
        loadScreenshots();
        int panelW = Math.min(430, this.width - 36);
        int panelH = Math.min(265, this.height - 36);
        int left = (this.width - panelW) / 2;
        int top = (this.height - panelH) / 2;

        int y = top + 40;
        for (int i = 0; i < Math.min(files.size(), 7); i++) {
            final Path f = files.get(i);
            addDrawableChild(ButtonWidget.builder(Text.literal("Open"), b -> Util.getOperatingSystem().open(f.toFile()))
                .dimensions(left + panelW - 110, y + i * 24, 46, 18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("§cDel"), b -> {
                try { Files.deleteIfExists(f); } catch (Throwable ignored) {}
                init();
            }).dimensions(left + panelW - 58, y + i * 24, 40, 18).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Open Folder"), b -> {
            Path dir = screenshotsDir();
            if (dir != null) {
                try { Files.createDirectories(dir); } catch (Throwable ignored) {}
                Util.getOperatingSystem().open(dir.toFile());
            }
        }).dimensions(left + 14, top + panelH - 28, 92, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Refresh"), b -> init())
            .dimensions(left + 112, top + panelH - 28, 68, 20).build());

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

            context.drawTextWithShadow(this.textRenderer, Text.literal("§6✦ Abyss Screenshots (" + files.size() + ") §7— [I]"), left + 14, top + 13, 0xFFFFFFFF);
            int y = top + 40;
            if (files.isEmpty()) {
                context.drawTextWithShadow(this.textRenderer, Text.literal("§7No screenshots yet. Press [F2] in-game!"), left + 18, y + 12, 0xFF94A3B8);
            } else {
                for (int i = 0; i < Math.min(files.size(), 7); i++) {
                    Path f = files.get(i);
                    long kb = Math.max(1L, f.toFile().length() / 1024L);
                    String name = f.getFileName().toString();
                    if (name.length() > 30) name = name.substring(0, 27) + "...";
                    context.fill(left + 12, y + i * 24 - 2, left + panelW - 12, y + i * 24 + 19, 0x66000000);
                    context.drawTextWithShadow(this.textRenderer, Text.literal("§f" + name + " §8(" + kb + " KB)"), left + 18, y + i * 24 + 4, 0xFFFFFFFF);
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
