package com.mcode.littleskin.mixin;

import com.mcode.littleskin.SkinImageFixer;
import net.minecraft.ImageBufferDownload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.awt.image.BufferedImage;

/**
 * 皮肤图片解析入口，在 MITE 裁剪之前修正 slim 手臂。
 *
 * <p>{@code ImageBufferDownload} 只用于皮肤（披风用的是另一个 IImageBuffer 实现），
 * 所以这里不会碰到披风贴图。
 *
 * <p>注入点选在方法头：MITE 自己会把原图拷进一张 64x32 的新图再返回，
 * 我们就地改原图，改完的内容会被它一起拷走。
 */
@Mixin(ImageBufferDownload.class)
public abstract class ImageBufferDownloadMixin {

    @Inject(method = "parseUserSkin", at = @At("HEAD"))
    private void littleskin$fixSlimSkin(BufferedImage image, CallbackInfoReturnable<BufferedImage> cir) {
        SkinImageFixer.fix(image);
    }
}
