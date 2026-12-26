package com.abysslauncher.wardrobe.mixin;

import com.abysslauncher.wardrobe.AbyssFriendsScreen;
import com.abysslauncher.wardrobe.AbyssUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a sleek Magma-styled "Friend Worlds" quick button to the Multiplayer screen.
 */
@Mixin(MultiplayerScreen.class)
public abstract class MultiplayerScreenMixin extends Screen {
    protected MultiplayerScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void abyss$addFriendWorldsButton(CallbackInfo ci) {
        this.addDrawableChild(ButtonWidget.builder(Text.literal(""), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssFriendsScreen(this));
        }).dimensions(this.width - 134, 6, 124, 20).build());
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void abyss$renderFriendWorldsButton(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        int x = this.width - 134;
        int y = 6;
        int online = AbyssFriendsScreen.getCachedOnlineCount();
        String label = online > 0 ? "§a● §fFriend Worlds (" + online + ")" : "§6✦ §fFriend Worlds";
        AbyssUi.drawButton(context, this.textRenderer, x, y, 124, 20, label,
            AbyssUi.BtnStyle.ACTIVE, AbyssUi.hit(mouseX, mouseY, x, y, 124, 20));
    }
}
