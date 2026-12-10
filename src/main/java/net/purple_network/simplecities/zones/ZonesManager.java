package net.purple_network.simplecities.zones;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.purple_network.simplecities.database.Database;
import net.purple_network.simplecities.database.DatabaseManager;
import net.purple_network.simplecities.database.Row;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.cities.City;
import net.purple_network.simplecities.cities.GuildManager;
import net.purple_network.simplecities.zones.claims.Claim;
import net.purple_network.simplecities.zones.regions.Region;
import net.purple_network.simplecities.zones.regions.RegionsSavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class ZonesManager {
    private final List<Zone> ZONES = new ArrayList<>();
    private MinecraftServer server;

    //Liste des joueurs soumis à l'antigravité
    public static final Map<UUID, Long> LAST_ANTIGRAV_TICK_BY_ENTITY = new HashMap<>();
    public static final Map<UUID, Long> LAST_FULLGRAV_TICK_BY_ENTITY = new HashMap<>();

    public ZonesManager(){
        super();
    }

    public static ZonesManager get(MinecraftServer server) {
        Simplecities.MANAGER.setServer(server);
        return Simplecities.MANAGER;
    }

    public static ZonesManager get() {
        return Simplecities.MANAGER;
    }

    public void tickAllZones(ServerLevel level){
        for (Zone zone : ZONES){
            zone.onTick(level);
        }
    }

    public MinecraftServer getServer() {
        return server;
    }

    public void setServer(MinecraftServer server) {
        this.server = server;
    }

    public void addRegion(Region region) {
        ZONES.add(region);
        if (this.server != null) {
            RegionsSavedData.get(this.server).addRegion(region);
        }
    }

    public void addAntiGravZone(Zone zone){
        ZONES.add(zone);
        if (zone instanceof Region region && this.server != null) {
            RegionsSavedData.get(this.server).addRegion(region);
        }
    }

    public void removeZone(Zone zone){
        ZONES.remove(zone);
        if (zone instanceof Region region && this.server != null) {
            RegionsSavedData.get(this.server).removeRegion(region);
        }
    }

    public List<Zone> getAllZones(){
        return ZONES;
    }

    public List<Region> getAllRegions() {
        List<Region> regions = new ArrayList<>();
        for (Zone zone : ZONES) {
            if (zone instanceof Region region) {
                regions.add(region);
            }
        }
        return regions;
    }

    public List<Claim> getAllClaims() {
        List<Claim> claims = new ArrayList<>();
        for (Zone zone : ZONES) {
            if (zone instanceof Claim claim) {
                claims.add(claim);
            }
        }
        return claims;
    }

    public Zone getAntiGravZoneById(String id){
        for (Zone zone : ZONES){
            if (Objects.equals(zone.getZoneId(), id)) return zone;
        }
        return null;
    }

    @Nullable public Zone getZoneAtPos(BlockPos pos) {
        for (Zone zone : ZONES){
            if (zone.getZone().contains(pos.getX(), pos.getY(), pos.getZ())){
                return zone;
            }
        }
        return null;
    }

    @Nullable public Zone getZoneAtPos(BlockPos pos, ResourceKey<Level> dimension) {
        for (Zone zone : ZONES){
            if (zone instanceof Claim claim && !claim.getLevel().equals(dimension)) {
                continue;
            }
            if (zone instanceof Region region && region.getDimension() != null && !region.getDimension().equals(dimension)) {
                continue;
            }
            if (zone.getZone().contains(pos.getX(), pos.getY(), pos.getZ())){
                return zone;
            }
        }
        return null;
    }

    @Nullable public Claim getClaimAtPos(BlockPos pos, ResourceKey<Level> dimension) {
        for (Zone zone : ZONES){
            if (zone instanceof Claim claim && claim.getLevel().equals(dimension)) {
                if (claim.getZone().contains(pos.getX(), pos.getY(), pos.getZ())){
                    return claim;
                }
            }
        }
        return null;
    }

    // Chargement des Regions depuis le SavedData local du monde
    public void initialiseRegions() {
        if (this.server == null) return;
        RegionsSavedData data = RegionsSavedData.get(this.server);
        for (Region region : data.getRegions()) {
            if (!this.ZONES.contains(region)) {
                this.ZONES.add(region);
            }
        }
    }

    // Initialisation server pour les claims (BDD)
    public void initialiseClaims() {
        syncClaimsWithDB();
    }

    /**
     * Synchronise les claims en mémoire avec la base de données (DB -> mémoire).
     * S'inspire du schéma de synchronisation de GuildManager :
     * 1. On indexe les claims existants en mémoire dans une Map (in_game_id -> Claim).
     * 2. Pour chaque ligne reçue de la table claims :
     *    - Si la zone existe déjà, elle est mise à jour (remplacée dans ZONES).
     *    - Sinon, elle est ajoutée.
     * 3. Les zones restantes qui n'existent plus dans la DB sont supprimées de la mémoire.
     */
    public void syncClaimsWithDB() {
        if (this.server == null || !net.purple_network.simplecities.Registries.DatabaseSetup.isDatabaseReady()) return;
        Database db = DatabaseManager.get().database(net.purple_network.simplecities.Registries.DatabaseSetup.name());

        // Map des claims existants en mémoire (in_game_id -> Claim)
        Map<String, Claim> existingClaims = new HashMap<>();
        for (Zone zone : this.ZONES) {
            if (zone instanceof Claim claim) {
                existingClaims.put(claim.getZoneId(), claim);
            }
        }

        List<Row> rows;
        try {
            rows = db.raw("SELECT guild_uuid, aabb, in_game_id, level, whitelist FROM claims").fetchAll();
        } catch (Exception e) {
            // Si la colonne level n'existe pas encore dans la base, fallback sans cette colonne
            rows = db.raw("SELECT guild_uuid, aabb, in_game_id, whitelist FROM claims").fetchAll();
        }

        for (Row row : rows) {
            String inGameId = row.getString("in_game_id");
            if (inGameId == null) continue;

            List<String> coordsString = Arrays.stream(row.getString("aabb").split(",")).toList();
            List<Integer> cos = coordsString.stream().map(s -> Integer.parseInt(s.trim())).toList();
            AABB aabb = new AABB(cos.get(0), cos.get(1), cos.get(2), cos.get(3), cos.get(4), cos.get(5));

            UUID guildUUID = UUID.fromString(row.getString("guild_uuid"));
            City guild = GuildManager.get(this.server).getGuild(guildUUID);

            // Lecture de la dimension (level)
            String levelStr = null;
            try {
                levelStr = row.getString("level");
            } catch (Exception ignored) {}

            ResourceKey<Level> levelKey = Level.OVERWORLD;
            if (levelStr != null && !levelStr.isBlank()) {
                levelKey = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(levelStr.trim()));
            }

            Claim zone = new Claim(aabb, inGameId, guild, levelKey);

            // Désérialisation de la whitelist JSON si présente
            String whitelistJson = row.getString("whitelist");
            if (whitelistJson != null && !whitelistJson.isBlank()) {
                try {
                    JsonElement jsonElement = JsonParser.parseString(whitelistJson);
                    if (jsonElement.isJsonArray()) {
                        for (JsonElement elem : jsonElement.getAsJsonArray()) {
                            zone.addToWhitelist(UUID.fromString(elem.getAsString()));
                        }
                    }
                } catch (Exception ignored) {
                }
            }

            Claim existing = existingClaims.remove(inGameId);
            if (existing != null) {
                // Zone existante en jeu : mise à jour
                int index = this.ZONES.indexOf(existing);
                if (index != -1) {
                    this.ZONES.set(index, zone);
                } else {
                    this.ZONES.add(zone);
                }
            } else {
                // Nouvelle zone provenant de la DB : ajout
                this.ZONES.add(zone);
            }
        }

        // Ce qui reste dans existingClaims n'existe plus en base de données (claim supprimé)
        for (Claim removedClaim : existingClaims.values()) {
            this.ZONES.remove(removedClaim);
        }
    }

    /**
     * Envoie tous les claims en mémoire vers la table claims de la base de données (mémoire -> DB).
     * Miroir exact de syncGuildsWithDB dans GuildManager :
     * 1. Récupère les IDs existants en base (in_game_id -> zone_id).
     * 2. UPDATE si déjà présent, sinon INSERT.
     * 3. DELETE les lignes qui n'existent plus en jeu.
     */
    public void syncClaimsToDB() {
        if (this.server == null || !net.purple_network.simplecities.Registries.DatabaseSetup.isDatabaseReady()) return;
        Database db = DatabaseManager.get().database(net.purple_network.simplecities.Registries.DatabaseSetup.name());

        Map<String, Integer> existingRows = new HashMap<>(); // in_game_id -> zone_id
        for (Row row : db.raw("SELECT zone_id, in_game_id FROM claims").fetchAll()) {
            existingRows.put(row.getString("in_game_id"), row.getInt("zone_id"));
        }

        for (Zone zone : this.ZONES) {
            if (!(zone instanceof Claim claim)) continue;

            AABB box = claim.getZone();
            String aabbStr = (int) box.minX + "," + (int) box.minY + "," + (int) box.minZ + ","
                    + (int) box.maxX + "," + (int) box.maxY + "," + (int) box.maxZ;
            String guildUuid = claim.getOwner() != null ? claim.getOwner().getGuildId().toString() : null;
            String levelStr = claim.getLevel() != null ? claim.getLevel().location().toString() : "minecraft:overworld";

            JsonArray whitelistArr = new JsonArray();
            for (UUID uuid : claim.getWhitelist()) {
                whitelistArr.add(uuid.toString());
            }
            String whitelistJson = whitelistArr.toString();

            Integer rowId = existingRows.remove(claim.getZoneId());
            if (rowId != null) {
                db.raw("UPDATE claims SET aabb = ?, guild_uuid = ?, level = ?, whitelist = ? WHERE zone_id = ?",
                        aabbStr, guildUuid, levelStr, whitelistJson, rowId).executeUpdate();
            } else {
                db.raw("INSERT INTO claims (aabb, in_game_id, guild_uuid, level, whitelist) VALUES (?, ?, ?, ?, ?)",
                        aabbStr, claim.getZoneId(), guildUuid, levelStr, whitelistJson).executeUpdate();
            }
        }

        // Ce qui reste n'existe plus en jeu (claim supprimé)
        for (int rowId : existingRows.values()) {
            db.raw("DELETE FROM claims WHERE zone_id = ?", rowId).executeUpdate();
        }
    }
}
