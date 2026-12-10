package net.purple_network.simplecities.cities;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.purple_network.simplecities.database.Database;
import net.purple_network.simplecities.database.DatabaseManager;
import net.purple_network.simplecities.database.Row;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

public class GuildManager {

    private static final Map<MinecraftServer, GuildManager> INSTANCES = new WeakHashMap<>();

    private final Map<UUID, City> guilds = new HashMap<>();
    private final Map<UUID, UUID> playerGuildMap = new HashMap<>(); // playerId → guildId
    private final Map<UUID, UUID> pendingInvites = new HashMap<>(); // playerId → guildId

    // Gestion multi-serveur : instances en mémoire par MinecraftServer, données synchronisées avec BDD
    public static synchronized GuildManager get(MinecraftServer server) {
        if (server == null) {
            throw new IllegalArgumentException("MinecraftServer cannot be null when accessing GuildManager");
        }
        return INSTANCES.computeIfAbsent(server, s -> new GuildManager());
    }

    public static synchronized void removeServer(MinecraftServer server) {
        INSTANCES.remove(server);
    }

    public City createGuild(MinecraftServer server, String name, String tag, UUID leaderId, String leaderName, int color) throws IOException {
        City guild = new City(UUID.randomUUID(), name, tag, color);
        GuildRank chief = new GuildRank("Chef",-1,
                new GuildPermissions(), true);
        guild.addMember(new GuildMember(leaderId, leaderName, chief)); //L'owner doit pouvoir bypass toutes les perms sinon nope
        guild.addRank(chief);
        guild.addRank(guild.getDefaultGuildRank());
        //Path image = TagGenerator.generateImage(server, name.replace(' ', '_'), tag, color);
        guilds.put(guild.getGuildId(), guild);
        playerGuildMap.put(leaderId, guild.getGuildId());
        setDirty();
        return guild;
    }

    public City getGuildByPlayer(UUID playerId) {
        UUID guildId = playerGuildMap.get(playerId);
        return guildId != null ? guilds.get(guildId) : null;
    }
    @Nullable
    public City getGuildByName(String name) {
        for (City city : guilds.values()){
            if (city.getName().equals(name)) return city;
        }
        return null;
    }

    public City getGuild(UUID guildId) {
        return guilds.get(guildId);
    }

    public City getGuildAtChunk(int chunkX, int chunkZ, ResourceKey<Level> dim) {
        return guilds.values().stream()
            .filter(g -> g.hasClaim(chunkX, chunkZ, dim))
            .findFirst()
            .orElse(null);
    }

    public void invitePlayer(UUID targetId, UUID guildId) {
        pendingInvites.put(targetId, guildId);
        setDirty();
    }
    public void removePlayer(UUID target, City guild){
        playerGuildMap.remove(target);
        GuildMember member = guild.getMember(target);
        if (member != null) {
            guild.removeMember(member);
        }
        if (guild.getMembers().isEmpty()) {
            guilds.remove(guild.getGuildId());
        }
        setDirty();
    }

    public void deleteGuild(City guild){
        for (GuildMember member : guild.getMembers()) {
            playerGuildMap.remove(member.playerId());
        }
        guilds.remove(guild.getGuildId());
        setDirty();
    }

    public boolean setMemberRank(UUID targetId, GuildRank rank) {
        City guild = getGuildByPlayer(targetId);
        if (guild == null) {
            return false;
        }
        guild.setRank(targetId, rank);
        setDirty();
        return true;
    }

    public boolean acceptInvite(UUID playerId, String playerName) {
        if (playerGuildMap.containsKey(playerId)) return false;
        UUID guildId = pendingInvites.remove(playerId);
        if (guildId == null) return false;
        City guild = guilds.get(guildId);
        if (guild == null) return false;
        guild.addMember(new GuildMember(playerId, playerName, guild.getDefaultGuildRank()));
        playerGuildMap.put(playerId, guildId);
        setDirty();
        return true;
    }
    public void leaveGuild(UUID playerId, City guild){
        removePlayer(playerId, guild);
        setDirty();
    }
    public void denyInvite(UUID playerId){
        pendingInvites.remove(playerId);
        setDirty();
    }
    public void editGuildInformations(MinecraftServer server, City guild, String newName, String newTag, String discord, String forms, boolean enableRecruiting, String color, String description){
        if (!newName.isEmpty() && guilds.values().stream().noneMatch(g -> !g.getGuildId().equals(guild.getGuildId()) && g.getName().equalsIgnoreCase(newName))) {
            guild.setName(newName);
        }
        if (!newTag.isEmpty() && guilds.values().stream().noneMatch(g -> !g.getGuildId().equals(guild.getGuildId()) && g.getTag().equalsIgnoreCase(newTag))) {
            guild.setTag(newTag);
        }
        if (!discord.isEmpty()) guild.setDiscord(discord);
        if (!forms.isEmpty()) guild.setForms(forms);
        guild.setDescription(description);
        guild.setRecruiting(enableRecruiting);
        
        if (color != null && !color.isBlank()) {
            int hexColor = hexToInt(color, guild.getColor());
            guild.setColor(hexColor);
        }

        if (server != null) {
            try {
                //TagGenerator.updateTag(server, guild.getName().replace(' ', '_'), guild.getTag(), guild.getColor());
            } catch (Exception e) {
                // Ignore texture generation error if assets are missing
            }
        }

        setDirty();
    }
    public static int hexToInt(String hex, int defaultColor) {
        if (hex == null || hex.isBlank()) return defaultColor;
        try {
            String cleanHex = hex.replace("#", "").replace("0x", "").trim();
            return (int) Long.parseLong(cleanHex, 16);
        } catch (Exception e) {
            return defaultColor;
        }
    }

    public void setDirty() {
        // No-op : les guildes ne sont pas sauvegardées via SavedData mais synchronisées via BDD
    }

    public Collection<City> getGuilds() {
        return Collections.unmodifiableCollection(guilds.values());
    }

    public List<Integer> encodeGuildPermissions(GuildPermissions permissions){
        List<Integer> perms = new ArrayList<>();
        for (permissionStatus status : permissions.getPerms()){
            perms.add(switch (status){
                case AUTHORIZED -> 1;
                case UNSET -> 0;
                case BLOCK -> -1;
            });
        }
        return perms;
    }
    public static GuildPermissions decodeGuildPermissions(int[] perms){
        GuildPermissions perm = new GuildPermissions();
        List<permissionStatus> permsAsStatuses = new ArrayList<>();
        for (int permission : perms){
            permsAsStatuses.add(switch (permission){
                case 1 -> permissionStatus.AUTHORIZED;
                case -1 -> permissionStatus.BLOCK;
                default -> permissionStatus.UNSET;
            });
        }
        return perm.setAllPerms(permsAsStatuses);
    }
    // ===================== BASE DE DONNEES =====================
    public void initializeGuilds() {
        if (!net.purple_network.simplecities.Registries.DatabaseSetup.isDatabaseReady()) return;
        Database db = DatabaseManager.get().database(net.purple_network.simplecities.Registries.DatabaseSetup.name());
        List<Row> rows = db.raw("SELECT guild_attributes, bank, members, ranks FROM guilds").fetchAll();
        for (Row row : rows) {
            City guild = guildFromJson(
                    row.getString("guild_attributes"),
                    row.getString("ranks"),
                    row.getString("members"),
                    row.getDouble("bank"));
            guilds.put(guild.getGuildId(), guild);
            for (GuildMember member : guild.getMembers()) {
                playerGuildMap.put(member.playerId(), guild.getGuildId());
            }
        }
    }

    /**
     * Envoie toutes les guildes en memoire vers la table guilds.
     * guild_id est un INT auto-incremente : la guilde est retrouvee via l'UUID stocke
     * dans guild_attributes ($.id), puis mise a jour ou inseree. Les lignes dont la
     * guilde n'existe plus en jeu sont supprimees.
     */
    public void syncGuildsWithDB() {
        if (!net.purple_network.simplecities.Registries.DatabaseSetup.isDatabaseReady()) return;
        Database db = DatabaseManager.get().database(net.purple_network.simplecities.Registries.DatabaseSetup.name());

        Map<String, Integer> existingRows = new HashMap<>(); // guildUUID → guild_id
        for (Row row : db.raw("SELECT guild_id, JSON_UNQUOTE(JSON_EXTRACT(guild_attributes, '$.id')) AS guild_uuid FROM guilds").fetchAll()) {
            existingRows.put(row.getString("guild_uuid"), row.getInt("guild_id"));
        }

        for (City guild : guilds.values()) {
            String attributes = guildAttributesToJson(guild).toString();
            String members = membersToJson(guild).toString();
            String ranks = ranksToJson(guild).toString();
            UUID owner = guild.getMembers().stream()
                    .filter(m -> m.rank().isOwner())
                    .map(GuildMember::playerId)
                    .findFirst()
                    .orElse(null);

            Integer rowId = existingRows.remove(guild.getGuildId().toString());
            if (rowId != null) {
                db.raw("UPDATE guilds SET guild_attributes = ?, owner = ?, bank = ?, members = ?, ranks = ? WHERE guild_id = ?",
                        attributes, owner, guild.getGuildMoney(), members, ranks, rowId).executeUpdate();
            } else {
                db.raw("INSERT INTO guilds (guild_attributes, owner, bank, members, ranks) VALUES (?, ?, ?, ?, ?)",
                        attributes, owner, guild.getGuildMoney(), members, ranks).executeUpdate();
            }
        }

        // Ce qui reste n'existe plus en jeu (guilde dissoute)
        for (int rowId : existingRows.values()) {
            db.raw("DELETE FROM guilds WHERE guild_id = ?", rowId).executeUpdate();
        }
    }

    // ----- City → JSON (meme contenu que la sauvegarde NBT) -----

    private static JsonObject guildAttributesToJson(City guild) {
        JsonObject json = new JsonObject();
        json.addProperty("id", guild.getGuildId().toString());
        json.addProperty("name", guild.getName());
        json.addProperty("tag", guild.getTag());
        json.addProperty("color", guild.getColor());
        json.addProperty("discord", guild.getDiscord());
        json.addProperty("forms", guild.getForms());
        json.addProperty("description", guild.getDescription());
        json.addProperty("isRecruiting", guild.isRecruiting());
        json.addProperty("availableClaims", guild.getAvailableClaims());
        JsonArray completedQuests = new JsonArray();
        for (String questId : guild.getCompletedQuestIds()) completedQuests.add(questId);
        json.add("completedQuests", completedQuests);

        JsonArray history = new JsonArray();
        for (GuildBankTransaction transaction : guild.getBankHistory()) {
            JsonObject t = new JsonObject();
            t.addProperty("actor", transaction.actor());
            t.addProperty("amount", transaction.amount());
            t.addProperty("deposit", transaction.deposit());
            t.addProperty("reason", transaction.reason());
            t.addProperty("timestamp", transaction.timestamp());
            history.add(t);
        }
        json.add("bankHistory", history);

        JsonArray claims = new JsonArray();
        for (GuildClaim claim : guild.getClaims()) {
            JsonObject c = new JsonObject();
            c.addProperty("chunkX", claim.chunkX());
            c.addProperty("chunkZ", claim.chunkZ());
            c.addProperty("dimension", claim.dimension().location().toString());
            c.addProperty("spikePos", claim.spikePos().asLong());
            c.addProperty("claimTime", claim.claimTime());
            claims.add(c);
        }
        json.add("claims", claims);

        JsonArray warps = new JsonArray();
        for (GuildWarp warp : guild.getWarps()) {
            JsonObject w = new JsonObject();
            w.addProperty("blockPos", warp.blockPos().asLong());
            w.addProperty("dimension", warp.dimension().location().toString());
            w.addProperty("rank", warp.rank() == null ? "" : warp.rank().getRankName());
            w.addProperty("name", warp.name());
            w.addProperty("public", warp.isPublic());
            warps.add(w);
        }
        json.add("warps", warps);
        if (guild.getCityWarp() != null) {
            GuildWarp warp = guild.getCityWarp();
            JsonObject w = new JsonObject();
            w.addProperty("blockPos", warp.blockPos().asLong());
            w.addProperty("dimension", warp.dimension().location().toString());
            json.add("cityWarp", w);
        }
        return json;
    }

    private static JsonArray membersToJson(City guild) {
        JsonArray members = new JsonArray();
        for (GuildMember member : guild.getMembers()) {
            JsonObject m = new JsonObject();
            m.addProperty("uuid", member.playerId().toString());
            m.addProperty("name", member.playerName());
            m.addProperty("rank", member.rank().getRankName());
            members.add(m);
        }
        return members;
    }

    private static JsonArray ranksToJson(City guild) {
        JsonArray ranks = new JsonArray();
        for (GuildRank rank : guild.getGuildRanks()) {
            JsonObject r = new JsonObject();
            r.addProperty("name", rank.getRankName());
            r.addProperty("pos", rank.getPosition());
            r.addProperty("is_owner", rank.isOwner());
            JsonArray perms = new JsonArray();
            for (permissionStatus status : rank.getRankPerms().getPerms()) {
                perms.add(switch (status) {
                    case AUTHORIZED -> 1;
                    case UNSET -> 0;
                    case BLOCK -> -1;
                });
            }
            r.add("perms", perms);
            ranks.add(r);
        }
        return ranks;
    }

    // ----- JSON → City -----

    private static City guildFromJson(String attributesJson, String ranksJson, String membersJson, double bank) {
        JsonObject attributes = JsonParser.parseString(attributesJson).getAsJsonObject();
        City guild = new City(
                UUID.fromString(attributes.get("id").getAsString()),
                attributes.get("name").getAsString(),
                attributes.get("tag").getAsString(),
                attributes.get("color").getAsInt());

        guild.setDiscord(attributes.has("discord") ? attributes.get("discord").getAsString() : "");
        guild.setForms(attributes.has("forms") ? attributes.get("forms").getAsString() : "");
        guild.setDescription(attributes.has("description") ? attributes.get("description").getAsString() : "");
        guild.setRecruiting(attributes.has("isRecruiting") && attributes.get("isRecruiting").getAsBoolean());
        if (attributes.has("completedQuests")) {
            for (JsonElement quest : attributes.getAsJsonArray("completedQuests")) {
                CityQuest definition = CityQuest.byId(quest.getAsString());
                if (definition != null) guild.completeQuest(definition);
            }
        }
        // The saved counter is authoritative; it naturally supports future reward rebalancing.
        if (attributes.has("availableClaims")) guild.setAvailableClaims(attributes.get("availableClaims").getAsInt());
        guild.setGuildMoney(bank);

        List<GuildBankTransaction> history = new ArrayList<>();
        for (JsonElement e : attributes.getAsJsonArray("bankHistory")) {
            JsonObject t = e.getAsJsonObject();
            history.add(new GuildBankTransaction(
                    t.get("actor").getAsString(),
                    t.get("amount").getAsDouble(),
                    t.get("deposit").getAsBoolean(),
                    t.get("reason").getAsString(),
                    t.get("timestamp").getAsLong()));
        }
        if (!history.isEmpty()) {
            guild.setBankHistory(history);
        }

        // Ranks avant membres et warps : ils sont referencés par leur nom
        for (JsonElement e : JsonParser.parseString(ranksJson).getAsJsonArray()) {
            JsonObject r = e.getAsJsonObject();
            JsonArray permsArray = r.getAsJsonArray("perms");
            int[] perms = new int[permsArray.size()];
            for (int i = 0; i < perms.length; i++) {
                perms[i] = permsArray.get(i).getAsInt();
            }
            guild.addRank(new GuildRank(
                    r.get("name").getAsString(),
                    r.get("pos").getAsInt(),
                    decodeGuildPermissions(perms),
                    r.get("is_owner").getAsBoolean()));
        }
        guild.normalizeRankPositions();

        for (JsonElement e : JsonParser.parseString(membersJson).getAsJsonArray()) {
            JsonObject m = e.getAsJsonObject();
            GuildRank rank = guild.getRankFromName(m.get("rank").getAsString());
            if (rank == null) {
                rank = guild.getDefaultGuildRank();
            }
            guild.addMember(new GuildMember(
                    UUID.fromString(m.get("uuid").getAsString()),
                    m.get("name").getAsString(),
                    rank));
        }

        for (JsonElement e : attributes.getAsJsonArray("claims")) {
            JsonObject c = e.getAsJsonObject();
            guild.addClaim(new GuildClaim(
                    c.get("chunkX").getAsInt(),
                    c.get("chunkZ").getAsInt(),
                    dimensionKey(c.get("dimension").getAsString()),
                    BlockPos.of(c.get("spikePos").getAsLong()),
                    c.get("claimTime").getAsLong()));
        }

        for (JsonElement e : attributes.getAsJsonArray("warps")) {
            JsonObject w = e.getAsJsonObject();
            GuildRank warpRank = w.has("rank") ? guild.getRankFromName(w.get("rank").getAsString()) : null;
            if (warpRank == null) {
                warpRank = w.has("public") && w.get("public").getAsBoolean() ? null : guild.getDefaultGuildRank();
            }
            guild.addOrUpdateWarp(new GuildWarp(
                    BlockPos.of(w.get("blockPos").getAsLong()),
                    dimensionKey(w.get("dimension").getAsString()),
                    warpRank,
                    w.get("name").getAsString(),
                    w.has("public") && w.get("public").getAsBoolean()));
        }
        if (attributes.has("cityWarp")) {
            JsonObject w = attributes.getAsJsonObject("cityWarp");
            guild.setCityWarp(new GuildWarp(BlockPos.of(w.get("blockPos").getAsLong()),
                    dimensionKey(w.get("dimension").getAsString()), null, "Ville", true));
        }
        return guild;
    }

    private static ResourceKey<Level> dimensionKey(String dimension) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimension));
    }
}
