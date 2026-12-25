package com.abysslauncher.wardrobe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loads synced Abyss Ecosystem cosmetics from:
 *   1) `<gameDir>/abyss_wardrobe/cosmetics_manifest.json` or `cosmetics.json` (exported by Abyss Launcher PC & Android)
 *   2) Optional live read-only GET `<portalUrl>/api/public/player/<playerRef>`
 *
 * Remote player cosmetics are ONLY visible to players running AbyssWardrobeMod
 * who share accounts on the Abyss portal. Local player cosmetics work offline!
 */
public final class AbyssCosmeticsSync {
    public static final String DEFAULT_PORTAL_URL = "https://abyss-launcher.cloud.run";
    private static final long REMOTE_TTL_MS = 60_000L;

    private static volatile String abyssId = "";
    private static volatile String portalUrl = DEFAULT_PORTAL_URL;
    private static volatile Map<String, String> localEquipped = Collections.emptyMap();
    private static final ConcurrentHashMap<String, CachedEntry> REMOTE_CACHE = new ConcurrentHashMap<>();
    private static final Set<String> PENDING = ConcurrentHashMap.newKeySet();

    private static final class CachedEntry {
        final Map<String, String> equipped;
        final long fetchedAt;
        CachedEntry(Map<String, String> eq, long ts) {
            this.equipped = eq;
            this.fetchedAt = ts;
        }
    }

    private AbyssCosmeticsSync() {}

    public static void loadLocalManifest(Path gameDir) {
        try {
            Path dir = gameDir.resolve("abyss_wardrobe");
            Path file = Files.isRegularFile(dir.resolve("cosmetics_manifest.json"))
                ? dir.resolve("cosmetics_manifest.json")
                : dir.resolve("cosmetics.json");
            if (!Files.isRegularFile(file)) return;
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            if (obj.has("abyssId")) abyssId = obj.get("abyssId").getAsString();
            else if (obj.has("abyss_id")) abyssId = obj.get("abyss_id").getAsString();
            if (obj.has("portalUrl")) portalUrl = obj.get("portalUrl").getAsString().replaceAll("/+$", "");
            else if (obj.has("backend_url")) portalUrl = obj.get("backend_url").getAsString().replaceAll("/+$", "");
            if (obj.has("equipped") && obj.get("equipped").isJsonObject()) {
                ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
                for (Map.Entry<String, JsonElement> e : obj.getAsJsonObject("equipped").entrySet()) {
                    if (!e.getValue().isJsonNull()) {
                        String val = e.getValue().getAsString().trim();
                        if (!val.isEmpty()) map.put(e.getKey(), val);
                    }
                }
                localEquipped = map;
            }
        } catch (Throwable ignored) {
        }
    }

    public static Map<String, String> resolveEquipped(String playerRef, boolean isLocalPlayer) {
        if (isLocalPlayer) {
            if (!localEquipped.isEmpty()) return localEquipped;
        }
        if (playerRef == null || playerRef.isEmpty()) return Collections.emptyMap();
        String key = playerRef.toLowerCase();
        CachedEntry cached = REMOTE_CACHE.get(key);
        long now = System.currentTimeMillis();
        if (cached != null && (now - cached.fetchedAt) < REMOTE_TTL_MS) {
            return cached.equipped;
        }
        if (cached == null || (now - cached.fetchedAt) >= REMOTE_TTL_MS) {
            refreshRemoteAsync(playerRef);
        }
        return cached != null ? cached.equipped : Collections.emptyMap();
    }

    public static void refreshRemoteAsync(String playerRef) {
        final String base = (portalUrl == null || portalUrl.isEmpty()) ? DEFAULT_PORTAL_URL : portalUrl;
        if (playerRef == null || playerRef.isEmpty()) return;
        final String key = playerRef.toLowerCase();
        if (!PENDING.add(key)) return;

        Thread t = new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                String enc = URLEncoder.encode(playerRef, StandardCharsets.UTF_8);
                URL url = URI.create(base + "/api/public/player/" + enc).toURL();
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(3500);
                conn.setReadTimeout(4500);
                if (conn.getResponseCode() != 200) {
                    REMOTE_CACHE.put(key, new CachedEntry(Collections.emptyMap(), System.currentTimeMillis()));
                    return;
                }
                try (InputStreamReader r = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                    JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
                    JsonObject eqObj = null;
                    if (root.has("equipped") && root.get("equipped").isJsonObject()) {
                        eqObj = root.getAsJsonObject("equipped");
                    } else if (root.has("player") && root.get("player").isJsonObject()) {
                        JsonObject pl = root.getAsJsonObject("player");
                        if (pl.has("equipped") && pl.get("equipped").isJsonObject()) {
                            eqObj = pl.getAsJsonObject("equipped");
                        }
                    }
                    ConcurrentHashMap<String, String> map = new ConcurrentHashMap<>();
                    if (eqObj != null) {
                        for (Map.Entry<String, JsonElement> e : eqObj.entrySet()) {
                            if (!e.getValue().isJsonNull()) {
                                String val = e.getValue().getAsString().trim();
                                if (!val.isEmpty()) map.put(e.getKey(), val);
                            }
                        }
                    }
                    REMOTE_CACHE.put(key, new CachedEntry(map, System.currentTimeMillis()));
                }
            } catch (Throwable ignored) {
                REMOTE_CACHE.put(key, new CachedEntry(Collections.emptyMap(), System.currentTimeMillis()));
            } finally {
                if (conn != null) conn.disconnect();
                PENDING.remove(key);
            }
        }, "AbyssCosmeticsSync");
        t.setDaemon(true);
        t.start();
    }

    public static String getAbyssId() { return abyssId; }
    public static String getBackendUrl() { return portalUrl; }
    public static Map<String, String> getLocalEquipped() { return localEquipped; }
    public static Map<String, String> getRemoteEquipped(String playerRef) {
        if (playerRef == null) return Collections.emptyMap();
        CachedEntry c = REMOTE_CACHE.get(playerRef.toLowerCase());
        return c != null ? c.equipped : Collections.emptyMap();
    }
}
