package com.mcode.littleskin.mixin;

import com.mcode.littleskin.LittleSkinResolver;
import net.minecraft.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 把皮肤 / 披风的下载地址从 Mojang 换成 LittleSkin。
 *
 * <p>原版实现（{@code beu.getSkinUrl} / {@code beu.getCapeUrl}）硬编码了
 * {@code http://skins.minecraft.net/MinecraftSkins/%s.png} 和
 * {@code http://skins.minecraft.net/MinecraftCloaks/%s.png}。
 * 这里在方法头直接返回 LittleSkin 的 URL，后面的下载管线（FishModLoader 的
 * {@code SkinDownloadThread}）会原样使用这个 URL，其它逻辑完全不用动。
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkinUrl", at = @At("HEAD"), cancellable = true)
    private static void littleskin$redirectSkinUrl(String playerName, CallbackInfoReturnable<String> cir) {
        String url = LittleSkinResolver.skinUrl(playerName);
        if (url != null) {
            cir.setReturnValue(url);
        }
    }

    @Inject(method = "getCapeUrl", at = @At("HEAD"), cancellable = true)
    private static void littleskin$redirectCapeUrl(String playerName, CallbackInfoReturnable<String> cir) {
        String url = LittleSkinResolver.capeUrl(playerName);
        if (url != null) {
            cir.setReturnValue(url);
        }
    }
}
