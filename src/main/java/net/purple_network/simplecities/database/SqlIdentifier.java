package net.purple_network.simplecities.database;

import java.util.regex.Pattern;

/**
 * Validation/échappement des identifiants SQL (table, colonne).
 * Empêche toute injection sur les fragments qui ne peuvent pas être paramétrés.
 */
public final class SqlIdentifier {
    private static final Pattern VALID = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]{0,63}$");

    private SqlIdentifier() {}

    /** Vérifie que l'identifiant est composé uniquement de [A-Za-z0-9_]. */
    public static String validate(String identifier) {
        if (identifier == null) {
            throw new DatabaseException("Identifier cannot be null");
        }
        if (!VALID.matcher(identifier).matches()) {
            throw new DatabaseException("Invalid SQL identifier: '" + identifier + "'");
        }
        return identifier;
    }

    /** Retourne `name` après validation, prêt à concaténer dans un SQL. */
    public static String quote(String identifier) {
        return "`" + validate(identifier) + "`";
    }

    /** Supporte les formes simples "table" ou "table.column". */
    public static String quoteQualified(String identifier) {
        if (identifier == null) {
            throw new DatabaseException("Identifier cannot be null");
        }
        if (identifier.contains(".")) {
            String[] parts = identifier.split("\\.", 2);
            return quote(parts[0]) + "." + quote(parts[1]);
        }
        return quote(identifier);
    }
}
