package com.abysslauncher.wardrobe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * MC 1.20.4 - 1.21.1 FeatureRenderer rendering real animated 3D Abyss cosmetics.
 * Uses a tiny cached reflection bridge for VertexConsumer so both 1.20.x (.next() + Matrix3f)
 * and 1.21/1.21.1 (no .next() + MatrixStack.Entry) compile and run from one source file!
 */
public class AbyssCosmeticsFeatureRenderer extends FeatureRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> {
    private static boolean reflectInit = false;
    private static Method mVertex;
    private static Method mColor;
    private static Method mTexture;
    private static Method mOverlay;
    private static Method mLight;
    private static Method mNormalEntry;
    private static Method mNormalMat3;
    private static Method mNext;
    private static Method mRotate;

    public AbyssCosmeticsFeatureRenderer(FeatureRendererContext<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> context) {
        super(context);
    }

    private static void initReflect(VertexConsumer vc, ModelPart head) {
        if (reflectInit) return;
        reflectInit = true;
        try { mVertex = vc.getClass().getMethod("vertex", Matrix4f.class, float.class, float.class, float.class); } catch (Throwable ignored) {}
        try { mColor = vc.getClass().getMethod("color", int.class, int.class, int.class, int.class); } catch (Throwable ignored) {}
        try { mTexture = vc.getClass().getMethod("texture", float.class, float.class); } catch (Throwable ignored) {}
        try { mOverlay = vc.getClass().getMethod("overlay", int.class); } catch (Throwable ignored) {}
        try { mLight = vc.getClass().getMethod("light", int.class); } catch (Throwable ignored) {}
        try { mNormalEntry = vc.getClass().getMethod("normal", MatrixStack.Entry.class, float.class, float.class, float.class); } catch (Throwable ignored) {}
        try { mNormalMat3 = vc.getClass().getMethod("normal", Matrix3f.class, float.class, float.class, float.class); } catch (Throwable ignored) {}
        try { mNext = vc.getClass().getMethod("next"); } catch (Throwable ignored) {}
        try { mRotate = head.getClass().getMethod("rotate", MatrixStack.class); } catch (Throwable ignored) {}
        if (mRotate == null) {
            try { mRotate = head.getClass().getMethod("applyTransform", MatrixStack.class); } catch (Throwable ignored) {}
        }
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       AbstractClientPlayerEntity entity, float limbAngle, float limbDistance,
                       float tickDelta, float animationProgress, float headYaw, float headPitch) {
        if (entity == null || entity.isInvisible() || entity.isSpectator()) return;
        MinecraftClient client = MinecraftClient.getInstance();
        boolean isLocal = client != null && client.player != null && entity.getId() == client.player.getId();
        Map<String, String> equipped = AbyssCosmeticsSync.resolveEquipped(entity.getName().getString(), isLocal);
        if (equipped == null || equipped.isEmpty()) return;

        WardrobeManager.WardrobeConfig cfg = WardrobeManager.getConfig();
        float ageTicks = animationProgress;
        boolean gliding = entity.isFallFlying();
        boolean sneaking = entity.isInSneakingPose();
        PlayerEntityModel<AbstractClientPlayerEntity> model = this.getContextModel();

        // 1. 3D Flapping Wings
        String wingsId = equipped.getOrDefault("wings", "");
        if (cfg.wingsEnabled && !wingsId.isEmpty()) {
            Identifier wingTex = AbyssCosmeticGeometry.resolveWingTexture(wingsId);
            if (wingTex != null) {
                VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(wingTex));
                initReflect(vc, model.head);
                AbyssCosmeticGeometry.drawFlappingWings(matrices, createSink(vc, AbyssCosmeticGeometry.FULL_BRIGHT), ageTicks, gliding, sneaking);
            }
        }

        // 2. Back Cosmetics (Scythe / Jetpack / Backpack / Twin Katanas)
        String backId = equipped.getOrDefault("back", "");
        if (cfg.backEnabled && !backId.isEmpty()) {
            Identifier tex = AbyssCosmeticGeometry.resolveBackTexture(backId);
            if (tex != null) {
                VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex));
                initReflect(vc, model.head);
                int bLight = backId.contains("scythe") || backId.contains("jetpack") ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                AbyssCosmeticGeometry.drawBackCosmetic(matrices, createSink(vc, bLight), backId, ageTicks, sneaking);
            }
        }

        // 3. Head & Face Cosmetics (Halo / Crown / Horns / Wizard Hat / Neko Ears / Masks / Visor)
        String headId = equipped.getOrDefault("head", "");
        String faceId = equipped.getOrDefault("face", "");
        if (cfg.headCosmeticsEnabled && (!headId.isEmpty() || !faceId.isEmpty())) {
            matrices.push();
            if (mRotate == null) {
                try { mRotate = model.head.getClass().getMethod("rotate", MatrixStack.class); } catch (Throwable ignored) {}
            }
            if (mRotate != null) {
                try { mRotate.invoke(model.head, matrices); } catch (Throwable ignored) {}
            }
            if (!headId.isEmpty()) {
                Identifier tex = AbyssCosmeticGeometry.resolveHeadTexture(headId);
                if (tex != null) {
                    VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex));
                    initReflect(vc, model.head);
                    if (headId.contains("halo")) {
                        AbyssCosmeticGeometry.drawMagmaHalo(matrices, createSink(vc, AbyssCosmeticGeometry.FULL_BRIGHT), ageTicks);
                    } else if (headId.contains("crown")) {
                        AbyssCosmeticGeometry.drawCyberCrown(matrices, createSink(vc, AbyssCosmeticGeometry.FULL_BRIGHT), ageTicks);
                    } else if (headId.contains("horns")) {
                        AbyssCosmeticGeometry.drawShadowHorns(matrices, createSink(vc, headId.contains("nether") ? AbyssCosmeticGeometry.FULL_BRIGHT : light));
                    } else if (headId.contains("wizard")) {
                        AbyssCosmeticGeometry.drawWizardHat(matrices, createSink(vc, light));
                    } else if (headId.contains("ears") || headId.contains("neko")) {
                        AbyssCosmeticGeometry.drawNekoEars(matrices, createSink(vc, AbyssCosmeticGeometry.FULL_BRIGHT));
                    }
                }
            }
            if (!faceId.isEmpty()) {
                Identifier fTex = AbyssCosmeticGeometry.resolveFaceTexture(faceId);
                if (fTex != null) {
                    VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(fTex));
                    initReflect(vc, model.head);
                    AbyssCosmeticGeometry.drawFaceMask(matrices, createSink(vc, faceId.contains("visor") ? AbyssCosmeticGeometry.FULL_BRIGHT : light), faceId);
                }
            }
            matrices.pop();
        }

        // 4. Orbiting Shoulder / Floating Pet
        String petId = equipped.getOrDefault("shoulder_pet", "");
        if (petId.isEmpty()) petId = equipped.getOrDefault("floating_pet", "");
        if (cfg.petEnabled && !petId.isEmpty()) {
            Identifier petTex = AbyssCosmeticGeometry.resolvePetTexture(petId);
            if (petTex != null) {
                VertexConsumer vc = vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(petTex));
                initReflect(vc, model.head);
                int petLight = (petId.contains("phoenix") || petId.contains("wisp") || petId.contains("spirit") || petId.contains("robot") || petId.contains("slime"))
                    ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                AbyssCosmeticGeometry.drawShoulderPet(matrices, createSink(vc, petLight), petId, ageTicks);
            }
        }
    }

    private static AbyssCosmeticGeometry.QuadSink createSink(VertexConsumer vc, int light) {
        return (matrices, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, nx, ny, nz, argb) -> {
            MatrixStack.Entry entry = matrices.peek();
            Matrix4f mat = entry.getPositionMatrix();
            int a = (argb >>> 24) & 0xFF;
            int r = (argb >>> 16) & 0xFF;
            int g = (argb >>> 8) & 0xFF;
            int b = argb & 0xFF;
            emit(vc, entry, mat, x0, y0, z0, r, g, b, a, u0, v0, light, nx, ny, nz);
            emit(vc, entry, mat, x1, y1, z1, r, g, b, a, u1, v1, light, nx, ny, nz);
            emit(vc, entry, mat, x2, y2, z2, r, g, b, a, u2, v2, light, nx, ny, nz);
            emit(vc, entry, mat, x3, y3, z3, r, g, b, a, u3, v3, light, nx, ny, nz);
        };
    }

    private static void emit(VertexConsumer vc, MatrixStack.Entry entry, Matrix4f mat,
                             float x, float y, float z, int r, int g, int b, int a,
                             float u, float v, int light, float nx, float ny, float nz) {
        try {
            if (mVertex == null) return;
            Object cur = mVertex.invoke(vc, mat, x, y, z);
            if (mColor != null) cur = mColor.invoke(cur, r, g, b, a);
            if (mTexture != null) cur = mTexture.invoke(cur, u, v);
            if (mOverlay != null) cur = mOverlay.invoke(cur, OverlayTexture.DEFAULT_UV);
            if (mLight != null) cur = mLight.invoke(cur, light);
            if (mNormalEntry != null) {
                cur = mNormalEntry.invoke(cur, entry, nx, ny, nz);
            } else if (mNormalMat3 != null) {
                cur = mNormalMat3.invoke(cur, entry.getNormalMatrix(), nx, ny, nz);
            }
            if (mNext != null) mNext.invoke(cur);
        } catch (Throwable ignored) {}
    }
}
