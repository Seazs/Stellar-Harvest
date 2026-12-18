package com.stellarharvest.orbit;

import com.stellarharvest.config.ServerConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;

/**
 * Class of a scanned asteroid, rolled when a targeting beacon finishes its scan. It sets how many drones the
 * asteroid holds and how rich it is (multiplier on the power of the drones mining it). Values are in the server
 * config; the enum only fixes the order, the colors and the translation keys.
 */
public enum AsteroidClass {
    FRAGMENT(0x969696, ChatFormatting.GRAY),
    STANDARD(0xE8ECF2, ChatFormatting.WHITE),
    RICH(0x5FE678, ChatFormatting.GREEN),
    MOTHERLODE(0x50AAFF, ChatFormatting.AQUA),
    LEGENDARY(0xFFC428, ChatFormatting.GOLD);

    private static final AsteroidClass[] VALUES = values();

    private final int color;
    private final ChatFormatting chatColor;

    AsteroidClass(int color, ChatFormatting chatColor) {
        this.color = color;
        this.chatColor = chatColor;
    }

    public static AsteroidClass byId(int id) {
        return id >= 0 && id < VALUES.length ? VALUES[id] : STANDARD;
    }

    public int id() {
        return ordinal();
    }

    /** By {@link #key()}, e.g. {@code "rich"}; used by advancement criteria. */
    public static final com.mojang.serialization.Codec<AsteroidClass> CODEC =
            com.mojang.serialization.Codec.STRING.comapFlatMap(key -> {
                for (AsteroidClass c : VALUES) {
                    if (c.key().equals(key)) return com.mojang.serialization.DataResult.success(c);
                }
                return com.mojang.serialization.DataResult.error(() -> "Unknown asteroid class: " + key);
            }, AsteroidClass::key);

    public String key() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** RGB color of the class (scanner frame, glow, terminal). */
    public int color() {
        return color;
    }

    public ChatFormatting chatColor() {
        return chatColor;
    }

    public MutableComponent displayName() {
        return Component.translatable("asteroid_class.stellarharvest." + key()).withStyle(chatColor);
    }

    /** Drones this asteroid can hold. */
    public long capacity() {
        return ServerConfig.get(ServerConfig.CLASS_CAPACITY.get(this));
    }

    /** Multiplier applied to the power of the drones mining this asteroid. */
    public double richness() {
        return ServerConfig.get(ServerConfig.CLASS_RICHNESS.get(this));
    }

    /** Relative chance of rolling this class. */
    public double weight() {
        return ServerConfig.get(ServerConfig.CLASS_WEIGHT.get(this));
    }

    /** True for classes announced with a sound and a chat message. */
    public boolean isRare() {
        return ordinal() >= RICH.ordinal();
    }

    /**
     * Rolls a class. The first asteroid of a resource is never a Fragment, so unlocking never feels bad.
     */
    public static AsteroidClass roll(RandomSource random, boolean firstOfResource) {
        double total = 0;
        for (AsteroidClass c : VALUES) {
            if (!(firstOfResource && c == FRAGMENT)) total += c.weight();
        }
        if (total <= 0) return STANDARD;
        double r = random.nextDouble() * total;
        for (AsteroidClass c : VALUES) {
            if (firstOfResource && c == FRAGMENT) continue;
            r -= c.weight();
            if (r < 0) return c;
        }
        return STANDARD;
    }

    /** Chance of this class in percent, as rolled for a resource that is already unlocked. */
    public double chancePercent() {
        double total = 0;
        for (AsteroidClass c : VALUES) total += c.weight();
        return total <= 0 ? 0 : weight() * 100 / total;
    }
}
