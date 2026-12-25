package com.abysslauncher.wardrobe.mixin;

import com.abysslauncher.wardrobe.AbyssCosmeticsSync;
import com.abysslauncher.wardrobe.AbyssEmoteWheelScreen;
import com.abysslauncher.wardrobe.AbyssFriendsScreen;
import com.abysslauncher.wardrobe.AbyssWardrobeScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Adds Essential-style quick buttons (Friends w/ live online count, Wardrobe, Emotes)
 * and a Magma player/cosmetics summary card to the Minecraft TitleScreen.
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
    protected TitleScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void abyss$addHomeButtons(CallbackInfo ci) {
        if (this.client != null) {
            AbyssCosmeticsSync.loadLocalManifest(this.client.runDirectory.toPath());
            AbyssFriendsScreen.preloadCounts(this.client.runDirectory.toPath());
        }
        int bx = this.width - 122;
        int online = AbyssFriendsScreen.getCachedOnlineCount();
        String friendsLabel = online > 0 ? "§a● §fFriends (" + online + ")" : "§6✦ §fFriends";

        this.addDrawableChild(ButtonWidget.builder(Text.literal(friendsLabel), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssFriendsScreen(this));
        }).dimensions(bx, 12, 110, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("§6✦ §fWardrobe [K]"), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssWardrobeScreen(this));
        }).dimensions(bx, 36, 110, 20).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal("§6✦ §fEmotes [B]"), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssEmoteWheelScreen(this));
        }).dimensions(bx, 60, 110, 20).build());
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void abyss$renderHomeCard(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        int cardW = 110;
        int cardH = 54;
        int x = this.width - cardW - 12;
        int y = 86;

        context.fill(x, y, x + cardW, y + cardH, 0xCC12090B);
        context.fill(x, y, x + cardW, y + 1, 0xCCFF6B2B);
        context.fill(x, y + cardH - 1, x + cardW, y + cardH, 0x88FF6B2B);
        context.fill(x, y, x + 1, y + cardH, 0x88FF6B2B);
        context.fill(x + cardW - 1, y, x + cardW, y + cardH, 0x88FF6B2B);

        String name = (this.client != null && this.client.getSession() != null)
            ? this.client.getSession().getUsername() : "Player";
        Map<String, String> eq = AbyssCosmeticsSync.getLocalEquipped();
        int eqCount = eq != null ? eq.size() : 0;
        int online = AbyssFriendsScreen.getCachedOnlineCount();
        int offline = AbyssFriendsScreen.getCachedOfflineCount();

        context.drawTextWithShadow(this.textRenderer, Text.literal("§6" + name), x + 6, y + 8, 0xFFFFFFFF);
        context.drawTextWithShadow(this.textRenderer, Text.literal("§73D Items: §e" + eqCount), x + 6, y + 22, 0xFFE2E8F0);
        context.drawTextWithShadow(this.textRenderer, Text.literal("§a" + online + " on §7/ §8" + offline + " off"), x + 6, y + 36, 0xFFCBD5E1);
    }
}
