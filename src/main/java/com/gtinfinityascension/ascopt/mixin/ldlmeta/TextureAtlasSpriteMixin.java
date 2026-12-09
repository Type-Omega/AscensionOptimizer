package com.gtinfinityascension.ascopt.mixin.ldlmeta;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import com.gtinfinityascension.ascopt.compat.ldlib.SpriteMetaHolder;
import com.gtinfinityascension.ascopt.compat.ldlib.SpriteMetaMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(TextureAtlasSprite.class)
public abstract class TextureAtlasSpriteMixin implements SpriteMetaHolder {

    @Unique
    private final SpriteMetaMemo ascopt$ldlMeta = new SpriteMetaMemo();

    @Override
    public SpriteMetaMemo ascopt$ldlMeta() {
        return ascopt$ldlMeta;
    }
}
