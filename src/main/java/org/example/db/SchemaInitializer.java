package org.example.db;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Component
@Order(1)
public class SchemaInitializer implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(SchemaInitializer.class);

    private final DataSource dataSource;

    public SchemaInitializer(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        LOG.info("开始初始化库表");
        init();
        LOG.info("库表已就绪");
    }

    public void init() throws SQLException, IOException {
        List<String> statements = loadStatements("/sql/init.sql");
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            conn.setAutoCommit(true);
            for (String sql : statements) {
                String normalized = sql.trim().toUpperCase();
                if (normalized.startsWith("CREATE DATABASE") || normalized.startsWith("USE ")) {
                    continue;
                }
                try {
                    stmt.execute(sql);
                } catch (SQLException e) {
                    if (isIgnorableSchemaError(e)) {
                        continue;
                    }
                    throw e;
                }
            }
        }
    }

    private static List<String> loadStatements(String classpath) throws IOException {
        InputStream in = SchemaInitializer.class.getResourceAsStream(classpath);
        if (in == null) {
            throw new IOException("找不到 SQL 脚本: " + classpath);
        }
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("--")) {
                    continue;
                }
                current.append(line).append('\n');
                if (trimmed.endsWith(";")) {
                    statements.add(current.toString());
                    current.setLength(0);
                }
            }
        }
        if (!current.isEmpty()) {
            statements.add(current.toString());
        }
        return statements;
    }

    private static boolean isIgnorableSchemaError(SQLException e) {
        String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        return message.contains("duplicate column")
                || message.contains("duplicate key")
                || message.contains("already exists");
    }
}
