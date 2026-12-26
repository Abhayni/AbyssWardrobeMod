package com.abysslauncher.wardrobe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/**
 * Redesigned Obsidian + Magma Radial Emote Wheel (keybind: [B]).
 * Concentric glowing ring guides, 8 custom hover-highlighted emote cards & center Close pill.
 */
public class AbyssEmoteWheelScreen extends Screen {
    private record BtnDraw(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style) {}

    private static final String[][] EMOTES = {
        { "wave",      "§b✦ Wave" },
        { "dance",     "§d♪ Dance" },
        { "victory",   "§6★ Victory" },
        { "sit",       "§a◆ Sit" },
        { "bow",       "§7▼ Bow" },
        { "laugh",     "§e☺ Laugh" },
        { "celebrate", "§6✧ Celebrate" },
        { "backflip",  "§c⚡ Backflip" },
    };

    private static volatile String activeEmote = "";
    private static volatile long activeUntilMs = 0L;

    public static String getActiveEmote() {
        if (System.currentTimeMillis() > activeUntilMs) return "";
        return activeEmote;
    }

    public static void triggerEmote(String id, String label) {
        activeEmote = id;
        activeUntilMs = System.currentTimeMillis() + 3500L;
        net.minecraft.client.MinecraftClient mc = net.minecraft.client.MinecraftClient.getInstance();
        if (mc != null && mc.player != null) {
            mc.player.sendMessage(Text.literal("§6[Abyss Emote] §e" + label + " §7(client preview)"), true);
            if (mc.world != null) {
                double px = mc.player.getX(), py = mc.player.getY() + 1.1, pz = mc.player.getZ();
                var particle = "backflip".equals(id) ? ParticleTypes.FLAME
                    : ("celebrate".equals(id) || "victory".equals(id)) ? ParticleTypes.TOTEM_OF_UNDYING
                    : ParticleTypes.END_ROD;
                for (int i = 0; i < 12; i++) {
                    double a = (i * Math.PI * 2.0) / 12.0;
                    spawnSafe(mc, particle, px + Math.cos(a) * 0.65, py, pz + Math.sin(a) * 0.65,
                        Math.cos(a) * 0.08, 0.12, Math.sin(a) * 0.08);
                }
            }
        }
    }

    private static java.lang.reflect.Method mSpawn = null;
    private static boolean spawnLookupDone = false;

    private static void spawnSafe(net.minecraft.client.MinecraftClient mc, net.minecraft.particle.ParticleEffect effect,
                                  double x, double y, double z, double vx, double vy, double vz) {
        if (mc.world == null) return;
        if (!spawnLookupDone) {
            spawnLookupDone = true;
            for (String n : new String[]{"addParticleClient", "addParticle"}) {
                try {
                    mSpawn = mc.world.getClass().getMethod(
                        n, net.minecraft.particle.ParticleEffect.class,
                        double.class, double.class, double.class, double.class, double.class, double.class
                    );
                    break;
                } catch (Throwable ignored) {}
            }
        }
        if (mSpawn != null) {
            try { mSpawn.invoke(mc.world, effect, x, y, z, vx, vy, vz); } catch (Throwable ignored) {}
        }
    }

    private final Screen parent;
    private final List<BtnDraw> buttons = new ArrayList<>();
    private boolean backgroundRenderedThisFrame = false;

    public AbyssEmoteWheelScreen(Screen parent) {
        super(Text.literal("Abyss Emote Wheel"));
        this.parent = parent;
    }

    private void addBtn(int x, int y, int w, int h, String label, AbyssUi.BtnStyle style, ButtonWidget.PressAction action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(""), action).dimensions(x, y, w, h).build());
        buttons.add(new BtnDraw(x, y, w, h, label, style));
    }

    @Override
    protected void init() {
        this.clearChildren();
        buttons.clear();

        int cx = this.width / 2;
        int cy = this.height / 2 + 6;
        int radius = Math.min(104, Math.min(this.width, this.height) / 3);

        for (int i = 0; i < EMOTES.length; i++) {
            final String id = EMOTES[i][0];
            final String label = EMOTES[i][1];
            double ang = (i * Math.PI * 2.0) / EMOTES.length - Math.PI / 2.0;
            int bx = cx + (int) Math.round(Math.cos(ang) * radius) - 48;
            int by = cy + (int) Math.round(Math.sin(ang) * (radius * 0.78)) - 13;
            boolean active = id.equals(getActiveEmote());
            addBtn(bx, by, 96, 26, label, active ? AbyssUi.BtnStyle.ACTIVE : AbyssUi.BtnStyle.SECONDARY, b -> {
                triggerEmote(id, label.replaceAll("§.", ""));
                this.close();
            });
        }

        addBtn(cx - 38, cy - 12, 76, 24, "Close", AbyssUi.BtnStyle.PRIMARY, b -> this.close());

        // Quick jump pill to Wardrobe
        addBtn(cx - 52, Math.min(this.height - 28, cy + radius + 12), 104, 19, "← Open Hub", AbyssUi.BtnStyle.GHOST,
            b -> AbyssUi.switchTo(this.client, "wardrobe", this.parent));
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
            int cx = this.width / 2;
            int cy = this.height / 2 + 6;
            int radius = Math.min(104, Math.min(this.width, this.height) / 3);

            // Outer translucent obsidian disc frame
            int fw = radius * 2 + 126;
            int fh = (int) (radius * 1.56) + 74;
            int fx = cx - fw / 2;
            int fy = cy - fh / 2;
            context.fill(fx, fy, fx + fw, fy + fh, 0xCC0C0608);
            AbyssUi.drawBorder(context, fx, fy, fw, fh, 0x66FF6B2B);
            context.fillGradient(fx, fy, fx + fw, fy + 2, AbyssUi.ACCENT_RED, AbyssUi.ACCENT_GOLD);

            // Dotted radial ring nodes connecting the wheel
            for (int i = 0; i < 32; i++) {
                double a = (i * Math.PI * 2.0) / 32.0;
                int rx = cx + (int) Math.round(Math.cos(a) * radius);
                int ry = cy + (int) Math.round(Math.sin(a) * (radius * 0.78));
                context.fill(rx - 1, ry - 1, rx + 1, ry + 1, (i % 4 == 0) ? AbyssUi.ACCENT_GOLD : 0x66FF6B2B);
            }

            // Header badge
            String title = "§6✦ ABYSS EMOTE WHEEL §7— [B]";
            context.drawCenteredTextWithShadow(this.textRenderer, Text.literal(title), cx, Math.max(12, fy - 14), AbyssUi.TEXT_WHITE);

            super.render(context, mouseX, mouseY, delta);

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
