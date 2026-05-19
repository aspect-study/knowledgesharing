package com.aspect.knowledgesharing.config.database.logger;

import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

@Component
@Scope("prototype")
@ConditionalOnProperty(name = "app.database.logger.enabled", havingValue = "true")
public class DatabaseInfoLogger implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseInfoLogger.class);

    private final DataSource dataSource;

    public DatabaseInfoLogger(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    private void logDatabaseInfo() {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();

            logger.info("=== DATABASE CONNECTION INFO ===");
            logger.info("Database: {} {}", metaData.getDatabaseProductName(), metaData.getDatabaseProductVersion());
            logger.info("Driver: {} {}", metaData.getDriverName(), metaData.getDriverVersion());
            logger.info("URL: {}", metaData.getURL());
            logger.info("Username: {}", metaData.getUserName());
            logger.info("Auto Commit: {}", connection.getAutoCommit());
            logger.info("Transaction Isolation: {}", getIsolationLevelName(connection.getTransactionIsolation()));
            logger.info("Read Only: {}", connection.isReadOnly());
            logger.info("Catalog: {}", connection.getCatalog());

            if (dataSource instanceof HikariDataSource hikariDS) {
                logger.info("=== HIKARICP POOL INFO ===");
                logger.info("Pool Name: {}", hikariDS.getPoolName());
                logger.info("Maximum Pool Size: {}", hikariDS.getMaximumPoolSize());
                logger.info("Minimum Idle: {}", hikariDS.getMinimumIdle());
                logger.info("Connection Timeout: {}ms", hikariDS.getConnectionTimeout());
                logger.info("Idle Timeout: {}ms", hikariDS.getIdleTimeout());
                logger.info("Max Lifetime: {}ms", hikariDS.getMaxLifetime());
                logger.info("=====================================");
            }

        } catch (Exception e) {
            logger.error("Failed to retrieve database info: {}", e.getMessage());
        }
    }

    private String getIsolationLevelName(int level) {
        return switch (level) {
            case Connection.TRANSACTION_READ_COMMITTED -> "READ_COMMITTED";
            case Connection.TRANSACTION_READ_UNCOMMITTED -> "READ_UNCOMMITTED";
            case Connection.TRANSACTION_REPEATABLE_READ -> "REPEATABLE_READ";
            case Connection.TRANSACTION_SERIALIZABLE -> "SERIALIZABLE";
            default -> "UNKNOWN";
        };
    }

    @Override
    public void run(String... args) throws Exception {
        logDatabaseInfo();
    }
}
