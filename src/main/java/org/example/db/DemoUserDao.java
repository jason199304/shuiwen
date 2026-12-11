package org.example.db;

import org.springframework.stereotype.Repository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Repository
public class DemoUserDao {

    private final DataSource dataSource;

    public DemoUserDao(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public List<DemoUser> findAll() throws SQLException {
        String sql = """
                SELECT id, username, email, status, last_sync_at, created_at
                FROM demo_user
                ORDER BY id
                """;
        List<DemoUser> users = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                users.add(mapRow(rs));
            }
        }
        return users;
    }

    public void updateSyncResult(Long id, String status, LocalDateTime lastSyncAt) throws SQLException {
        String sql = "UPDATE demo_user SET status = ?, last_sync_at = ? WHERE id = ?";
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setTimestamp(2, Timestamp.valueOf(lastSyncAt));
            ps.setLong(3, id);
            int updated = ps.executeUpdate();
            if (updated != 1) {
                throw new SQLException("更新用户同步结果失败, id=" + id + ", updated=" + updated);
            }
        }
    }

    private static DemoUser mapRow(ResultSet rs) throws SQLException {
        Timestamp lastSync = rs.getTimestamp("last_sync_at");
        Timestamp created = rs.getTimestamp("created_at");
        return new DemoUser(
                rs.getLong("id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("status"),
                lastSync == null ? null : lastSync.toLocalDateTime(),
                created == null ? null : created.toLocalDateTime()
        );
    }
}
