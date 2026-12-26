package com.abysslauncher.wardrobe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * Lightweight client-side particle ticker for Abyss Launcher cosmetics (MC 1.20.4 - 1.21.11).
 * Handles footstep trails, swirling waist auras, and ambient drifting particles.
 */
public final class AbyssCosmeticParticles {
    private static int tickCounter = 0;
    private static Method mAddParticle = null;
    private static boolean lookupDone = false;

    private AbyssCosmeticParticles() {}

    private static void spawn(MinecraftClient client, ParticleEffect effect, double x, double y, double z, double vx, double vy, double vz) {
        if (client.world == null || effect == null) return;
        if (!lookupDone) {
            lookupDone = true;
            String[] names = { "addParticleClient", "addParticle" };
            for (String n : names) {
                try {
                    mAddParticle = client.world.getClass().getMethod(
                        n, ParticleEffect.class, double.class, double.class, double.class, double.class, double.class, double.class
                    );
                    break;
                } catch (Throwable ignored) {}
            }
        }
        if (mAddParticle != null) {
            try { mAddParticle.invoke(client.world, effect, x, y, z, vx, vy, vz); } catch (Throwable ignored) {}
        }
    }

    public static void tick(MinecraftClient client) {
        if (client == null || client.world == null || client.player == null) return;
        if (!WardrobeManager.getConfig().particlesEnabled) return;

        tickCounter++;
        ClientPlayerEntity p = client.player;
        Map<String, String> eq = AbyssCosmeticsSync.getLocalEquipped();
        if (eq == null || eq.isEmpty()) return;

        double px = p.getX();
        double py = p.getY();
        double pz = p.getZ();
        double vx = p.getVelocity().x;
        double vz = p.getVelocity().z;
        boolean moving = (vx * vx + vz * vz) > 0.0016;

        // 1. Footstep trails
        String trail = eq.getOrDefault("trail", "");
        if (moving && p.isOnGround() && tickCounter % 2 == 0) {
            double jitterX = (client.world.random.nextDouble() - 0.5) * 0.34;
            double jitterZ = (client.world.random.nextDouble() - 0.5) * 0.34;
            if ("trail_lava_steps".equals(trail)) {
                spawn(client, ParticleTypes.FLAME, px + jitterX, py + 0.06, pz + jitterZ, 0.0, 0.02, 0.0);
                if (tickCounter % 6 == 0) spawn(client, ParticleTypes.LAVA, px + jitterX, py + 0.08, pz + jitterZ, 0.0, 0.04, 0.0);
            } else if ("trail_neon_steps".equals(trail) || "trail_soul_steps".equals(trail)) {
                spawn(client, ParticleTypes.SOUL_FIRE_FLAME, px + jitterX, py + 0.06, pz + jitterZ, 0.0, 0.02, 0.0);
            } else if ("trail_sakura_steps".equals(trail)) {
                spawn(client, ParticleTypes.CHERRY_LEAVES, px + jitterX, py + 0.14, pz + jitterZ, 0.0, 0.015, 0.0);
            } else if ("trail_frost_steps".equals(trail)) {
                spawn(client, ParticleTypes.SNOWFLAKE, px + jitterX, py + 0.08, pz + jitterZ, 0.0, 0.02, 0.0);
            } else if ("trail_galaxy_steps".equals(trail)) {
                spawn(client, ParticleTypes.END_ROD, px + jitterX, py + 0.08, pz + jitterZ, 0.0, 0.02, 0.0);
                if (tickCounter % 4 == 0) spawn(client, ParticleTypes.PORTAL, px + jitterX, py + 0.10, pz + jitterZ, 0.0, 0.03, 0.0);
            }
        }

        // 2. Swirling waist aura
        String aura = eq.getOrDefault("aura", "");
        if (!aura.isEmpty() && tickCounter % 3 == 0) {
            double ang = tickCounter * 0.28;
            ParticleEffect ef = null;
            if ("aura_infernal_core".equals(aura)) ef = ParticleTypes.FLAME;
            else if ("aura_electric_storm".equals(aura)) ef = ParticleTypes.ELECTRIC_SPARK;
            else if ("aura_shadow_storm".equals(aura)) ef = ParticleTypes.PORTAL;
            else if ("aura_ice_blizzard".equals(aura)) ef = ParticleTypes.SNOWFLAKE;
            else if ("aura_sakura_vortex".equals(aura)) ef = ParticleTypes.CHERRY_LEAVES;
            else if ("aura_toxic_surge".equals(aura)) ef = ParticleTypes.HAPPY_VILLAGER;

            if (ef != null) {
                for (int k = 0; k < 2; k++) {
                    double a = ang + k * Math.PI;
                    double ox = Math.cos(a) * 0.74;
                    double oz = Math.sin(a) * 0.74;
                    double oy = 0.2 + ((tickCounter + k * 10) % 24) / 24.0 * 1.4;
                    spawn(client, ef, px + ox, py + oy, pz + oz, 0.0, 0.015, 0.0);
                }
            }
        }

        // 3. Ambient rising/drifting particles
        String particles = eq.getOrDefault("particles", "");
        if (!particles.isEmpty() && tickCounter % 4 == 0) {
            double ox = (client.world.random.nextDouble() - 0.5) * 1.2;
            double oz = (client.world.random.nextDouble() - 0.5) * 1.2;
            double oy = 0.1 + client.world.random.nextDouble() * 1.9;
            if ("particles_void_sparks".equals(particles)) {
                spawn(client, ParticleTypes.END_ROD, px + ox, py + oy, pz + oz, 0.0, 0.015, 0.0);
            } else if ("particles_sakura_petals".equals(particles)) {
                spawn(client, ParticleTypes.CHERRY_LEAVES, px + ox, py + oy + 0.5, pz + oz, 0.01, -0.02, 0.01);
            } else if ("particles_frost_snow".equals(particles)) {
                spawn(client, ParticleTypes.SNOWFLAKE, px + ox, py + oy + 0.5, pz + oz, 0.0, -0.02, 0.0);
            }
        }
    }
}
