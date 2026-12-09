package com.gtinfinityascension.ascopt.mixin.ldlmeta;

import com.lowdragmc.lowdraglib.client.model.ModelFactory;
import com.lowdragmc.lowdraglib.client.model.custommodel.LDLMetadataSection;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

import com.gtinfinityascension.ascopt.compat.ldlib.SpriteMetaHolder;
import com.gtinfinityascension.ascopt.compat.ldlib.SpriteMetaMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// EN: LDLib builds a new "textures/<path>.png" ResourceLocation for every quad of a connected model just to look up a
// map keyed by it (~13-15 GB allocated per 90 s on the reference factory, measured with JFR). A sprite's name never
// changes and LDLib's map only changes through clearCache(), so the answer is kept on the sprite itself and dropped
// when clearCache() runs. @Overwrite, not a cancellable @Inject: that would allocate a CallbackInfoReturnable per call.
// PT: O LDLib monta um ResourceLocation "textures/<caminho>.png" novo para cada quad de modelo conectado só para
// consultar um mapa (~13-15 GB alocados em 90 s na fábrica de referência, medido com JFR). O nome do sprite nunca muda
// e o mapa do LDLib só muda via clearCache(), então a resposta fica no próprio sprite e é descartada no clearCache().
// @Overwrite e não @Inject cancelável, que alocaria um CallbackInfoReturnable por chamada.
// ZH: LDLib 为连接模型的每个四边形都新建一个 "textures/<path>.png" ResourceLocation，只为查询以它为键的映射
// （JFR 测得参考工厂每 90 秒约分配 13-15 GB）。精灵名称不会变，LDLib 的映射只在 clearCache() 时改变，
// 因此结果保存在精灵本身上，clearCache() 时作废。使用 @Overwrite 而非可取消的 @Inject，后者每次调用都会分配 CallbackInfoReturnable。
@Mixin(value = LDLMetadataSection.class, remap = false)
public abstract class LDLMetadataSectionMixin {

    @Shadow
    public static LDLMetadataSection getMetadata(ResourceLocation res) {
        throw new AssertionError();
    }

    @Shadow
    public static ResourceLocation spriteToAbsolute(ResourceLocation sprite) {
        throw new AssertionError();
    }

    /**
     * @author ascopt
     * @reason memoize the metadata per sprite instead of building a ResourceLocation per quad
     */
    @Overwrite
    public static LDLMetadataSection getMetadata(TextureAtlasSprite sprite) {
        SpriteMetaMemo memo = ((SpriteMetaHolder) sprite).ascopt$ldlMeta();
        return memo.get(() -> getMetadata(spriteToAbsolute(sprite.contents().name())));
    }

    /**
     * @author ascopt
     * @reason same lookup as getMetadata(TextureAtlasSprite)
     */
    @Overwrite
    public static boolean isEmissive(TextureAtlasSprite sprite) {
        return getMetadata(sprite).emissive;
    }

    /**
     * @author ascopt
     * @reason same lookup as getMetadata(TextureAtlasSprite)
     */
    @Overwrite
    public static TextureAtlasSprite getConnection(TextureAtlasSprite sprite) {
        LDLMetadataSection meta = getMetadata(sprite);
        return meta.connection == null ? null : ModelFactory.getBlockSprite(meta.connection);
    }

    @Inject(method = "clearCache", at = @At("TAIL"))
    private static void ascopt$invalidateSpriteMemos(CallbackInfo ci) {
        SpriteMetaMemo.invalidateAll();
    }
}
