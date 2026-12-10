package net.purple_network.simplecities.cities;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Definition shared by every city. Completion is stored on the city, never on a player. */
public record CityQuest(String id, String category, int order, String title, Item item, int amount, int claimReward) {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String CONFIG_PATH = "config/simplecities_quests.json";

    public static final List<CityQuest> ALL = new ArrayList<>();

    public static final StreamCodec<FriendlyByteBuf, CityQuest> STREAM_CODEC = StreamCodec.of(
            (buf, quest) -> {
                ByteBufCodecs.STRING_UTF8.encode(buf, quest.id());
                ByteBufCodecs.STRING_UTF8.encode(buf, quest.category());
                ByteBufCodecs.VAR_INT.encode(buf, quest.order());
                ByteBufCodecs.STRING_UTF8.encode(buf, quest.title());
                ByteBufCodecs.STRING_UTF8.encode(buf, BuiltInRegistries.ITEM.getKey(quest.item()).toString());
                ByteBufCodecs.VAR_INT.encode(buf, quest.amount());
                ByteBufCodecs.VAR_INT.encode(buf, quest.claimReward());
            },
            buf -> new CityQuest(
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.STRING_UTF8.decode(buf),
                    BuiltInRegistries.ITEM.get(ResourceLocation.parse(ByteBufCodecs.STRING_UTF8.decode(buf))),
                    ByteBufCodecs.VAR_INT.decode(buf),
                    ByteBufCodecs.VAR_INT.decode(buf)
            )
    );

    public static void setClientQuests(List<CityQuest> quests) {
        ALL.clear();
        ALL.addAll(quests);
    }

    public static void load(MinecraftServer server) {
        Path configPath = server.getServerDirectory().resolve(CONFIG_PATH);

        if (!Files.exists(configPath)) {
            createDefault(configPath);
        }

        ALL.clear();
        try (Reader reader = Files.newBufferedReader(configPath)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> categoryEntry : root.entrySet()) {
                if (!categoryEntry.getValue().isJsonObject()) continue;
                String category = categoryEntry.getKey();
                JsonObject questsObj = categoryEntry.getValue().getAsJsonObject();

                for (Map.Entry<String, JsonElement> questEntry : questsObj.entrySet()) {
                    if (!questEntry.getValue().isJsonObject()) continue;
                    String id = questEntry.getKey();
                    JsonObject q = questEntry.getValue().getAsJsonObject();

                    int order = q.has("order") ? q.get("order").getAsInt() : 0;
                    String title = q.has("title") ? q.get("title").getAsString() : id;
                    String itemId = q.get("item").getAsString();
                    Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
                    int amount = q.get("amount").getAsInt();
                    int claimReward = q.has("claimReward") ? q.get("claimReward").getAsInt() : 1;

                    ALL.add(new CityQuest(id, category, order, title, item, amount, claimReward));
                }
            }
            LOGGER.info("Loaded {} CityQuests from {}", ALL.size(), configPath);
        } catch (Exception e) {
            LOGGER.error("Failed to load CityQuests from {}", configPath, e);
        }
    }

    private static void createDefault(Path path) {
        JsonObject root = new JsonObject();

        JsonObject fondations = new JsonObject();
        fondations.add("starter_logs", questJson(10, "Bois pour les fondations", Items.OAK_LOG, 64, 1));
        fondations.add("starter_stone", questJson(20, "Pierre de taille", Items.COBBLESTONE, 128, 1));
        root.add("Fondations", fondations);

        JsonObject ravitaillement = new JsonObject();
        ravitaillement.add("food_supply", questJson(10, "Réserves de nourriture", Items.BREAD, 32, 1));
        root.add("Ravitaillement", ravitaillement);

        JsonObject industrie = new JsonObject();
        industrie.add("iron_supply", questJson(10, "Métal pour la ville", Items.IRON_INGOT, 32, 2));
        root.add("Industrie", industrie);

        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path)) {
                new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(root, writer);
            }
        } catch (Exception e) {
            LOGGER.error("Failed to create default CityQuests config at {}", path, e);
        }
    }

    private static JsonObject questJson(int order, String title, Item item, int amount, int claimReward) {
        JsonObject obj = new JsonObject();
        obj.addProperty("order", order);
        obj.addProperty("title", title);
        obj.addProperty("item", BuiltInRegistries.ITEM.getKey(item).toString());
        obj.addProperty("amount", amount);
        obj.addProperty("claimReward", claimReward);
        return obj;
    }

    public static CityQuest byId(String id) {
        return ALL.stream().filter(quest -> quest.id.equals(id)).findFirst().orElse(null);
    }
}
