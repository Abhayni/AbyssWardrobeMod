package com.abysslauncher.wardrobe.mixin;

import com.abysslauncher.wardrobe.AbyssFriendsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a "Friend Worlds" quick button to the Multiplayer screen so players can jump
 * straight to friend-hosted worlds, invites, and online statuses.
 */
@Mixin(MultiplayerScreen.class)
public abstract class MultiplayerScreenMixin extends Screen {
    protected MultiplayerScreenMixin(Text title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void abyss$addFriendWorldsButton(CallbackInfo ci) {
        int online = AbyssFriendsScreen.getCachedOnlineCount();
        String label = online > 0 ? "§a● §fFriend Worlds (" + online + ")" : "§6✦ §fFriend Worlds";
        this.addDrawableChild(ButtonWidget.builder(Text.literal(label), btn -> {
            if (this.client != null) this.client.setScreen(new AbyssFriendsScreen(this));
        }).dimensions(this.width - 134, 6, 124, 20).build());
    }
}
