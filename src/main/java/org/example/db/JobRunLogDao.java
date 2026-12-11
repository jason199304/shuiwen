package org.example.db;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

@Repository
public class JobRunLogDao {

    private final DataSource dataSource;

    public JobRunLogDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void insert(String jobName, boolean success, int processedCount, String message, LocalDateTime startedAt)
            throws SQLException {
        String sql = """
                INSERT INTO job_run_log (job_name, success, processed_count, message, started_at)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, jobName);
            ps.setBoolean(2, success);
            ps.setInt(3, processedCount);
            ps.setString(4, message);
            ps.setTimestamp(5, Timestamp.valueOf(startedAt));
            ps.executeUpdate();
        }
    }
}
