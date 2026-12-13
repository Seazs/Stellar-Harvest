package com.stellarharvest.config;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class CommonConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> PREFERRED_NAMESPACES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        PREFERRED_NAMESPACES = b.comment(
                        "When an asteroid output is a tag with several items, the first item whose mod id",
                        "appears earliest in this list is produced.")
                .defineListAllowEmpty("preferredNamespaces",
                        List.of("minecraft", "alltheores", "allthemodium", "mekanism", "thermal", "create",
                                "immersiveengineering", "ae2"),
                        () -> "", o -> o instanceof String);
        SPEC = b.build();
    }

    private CommonConfig() {}

    public static List<? extends String> preferredNamespaces() {
        try {
            return PREFERRED_NAMESPACES.get();
        } catch (IllegalStateException e) {
            return PREFERRED_NAMESPACES.getDefault();
        }
    }
}
