package net.purple_network.simplecities.database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Wrapper de transaction. Utilisé par {@link Database#transaction(TransactionWork)}
 * — commit automatique si le bloc retourne, rollback si une exception est levée.
 */
public final class Transaction {
    private final Connection connection;

    Transaction(Connection connection) {
        this.connection = connection;
    }

    public Connection connection() { return connection; }

    public void savepoint(String name) {
        try {
            connection.setSavepoint(name);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create savepoint " + name, e);
        }
    }

    @FunctionalInterface
    public interface TransactionWork<R> {
        R run(Transaction tx) throws Exception;
    }

    @FunctionalInterface
    public interface VoidTransactionWork {
        void run(Transaction tx) throws Exception;
    }
}
