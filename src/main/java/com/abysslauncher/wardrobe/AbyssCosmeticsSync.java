package com.abysslauncher.wardrobe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads synced Abyss Ecosystem cosmetics from:
 *   1) `<gameDir>/abyss_wardrobe/cosmetics.json` (exported by both Desktop PC & Android launchers)
 *   2) Optional live read-only GET `<backendUrl>/api/v1/cosmetics/ingame/<playerRef>`
 *
 * Honesty note: Remote player cosmetics are only visible to players running AbyssWardrobeMod
 * connected to the same Abyss backend URL — never claimed on vanilla/Mojang servers.
 */
public final class AbyssCosmeticsSync {
    private static volatile String abyssId = "";
    private static volatile String backendUrl = "";
    private static volatile Map<String, String> localEquipped = Collections.emptyMap();
    private static final ConcurrentHashMap<String, Map<String, String>> REMOTE_CACHE = new ConcurrentHashMap<>();

    private AbyssCosmeticsSync() {}

    public static void loadLocalManifest(Path gameDir) {
        try {
            Path file = gameDir.resolve("abyss_wardrobe").resolve("cosmetics.json");
            if (!Files.isRegularFile(file)) return;
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            if (obj.has("abyss_id")) abyssId = obj.get("abyss_id").getAsString();
            if (obj.has("backend_url")) backendUrl = obj.get("backend_url").getAsString().replaceAll("/+$", "");
            if (obj.has("equipped") && obj.get("equipped").isJsonObject()) {
                ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
                for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("equipped").entrySet()) {
                    if (!e.getValue().isJsonNull()) map.put(e.getKey(), e.getValue().getAsString());
                }
                localEquipped = map;
            }
        } catch (Throwable ignored) {
            // Safe fallback — never crash Minecraft if manifest is absent or unreadable.
        }
    }

    public static void refreshRemoteAsync(String playerRef) {
        final String base = backendUrl;
        if (base == null || base.isEmpty() || playerRef == null || playerRef.isEmpty()) return;
        Thread t = new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String enc = URLEncoder.encode(playerRef, StandardCharsets.UTF_8);
                URL url = new URL(base + "/api/v1/cosmetics/ingame/" + enc);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(5000);
                if (conn.getResponseCode() != 200) return;
                try (InputStreamReader r = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                    JsonObject obj = JsonParser.parseReader(r).getAsJsonObject();
                    if (obj.has("equipped") && obj.get("equipped").isJsonObject()) {
                        ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
                        for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("equipped").entrySet()) {
                            if (!e.getValue().isJsonNull()) map.put(e.getKey(), e.getValue().getAsString());
                        }
                        REMOTE_CACHE.put(playerRef.toLowerCase(), map);
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (conn != null) conn.disconnect();
            }
        }, "AbyssCosmeticsSync");
        t.setDaemon(true);
        t.start();
    }

    public static String getAbyssId() { return abyssId; }
    public static String getBackendUrl() { return backendUrl; }
    public static Map<String, String> getLocalEquipped() { return localEquipped; }
    public static Map<String, String> getRemoteEquipped(String playerRef) {
        if (playerRef == null) return Collections.emptyMap();
        return REMOTE_CACHE.getOrDefault(playerRef.toLowerCase(), Collections.emptyMap());
    }
}
