package com.abysslauncher.wardrobe;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.lang.reflect.Method;
import java.util.Map;

/**
 * Lightweight client-side particle ticker for Abyss Launcher cosmetics:
 *   - trail_lava_steps (Molten Lava Footsteps)
 *   - trail_neon_steps (Neon Cyber Footsteps)
 *   - aura_infernal_core (Swirling flame aura ring)
 *   - aura_electric_storm (Electric spark aura ring)
 *   - particles_void_sparks (Floating void starlight sparks)
 *
 * Uses cached reflection for addParticle vs addParticleClient (1.21.5+) so all 14
 * Fabric MC versions (1.20.4 - 1.21.11) share the exact same safe implementation.
 */
public final class AbyssCosmeticParticles {
    private static int tickCounter = 0;
    private static Method mAddParticle = null;
    private static boolean lookupDone = false;

    private AbyssCosmeticParticles() {}

    private static void spawn(MinecraftClient client, ParticleEffect effect, double x, double y, double z, double vx, double vy, double vz) {
        if (client.world == null) return;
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
            if ("trail_lava_steps".equals(trail)) {
                double jitterX = (client.world.random.nextDouble() - 0.5) * 0.34;
                double jitterZ = (client.world.random.nextDouble() - 0.5) * 0.34;
                spawn(client, ParticleTypes.FLAME, px + jitterX, py + 0.06, pz + jitterZ, 0.0, 0.02, 0.0);
                if (tickCounter % 6 == 0) {
                    spawn(client, ParticleTypes.LAVA, px + jitterX, py + 0.08, pz + jitterZ, 0.0, 0.04, 0.0);
                }
            } else if ("trail_neon_steps".equals(trail)) {
                double jitterX = (client.world.random.nextDouble() - 0.5) * 0.34;
                double jitterZ = (client.world.random.nextDouble() - 0.5) * 0.34;
                spawn(client, ParticleTypes.SOUL_FIRE_FLAME, px + jitterX, py + 0.06, pz + jitterZ, 0.0, 0.02, 0.0);
            }
        }

        // 2. Swirling waist aura
        String aura = eq.getOrDefault("aura", "");
        if (tickCounter % 3 == 0) {
            double ang = tickCounter * 0.28;
            if ("aura_infernal_core".equals(aura)) {
                for (int k = 0; k < 2; k++) {
                    double a = ang + k * Math.PI;
                    double ox = Math.cos(a) * 0.72;
                    double oz = Math.sin(a) * 0.72;
                    double oy = 0.2 + ((tickCounter + k * 10) % 24) / 24.0 * 1.4;
                    spawn(client, ParticleTypes.FLAME, px + ox, py + oy, pz + oz, 0.0, 0.015, 0.0);
                }
            } else if ("aura_electric_storm".equals(aura)) {
                for (int k = 0; k < 2; k++) {
                    double a = ang + k * Math.PI;
                    double ox = Math.cos(a) * 0.76;
                    double oz = Math.sin(a) * 0.76;
                    double oy = 0.3 + ((tickCounter + k * 8) % 22) / 22.0 * 1.3;
                    spawn(client, ParticleTypes.ELECTRIC_SPARK, px + ox, py + oy, pz + oz, 0.0, 0.02, 0.0);
                }
            }
        }

        // 3. Ambient rising particles
        String particles = eq.getOrDefault("particles", "");
        if ("particles_void_sparks".equals(particles) && tickCounter % 5 == 0) {
            double ox = (client.world.random.nextDouble() - 0.5) * 1.1;
            double oz = (client.world.random.nextDouble() - 0.5) * 1.1;
            double oy = 0.1 + client.world.random.nextDouble() * 1.9;
            spawn(client, ParticleTypes.END_ROD, px + ox, py + oy, pz + oz, 0.0, 0.015, 0.0);
        }
    }
}
