package net.purple_network.simplecities.cities;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

public class GuildConfig {
    private static Item requiredItem = Items.GOLD_INGOT;
    private static int requiredAmount = 32;

    public static void load(MinecraftServer server) {
        Path configPath = server.getServerDirectory().resolve("config/ytermod_guild.json");

        if (!Files.exists(configPath)) {
            createDefault(configPath);
            return;
        }

        try (Reader reader = Files.newBufferedReader(configPath)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            String itemId = json.get("creation_item").getAsString();
            requiredAmount = json.get("creation_amount").getAsInt();
            requiredItem = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
        } catch (Exception e) {
            // log erreur
        }
    }

    private static void createDefault(Path path) {
        JsonObject json = new JsonObject();
        json.addProperty("creation_item", "ytermod:purple_astralis");
        json.addProperty("creation_amount", 1);
        try {
            Files.createDirectories(path.getParent());
            try (java.io.Writer writer = Files.newBufferedWriter(path)) {
                new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(json, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Item getRequiredItem() { return requiredItem; }
    public static int getRequiredAmount() { return requiredAmount; }
}