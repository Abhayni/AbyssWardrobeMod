package com.abysslauncher.wardrobe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;

import java.util.Map;

/**
 * MC 1.21.2 - 1.21.8 FeatureRenderer rendering real animated 3D Abyss cosmetics:
 *   - Flapping dragon / angel / demon / valkyrie wings (with emissive fire glow pass)
 *   - Rotating molten Magma Halo & Cyber Sovereign Crown above head
 *   - Curved obsidian Shadow Horns anchored to head rotation
 *   - Orbiting flapping Ember Phoenix / Ender Dragon / Shadow Wolf / Star Wisp pet
 *   - Crossed Void Rift Twin Katanas strapped to torso back
 */
public class AbyssCosmeticsFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public AbyssCosmeticsFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        if (state == null || state.invisible || state.spectator) return;
        MinecraftClient client = MinecraftClient.getInstance();
        String playerName = state.name != null ? state.name : (state.playerName != null ? state.playerName.getString() : "");
        boolean isLocal = client != null && client.player != null && state.id == client.player.getId();

        Map<String, String> equipped = AbyssCosmeticsSync.resolveEquipped(playerName, isLocal);
        if (equipped == null || equipped.isEmpty()) return;

        WardrobeManager.WardrobeConfig cfg = WardrobeManager.getConfig();
        float ageTicks = state.age;
        boolean gliding = state.glidingTicks > 0.0f;
        boolean sneaking = state.isInSneakingPose;
        PlayerEntityModel model = this.getContextModel();

        // 1. 3D Flapping Wings (with emissive glow!)
        String wingsId = equipped.getOrDefault("wings", "");
        if (cfg.wingsEnabled && !wingsId.isEmpty()) {
            Identifier wingTex = AbyssCosmeticGeometry.resolveWingTexture(wingsId);
            if (wingTex != null) {
                AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(wingTex)), AbyssCosmeticGeometry.FULL_BRIGHT);
                AbyssCosmeticGeometry.drawFlappingWings(matrices, sink, ageTicks, gliding, sneaking);
            }
        }

        // 2. Back Cosmetics (Scythe / Jetpack / Backpack / Twin Katanas)
        String backId = equipped.getOrDefault("back", "");
        if (cfg.backEnabled && !backId.isEmpty()) {
            Identifier backTex = AbyssCosmeticGeometry.resolveBackTexture(backId);
            if (backTex != null) {
                int bLight = backId.contains("scythe") || backId.contains("jetpack") ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(backTex)), bLight);
                AbyssCosmeticGeometry.drawBackCosmetic(matrices, sink, backId, ageTicks, sneaking);
            }
        }

        // 3. Head & Face Cosmetics (Halo / Crown / Horns / Wizard Hat / Neko Ears / Masks / Visor)
        String headId = equipped.getOrDefault("head", "");
        String faceId = equipped.getOrDefault("face", "");
        if (cfg.headCosmeticsEnabled && (!headId.isEmpty() || !faceId.isEmpty())) {
            matrices.push();
            applyHeadTransform(model.head, matrices);
            if (!headId.isEmpty()) {
                Identifier tex = AbyssCosmeticGeometry.resolveHeadTexture(headId);
                if (tex != null) {
                    if (headId.contains("halo")) {
                        AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex)), AbyssCosmeticGeometry.FULL_BRIGHT);
                        AbyssCosmeticGeometry.drawMagmaHalo(matrices, sink, ageTicks);
                    } else if (headId.contains("crown")) {
                        AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex)), AbyssCosmeticGeometry.FULL_BRIGHT);
                        AbyssCosmeticGeometry.drawCyberCrown(matrices, sink, ageTicks);
                    } else if (headId.contains("horns")) {
                        AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex)), headId.contains("nether") ? AbyssCosmeticGeometry.FULL_BRIGHT : light);
                        AbyssCosmeticGeometry.drawShadowHorns(matrices, sink);
                    } else if (headId.contains("wizard")) {
                        AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex)), light);
                        AbyssCosmeticGeometry.drawWizardHat(matrices, sink);
                    } else if (headId.contains("ears") || headId.contains("neko")) {
                        AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(tex)), AbyssCosmeticGeometry.FULL_BRIGHT);
                        AbyssCosmeticGeometry.drawNekoEars(matrices, sink);
                    }
                }
            }
            if (!faceId.isEmpty()) {
                Identifier fTex = AbyssCosmeticGeometry.resolveFaceTexture(faceId);
                if (fTex != null) {
                    AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(fTex)), faceId.contains("visor") ? AbyssCosmeticGeometry.FULL_BRIGHT : light);
                    AbyssCosmeticGeometry.drawFaceMask(matrices, sink, faceId);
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
                int petLight = (petId.contains("phoenix") || petId.contains("wisp") || petId.contains("spirit") || petId.contains("robot") || petId.contains("slime"))
                    ? AbyssCosmeticGeometry.FULL_BRIGHT : light;
                AbyssCosmeticGeometry.QuadSink sink = createSink(vertexConsumers.getBuffer(RenderLayer.getEntityCutoutNoCull(petTex)), petLight);
                AbyssCosmeticGeometry.drawShoulderPet(matrices, sink, petId, ageTicks);
            }
        }
    }

    private static java.lang.reflect.Method mHeadTransform = null;
    private static boolean headLookupDone = false;

    private static void applyHeadTransform(net.minecraft.client.model.ModelPart head, MatrixStack matrices) {
        if (!headLookupDone) {
            headLookupDone = true;
            for (String n : new String[]{"applyTransform", "rotate"}) {
                try {
                    mHeadTransform = head.getClass().getMethod(n, MatrixStack.class);
                    break;
                } catch (Throwable ignored) {}
            }
        }
        if (mHeadTransform != null) {
            try { mHeadTransform.invoke(head, matrices); } catch (Throwable ignored) {}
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
            vc.vertex(mat, x0, y0, z0).color(r, g, b, a).texture(u0, v0).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, x1, y1, z1).color(r, g, b, a).texture(u1, v1).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, x2, y2, z2).color(r, g, b, a).texture(u2, v2).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
            vc.vertex(mat, x3, y3, z3).color(r, g, b, a).texture(u3, v3).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, nx, ny, nz);
        };
    }
}
