package com.abysslauncher.wardrobe;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/**
 * Pure version-independent 3D voxel & articulated wing geometry builder
 * for Abyss Launcher in-game animated cosmetics (MC 1.20.4 - 1.21.11).
 *
 * Uses a minimal QuadSink callback so 1.20.x, 1.21.x, and 1.21.9+ render layers
 * can emit identical crisp pixel-art 3D geometry without API divergence.
 */
public final class AbyssCosmeticGeometry {
    @FunctionalInterface
    public interface QuadSink {
        void quad(MatrixStack matrices, float x0, float y0, float z0, float u0, float v0,
                  float x1, float y1, float z1, float u1, float v1,
                  float x2, float y2, float z2, float u2, float v2,
                  float x3, float y3, float z3, float u3, float v3,
                  float nx, float ny, float nz, int argb);
    }

    public static final int FULL_BRIGHT = 0x00F000F0;

    private AbyssCosmeticGeometry() {}

    public static Identifier resolveWingTexture(String id) {
        if (id == null || id.isEmpty()) return null;
        return switch (id) {
            case "wings_magma_inferno" -> Identifier.tryParse("abysswardrobe:cosmetics/wings_magma_inferno.png");
            case "wings_dragon_abyss" -> Identifier.tryParse("abysswardrobe:cosmetics/wings_dragon_abyss.png");
            case "wings_angel_seraph" -> Identifier.tryParse("abysswardrobe:cosmetics/wings_angel_seraph.png");
            case "wings_demon_void" -> Identifier.tryParse("abysswardrobe:cosmetics/wings_demon_void.png");
            case "wings_cyber_valkyrie" -> Identifier.tryParse("abysswardrobe:cosmetics/wings_cyber_valkyrie.png");
            default -> Identifier.tryParse("abysswardrobe:cosmetics/wings_magma_inferno.png");
        };
    }

    public static Identifier resolvePetTexture(String id) {
        if (id == null || id.isEmpty()) return null;
        return switch (id) {
            case "pet_shoulder_dragon" -> Identifier.tryParse("abysswardrobe:cosmetics/pet_dragon.png");
            case "pet_shadow_wolf" -> Identifier.tryParse("abysswardrobe:cosmetics/pet_wolf.png");
            case "pet_floating_wisp" -> Identifier.tryParse("abysswardrobe:cosmetics/pet_wisp.png");
            default -> Identifier.tryParse("abysswardrobe:cosmetics/pet_phoenix.png");
        };
    }

    public static Identifier texHalo() { return Identifier.tryParse("abysswardrobe:cosmetics/solid_magma.png"); }
    public static Identifier texObsidian() { return Identifier.tryParse("abysswardrobe:cosmetics/solid_obsidian.png"); }
    public static Identifier texGold() { return Identifier.tryParse("abysswardrobe:cosmetics/solid_gold.png"); }
    public static Identifier texKatana() { return Identifier.tryParse("abysswardrobe:cosmetics/katana.png"); }

    /** Renders left & right articulated flapping dragon/angel wings in body-local space. */
    public static void drawFlappingWings(MatrixStack matrices, QuadSink sink, float ageTicks, boolean gliding, boolean sneaking) {
        float speed = gliding ? 0.42f : 0.11f;
        float amp = gliding ? 28.0f : 14.0f;
        float flapDeg = (float) Math.sin(ageTicks * speed) * amp;
        float breatheY = (float) Math.sin(ageTicks * 0.08f) * 0.02f;

        matrices.push();
        if (sneaking) {
            matrices.translate(0.0f, 0.2f, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(28.0f));
        }
        matrices.translate(0.0f, 0.18f + breatheY, 0.17f);

        float wingW = 1.05f;
        float wingH = 0.92f;
        float yTop = -0.52f;
        float yBot = yTop + wingH;

        // Left wing (player's right side looking from behind -> -X)
        matrices.push();
        matrices.translate(-0.08f, 0.0f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(26.0f + flapDeg));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-6.0f + flapDeg * 0.22f));
        emitDoubleSidedPlane(matrices, sink, -wingW, yTop, 0.0f, 0.0f, yBot, 0.0f, 0.0f, 0.0f, 1.0f, 1.0f, 0xFFFFFFFF);
        matrices.pop();

        // Right wing (+X, mirrored U)
        matrices.push();
        matrices.translate(0.08f, 0.0f, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-26.0f - flapDeg));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(6.0f - flapDeg * 0.22f));
        emitDoubleSidedPlane(matrices, sink, 0.0f, yTop, 0.0f, wingW, yBot, 0.0f, 1.0f, 0.0f, 0.0f, 1.0f, 0xFFFFFFFF);
        matrices.pop();

        matrices.pop();
    }

    /** Renders multi-ring floating Magma Halo with counter-rotating inner ring + 8 orbiting rune shards (head-local space). */
    public static void drawMagmaHalo(MatrixStack matrices, QuadSink sink, float ageTicks) {
        float bob = (float) Math.sin(ageTicks * 0.12f) * 0.045f;
        matrices.push();
        matrices.translate(0.0f, -0.76f + bob, 0.0f);

        // Outer 12-segment molten ring
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ageTicks * 1.9f));
        int segs = 12;
        float rOuter = 0.36f;
        float thick = 0.08f;
        float halfH = 0.032f;
        for (int i = 0; i < segs; i++) {
            double mid = (i * Math.PI * 2.0) / segs;
            float cx = (float) Math.cos(mid) * rOuter;
            float cz = (float) Math.sin(mid) * rOuter;
            float segLen = (float) (2.0 * rOuter * Math.sin(Math.PI / segs)) * 0.96f;
            matrices.push();
            matrices.translate(cx, 0.0f, cz);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (-Math.toDegrees(mid)) + 90.0f));
            drawBox(matrices, sink, -segLen * 0.5f, -halfH, -thick * 0.5f, segLen, halfH * 2.0f, thick, 0xFFFFFFFF);
            matrices.pop();
        }
        matrices.pop();

        // Inner counter-rotating thin rune ring
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-ageTicks * 2.8f));
        for (int i = 0; i < 8; i++) {
            double mid = (i * Math.PI * 2.0) / 8.0;
            float cx = (float) Math.cos(mid) * 0.24f;
            float cz = (float) Math.sin(mid) * 0.24f;
            matrices.push();
            matrices.translate(cx, 0.02f, cz);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) (-Math.toDegrees(mid)) + 90.0f));
            drawBox(matrices, sink, -0.07f, -0.018f, -0.018f, 0.14f, 0.036f, 0.036f, 0xFFFFFFFF);
            matrices.pop();
        }
        matrices.pop();

        // 8 orbiting floating diamond rune shards
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ageTicks * 1.25f));
        for (int i = 0; i < 8; i++) {
            double ang = (i * Math.PI * 2.0) / 8.0;
            float rx = (float) Math.cos(ang) * 0.44f;
            float rz = (float) Math.sin(ang) * 0.44f;
            float ry = (i % 2 == 0 ? 0.05f : -0.04f) + (float) Math.sin(ageTicks * 0.18f + i) * 0.025f;
            matrices.push();
            matrices.translate(rx, ry, rz);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45.0f));
            drawBox(matrices, sink, -0.025f, -0.045f, -0.025f, 0.05f, 0.09f, 0.05f, 0xFFFFFFFF);
            matrices.pop();
        }
        matrices.pop();

        matrices.pop();
    }

    /** Renders floating rotating Cyber Sovereign Crown above head. */
    public static void drawCyberCrown(MatrixStack matrices, QuadSink sink, float ageTicks) {
        float bob = (float) Math.sin(ageTicks * 0.1f) * 0.035f;
        matrices.push();
        matrices.translate(0.0f, -0.66f + bob, 0.0f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ageTicks * 1.4f));

        float r = 0.25f;
        for (int i = 0; i < 6; i++) {
            double ang = (i * Math.PI * 2.0) / 6.0;
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.toDegrees(ang)));
            drawBox(matrices, sink, -0.14f, -0.05f, r - 0.03f, 0.28f, 0.09f, 0.06f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.045f, -0.17f, r - 0.035f, 0.09f, 0.12f, 0.06f, 0xFFFFFFFF);
            matrices.pop();
        }
        matrices.pop();
    }

    /** Renders 5-segment curved ribbed obsidian Shadow Horns anchored to player head (head-local space). */
    public static void drawShadowHorns(MatrixStack matrices, QuadSink sink) {
        float[][] segs = {
            { 0.12f, 0.13f, 26.0f, -10.0f },
            { 0.105f, 0.125f, -10.0f, -8.0f },
            { 0.088f, 0.115f, -16.0f, -6.0f },
            { 0.072f, 0.105f, -20.0f, -4.0f },
            { 0.052f, 0.10f, -24.0f, 0.0f }
        };
        for (int side : new int[]{-1, 1}) {
            matrices.push();
            matrices.translate(side * 0.24f, -0.43f, -0.02f);
            for (float[] s : segs) {
                float w = s[0], h = s[1], rz = s[2], rx = s[3];
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * rz));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rx));
                drawBox(matrices, sink, -w * 0.5f, -h, -w * 0.5f, w, h, w, 0xFFFFFFFF);
                matrices.translate(0.0f, -h * 0.88f, 0.0f);
            }
            matrices.pop();
        }
    }

    /** Renders detailed Ember Phoenix / companion pet hovering beside player shoulder (body-local space). */
    public static void drawShoulderPet(MatrixStack matrices, QuadSink sink, String petId, float ageTicks) {
        float bob = (float) Math.sin(ageTicks * 0.16f) * 0.08f;
        float sway = (float) Math.cos(ageTicks * 0.09f) * 0.05f;
        boolean isWisp = "pet_floating_wisp".equals(petId) || "pet_mini_spirit".equals(petId);

        matrices.push();
        matrices.translate(0.64f + sway, -0.35f + bob, 0.02f);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float) Math.sin(ageTicks * 0.06f) * 14.0f));

        if (isWisp) {
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(ageTicks * 3.5f));
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(ageTicks * 2.0f));
            drawBox(matrices, sink, -0.11f, -0.11f, -0.11f, 0.22f, 0.22f, 0.22f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.2f, -0.02f, -0.2f, 0.4f, 0.04f, 0.04f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.2f, -0.02f, 0.16f, 0.4f, 0.04f, 0.04f, 0xFFFFFFFF);
        } else {
            float flap = (float) Math.sin(ageTicks * 0.48f) * 34.0f;
            // Torso + chest plume
            drawBox(matrices, sink, -0.095f, -0.085f, -0.125f, 0.19f, 0.17f, 0.25f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.07f, -0.05f, -0.155f, 0.14f, 0.11f, 0.05f, 0xFFFFFFFF);
            // Head + 3-layer feathered flame crest
            drawBox(matrices, sink, -0.08f, -0.22f, -0.185f, 0.16f, 0.15f, 0.155f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.022f, -0.32f, -0.15f, 0.044f, 0.11f, 0.07f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.02f, -0.29f, -0.09f, 0.04f, 0.09f, 0.06f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.018f, -0.26f, -0.04f, 0.036f, 0.07f, 0.05f, 0xFFFFFFFF);
            // Beak
            drawBox(matrices, sink, -0.03f, -0.145f, -0.26f, 0.06f, 0.05f, 0.08f, 0xFFFFFFFF);
            // Multi-segment Flapping Left Wing
            matrices.push();
            matrices.translate(-0.095f, -0.045f, -0.02f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(flap + 16.0f));
            drawBox(matrices, sink, -0.16f, -0.028f, -0.09f, 0.16f, 0.042f, 0.18f, 0xFFFFFFFF);
            drawBox(matrices, sink, -0.30f, -0.038f, -0.07f, 0.15f, 0.035f, 0.15f, 0xFFFFFFFF);
            matrices.pop();
            // Multi-segment Flapping Right Wing
            matrices.push();
            matrices.translate(0.095f, -0.045f, -0.02f);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-flap - 16.0f));
            drawBox(matrices, sink, 0.0f, -0.028f, -0.09f, 0.16f, 0.042f, 0.18f, 0xFFFFFFFF);
            drawBox(matrices, sink, 0.15f, -0.038f, -0.07f, 0.15f, 0.035f, 0.15f, 0xFFFFFFFF);
            matrices.pop();
            // Flowing 3-plume curved flame tail
            for (float tx : new float[]{-0.055f, 0.0f, 0.055f}) {
                matrices.push();
                matrices.translate(tx, 0.02f, 0.125f);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-24.0f + (float) Math.sin(ageTicks * 0.22f + tx * 8.0f) * 12.0f));
                drawBox(matrices, sink, -0.024f, -0.028f, 0.0f, 0.048f, 0.052f, 0.26f, 0xFFFFFFFF);
                matrices.pop();
            }
        }
        matrices.pop();
    }

    /** Renders crossed glowing twin katanas strapped across player back (body-local space). */
    public static void drawTwinKatanas(MatrixStack matrices, QuadSink sink, boolean sneaking) {
        matrices.push();
        if (sneaking) {
            matrices.translate(0.0f, 0.2f, 0.0f);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(28.0f));
        }
        matrices.translate(0.0f, 0.28f, 0.19f);
        for (int side : new int[]{-1, 1}) {
            matrices.push();
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 42.0f));
            // Blade
            drawBox(matrices, sink, -0.028f, -0.62f, -0.02f, 0.056f, 0.94f, 0.036f, 0xFFFFFFFF);
            // Crossguard
            drawBox(matrices, sink, -0.085f, -0.34f, -0.038f, 0.17f, 0.045f, 0.072f, 0xFFFFFFFF);
            // Hilt
            drawBox(matrices, sink, -0.024f, -0.58f, -0.022f, 0.048f, 0.24f, 0.044f, 0xFFFFFFFF);
            matrices.pop();
        }
        matrices.pop();
    }

    private static void emitDoubleSidedPlane(MatrixStack matrices, QuadSink sink,
                                             float x0, float y0, float z0,
                                             float x1, float y1, float z1,
                                             float u0, float v0, float u1, float v1,
                                             int argb) {
        // Front face (+Z)
        sink.quad(matrices,
            x0, y0, z0, u0, v0,
            x0, y1, z0, u0, v1,
            x1, y1, z1, u1, v1,
            x1, y0, z1, u1, v0,
            0.0f, 0.0f, 1.0f, argb);
        // Back face (-Z)
        sink.quad(matrices,
            x1, y0, z1, u1, v0,
            x1, y1, z1, u1, v1,
            x0, y1, z0, u0, v1,
            x0, y0, z0, u0, v0,
            0.0f, 0.0f, -1.0f, argb);
    }

    public static void drawBox(MatrixStack matrices, QuadSink sink,
                               float x, float y, float z,
                               float w, float h, float d,
                               int argb) {
        float x2 = x + w, y2 = y + h, z2 = z + d;
        // North (-Z)
        sink.quad(matrices, x2, y, z, 0, 0, x2, y2, z, 0, 1, x, y2, z, 1, 1, x, y, z, 1, 0, 0, 0, -1, argb);
        // South (+Z)
        sink.quad(matrices, x, y, z2, 0, 0, x, y2, z2, 0, 1, x2, y2, z2, 1, 1, x2, y, z2, 1, 0, 0, 0, 1, argb);
        // East (+X)
        sink.quad(matrices, x2, y, z2, 0, 0, x2, y2, z2, 0, 1, x2, y2, z, 1, 1, x2, y, z, 1, 0, 1, 0, 0, argb);
        // West (-X)
        sink.quad(matrices, x, y, z, 0, 0, x, y2, z, 0, 1, x, y2, z2, 1, 1, x, y, z2, 1, 0, -1, 0, 0, argb);
        // Top (-Y in entity model space)
        sink.quad(matrices, x, y, z, 0, 0, x, y, z2, 0, 1, x2, y, z2, 1, 1, x2, y, z, 1, 0, 0, -1, 0, argb);
        // Bottom (+Y in entity model space)
        sink.quad(matrices, x, y2, z2, 0, 0, x, y2, z, 0, 1, x2, y2, z, 1, 1, x2, y2, z2, 1, 0, 0, 1, 0, argb);
    }
}
