package com.abysslauncher.wardrobe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * MC 1.21.9 - 1.21.11 FeatureRenderer using OrderedRenderCommandQueue.submitCustom(...)
 * plus a tiny RenderLayers/RenderLayer reflection helper so 1.21.9, 1.21.10, and 1.21.11
 * all compile and render animated 3D Abyss cosmetics seamlessly!
 */
public class AbyssCosmeticsFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static Method mCutoutNoCull = null;
    private static boolean layerLookupDone = false;

    public AbyssCosmeticsFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    private static RenderLayer cutoutNoCull(Identifier id) {
        if (!layerLookupDone) {
            layerLookupDone = true;
            try {
                Class<?> renderLayersCls = Class.forName("net.minecraft.client.render.RenderLayers");
                mCutoutNoCull = renderLayersCls.getMethod("entityCutoutNoCull", Identifier.class);
            } catch (Throwable ignored) {
                try {
                    mCutoutNoCull = RenderLayer.class.getMethod("getEntityCutoutNoCull", Identifier.class);
                } catch (Throwable ignored2) {}
            }
        }
        if (mCutoutNoCull != null) {
            try { return (RenderLayer) mCutoutNoCull.invoke(null, id); } catch (Throwable ignored) {}
        }
        return null;
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (state == null || state.invisible || state.spectator) return;
        MinecraftClient client = MinecraftClient.getInstance();
        String playerName = state.playerName != null ? state.playerName.getString() : "";
        boolean isLocal = client != null && client.player != null && state.id == client.player.getId();

        Map<String, String> equipped = AbyssCosmeticsSync.resolveEquipped(playerName, isLocal);
        if (equipped == null || equipped.isEmpty()) return;

        WardrobeManager.WardrobeConfig cfg = WardrobeManager.getConfig();
        float ageTicks = state.age;
        boolean gliding = state.glidingTicks > 0.0f;
        boolean sneaking = state.isInSneakingPose;
        PlayerEntityModel model = this.getContextModel();

        // 1. 3D Flapping Wings
        String wingsId = equipped.getOrDefault("wings", "");
        if (cfg.wingsEnabled && !wingsId.isEmpty()) {
            RenderLayer layer = cutoutNoCull(AbyssCosmeticGeometry.resolveWingTexture(wingsId));
            if (layer != null) {
                queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                    MatrixStack ms = new MatrixStack();
                    ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                    ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                    AbyssCosmeticGeometry.drawFlappingWings(ms, sink(vc, AbyssCosmeticGeometry.FULL_BRIGHT), ageTicks, gliding, sneaking);
                });
            }
        }

        // 2. Back Cosmetics (Scythe / Jetpack / Backpack / Twin Katanas)
        String backId = equipped.getOrDefault("back", "");
        if (cfg.backEnabled && !backId.isEmpty()) {
            final String fBackId = backId;
            RenderLayer layer = cutoutNoCull(AbyssCosmeticGeometry.resolveBackTexture(fBackId));
            if (layer != null) {
                int bLight = fBackId.contains("scythe") || fBackId.contains("jetpack") ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                    MatrixStack ms = new MatrixStack();
                    ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                    ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                    AbyssCosmeticGeometry.drawBackCosmetic(ms, sink(vc, bLight), fBackId, ageTicks, sneaking);
                });
            }
        }

        // 3. Head & Face Cosmetics (Halo / Crown / Horns / Wizard Hat / Neko Ears / Masks / Visor)
        String headId = equipped.getOrDefault("head", "");
        String faceId = equipped.getOrDefault("face", "");
        if (cfg.headCosmeticsEnabled && (!headId.isEmpty() || !faceId.isEmpty())) {
            matrices.push();
            model.head.applyTransform(matrices);
            if (!headId.isEmpty()) {
                final String fHeadId = headId;
                RenderLayer layer = cutoutNoCull(AbyssCosmeticGeometry.resolveHeadTexture(fHeadId));
                if (layer != null) {
                    if (fHeadId.contains("halo")) {
                        queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                            MatrixStack ms = new MatrixStack();
                            ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                            ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                            AbyssCosmeticGeometry.drawMagmaHalo(ms, sink(vc, AbyssCosmeticGeometry.FULL_BRIGHT), ageTicks);
                        });
                    } else if (fHeadId.contains("crown")) {
                        queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                            MatrixStack ms = new MatrixStack();
                            ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                            ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                            AbyssCosmeticGeometry.drawCyberCrown(ms, sink(vc, AbyssCosmeticGeometry.FULL_BRIGHT), ageTicks);
                        });
                    } else if (fHeadId.contains("horns")) {
                        int hLight = fHeadId.contains("nether") ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                        queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                            MatrixStack ms = new MatrixStack();
                            ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                            ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                            AbyssCosmeticGeometry.drawShadowHorns(ms, sink(vc, hLight));
                        });
                    } else if (fHeadId.contains("wizard")) {
                        queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                            MatrixStack ms = new MatrixStack();
                            ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                            ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                            AbyssCosmeticGeometry.drawWizardHat(ms, sink(vc, light));
                        });
                    } else if (fHeadId.contains("ears") || fHeadId.contains("neko")) {
                        queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                            MatrixStack ms = new MatrixStack();
                            ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                            ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                            AbyssCosmeticGeometry.drawNekoEars(ms, sink(vc, AbyssCosmeticGeometry.FULL_BRIGHT));
                        });
                    }
                }
            }
            if (!faceId.isEmpty()) {
                final String fFaceId = faceId;
                RenderLayer layer = cutoutNoCull(AbyssCosmeticGeometry.resolveFaceTexture(fFaceId));
                if (layer != null) {
                    int fLight = fFaceId.contains("visor") ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                    queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                        MatrixStack ms = new MatrixStack();
                        ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                        ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                        AbyssCosmeticGeometry.drawFaceMask(ms, sink(vc, fLight), fFaceId);
                    });
                }
            }
            matrices.pop();
        }

        // 4. Orbiting Shoulder / Floating Pet
        String petId = equipped.getOrDefault("shoulder_pet", "");
        if (petId.isEmpty()) petId = equipped.getOrDefault("floating_pet", "");
        if (cfg.petEnabled && !petId.isEmpty()) {
            final String fPetId = petId;
            RenderLayer layer = cutoutNoCull(AbyssCosmeticGeometry.resolvePetTexture(fPetId));
            if (layer != null) {
                int petLight = (fPetId.contains("phoenix") || fPetId.contains("wisp") || fPetId.contains("spirit") || fPetId.contains("robot") || fPetId.contains("slime"))
                    ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                queue.submitCustom(matrices, layer, (baseEntry, vc) -> {
                    MatrixStack ms = new MatrixStack();
                    ms.peek().getPositionMatrix().set(baseEntry.getPositionMatrix());
                    ms.peek().getNormalMatrix().set(baseEntry.getNormalMatrix());
                    AbyssCosmeticGeometry.drawShoulderPet(ms, sink(vc, petLight), fPetId, ageTicks);
                });
            }
        }
    }

    private static AbyssCosmeticGeometry.QuadSink sink(VertexConsumer vc, int light) {
        return (matrices, x0, y0, z0, u0, v0, x1, y1, z1, u1, v1, x2, y2, z2, u2, v2, x3, y3, z3, u3, v3, nx, ny, nz, argb) -> {
            MatrixStack.Entry entry = matrices.peek();
            Matrix4f mat = entry.getPositionMatrix();
            int a = (argb >>> 24) & 0xFF;
            int r = (argb >>> 16) & 0xFF;
            int g = (argb >>> 8) & 0xFF;
            int b = argb & 0xFF;
            vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(u2, v2).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(u3, v3).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        };
    }
}
