# Abyss Wardrobe (Fabric Client Mod)

Essential-style **in-game Skin & Abyss Cape swapper** built specifically for **Abyss Launcher** (Android & PC) by **Abhay (@Abhayni)**.

## Features
- Renders your launcher's active **Skin & Abyss Cape** right inside Minecraft (`AbstractClientPlayerEntity#getSkinTextures`).
- Press **`K`** (or click **`✦ Wardrobe`** in the Pause Menu) to open the live cosmic Wardrobe GUI with a **3D rotating player preview**.
- Swap **Capes** (`Launcher Cape`, `Abyss Void`, `Neon Rift`, `Cyber Cyan`, `Crimson Core`, `Emerald Pulse`, `Off`, or custom PNGs in `abyss_wardrobe/capes/`).
- Swap **Skins** (`Default`, `Launcher Skin`, or custom PNGs in `abyss_wardrobe/skins/`).
- Compatible with **Sodium**, **Lithium**, **ImmediatelyFast**, **EntityCulling**, and **WaveyCapes**!
- Client-side rendering: works in singleplayer & multiplayer immediately (other players on Mojang/Hypixel servers only see Mojang-verified textures unless a shared network mod/backend is used).

## Auto-Sync Directory (`<gameDir>/abyss_wardrobe/`)
Both Abyss Launcher Android & PC automatically sync:
- `active_skin.png`
- `active_cape.png`
- `config.json`

## License
GPL-3.0
