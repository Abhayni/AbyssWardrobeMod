package com.abysslauncher.wardrobe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * Unified Obsidian + Magma + Electric Cyan UI design system for Abyss Essentials & Wardrobe.
 * Version-independent pure DrawContext primitives (zero vanilla grey button textures!).
 */
public final class AbyssUi {
    // Palette
    public static final int BACKDROP        = 0xB8090406;
    public static final int PANEL_BG        = 0xF511090C;
    public static final int PANEL_INNER     = 0xFF0B0608;
    public static final int HEADER_BG       = 0xFF170B0F;
    public static final int CARD_BG         = 0xFF1A0E12;
    public static final int CARD_HOVER      = 0xFF251419;
    public static final int CARD_ACTIVE     = 0xFF2B1713;
    public static final int BORDER_SUBTLE   = 0xFF331B20;
    public static final int BORDER_GLOW     = 0xFFFF6B2B;
    public static final int ACCENT_ORANGE   = 0xFFFF6B2B;
    public static final int ACCENT_HOT      = 0xFFFB923C;
    public static final int ACCENT_GOLD     = 0xFFFBBF24;
    public static final int ACCENT_CYAN     = 0xFF22D3EE;
    public static final int ACCENT_GREEN    = 0xFF34D399;
    public static final int ACCENT_RED      = 0xFFF43F5E;
    public static final int ACCENT_PURPLE   = 0xFFA855F7;
    public static final int TEXT_WHITE      = 0xFFF8FAFC;
    public static final int TEXT_SOFT       = 0xFFCBD5E1;
    public static final int TEXT_MUTED      = 0xFF8B7E84;

    public enum BtnStyle { PRIMARY, SECONDARY, ACTIVE, DANGER, SUCCESS, GHOST, CYAN }

    private AbyssUi() {}

    public static boolean hit(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public static void drawBorder(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    /** Draws a sleek Obsidian + Magma main window panel with shadow, gradient accent bar & header. */
    public static void drawWindow(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
                                  String title, String subtitle, String keyHint) {
        // Outer soft drop shadow
        ctx.fill(x - 4, y - 3, x + w + 4, y + h + 5, 0x66000000);
        ctx.fill(x - 2, y - 1, x + w + 2, y + h + 3, 0x88000000);

        // Main surface
        ctx.fill(x, y, x + w, y + h, PANEL_BG);

        // Header strip
        ctx.fill(x, y, x + w, y + 32, HEADER_BG);
        ctx.fill(x, y + 32, x + w, y + 33, BORDER_SUBTLE);

        // Top fiery magma gradient line
        ctx.fillGradient(x, y, x + w / 2, y + 2, ACCENT_RED, ACCENT_ORANGE);
        ctx.fillGradient(x + w / 2, y, x + w, y + 2, ACCENT_ORANGE, ACCENT_GOLD);

        // Subtle outer border + corner highlights
        drawBorder(ctx, x, y, w, h, 0xFF3E1E1A);
        ctx.fill(x, y, x + 14, y + 1, ACCENT_GOLD);
        ctx.fill(x + w - 14, y, x + w, y + 1, ACCENT_GOLD);
        ctx.fill(x, y + h - 1, x + 14, y + h, ACCENT_ORANGE);
        ctx.fill(x + w - 14, y + h - 1, x + w, y + h, ACCENT_ORANGE);

        // Brand emblem square
        ctx.fill(x + 10, y + 8, x + 26, y + 24, 0xFF2B120E);
        drawBorder(ctx, x + 10, y + 8, 16, 16, ACCENT_ORANGE);
        ctx.drawCenteredTextWithShadow(font, Text.literal("§6✦"), x + 18, y + 12, ACCENT_GOLD);

        // Title & Subtitle
        ctx.drawTextWithShadow(font, Text.literal(title), x + 32, y + 8, TEXT_WHITE);
        if (subtitle != null && !subtitle.isEmpty()) {
            ctx.drawTextWithShadow(font, Text.literal(subtitle), x + 32, y + 19, TEXT_MUTED);
        }

        // Keybind pill on top-right
        if (keyHint != null && !keyHint.isEmpty()) {
            int kw = font.getWidth(keyHint) + 10;
            int kx = x + w - kw - 10;
            ctx.fill(kx, y + 9, kx + kw, y + 23, 0xFF261215);
            drawBorder(ctx, kx, y + 9, kw, 14, ACCENT_ORANGE);
            ctx.drawCenteredTextWithShadow(font, Text.literal("§6" + keyHint), kx + kw / 2, y + 12, ACCENT_GOLD);
        }
    }

    /** Draws an elevated card box with optional hover highlight & left accent stripe. */
    public static void drawCard(DrawContext ctx, int x, int y, int w, int h, boolean hovered, int accentBar) {
        ctx.fill(x, y, x + w, y + h, hovered ? CARD_HOVER : CARD_BG);
        drawBorder(ctx, x, y, w, h, hovered ? accentBar : BORDER_SUBTLE);
        if (accentBar != 0) {
            ctx.fill(x, y + 1, x + 3, y + h - 1, accentBar);
        }
    }

    /** Draws a custom sleek button over a ButtonWidget's exact bounds (hides vanilla grey box!). */
    public static void drawButton(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
                                  String label, BtnStyle style, boolean hovered) {
        int bg;
        int border;
        int fg = TEXT_WHITE;
        int stripe = 0;
        switch (style) {
            case PRIMARY -> {
                bg = hovered ? 0xFFFF7B3A : 0xFFE85A1F;
                border = hovered ? ACCENT_GOLD : 0xFFFF9A5A;
                fg = 0xFFFFFFFF;
                stripe = ACCENT_GOLD;
            }
            case ACTIVE -> {
                bg = hovered ? 0xFF3A1A14 : 0xFF2E1410;
                border = ACCENT_ORANGE;
                fg = ACCENT_GOLD;
                stripe = ACCENT_ORANGE;
            }
            case CYAN -> {
                bg = hovered ? 0xFF0E3A4A : 0xFF0A2A38;
                border = ACCENT_CYAN;
                fg = ACCENT_CYAN;
                stripe = ACCENT_CYAN;
            }
            case SUCCESS -> {
                bg = hovered ? 0xFF0F3A2A : 0xFF0B2B20;
                border = ACCENT_GREEN;
                fg = ACCENT_GREEN;
            }
            case DANGER -> {
                bg = hovered ? 0xFF4A1222 : 0xFF330C18;
                border = ACCENT_RED;
                fg = 0xFFFDA4AF;
            }
            case GHOST -> {
                bg = hovered ? 0xFF241418 : 0xFF140B0E;
                border = hovered ? BORDER_GLOW : 0xFF2A161B;
                fg = hovered ? TEXT_WHITE : TEXT_SOFT;
            }
            default -> {
                bg = hovered ? 0xFF2A181D : 0xFF1D1014;
                border = hovered ? ACCENT_ORANGE : 0xFF3D2228;
                fg = hovered ? TEXT_WHITE : TEXT_SOFT;
            }
        }
        ctx.fill(x, y, x + w, y + h, bg);
        if (style == BtnStyle.PRIMARY) {
            ctx.fill(x + 1, y + 1, x + w - 1, y + 2, 0x66FFFFFF);
        }
        if (stripe != 0) {
            ctx.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, stripe);
        }
        drawBorder(ctx, x, y, w, h, border);
        int textY = y + (h - 8) / 2;
        ctx.drawCenteredTextWithShadow(font, Text.literal(label), x + w / 2, textY, fg);
    }

    /** Draws a modern toggle row with sliding ON/OFF pill switch! */
    public static void drawToggleRow(DrawContext ctx, TextRenderer font, int x, int y, int w, int h,
                                     String title, boolean enabled, boolean hovered) {
        drawCard(ctx, x, y, w, h, hovered, enabled ? ACCENT_GREEN : 0xFF475569);
        ctx.drawTextWithShadow(font, Text.literal(title), x + 10, y + (h - 8) / 2, TEXT_WHITE);

        // Sliding pill switch on right
        int pw = 32;
        int ph = 12;
        int px = x + w - pw - 8;
        int py = y + (h - ph) / 2;
        ctx.fill(px, py, px + pw, py + ph, enabled ? 0xFF064E3B : 0xFF1E293B);
        drawBorder(ctx, px, py, pw, ph, enabled ? ACCENT_GREEN : 0xFF475569);
        int kx = enabled ? px + pw - 11 : px + 2;
        ctx.fill(kx, py + 2, kx + 9, py + ph - 2, enabled ? ACCENT_GREEN : 0xFF94A3B8);
    }

    /** Draws a crisp colored badge pill. */
    public static int drawBadge(DrawContext ctx, TextRenderer font, String text, int x, int y,
                                int bg, int border, int fg) {
        int bw = font.getWidth(text) + 8;
        ctx.fill(x, y, x + bw, y + 12, bg);
        drawBorder(ctx, x, y, bw, 12, border);
        ctx.drawTextWithShadow(font, Text.literal(text), x + 4, y + 2, fg);
        return bw;
    }

    /** Draws a stylized voxel avatar initial square with live status dot. */
    public static void drawAvatar(DrawContext ctx, TextRenderer font, int x, int y, int size,
                                  String username, boolean online, boolean inGame) {
        int hash = username != null ? Math.abs(username.hashCode()) : 0;
        int[] palette = { 0xFF7C2D12, 0xFF581C87, 0xFF0C4A6E, 0xFF881337, 0xFF065F46, 0xFF3730A3 };
        int bg = palette[hash % palette.length];
        ctx.fill(x, y, x + size, y + size, bg);
        drawBorder(ctx, x, y, size, size, inGame ? ACCENT_ORANGE : (online ? ACCENT_GREEN : 0xFF475569));
        String ch = (username != null && !username.isEmpty()) ? username.substring(0, 1).toUpperCase() : "?";
        ctx.drawCenteredTextWithShadow(font, Text.literal(ch), x + size / 2, y + (size - 8) / 2, TEXT_WHITE);
        // Status dot
        int dot = inGame ? ACCENT_ORANGE : (online ? ACCENT_GREEN : 0xFF64748B);
        ctx.fill(x + size - 5, y + size - 5, x + size + 1, y + size + 1, 0xFF0A0506);
        ctx.fill(x + size - 4, y + size - 4, x + size, y + size, dot);
    }

    /** Draws a sleek unified footer nav hint bar. */
    public static void drawFooterStrip(DrawContext ctx, TextRenderer font, int x, int y, int w, int h, String note) {
        ctx.fill(x, y + h - 32, x + w, y + h, HEADER_BG);
        ctx.fill(x, y + h - 32, x + w, y + h - 31, BORDER_SUBTLE);
        if (note != null && !note.isEmpty()) {
            ctx.drawTextWithShadow(font, Text.literal(note), x + 12, y + h - 20, TEXT_MUTED);
        }
    }

    /** Unified nav destinations for all Abyss Essentials screens. */
    public static final String[] NAV_IDS = { "wardrobe", "friends", "party", "emotes", "alerts", "shots" };
    public static final String[] NAV_LABELS = { "Wardrobe", "Friends", "Party", "Emotes", "Alerts", "Shots" };

    public static Screen createScreenFor(String navId, Screen parent) {
        return switch (navId) {
            case "wardrobe" -> new AbyssWardrobeScreen(parent);
            case "friends" -> new AbyssFriendsScreen(parent);
            case "party" -> new AbyssPartyScreen(parent);
            case "emotes" -> new AbyssEmoteWheelScreen(parent);
            case "alerts" -> new AbyssNotificationsScreen(parent);
            case "shots" -> new AbyssScreenshotsScreen(parent);
            default -> new AbyssWardrobeScreen(parent);
        };
    }

    public static void switchTo(MinecraftClient mc, String navId, Screen currentParent) {
        if (mc == null) return;
        mc.setScreen(createScreenFor(navId, currentParent));
    }

    /** Draws the unified nav strip right below the window header. */
    public static void drawNavBar(DrawContext ctx, TextRenderer font, int x, int y, int w, String activeId, int mx, int my) {
        ctx.fill(x, y, x + w, y + 22, 0xFF12080B);
        ctx.fill(x, y + 21, x + w, y + 22, BORDER_SUBTLE);
        int count = NAV_IDS.length;
        int gap = 4;
        int tabW = (w - 16 - gap * (count - 1)) / count;
        for (int i = 0; i < count; i++) {
            int tx = x + 8 + i * (tabW + gap);
            boolean active = NAV_IDS[i].equals(activeId);
            boolean hov = hit(mx, my, tx, y + 3, tabW, 16);
            drawButton(ctx, font, tx, y + 3, tabW, 16, NAV_LABELS[i], active ? BtnStyle.ACTIVE : BtnStyle.GHOST, hov);
        }
    }
}
