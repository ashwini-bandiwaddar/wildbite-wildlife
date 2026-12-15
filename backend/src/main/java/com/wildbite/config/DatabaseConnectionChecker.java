package com.wildbite.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Verifies and logs the MySQL database connection on application startup.
 */
@Component
public class DatabaseConnectionChecker implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConnectionChecker.class);

    private final DataSource dataSource;

    public DatabaseConnectionChecker(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            log.info(
                    "MySQL connection verified: database='{}', product='{} {}'",
                    connection.getCatalog(),
                    metaData.getDatabaseProductName(),
                    metaData.getDatabaseProductVersion()
            );
        }
    }
}
