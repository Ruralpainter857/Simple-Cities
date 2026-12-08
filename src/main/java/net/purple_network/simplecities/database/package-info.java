/**
 * Système complet de gestion MySQL pour les mods serveur.
 *
 * <h2>Pourquoi</h2>
 * Fournit aux mods du serveur un accès BDD :
 * <ul>
 *     <li>sécurisé (paramètres préparés partout, identifiants validés contre l'injection),</li>
 *     <li>poolé (HikariCP, réutilisation des connexions),</li>
 *     <li>fluide (builders SELECT/INSERT/UPDATE/DELETE),</li>
 *     <li>transactionnel,</li>
 *     <li>asynchrone (CompletableFuture),</li>
 *     <li>versionné (système de migrations).</li>
 * </ul>
 *
 * <h2>Démarrage rapide</h2>
 * <pre>{@code
 * import com.example.yterialib.database.*;
 * import com.example.yterialib.database.query.Where;
 * import com.example.yterialib.database.schema.Column;
 *
 * // À faire une fois dans ServerStartingEvent (côté serveur uniquement) :
 * Database db = DatabaseManager.get().register("mymod",
 *     DatabaseConfig.builder()
 *         .host("localhost").port(3306)
 *         .database("mymod_data")
 *         .credentials("mymod", "secret")
 *         .maxPoolSize(10)
 *         .build());
 *
 * // Création de schéma :
 * db.schema().createTable("players").ifNotExists()
 *     .column(Column.uuid("uuid").primaryKey())
     .column(Column.varchar("name", 32).notNull())
 *     .column(Column.bigInt("xp").notNull().defaultValue(0))
 *     .column(Column.timestamp("last_seen").defaultCurrentTimestamp().onUpdateCurrentTimestamp())
 *     .index("idx_name", "name")
 *     .execute();
 *
 * // Insertion :
 * db.insertInto("players")
 *     .set("uuid", uuid)
 *     .set("name", "Yter")
 *     .set("xp", 0)
 *     .onDuplicateKeyUpdate()
 *     .execute();
 *
 * // Lecture :
 * var top = db.select("uuid", "name", "xp").from("players")
 *     .where(Where.gt("xp", 0))
 *     .orderBy("xp", true)
 *     .limit(10)
 *     .fetchAll();
 *
 * // Mise à jour atomique (incrément) :
 * db.update("players")
 *     .increment("xp", 5)
 *     .where(Where.eq("uuid", uuid))
 *     .execute();
 *
 * // Suppression sécurisée (refuse sans WHERE par défaut) :
 * db.deleteFrom("players").where(Where.eq("uuid", uuid)).execute();
 *
 * // Transaction :
 * db.transactionVoid(tx -> {
 *     db.update("accounts").decrement("balance", 100).where(Where.eq("id", from)).execute();
 *     db.update("accounts").increment("balance", 100).where(Where.eq("id", to)).execute();
 * });
 *
 * // Async :
 * db.async(() -> db.count("players")).thenAccept(n -> System.out.println(n + " joueurs"));
 *
 * // Requête brute paramétrée :
 * db.raw("SELECT name FROM players WHERE xp BETWEEN ? AND ?", 100, 500).fetchAll();
 * }</pre>
 *
 * <h2>Migrations</h2>
 * <pre>{@code
 * new MigrationRunner(db, "mymod")
 *     .add(new Migration() {
 *         public String id() { return "001_init"; }
 *         public void up(Database db) {
 *             db.schema().createTable("mymod_users").ifNotExists()
 *                 .column(Column.bigInt("id").primaryKey().autoIncrement())
 *                 .column(Column.varchar("name", 64).notNull())
 *                 .execute();
 *         }
 *     })
 *     .add(new Migration() {
 *         public String id() { return "002_add_email"; }
 *         public void up(Database db) {
 *             db.schema().addColumn("mymod_users", Column.varchar("email", 191));
 *         }
 *     })
 *     .run();
 * }</pre>
 *
 * <h2>Sécurité</h2>
 * <ul>
 *     <li>Toutes les valeurs passent par {@code PreparedStatement} avec {@code ?}.</li>
 *     <li>Les identifiants (table/colonne) sont validés via {@link net.purple_network.simplecities.database.SqlIdentifier}.</li>
 *     <li>{@code UPDATE} et {@code DELETE} sans {@code WHERE} sont refusés par défaut — appeler
 *         {@code .allowEmptyWhere()} explicitement si volontaire.</li>
 *     <li>Le pool ferme automatiquement les connexions quand le serveur s'arrête
 *         ({@link net.purple_network.simplecities.database.DatabaseLifecycle}).</li>
 * </ul>
 */
package net.purple_network.simplecities.database;
