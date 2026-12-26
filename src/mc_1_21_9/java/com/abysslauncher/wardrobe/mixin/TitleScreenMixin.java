package com.abysslauncher.wardrobe.mixin;

import com.abysslauncher.wardrobe.AbyssCosmeticsSync;
import com.abysslauncher.wardrobe.AbyssEmoteWheelScreen;
import com.abysslauncher.wardrobe.AbyssFriendsScreen;
import com.abysslauncher.wardrobe.AbyssPartyScreen;
import com.abysslauncher.wardrobe.AbyssUi;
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
 * Adds a sleek Essential-style Obsidian + Magma Abyss Hub card & quick-launch buttons
 * (Friends, Wardrobe, Party, Emotes) to the Minecraft TitleScreen.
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
        int cardW = 136;
        int x = this.width - cardW - 10;
        int btnW = (cardW - 14) / 2;

        this.addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssFriendsScreen(this));
        }).dimensions(x + 5, 62, btnW, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssWardrobeScreen(this));
        }).dimensions(x + 9 + btnW, 62, btnW, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssPartyScreen(this));
        }).dimensions(x + 5, 84, btnW, 18).build());

        this.addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssEmoteWheelScreen(this));
        }).dimensions(x + 9 + btnW, 84, btnW, 18).build());
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void abyss$renderHomeCard(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        int cardW = 136;
        int cardH = 98;
        int x = this.width - cardW - 10;
        int y = 10;

        // Shadow + Obsidian Magma Hub Card
        context.fill(x - 2, y - 1, x + cardW + 2, y + cardH + 2, 0x77000000);
        context.fill(x, y, x + cardW, y + cardH, 0xEE11090C);
        context.fillGradient(x, y, x + cardW, y + 2, AbyssUi.ACCENT_RED, AbyssUi.ACCENT_GOLD);
        AbyssUi.drawBorder(context, x, y, cardW, cardH, 0xFF3E1E1A);

        String name = (this.client != null && this.client.getSession() != null)
            ? this.client.getSession().getUsername() : "Player";
        Map<String, String> eq = AbyssCosmeticsSync.getLocalEquipped();
        int eqCount = eq != null ? eq.size() : 0;
        int online = AbyssFriendsScreen.getCachedOnlineCount();

        // Player Avatar + Name + Badges
        AbyssUi.drawAvatar(context, this.textRenderer, x + 8, y + 10, 26, name, true, true);
        String disp = name.length() > 13 ? name.substring(0, 12) + "…" : name;
        context.drawTextWithShadow(this.textRenderer, Text.literal("§6" + disp), x + 40, y + 11, AbyssUi.TEXT_WHITE);
        context.drawTextWithShadow(this.textRenderer, Text.literal("§a● " + online + " online §7• §e" + eqCount + " 3D"), x + 40, y + 24, AbyssUi.TEXT_SOFT);
        context.fill(x + 8, y + 43, x + cardW - 8, y + 44, AbyssUi.BORDER_SUBTLE);

        // 4 Custom Styled Quick-Launch Buttons (paint over invisible hitboxes cleanly!)
        int btnW = (cardW - 14) / 2;
        String fLbl = online > 0 ? "§a● §fFriends" : "§fFriends";
        AbyssUi.drawButton(context, this.textRenderer, x + 5, 62, btnW, 18, fLbl,
            AbyssUi.BtnStyle.SECONDARY, AbyssUi.hit(mouseX, mouseY, x + 5, 62, btnW, 18));
        AbyssUi.drawButton(context, this.textRenderer, x + 9 + btnW, 62, btnW, 18, "§6Wardrobe",
            AbyssUi.BtnStyle.PRIMARY, AbyssUi.hit(mouseX, mouseY, x + 9 + btnW, 62, btnW, 18));
        AbyssUi.drawButton(context, this.textRenderer, x + 5, 84, btnW, 18, "§bParty",
            AbyssUi.BtnStyle.CYAN, AbyssUi.hit(mouseX, mouseY, x + 5, 84, btnW, 18));
        AbyssUi.drawButton(context, this.textRenderer, x + 9 + btnW, 84, btnW, 18, "§dEmotes",
            AbyssUi.BtnStyle.SECONDARY, AbyssUi.hit(mouseX, mouseY, x + 9 + btnW, 84, btnW, 18));
    }
}
