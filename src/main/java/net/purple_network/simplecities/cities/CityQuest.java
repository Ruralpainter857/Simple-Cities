package net.purple_network.simplecities.cities;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/** Definition shared by every city. Completion is stored on the city, never on a player. */
public record CityQuest(String id, String category, int order, String title, Item item, int amount, int claimReward) {
    public static final List<CityQuest> ALL = List.of(
            new CityQuest("starter_logs", "Fondations", 10, "Bois pour les fondations", Items.OAK_LOG, 64, 1),
            new CityQuest("starter_stone", "Fondations", 20, "Pierre de taille", Items.COBBLESTONE, 128, 1),
            new CityQuest("food_supply", "Ravitaillement", 10, "Réserves de nourriture", Items.BREAD, 32, 1),
            new CityQuest("iron_supply", "Industrie", 10, "Métal pour la ville", Items.IRON_INGOT, 32, 2)
    );

    public static CityQuest byId(String id) {
        return ALL.stream().filter(quest -> quest.id.equals(id)).findFirst().orElse(null);
    }
}
