package com.abysslauncher.wardrobe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

public class WardrobeManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final String[] BUILTIN_CAPES = {
        "abyss_vortex", "abyss_void", "blood_moon", "galaxy_rift", "glacier_frost",
        "sakura_bloom", "toxic_neon", "royal_gold", "neon_rift", "cyber_cyan",
        "crimson_core", "emerald_pulse"
    };

    public static class WardrobeConfig {
        public boolean skinEnabled = true;
        public boolean capeEnabled = true;
        public boolean autoSyncLauncher = true;
        public boolean wingsEnabled = true;
        public boolean headCosmeticsEnabled = true;
        public boolean petEnabled = true;
        public boolean backEnabled = true;
        public boolean particlesEnabled = true;
        public String selectedSkin = "launcher"; // default | launcher | file:<name>
        public String selectedCape = "launcher"; // none | launcher | <builtin> | file:<name>
        public String skinModel = "auto";        // auto | wide | slim
    }

    private static WardrobeConfig config = new WardrobeConfig();
    private static Path wardrobeDir;
    private static Path skinsDir;
    private static Path capesDir;
    private static Path configFile;

    private static Identifier activeSkinId = null;
    private static Identifier activeCapeId = null;
    private static int textureSeq = 0;

    public static void init() {
        MinecraftClient client = MinecraftClient.getInstance();
        wardrobeDir = client.runDirectory.toPath().resolve("abyss_wardrobe");
        skinsDir = wardrobeDir.resolve("skins");
        capesDir = wardrobeDir.resolve("capes");
        configFile = wardrobeDir.resolve("config.json");
        try {
            Files.createDirectories(skinsDir);
            Files.createDirectories(capesDir);
        } catch (IOException ignored) {
        }
        loadConfig();
        reloadTextures();
    }

    public static Path getWardrobeDir() {
        return wardrobeDir;
    }

    public static Path getSkinsDir() {
        return skinsDir;
    }

    public static Path getCapesDir() {
        return capesDir;
    }

    public static WardrobeConfig getConfig() {
        return config;
    }

    public static void loadConfig() {
        if (configFile != null && Files.exists(configFile)) {
            try {
                String json = Files.readString(configFile, StandardCharsets.UTF_8);
                WardrobeConfig loaded = GSON.fromJson(json, WardrobeConfig.class);
                if (loaded != null) {
                    config = loaded;
                    if (config.selectedSkin == null) config.selectedSkin = "launcher";
                    if (config.selectedCape == null) config.selectedCape = "launcher";
                    if (config.skinModel == null) config.skinModel = "auto";
                }
            } catch (Exception ignored) {
            }
        }
    }

    public static void saveConfig() {
        if (configFile == null) return;
        try {
            Files.createDirectories(wardrobeDir);
            Files.writeString(configFile, GSON.toJson(config), StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }

    public static List<String> listCustomSkins() {
        return listPngs(skinsDir);
    }

    public static List<String> listCustomCapes() {
        return listPngs(capesDir);
    }

    private static List<String> listPngs(Path dir) {
        if (dir == null || !Files.isDirectory(dir)) return Collections.emptyList();
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png"))
             .map(p -> p.getFileName().toString())
             .sorted()
             .forEach(out::add);
        } catch (IOException ignored) {
        }
        return out;
    }

    public static void reloadFromLauncher() {
        loadConfig();
        reloadTextures();
    }

    public static void reloadTextures() {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        client.execute(() -> {
            activeSkinId = resolveSkinTexture(client);
            activeCapeId = resolveCapeTexture(client);
        });
    }

    private static Identifier resolveSkinTexture(MinecraftClient client) {
        if (!config.skinEnabled) return null;
        String sel = config.selectedSkin;
        if ("default".equals(sel)) return null;

        Path filePath = null;
        if ("launcher".equals(sel)) {
            filePath = wardrobeDir.resolve("active_skin.png");
        } else if (sel.startsWith("file:")) {
            filePath = skinsDir.resolve(sel.substring(5));
        }
        if (filePath != null && Files.exists(filePath)) {
            try (InputStream in = Files.newInputStream(filePath)) {
                return registerNativeTexture(client, "skin", NativeImage.read(in));
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private static Identifier resolveCapeTexture(MinecraftClient client) {
        if (!config.capeEnabled) return null;
        String sel = config.selectedCape;
        if ("none".equals(sel)) return null;

        // 1. Launcher exported cape
        if ("launcher".equals(sel)) {
            Path p = wardrobeDir.resolve("active_cape.png");
            if (Files.exists(p)) {
                try (InputStream in = Files.newInputStream(p)) {
                    return registerNativeTexture(client, "cape", NativeImage.read(in));
                } catch (Exception ignored) {
                }
            }
            // Fallback to default Abyss Void cape if launcher hasn't written one yet
            return Identifier.tryParse("abysswardrobe:capes/abyss_void.png");
        }

        // 2. Custom PNG inside abyss_wardrobe/capes/
        if (sel.startsWith("file:")) {
            Path p = capesDir.resolve(sel.substring(5));
            if (Files.exists(p)) {
                try (InputStream in = Files.newInputStream(p)) {
                    return registerNativeTexture(client, "cape", NativeImage.read(in));
                } catch (Exception ignored) {
                }
            }
            return null;
        }

        // 3. Built-in Abyss cape bundled in mod assets
        for (String builtin : BUILTIN_CAPES) {
            if (builtin.equals(sel)) {
                return Identifier.tryParse("abysswardrobe:capes/" + builtin + ".png");
            }
        }
        return null;
    }

    private static Identifier registerNativeTexture(MinecraftClient client, String prefix, NativeImage image) {
        textureSeq++;
        String texName = "dynamic_" + prefix + "_" + textureSeq;
        Identifier id = Identifier.tryParse("abysswardrobe:" + texName);
        NativeImageBackedTexture tex;
        try {
            // MC 1.20.4 - 1.21.4: NativeImageBackedTexture(NativeImage)
            tex = NativeImageBackedTexture.class.getConstructor(NativeImage.class).newInstance(image);
        } catch (NoSuchMethodException e) {
            try {
                // MC 1.21.5+: NativeImageBackedTexture(Supplier<String>, NativeImage)
                java.util.function.Supplier<String> nameSupplier = () -> "abysswardrobe/" + texName;
                tex = NativeImageBackedTexture.class.getConstructor(java.util.function.Supplier.class, NativeImage.class)
                    .newInstance(nameSupplier, image);
            } catch (Exception ex) {
                return null;
            }
        } catch (Exception e) {
            return null;
        }
        client.getTextureManager().registerTexture(id, tex);
        return id;
    }

    public static SkinTextures apply(SkinTextures original) {
        Identifier skin = activeSkinId != null && config.skinEnabled ? activeSkinId : original.texture();
        Identifier cape = activeCapeId != null && config.capeEnabled ? activeCapeId : original.capeTexture();
        Identifier elytra = activeCapeId != null && config.capeEnabled ? activeCapeId : original.elytraTexture();

        SkinTextures.Model model = original.model();
        if ("wide".equals(config.skinModel)) {
            model = SkinTextures.Model.WIDE;
        } else if ("slim".equals(config.skinModel)) {
            model = SkinTextures.Model.SLIM;
        }

        if (skin.equals(original.texture())
                && java.util.Objects.equals(cape, original.capeTexture())
                && model == original.model()) {
            return original;
        }
        return new SkinTextures(skin, original.textureUrl(), cape, elytra, model, original.secure());
    }

    public static String prettyCapeName(String id) {
        return switch (id) {
            case "launcher" -> "Launcher Cape";
            case "abyss_vortex" -> "Abyss Vortex";
            case "abyss_void" -> "Abyss Void";
            case "neon_rift" -> "Neon Rift";
            case "cyber_cyan" -> "Cyber Cyan";
            case "crimson_core" -> "Crimson Core";
            case "emerald_pulse" -> "Emerald Pulse";
            case "none" -> "Off (None)";
            default -> id.startsWith("file:") ? id.substring(5).replace(".png", "") : id;
        };
    }

    public static String prettySkinName(String id) {
        return switch (id) {
            case "default" -> "Default Account";
            case "launcher" -> "Launcher Skin";
            default -> id.startsWith("file:") ? id.substring(5).replace(".png", "") : id;
        };
    }
}
