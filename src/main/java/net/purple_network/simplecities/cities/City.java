package net.purple_network.simplecities.cities;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.purple_network.simplecities.GsonHelper;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class City {
    private final UUID guildId;
    private String name;
    private String tag;           // ex: [TAG]
    private int color;
    private List<GuildMember> members;
    private List<GuildWarp> warps;
    private GuildWarp cityWarp;
    private final Set<String> completedQuestIds = new HashSet<>();
    private int availableClaims;
    private final List<GuildClaim> claims = new ArrayList<>();
    private final List<UUID> pendingInvites = new ArrayList<>();
    private final GuildRank defaultGuildRank;
    private List<GuildRank> guildRanks;
    private boolean isRecruiting;
    private String discord;
    private String forms;
    private String description;
    /** Names only are sufficient for the guild GUI; positions stay server-side. */
    private List<String> publicWarpNames = new ArrayList<>();
    private List<String> privateWarpNames = new ArrayList<>();


    private double guildMoney;
    /** Historique de la banque, du plus recent au plus ancien. */
    private List<GuildBankTransaction> bankHistory;

    public City(UUID guildId, String name, String tag, int color) {
        this.guildId = guildId;
        this.members = new ArrayList<>();
        this.warps = new ArrayList<>();
        this.availableClaims = 0;
        this.name = name;
        this.tag = tag;
        this.color = color;
        this.guildMoney = 100;
        this.bankHistory = new ArrayList<>();
        this.bankHistory.add(GuildBankTransaction.deposit("Console", 100.0D, "Fondation de la guilde"));
        this.defaultGuildRank = new GuildRank("Recrue",0, new GuildPermissions(), false);
        this.guildRanks = new ArrayList<>();
        this.isRecruiting = false;
        this.discord = "";
        this.forms = "";
        this.description = "";
    }
    public static City fromJsonFile(String json) {
        return GsonHelper.getGson().fromJson(json, City.class);
    }
    public String toJsonFile() {
        return GsonHelper.getGson().toJson(this);
    }
    public static City fromCodecForGuildGui(
            String guildId,
            String name,
            String tag,
            int color,
            List<GuildMember> guildMembers,
            double guildMoney,
            List<GuildBankTransaction> bankHistory,
            String discord,
            String forms,
            Boolean isRecruiting,
            List<GuildRank> guildRanks,
            List<String> completedQuestIds,
            int availableClaims,
            String description,
            List<String> publicWarpNames,
            List<String> privateWarpNames
    ){
        City guild = new City(UUID.fromString(guildId), name, tag, color);
        guild.applyGuildData(guildMembers, guildRanks, discord, forms, guildMoney, isRecruiting, bankHistory);
        guild.completedQuestIds.addAll(completedQuestIds);
        guild.availableClaims = availableClaims;
        guild.description = description;
        guild.publicWarpNames = publicWarpNames;
        guild.privateWarpNames = privateWarpNames;
        return guild;
    }


    public static final Codec<City> CODEC_FOR_GUI =
            RecordCodecBuilder.create(guildInstance -> guildInstance.group(
                    Codec.STRING.fieldOf("guildId")
                            .forGetter(City::getGuildIdAsString),
                    Codec.STRING.fieldOf("name")
                            .forGetter(City::getName),
                    Codec.STRING.fieldOf("tag")
                            .forGetter(City::getTag),
                    Codec.INT.fieldOf("color")
                            .forGetter(City::getColor),
                    Codec.list(GuildMember.CODEC)
                            .fieldOf("guildMembers")
                            .forGetter(City::getMembers),
                    Codec.DOUBLE.fieldOf("guildMoney")
                            .forGetter(City::getGuildMoney),
                    Codec.list(GuildBankTransaction.CODEC).fieldOf("bankHistory")
                            .forGetter(City::getBankHistory),
                    Codec.STRING.fieldOf("discord")
                            .forGetter(City::getDiscord),
                    Codec.STRING.fieldOf("forms")
                            .forGetter(City::getForms),
                    Codec.BOOL.fieldOf("isRecruiting")
                            .forGetter(City::isRecruiting),
                    Codec.list(GuildRank.CODEC).fieldOf("guildRanks")
                            .forGetter(City::getGuildRanks),
                    Codec.list(Codec.STRING).fieldOf("completedQuestIds").forGetter(City::getCompletedQuestIds),
                    Codec.INT.fieldOf("availableClaims").forGetter(City::getAvailableClaims)
                    ,Codec.STRING.fieldOf("description").forGetter(City::getDescription)
                    ,Codec.list(Codec.STRING).fieldOf("publicWarpNames").forGetter(City::getPublicWarpNames)
                    ,Codec.list(Codec.STRING).fieldOf("privateWarpNames").forGetter(City::getPrivateWarpNames)
                    ).apply(guildInstance, City::fromCodecForGuildGui)
            );


    public void applyGuildData(
            List<GuildMember> members,
            List<GuildRank> ranks,
            String discord,
            String forms,
            double guildMoney,
            boolean isRecruiting,
            List<GuildBankTransaction> bankHistory
    ){
        this.members = members;
        this.guildRanks = ranks;
        this.discord = discord;
        this.forms = forms;
        this.guildMoney = guildMoney;
        this.isRecruiting = isRecruiting;
        this.bankHistory = new ArrayList<>(bankHistory);
    }


    public SuggestionProvider<CommandSourceStack> RANK_SUGGESTIONS = (ctx, builder) -> {
        for (GuildRank rank : this.guildRanks) {
            builder.suggest(rank.name());
        }
        return builder.buildFuture();
    };



    public boolean isRecruiting() {
        return this.isRecruiting;
    }
    public void setRecruiting(boolean bo){
        this.isRecruiting = bo;
    }

    public String getDiscord() {
        return this.discord;
    }

    public String getForms() {
        return this.forms;
    }

    public void setDiscord(String discord) {
        this.discord = discord;
    }

    public void setForms(String forms) {
        this.forms = forms;
    }
    public String getDescription() { return description; }
    public void setDescription(String description) {
        this.description = description == null ? "" : java.text.Normalizer.normalize(description, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replaceAll("[^\\x20-\\x7E]", "");
    }

    public boolean isMember(UUID playerId) {
        for(GuildMember member : this.members){
            if(member.playerId().equals(playerId)){
                return true;
            }
        }
        return false;
    }
    public GuildRank getRank(UUID playerId) {
        for(GuildMember member : this.members){
            if(member.playerId().equals(playerId)){
                return getCanonicalRank(member.rank());
            }
        }
        return null;
    }
    public void setRank(UUID playerId, GuildRank rank){
        GuildMember target = getMember(playerId);
        /*if(rank.isOwner()){
            for(GuildMember member : this.members){
                if(member.rank().isOwner() && !member.playerId().equals(playerId)){
                    this.removeMember();
                }
            }
        }*/
        target.setRank(rank);
    }

    public boolean addMoneyToBank(double amount, String initier, String reason) {
        if (amount <= 0.0D) {
            return false;
        }
        this.guildMoney += amount;
        pushTransaction(GuildBankTransaction.deposit(initier, amount, reason));
        return true;
    }

    public boolean withdrawMoneyFromBank(double amount, String initier, String reason) {
        if (amount <= 0.0D || this.guildMoney < amount) {
            return false;
        }
        this.guildMoney -= amount;
        pushTransaction(GuildBankTransaction.withdrawal(initier, amount, reason));
        return true;
    }

    /** Ajoute une entree en tete et limite la taille de l'historique. */
    public void pushTransaction(GuildBankTransaction transaction) {
        this.bankHistory.addFirst(transaction);
        while (this.bankHistory.size() > GuildBankTransaction.MAX_HISTORY) {
            this.bankHistory.removeLast();
        }
    }

    /** Historique de la banque, du plus recent au plus ancien. */
    public List<GuildBankTransaction> getBankHistory() {
        return this.bankHistory;
    }

    public void setBankHistory(List<GuildBankTransaction> history) {
        this.bankHistory = new ArrayList<>(history);
    }
    public double getGuildMoney(){
        return this.guildMoney;
    }

    public void setRank(GuildMember member, GuildRank rank){
        member.setRank(rank);
    }
    public GuildMember getMember(UUID playerId){
        for(GuildMember member : this.members){
            if(member.playerId().equals(playerId)){
                return member;
            }
        }
        return null;
    }
    public boolean hasClaim(int chunkX, int chunkZ, ResourceKey<Level> dim) {
        for(GuildClaim claim : this.claims){
            if (claim.chunkX() == chunkX && claim.chunkZ() == chunkZ && claim.dimension().equals(dim)) {
                return true;
            }
        }
        return false;
    }
    public void addClaim(GuildClaim claim) {
        this.claims.addLast(claim);
    }
    public int getAvailableClaims() { return availableClaims; }
    public boolean consumeAvailableClaim() {
        if (availableClaims <= 0) return false;
        availableClaims--;
        return true;
    }
    public void addAvailableClaims(int amount) { availableClaims += Math.max(0, amount); }
    public void setAvailableClaims(int amount) { availableClaims = Math.max(0, amount); }
    public List<String> getCompletedQuestIds() { return List.copyOf(completedQuestIds); }
    public boolean isQuestCompleted(String questId) { return completedQuestIds.contains(questId); }
    public boolean completeQuest(CityQuest quest) {
        if (quest == null || !completedQuestIds.add(quest.id())) return false;
        addAvailableClaims(quest.claimReward());
        return true;
    }
    public void removeClaim(ServerPlayer player) {
        int chunkX = player.getOnPos().getX() >> 4;
        int chunkZ = player.getOnPos().getZ() >> 4;

        this.claims.removeIf(claim -> claim.chunkX() == chunkX && claim.chunkZ() == chunkZ); // plus propre
    }
    public void addMember(GuildMember member){
        this.members.addLast(member);
    }
    public void removeMember(GuildMember member){
        this.members.remove(member);
    }

    public void addOrUpdateWarp(GuildWarp warp) {
        this.warps.removeIf(existingWarp ->
                existingWarp.blockPos().equals(warp.blockPos())
                        && existingWarp.dimension().equals(warp.dimension())
        );
        this.warps.add(warp);
    }

    public void removeWarp(BlockPos blockPos, ResourceKey<Level> dimension) {
        this.warps.removeIf(warp ->
                warp.blockPos().equals(blockPos)
                        && warp.dimension().equals(dimension)
        );
    }

    public String getDisplayPseudo(String pseudo) {
        String normalizedGuildTag = this.tag == null ? "" : this.tag.trim();
        String normalizedPseudo = pseudo == null ? "" : pseudo.trim();
        if (normalizedGuildTag.isEmpty()) {
            return normalizedPseudo;
        }
        return "[" + normalizedGuildTag + "] " + normalizedPseudo;
    }

    public String getDisplayPseudo(GuildMember member) {
        return getDisplayPseudo(member.playerName());
    }

    public List<String> getDisplayPseudos() {
        return this.members.stream()
                .map(this::getDisplayPseudo)
                .collect(Collectors.toList());
    }

    public UUID getGuildId() {
        return this.guildId;
    }
    public String getGuildIdAsString() {
        return this.guildId.toString();
    }
    public String getName(){
        return this.name;
    }
    public List<GuildMember> getMembers(){
        return this.members;
    }
    public List<GuildClaim> getClaims(){
        return this.claims;
    }
    public List<GuildWarp> getWarps(){
        return this.warps;
    }
    public List<String> getPublicWarpNames() {
        if (warps.isEmpty()) return List.copyOf(publicWarpNames);
        List<String> names = new ArrayList<>();
        if (cityWarp != null) names.add("__city__");
        names.addAll(warps.stream().filter(GuildWarp::isPublic).map(GuildWarp::name).toList());
        return names;
    }
    public List<String> getPrivateWarpNames() {
        return warps.isEmpty() ? List.copyOf(privateWarpNames) : warps.stream().filter(warp -> !warp.isPublic()).map(GuildWarp::name).toList();
    }
    public GuildWarp getCityWarp() { return cityWarp; }
    public void setCityWarp(GuildWarp cityWarp) { this.cityWarp = cityWarp; }
    public String getTag(){
        return this.tag;
    }
    public int getColor() {
        return this.color;
    }
    public void setColor(int color){this.color = color;}

    public void setName(String newName){
        this.name = newName;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public void setGuildMoney(double guildMoney) {
        this.guildMoney = guildMoney;
    }
    public GuildRank getDefaultGuildRank(){
        GuildRank rank = getRankFromName(this.defaultGuildRank.getRankName());
        return rank == null ? this.defaultGuildRank : rank;
    }

    public List<GuildRank> getGuildRanks() {
        return this.guildRanks;
    }
    public GuildRank getRankFromName(String name){
        for(GuildRank rank : this.guildRanks){
            if (Objects.equals(rank.getRankName(), name)){
                return rank;
            }
        }
        return null;
    }
    public GuildRank getRankFromPosition(int pos){
        for (GuildRank rank : this.guildRanks){
            if (rank.getPosition() == pos){
                return rank;
            }
        }
        return null;
    }
    public void addRank(GuildRank rank){
        this.guildRanks.removeIf(existingRank -> Objects.equals(existingRank.getRankName(), rank.getRankName()));
        this.guildRanks.add(rank);
    }
    public void removeRank(int pos){
        this.guildRanks.removeIf(rank -> rank.getPosition() == pos && !rank.isOwner());
    }

    /** Rangs non proprietaires, du plus bas au plus haut. */
    public List<GuildRank> getOrderedRanks() {
        return this.guildRanks.stream()
                .filter(rank -> !rank.isOwner())
                .sorted(Comparator.comparingInt(GuildRank::getPosition))
                .collect(Collectors.toList());
    }

    /**
     * Rang immediatement superieur (ou inferieur) a celui donne.
     * Se base sur l'ordre reel des rangs et non sur position +/- 1, qui echouait des
     * qu'un rang intermediaire avait ete supprime.
     */
    public GuildRank getAdjacentRank(GuildRank rank, boolean higher) {
        if (rank == null) {
            return null;
        }
        List<GuildRank> ordered = getOrderedRanks();
        int index = -1;
        for (int i = 0; i < ordered.size(); i++) {
            if (Objects.equals(ordered.get(i).getRankName(), rank.getRankName())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            return null;
        }
        int target = higher ? index + 1 : index - 1;
        return target < 0 || target >= ordered.size() ? null : ordered.get(target);
    }

    /**
     * Supprime un rang et bascule ses membres sur le rang par defaut.
     *
     * @return vrai si le rang a bien ete supprime
     */
    public boolean deleteRank(String rankName) {
        GuildRank rank = getRankFromName(rankName);
        if (rank == null || rank.isOwner()) {
            return false;
        }
        if (Objects.equals(this.defaultGuildRank.getRankName(), rank.getRankName())) {
            // Le rang par defaut doit toujours exister : sinon les nouveaux membres n'en ont plus.
            return false;
        }
        GuildRank fallback = getRankFromName(this.defaultGuildRank.getRankName());
        if (fallback == null) {
            // Le rang par defaut a disparu d'une ancienne sauvegarde : on rabat sur le plus bas.
            fallback = getOrderedRanks().stream()
                    .filter(existing -> !Objects.equals(existing.getRankName(), rank.getRankName()))
                    .findFirst()
                    .orElse(null);
        }
        if (fallback == null) {
            // Supprimer le dernier rang laisserait les membres sans rang valide.
            return false;
        }
        this.guildRanks.remove(rank);
        for (GuildMember member : this.members) {
            if (member.rank() != null && Objects.equals(member.rank().getRankName(), rank.getRankName())) {
                member.setRank(fallback);
            }
        }
        normalizeRankPositions();
        return true;
    }

    /**
     * Deplace un rang d'un cran dans la hierarchie en echangeant sa position avec son voisin.
     *
     * @return vrai si le deplacement a eu lieu
     */
    public boolean moveRank(String rankName, boolean higher) {
        GuildRank rank = getRankFromName(rankName);
        if (rank == null || rank.isOwner()) {
            return false;
        }
        GuildRank neighbour = getAdjacentRank(rank, higher);
        if (neighbour == null) {
            return false;
        }
        int position = rank.getPosition();
        rank.setPosition(neighbour.getPosition());
        neighbour.setPosition(position);
        return true;
    }

    /** Renumerote les rangs non proprietaires de 0 a n-1, sans trou. */
    public void normalizeRankPositions() {
        int position = 0;
        for (GuildRank rank : getOrderedRanks()) {
            rank.setPosition(position++);
        }
    }

    public List<UUID> getPendingInvites() {
        return pendingInvites;
    }

    public boolean hasPermission(UUID playerId, Function<GuildPermissions, permissionStatus> permission) {
        if (!isMember(playerId)) {
            return false;
        }

        GuildRank rank = getRank(playerId);
        if (rank == null) {
            return false;
        }
        if (rank.isOwner()) {
            return true;
        }

        permissionStatus status = permission.apply(rank.getRankPerms());
        if (status == permissionStatus.BLOCK) {
            return false;
        }
        if (status == permissionStatus.AUTHORIZED) {
            return true;
        }
        return permission.apply(getDefaultGuildRank().getRankPerms()) == permissionStatus.AUTHORIZED;
    }

    public boolean canModifyRank(UUID actorId, GuildRank targetRank) {
        if (!isMember(actorId) || targetRank == null || targetRank.isOwner()) {
            return false;
        }

        GuildRank actorRank = getRank(actorId);
        if (actorRank == null) {
            return false;
        }
        return actorRank.isOwner() || actorRank.getPosition() > targetRank.getPosition();
    }

    public boolean canAccessRank(UUID actorId, GuildRank requiredRank) {
        if (!isMember(actorId)) {
            return false;
        }

        GuildRank actorRank = getRank(actorId);
        if (actorRank == null) {
            return false;
        }
        return actorRank.isOwner() || requiredRank == null || actorRank.getPosition() >= requiredRank.getPosition();
    }

    private GuildRank getCanonicalRank(GuildRank rank) {
        if (rank == null) {
            return null;
        }

        GuildRank canonicalRank = getRankFromName(rank.getRankName());
        return canonicalRank == null ? rank : canonicalRank;
    }
}
