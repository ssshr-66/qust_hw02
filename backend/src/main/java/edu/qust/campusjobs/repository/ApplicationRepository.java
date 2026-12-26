package edu.qust.campusjobs.repository;

import edu.qust.campusjobs.model.Models.Application;
import edu.qust.campusjobs.model.Models.Feedback;
import edu.qust.campusjobs.model.Models.FeedbackSummary;
import edu.qust.campusjobs.model.Models.Message;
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
public class ApplicationRepository {
    private static final String APPLICATION_QUERY = "SELECT a.id, a.job_id, a.student_id, u.display_name AS student_name, " +
            "j.title AS job_title, a.status, a.applied_at, a.updated_at, " +
            "EXISTS(SELECT 1 FROM feedback f WHERE f.application_id = a.id) AS feedback_submitted " +
            "FROM application a JOIN app_user u ON u.id = a.student_id JOIN job j ON j.id = a.job_id";
    private final JdbcTemplate jdbc;

    public ApplicationRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean existsForStudentAndJob(long jobId, long studentId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM application WHERE job_id = ? AND student_id = ?",
                Integer.class, jobId, studentId);
        return count != null && count > 0;
    }

    public long create(long jobId, long studentId) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO application(job_id, student_id, status) VALUES (?, ?, 'PENDING')", new String[]{"id"});
            statement.setLong(1, jobId);
            statement.setLong(2, studentId);
            return statement;
        }, keys);
        return generatedId(keys);
    }

    public Optional<Application> findById(long id) {
        return jdbc.query(APPLICATION_QUERY + " WHERE a.id = ?", this::mapApplication, id).stream().findFirst();
    }

    public List<Application> findByStudent(long studentId) {
        return jdbc.query(APPLICATION_QUERY + " WHERE a.student_id = ? ORDER BY a.updated_at DESC", this::mapApplication, studentId);
    }

    public List<Application> findAll() {
        return jdbc.query(APPLICATION_QUERY + " ORDER BY a.updated_at DESC", this::mapApplication);
    }

    public void updateStatus(long id, String status) {
        jdbc.update("UPDATE application SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", status, id);
    }

    public List<Message> findMessages(long applicationId) {
        return jdbc.query("SELECT m.id, m.application_id, m.sender_id, u.display_name AS sender_name, u.role AS sender_role, " +
                        "m.content, m.created_at FROM message m JOIN app_user u ON u.id = m.sender_id " +
                        "WHERE m.application_id = ? ORDER BY m.created_at, m.id", this::mapMessage, applicationId);
    }

    public Message createMessage(long applicationId, long senderId, String content) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO message(application_id, sender_id, content) VALUES (?, ?, ?)", new String[]{"id"});
            statement.setLong(1, applicationId);
            statement.setLong(2, senderId);
            statement.setString(3, content);
            return statement;
        }, keys);
        long id = generatedId(keys);
        return jdbc.queryForObject("SELECT m.id, m.application_id, m.sender_id, u.display_name AS sender_name, " +
                        "u.role AS sender_role, m.content, m.created_at FROM message m JOIN app_user u ON u.id = m.sender_id " +
                        "WHERE m.id = ?", this::mapMessage, id);
    }

    public boolean hasFeedback(long applicationId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM feedback WHERE application_id = ?", Integer.class, applicationId);
        return count != null && count > 0;
    }

    public Feedback createFeedback(long applicationId, long studentId, int rating, String content) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO feedback(application_id, student_id, rating, content) VALUES (?, ?, ?, ?)", new String[]{"id"});
            statement.setLong(1, applicationId);
            statement.setLong(2, studentId);
            statement.setInt(3, rating);
            statement.setString(4, content);
            return statement;
        }, keys);
        long id = generatedId(keys);
        return jdbc.queryForObject("SELECT id, application_id, student_id, rating, content, created_at FROM feedback WHERE id = ?",
                this::mapFeedback, id);
    }

    public List<FeedbackSummary> findFeedback() {
        return jdbc.query("SELECT f.id, f.application_id, f.student_id, u.display_name AS student_name, j.title AS job_title, " +
                        "f.rating, f.content, f.created_at FROM feedback f JOIN app_user u ON u.id = f.student_id " +
                        "JOIN application a ON a.id = f.application_id JOIN job j ON j.id = a.job_id ORDER BY f.created_at DESC",
                this::mapFeedbackSummary);
    }

    private Application mapApplication(ResultSet rs, int row) throws SQLException {
        Timestamp applied = rs.getTimestamp("applied_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        return new Application(rs.getLong("id"), rs.getLong("job_id"), rs.getLong("student_id"),
                rs.getString("student_name"), rs.getString("job_title"), rs.getString("status"),
                applied == null ? null : applied.toLocalDateTime(), updated == null ? null : updated.toLocalDateTime(),
                rs.getBoolean("feedback_submitted"));
    }

    private Message mapMessage(ResultSet rs, int row) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        return new Message(rs.getLong("id"), rs.getLong("application_id"), rs.getLong("sender_id"),
                rs.getString("sender_name"), rs.getString("sender_role"), rs.getString("content"),
                created == null ? null : created.toLocalDateTime());
    }

    private Feedback mapFeedback(ResultSet rs, int row) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        return new Feedback(rs.getLong("id"), rs.getLong("application_id"), rs.getLong("student_id"),
                rs.getInt("rating"), rs.getString("content"), created == null ? null : created.toLocalDateTime());
    }

    private FeedbackSummary mapFeedbackSummary(ResultSet rs, int row) throws SQLException {
        Timestamp created = rs.getTimestamp("created_at");
        return new FeedbackSummary(rs.getLong("id"), rs.getLong("application_id"), rs.getLong("student_id"),
                rs.getString("student_name"), rs.getString("job_title"), rs.getInt("rating"), rs.getString("content"),
                created == null ? null : created.toLocalDateTime());
    }

    private static long generatedId(KeyHolder keys) {
        Map<String, Object> row = keys.getKeyList().get(0);
        Object id = row.get("id");
        if (id == null) id = row.get("ID");
        if (id instanceof Number number) return number.longValue();
        throw new IllegalStateException("Database did not return the inserted record id");
    }
}
