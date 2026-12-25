package com.abysslauncher.wardrobe;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;

/**
 * Radial / grid Magma-themed Emote Wheel (keybind: [B]).
 * Triggers immediate client-side emote feedback + celebratory particle bursts.
 */
public class AbyssEmoteWheelScreen extends Screen {
    private static final String[][] EMOTES = {
        { "wave", "Wave", "👋" },
        { "dance", "Dance", "💃" },
        { "victory", "Victory", "🏆" },
        { "sit", "Sit", "🪑" },
        { "bow", "Bow", "🙇" },
        { "laugh", "Laugh", "😂" },
        { "celebrate", "Celebrate", "🎉" },
        { "backflip", "Backflip", "🔥" },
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

    public AbyssEmoteWheelScreen(Screen parent) {
        super(Text.literal("Abyss Emote Wheel"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.clearChildren();
        int cx = this.width / 2;
        int cy = this.height / 2;
        int radius = Math.min(92, Math.min(this.width, this.height) / 3);

        for (int i = 0; i < EMOTES.length; i++) {
            final String id = EMOTES[i][0];
            final String label = EMOTES[i][1];
            double ang = (i * Math.PI * 2.0) / EMOTES.length - Math.PI / 2.0;
            int bx = cx + (int) Math.round(Math.cos(ang) * radius) - 44;
            int by = cy + (int) Math.round(Math.sin(ang) * (radius * 0.78)) - 11;
            addDrawableChild(ButtonWidget.builder(Text.literal("§6" + label), b -> {
                triggerEmote(id, label);
                this.close();
            }).dimensions(bx, by, 88, 22).build());
        }

        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> this.close())
            .dimensions(cx - 34, cy - 10, 68, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0x990A0506);
        int cx = this.width / 2;
        int top = Math.max(18, this.height / 2 - 118);
        context.drawCenteredTextWithShadow(this.textRenderer, Text.literal("§6✦ Abyss Emote Wheel §7— [B]"), cx, top, 0xFFFFFFFF);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(this.parent);
    }
}
