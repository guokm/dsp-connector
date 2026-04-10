package org.tds.walletservice.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.SQLException;

/**
 * Keeps wallet tables forward-compatible for local upgrades without manual SQL.
 */
@Component
public class WalletDatabaseSchemaSupport implements ApplicationRunner {
    private final DataSource dataSource;

    public WalletDatabaseSchemaSupport(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureSchema(dataSource);
    }

    static void ensureSchema(DataSource dataSource) {
        try (var connection = dataSource.getConnection();
             var statement = connection.createStatement()) {
            statement.executeUpdate("""
                    ALTER TABLE wallet_settlement_ledger
                    MODIFY COLUMN tx_hash VARCHAR(1024) NOT NULL DEFAULT '' COMMENT '链上分账存证交易 Hash / CHAIN_ERROR:{reason}'
                    """);
        } catch (SQLException exception) {
            throw new IllegalStateException("Failed to ensure wallet database schema", exception);
        }
    }
}
