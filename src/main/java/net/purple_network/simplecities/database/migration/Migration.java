package net.purple_network.simplecities.database.migration;

import net.purple_network.simplecities.database.Database;

/**
 * Représente une migration unique. L'identifiant doit être stable et croissant.
 * Exemple: "001_create_users", "002_add_email".
 */
public interface Migration {
    /** Identifiant unique, ex. "001_create_users". */
    String id();

    /** Description courte. */
    default String description() { return id(); }

    /** Logique d'application — peut utiliser db.schema(), db.raw(...), etc. */
    void up(Database db) throws Exception;
}
