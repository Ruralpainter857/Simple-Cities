package net.purple_network.simplecities.cities;

import com.google.gson.GsonBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.nbt.CompoundTag;

/**
 * Une ligne de l'historique de la banque de guilde.
 *
 * <p>L'historique etait auparavant une unique chaine concatenee, impossible a relire
 * correctement et jamais sauvegardee. Il est desormais compose d'entrees typees.</p>
 *
 * @param actor     nom du joueur (ou "Console") a l'origine du mouvement
 * @param amount    montant, toujours positif
 * @param deposit   vrai pour un depot, faux pour un retrait
 * @param reason    motif saisi dans la GUI, peut etre vide
 * @param timestamp date du mouvement, en millisecondes
 */
public record GuildBankTransaction(String actor, double amount, boolean deposit, String reason, long timestamp) {

    /** Nombre d'entrees conservees par guilde : au-dela, les plus anciennes sont oubliees. */
    public static final int MAX_HISTORY = 60;

    public static final int MAX_ACTOR_LENGTH = 32;
    public static final int MAX_REASON_LENGTH = 64;

    public GuildBankTransaction {
        actor = trim(actor == null || actor.isBlank() ? "Inconnu" : actor.trim(), MAX_ACTOR_LENGTH);
        reason = trim(reason == null ? "" : reason.trim(), MAX_REASON_LENGTH);
        amount = Math.max(0.0D, amount);
    }

    public static final Codec<GuildBankTransaction> CODEC =
            RecordCodecBuilder.create(instance -> instance.group(
                    Codec.STRING.fieldOf("actor").forGetter(GuildBankTransaction::actor),
                    Codec.DOUBLE.fieldOf("amount").forGetter(GuildBankTransaction::amount),
                    Codec.BOOL.fieldOf("deposit").forGetter(GuildBankTransaction::deposit),
                    Codec.STRING.optionalFieldOf("reason", "").forGetter(GuildBankTransaction::reason),
                    Codec.LONG.optionalFieldOf("timestamp", 0L).forGetter(GuildBankTransaction::timestamp)
            ).apply(instance, GuildBankTransaction::new));

    public static GuildBankTransaction deposit(String actor, double amount, String reason) {
        return new GuildBankTransaction(actor, amount, true, reason, System.currentTimeMillis());
    }

    public static GuildBankTransaction withdrawal(String actor, double amount, String reason) {
        return new GuildBankTransaction(actor, amount, false, reason, System.currentTimeMillis());
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("actor", this.actor);
        tag.putDouble("amount", this.amount);
        tag.putBoolean("deposit", this.deposit);
        tag.putString("reason", this.reason);
        tag.putLong("timestamp", this.timestamp);
        return tag;
    }

    public static GuildBankTransaction load(CompoundTag tag) {
        return new GuildBankTransaction(
                tag.getString("actor"),
                tag.getDouble("amount"),
                tag.getBoolean("deposit"),
                tag.getString("reason"),
                tag.getLong("timestamp"));
    }

    /** Montant signe, pour l'affichage. */
    public String signedAmount() {
        long rounded = Math.round(this.amount);
        return (this.deposit ? "+" : "-") + rounded;
    }

    private static String trim(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
    /*public String toJson() {

    }*/
}
