package edu.qust.campusjobs.repository;

import edu.qust.campusjobs.model.Models.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository {
    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Optional<User> findByUsername(String username) {
        return jdbc.query("SELECT id, username, password_hash, role, display_name FROM app_user WHERE username = ?",
                this::map, username).stream().findFirst();
    }

    public Optional<User> findById(long id) {
        return jdbc.query("SELECT id, username, password_hash, role, display_name FROM app_user WHERE id = ?",
                this::map, id).stream().findFirst();
    }

    public boolean existsByUsername(String username) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM app_user WHERE username = ?", Integer.class, username);
        return count != null && count > 0;
    }

    public void createStudent(String username, String passwordHash, String displayName) {
        jdbc.update("INSERT INTO app_user(username, password_hash, role, display_name) VALUES (?, ?, 'STUDENT', ?)",
                username, passwordHash, displayName);
    }

    public void createAdminIfMissing(String username, String passwordHash) {
        if (!existsByUsername(username)) {
            jdbc.update("INSERT INTO app_user(username, password_hash, role, display_name) VALUES (?, ?, 'ADMIN', ?)",
                    username, passwordHash, "平台管理员");
        }
    }

    private User map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new User(rs.getLong("id"), rs.getString("username"), rs.getString("password_hash"),
                rs.getString("role"), rs.getString("display_name"));
    }
}
