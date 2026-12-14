package com.typeomega.ascopt.mixin.ldlmeta;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

import com.typeomega.ascopt.compat.ldlib.SpriteMetaHolder;
import com.typeomega.ascopt.compat.ldlib.SpriteMetaMemo;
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
