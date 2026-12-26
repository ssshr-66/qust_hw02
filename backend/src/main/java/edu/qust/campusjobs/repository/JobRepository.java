package edu.qust.campusjobs.repository;

import edu.qust.campusjobs.model.Models.Job;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class JobRepository {
    private static final String FIELDS = "id, title, description, location, work_time, pay_description, status, created_at, updated_at";
    private final JdbcTemplate jdbc;

    public JobRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public List<Job> findPublished() {
        return jdbc.query("SELECT " + FIELDS + " FROM job WHERE status = 'PUBLISHED' ORDER BY created_at DESC", this::map);
    }

    public List<Job> findAll() {
        return jdbc.query("SELECT " + FIELDS + " FROM job ORDER BY updated_at DESC", this::map);
    }

    public Optional<Job> findById(long id) {
        return jdbc.query("SELECT " + FIELDS + " FROM job WHERE id = ?", this::map, id).stream().findFirst();
    }

    public long create(String title, String description, String location, String workTime, String pay, long adminId) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO job(title, description, location, work_time, pay_description, status, created_by) " +
                            "VALUES (?, ?, ?, ?, ?, 'DRAFT', ?)", new String[]{"id"});
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setString(3, location);
            statement.setString(4, workTime);
            statement.setString(5, pay);
            statement.setLong(6, adminId);
            return statement;
        }, keys);
        return generatedId(keys);
    }

    public void update(long id, String title, String description, String location, String workTime, String pay) {
        jdbc.update("UPDATE job SET title = ?, description = ?, location = ?, work_time = ?, pay_description = ?, " +
                        "updated_at = CURRENT_TIMESTAMP WHERE id = ?", title, description, location, workTime, pay, id);
    }

    public void updateStatus(long id, String status) {
        jdbc.update("UPDATE job SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", status, id);
    }

    private Job map(ResultSet rs, int row) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return new Job(rs.getLong("id"), rs.getString("title"), rs.getString("description"), rs.getString("location"),
                rs.getString("work_time"), rs.getString("pay_description"), rs.getString("status"),
                created == null ? null : created.toLocalDateTime(), updated == null ? null : updated.toLocalDateTime());
    }

    private static long generatedId(KeyHolder keys) {
        Map<String, Object> row = keys.getKeyList().get(0);
        Object id = row.get("id");
        if (id == null) id = row.get("ID");
        if (id instanceof Number number) return number.longValue();
        throw new IllegalStateException("Database did not return the inserted job id");
    }
}
