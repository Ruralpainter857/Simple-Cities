package net.purple_network.simplecities;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

import java.util.ArrayList;
import java.util.List;

public class ServerConfig {

    public static final ServerConfig CONFIG;
    public static final ModConfigSpec CONFIG_SPEC;

    static {
        Pair<ServerConfig, ModConfigSpec> pair =
                new ModConfigSpec.Builder().configure(ServerConfig::new);

        CONFIG = pair.getLeft();
        CONFIG_SPEC = pair.getRight();
    }

    // Configuration values
    public final ModConfigSpec.ConfigValue<String> ZDBPW;
    public final ModConfigSpec.ConfigValue<String> URL;
    public final ModConfigSpec.ConfigValue<String> NAME;
    public final ModConfigSpec.ConfigValue<String> USERNAME;
    public final ModConfigSpec.IntValue baseMoney;
    public final ModConfigSpec.ConfigValue<Integer> port;
    public final ModConfigSpec.ConfigValue<List<? extends String>> bannedWords;

    private ServerConfig(ModConfigSpec.Builder builder) {

        builder.push("cities");

        ZDBPW = builder.comment("DB password").define("ZDBPW", "123456");

        URL = builder.comment("DB URL").define("URL", "localhost");
        NAME = builder.comment("DB NAME").define("NAME", "simplecities_data");

        USERNAME = builder.comment("DB USERNAME").define("USERNAME", "simplecities");

        port = builder.comment("Port of the server").define("port", 3306);

        baseMoney = builder
                .comment("Departure amount of money")
                .defineInRange("basemoney", 500, 1, 10000);
        bannedWords = builder.comment("A list of items to log on common setup.")
                .defineListAllowEmpty("items", List.of("Fiouze", "Fuze", "FuzeIII"), () -> "", ServerConfig::validateItemName);

        builder.pop();

        builder.push("general");


        builder.pop();


    }
    private static boolean validateItemName(final Object obj) {
        return obj instanceof String;
    }
}
