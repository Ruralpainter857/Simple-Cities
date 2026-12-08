package net.purple_network.simplecities.database;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Configuration immuable d'une connexion à une base MySQL.
 * Construire via {@link #builder()}.
 */
public final class DatabaseConfig {
    private final String host;
    private final int port;
    private final String database;
    private final String user;
    private final String password;
    private final int maxPoolSize;
    private final int minIdle;
    private final long connectionTimeoutMs;
    private final long idleTimeoutMs;
    private final long maxLifetimeMs;
    private final boolean useSSL;
    private final boolean autoReconnect;
    private final String timezone;
    private final Map<String, String> extraProperties;

    private DatabaseConfig(Builder b) {
        this.host = Objects.requireNonNull(b.host, "host");
        this.port = b.port;
        this.database = Objects.requireNonNull(b.database, "database");
        this.user = Objects.requireNonNull(b.user, "user");
        this.password = b.password == null ? "" : b.password;
        this.maxPoolSize = b.maxPoolSize;
        this.minIdle = b.minIdle;
        this.connectionTimeoutMs = b.connectionTimeoutMs;
        this.idleTimeoutMs = b.idleTimeoutMs;
        this.maxLifetimeMs = b.maxLifetimeMs;
        this.useSSL = b.useSSL;
        this.autoReconnect = b.autoReconnect;
        this.timezone = b.timezone;
        this.extraProperties = Map.copyOf(b.extraProperties);
    }

    public String host() { return host; }
    public int port() { return port; }
    public String database() { return database; }
    public String user() { return user; }
    public String password() { return password; }
    public int maxPoolSize() { return maxPoolSize; }
    public int minIdle() { return minIdle; }
    public long connectionTimeoutMs() { return connectionTimeoutMs; }
    public long idleTimeoutMs() { return idleTimeoutMs; }
    public long maxLifetimeMs() { return maxLifetimeMs; }
    public boolean useSSL() { return useSSL; }
    public boolean autoReconnect() { return autoReconnect; }
    public String timezone() { return timezone; }
    public Map<String, String> extraProperties() { return extraProperties; }

    public String jdbcUrl() {
        StringBuilder sb = new StringBuilder();
        sb.append("jdbc:mysql://").append(host).append(':').append(port).append('/').append(database);
        sb.append("?useUnicode=true&characterEncoding=UTF-8");
        sb.append("&useSSL=").append(useSSL);
        sb.append("&autoReconnect=").append(autoReconnect);
        sb.append("&serverTimezone=").append(timezone);
        sb.append("&allowPublicKeyRetrieval=true");
        for (Map.Entry<String, String> e : extraProperties.entrySet()) {
            sb.append('&').append(e.getKey()).append('=').append(e.getValue());
        }
        return sb.toString();
    }

    public static Builder builder() { return new Builder(); }

    public static final class Builder {
        private String host = "localhost";
        private int port = 3306;
        private String database;
        private String user = "root";
        private String password = "";
        private int maxPoolSize = 10;
        private int minIdle = 2;
        private long connectionTimeoutMs = 10_000L;
        private long idleTimeoutMs = 600_000L;
        private long maxLifetimeMs = 1_800_000L;
        private boolean useSSL = false;
        private boolean autoReconnect = true;
        private String timezone = "UTC";
        private final Map<String, String> extraProperties = new LinkedHashMap<>();

        public Builder host(String host) { this.host = host; return this; }
        public Builder port(int port) { this.port = port; return this; }
        public Builder database(String database) { this.database = database; return this; }
        public Builder credentials(String user, String password) {
            this.user = user; this.password = password; return this;
        }
        public Builder user(String user) { this.user = user; return this; }
        public Builder password(String password) { this.password = password; return this; }
        public Builder maxPoolSize(int v) { this.maxPoolSize = v; return this; }
        public Builder minIdle(int v) { this.minIdle = v; return this; }
        public Builder connectionTimeoutMs(long v) { this.connectionTimeoutMs = v; return this; }
        public Builder idleTimeoutMs(long v) { this.idleTimeoutMs = v; return this; }
        public Builder maxLifetimeMs(long v) { this.maxLifetimeMs = v; return this; }
        public Builder useSSL(boolean v) { this.useSSL = v; return this; }
        public Builder autoReconnect(boolean v) { this.autoReconnect = v; return this; }
        public Builder timezone(String v) { this.timezone = v; return this; }
        public Builder property(String k, String v) { this.extraProperties.put(k, v); return this; }

        public DatabaseConfig build() {
            if (database == null || database.isBlank()) {
                throw new IllegalStateException("database name is required");
            }
            if (minIdle > maxPoolSize) minIdle = maxPoolSize;
            return new DatabaseConfig(this);
        }
    }
}
