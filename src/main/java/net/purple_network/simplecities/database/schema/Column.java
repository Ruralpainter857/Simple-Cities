package net.purple_network.simplecities.database.schema;

import net.purple_network.simplecities.database.SqlIdentifier;

/**
 * Définition d'une colonne pour CREATE/ALTER TABLE.
 * Utiliser les fabriques statiques: {@link #intCol}, {@link #varchar}, etc.
 */
public final class Column {
    private final String name;
    private final String type;
    private boolean nullable = true;
    private boolean primaryKey;
    private boolean autoIncrement;
    private boolean unique;
    private Object defaultValue;
    private String defaultRaw;
    private boolean useDefault;
    private String onUpdate;
    private String comment;

    private Column(String name, String type) {
        this.name = SqlIdentifier.validate(name);
        this.type = type;
    }

    public static Column intCol(String name) { return new Column(name, "INT"); }
    public static Column bigInt(String name) { return new Column(name, "BIGINT"); }
    public static Column smallInt(String name) { return new Column(name, "SMALLINT"); }
    public static Column tinyInt(String name) { return new Column(name, "TINYINT"); }
    public static Column bool(String name) { return new Column(name, "TINYINT(1)"); }
    public static Column doubleCol(String name) { return new Column(name, "DOUBLE"); }
    public static Column floatCol(String name) { return new Column(name, "FLOAT"); }
    public static Column decimal(String name, int precision, int scale) {
        return new Column(name, "DECIMAL(" + precision + "," + scale + ")");
    }
    public static Column varchar(String name, int length) {
        return new Column(name, "VARCHAR(" + length + ")");
    }
    public static Column charCol(String name, int length) {
        return new Column(name, "CHAR(" + length + ")");
    }
    public static Column text(String name) { return new Column(name, "TEXT"); }
    public static Column mediumText(String name) { return new Column(name, "MEDIUMTEXT"); }
    public static Column longText(String name) { return new Column(name, "LONGTEXT"); }
    public static Column json(String name) { return new Column(name, "JSON"); }
    public static Column blob(String name) { return new Column(name, "BLOB"); }
    public static Column uuid(String name) { return new Column(name, "CHAR(36)"); }
    public static Column timestamp(String name) { return new Column(name, "TIMESTAMP"); }
    public static Column datetime(String name) { return new Column(name, "DATETIME"); }
    public static Column date(String name) { return new Column(name, "DATE"); }
    public static Column custom(String name, String rawType) { return new Column(name, rawType); }

    public Column notNull() { this.nullable = false; return this; }
    public Column nullable() { this.nullable = true; return this; }
    public Column primaryKey() { this.primaryKey = true; this.nullable = false; return this; }
    public Column autoIncrement() { this.autoIncrement = true; return this; }
    public Column unique() { this.unique = true; return this; }
    public Column defaultValue(Object v) { this.defaultValue = v; this.useDefault = true; return this; }
    public Column defaultRaw(String raw) { this.defaultRaw = raw; this.useDefault = true; return this; }
    public Column defaultCurrentTimestamp() { return defaultRaw("CURRENT_TIMESTAMP"); }
    public Column onUpdateCurrentTimestamp() { this.onUpdate = "CURRENT_TIMESTAMP"; return this; }
    public Column comment(String comment) { this.comment = comment; return this; }

    public String name() { return name; }
    public boolean isPrimaryKey() { return primaryKey; }
    public boolean isUnique() { return unique; }

    public String toSql() {
        StringBuilder sb = new StringBuilder(SqlIdentifier.quote(name)).append(' ').append(type);
        if (!nullable) sb.append(" NOT NULL");
        if (autoIncrement) sb.append(" AUTO_INCREMENT");
        if (useDefault) {
            sb.append(" DEFAULT ");
            if (defaultRaw != null) sb.append(defaultRaw);
            else if (defaultValue == null) sb.append("NULL");
            else if (defaultValue instanceof Number || defaultValue instanceof Boolean) sb.append(defaultValue);
            else sb.append('\'').append(defaultValue.toString().replace("'", "''")).append('\'');
        }
        if (onUpdate != null) sb.append(" ON UPDATE ").append(onUpdate);
        if (comment != null) sb.append(" COMMENT '").append(comment.replace("'", "''")).append('\'');
        return sb.toString();
    }
}
