package com.stellarharvest.asteroid;

import com.mojang.serialization.Codec;
import com.stellarharvest.StellarHarvest;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** Icon family shown on a targeting beacon (tinted with the asteroid color). */
public enum AsteroidShape implements StringRepresentable {
    ROCK, INGOT, GEM, DUST, MOB, STAR;

    public static final Codec<AsteroidShape> CODEC = StringRepresentable.fromEnum(AsteroidShape::values);
    /** Item property of the targeting beacon selecting the icon model. */
    public static final ResourceLocation ICON_PROPERTY = StellarHarvest.id("shape");

    /** Item property value of this shape; {@code 0} (no target) keeps the default model. */
    public float iconValue() {
        return (ordinal() + 1) / 10f;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
