package edu.qust.campusjobs;

import org.springframework.http.HttpStatus;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApiController {
    private static final String JOB_FIELDS = "id, title, description, location, work_time, pay_description, status, created_at, updated_at";
    private static final String APPLICATION_QUERY = "SELECT a.id, a.job_id, a.student_id, u.display_name AS student_name, " +
            "j.title AS job_title, a.status, a.applied_at, a.updated_at, " +
            "EXISTS(SELECT 1 FROM feedback f WHERE f.application_id = a.id) AS feedback_submitted FROM application a " +
            "JOIN app_user u ON u.id = a.student_id JOIN job j ON j.id = a.job_id";

    private final JdbcTemplate jdbc;

    public ApiController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @GetMapping("/jobs")
    public List<Job> jobs() {
        return jdbc.query("SELECT " + JOB_FIELDS + " FROM job WHERE status = 'PUBLISHED' ORDER BY created_at DESC", this::jobRow);
    }

    @GetMapping("/jobs/{jobId}")
    public Job job(@PathVariable long jobId) {
        Job job = findJob(jobId);
        if (!"PUBLISHED".equals(job.status())) throw notFound("兼职不存在或暂未发布");
        return job;
    }

    @GetMapping("/admin/jobs")
    public List<Job> adminJobs() {
        return jdbc.query("SELECT " + JOB_FIELDS + " FROM job ORDER BY updated_at DESC", this::jobRow);
    }

    @PostMapping("/admin/jobs")
    public Job createJob(@RequestBody JobRequest request) {
        validateJob(request);
        long adminId = currentPrincipal().id();
        long id = insert("INSERT INTO job(title, description, location, work_time, pay_description, status, created_by) " +
                        "VALUES (?, ?, ?, ?, ?, 'DRAFT', ?)", statement -> {
                    statement.setString(1, clean(request.title()));
                    statement.setString(2, clean(request.description()));
                    statement.setString(3, clean(request.location()));
                    statement.setString(4, clean(request.workTime()));
                    statement.setString(5, clean(request.payDescription()));
                    statement.setLong(6, adminId);
                });
        return findJob(id);
    }

    @PutMapping("/admin/jobs/{jobId}")
    public Job updateJob(@PathVariable long jobId, @RequestBody JobRequest request) {
        validateJob(request);
        requireJob(jobId);
        jdbc.update("UPDATE job SET title = ?, description = ?, location = ?, work_time = ?, pay_description = ?, " +
                        "updated_at = CURRENT_TIMESTAMP WHERE id = ?", clean(request.title()), clean(request.description()),
                clean(request.location()), clean(request.workTime()), clean(request.payDescription()), jobId);
        return findJob(jobId);
    }

    @PatchMapping("/admin/jobs/{jobId}/status")
    public Job updateJobStatus(@PathVariable long jobId, @RequestBody StatusRequest request) {
        requireJob(jobId);
        String status = upper(request.status());
        if (!List.of("DRAFT", "PUBLISHED", "OFFLINE").contains(status)) throw badRequest("兼职状态无效");
        jdbc.update("UPDATE job SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", status, jobId);
        return findJob(jobId);
    }

    @PostMapping("/jobs/{jobId}/applications")
    public ApplicationRow apply(@PathVariable long jobId) {
        AppPrincipal student = currentPrincipal();
        if (!"PUBLISHED".equals(findJob(jobId).status())) throw badRequest("该兼职当前不可申请");
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM application WHERE job_id = ? AND student_id = ?",
                Integer.class, jobId, student.id());
        if (count != null && count > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "你已经申请过这个兼职");
        try {
            long id = insert("INSERT INTO application(job_id, student_id, status) VALUES (?, ?, 'PENDING')", statement -> {
                statement.setLong(1, jobId);
                statement.setLong(2, student.id());
            });
            return findApplication(id);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "你已经申请过这个兼职");
        }
    }

    @GetMapping("/me/applications")
    public List<ApplicationRow> myApplications() {
        return jdbc.query(APPLICATION_QUERY + " WHERE a.student_id = ? ORDER BY a.updated_at DESC",
                this::applicationRow, currentPrincipal().id());
    }

    @GetMapping("/admin/applications")
    public List<ApplicationRow> adminApplications() {
        return jdbc.query(APPLICATION_QUERY + " ORDER BY a.updated_at DESC", this::applicationRow);
    }

    @GetMapping("/applications/{applicationId}")
    public ApplicationRow application(@PathVariable long applicationId) {
        requireApplicationAccess(applicationId);
        return findApplication(applicationId);
    }

    @PatchMapping("/admin/applications/{applicationId}/status")
    public ApplicationRow updateApplicationStatus(@PathVariable long applicationId, @RequestBody StatusRequest request) {
        findApplication(applicationId);
        String status = upper(request.status());
        if (!List.of("PENDING", "PROCESSING", "COMPLETED").contains(status)) throw badRequest("申请状态无效");
        jdbc.update("UPDATE application SET status = ?, updated_at = CURRENT_TIMESTAMP WHERE id = ?", status, applicationId);
        return findApplication(applicationId);
    }

    @GetMapping("/applications/{applicationId}/messages")
    public List<Message> messages(@PathVariable long applicationId) {
        requireApplicationAccess(applicationId);
        return jdbc.query("SELECT m.id, m.application_id, m.sender_id, u.display_name AS sender_name, u.role AS sender_role, " +
                        "m.content, m.created_at FROM message m JOIN app_user u ON u.id = m.sender_id " +
                        "WHERE m.application_id = ? ORDER BY m.created_at, m.id",
                (rs, row) -> messageRow(rs), applicationId);
    }

    @PostMapping("/applications/{applicationId}/messages")
    public Message sendMessage(@PathVariable long applicationId, @RequestBody MessageRequest request) {
        requireApplicationAccess(applicationId);
        String content = clean(request.content());
        if (content.isBlank() || content.length() > 2000) throw badRequest("消息不能为空且不能超过 2000 个字符");
        AppPrincipal sender = currentPrincipal();
        long id = insert("INSERT INTO message(application_id, sender_id, content) VALUES (?, ?, ?)", statement -> {
            statement.setLong(1, applicationId);
            statement.setLong(2, sender.id());
            statement.setString(3, content);
        });
        return jdbc.queryForObject("SELECT m.id, m.application_id, m.sender_id, u.display_name AS sender_name, " +
                        "u.role AS sender_role, m.content, m.created_at FROM message m JOIN app_user u ON u.id = m.sender_id " +
                        "WHERE m.id = ?", (rs, row) -> messageRow(rs), id);
    }

    @PostMapping("/applications/{applicationId}/feedback")
    public Feedback submitFeedback(@PathVariable long applicationId, @RequestBody FeedbackRequest request) {
        AppPrincipal student = currentPrincipal();
        ApplicationRow application = findApplication(applicationId);
        if (!"STUDENT".equals(student.role()) || application.studentId() != student.id()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权评价此申请");
        }
        if (!"COMPLETED".equals(application.status())) throw badRequest("兼职完成后才能提交评价");
        if (request.rating() < 1 || request.rating() > 5) throw badRequest("评分需在 1 到 5 之间");
        String content = clean(request.content());
        if (content.isBlank() || content.length() > 2000) throw badRequest("反馈内容不能为空且不能超过 2000 个字符");
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM feedback WHERE application_id = ?", Integer.class, applicationId);
        if (count != null && count > 0) throw new ResponseStatusException(HttpStatus.CONFLICT, "该申请已经评价过");
        long id = insert("INSERT INTO feedback(application_id, student_id, rating, content) VALUES (?, ?, ?, ?)", statement -> {
            statement.setLong(1, applicationId);
            statement.setLong(2, student.id());
            statement.setInt(3, request.rating());
            statement.setString(4, content);
        });
        return jdbc.queryForObject("SELECT id, application_id, student_id, rating, content, created_at FROM feedback WHERE id = ?",
                (rs, row) -> feedbackRow(rs), id);
    }

    @GetMapping("/admin/feedback")
    public List<FeedbackSummary> adminFeedback() {
        return jdbc.query("SELECT f.id, f.application_id, f.student_id, u.display_name AS student_name, j.title AS job_title, " +
                        "f.rating, f.content, f.created_at FROM feedback f JOIN app_user u ON u.id = f.student_id " +
                        "JOIN application a ON a.id = f.application_id JOIN job j ON j.id = a.job_id ORDER BY f.created_at DESC",
                (rs, row) -> new FeedbackSummary(rs.getLong("id"), rs.getLong("application_id"), rs.getLong("student_id"),
                        rs.getString("student_name"), rs.getString("job_title"), rs.getInt("rating"), rs.getString("content"),
                        time(rs, "created_at")));
    }

    static AppPrincipal currentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AppPrincipal principal) return principal;
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
    }

    private long insert(String sql, PreparedStatementSetter values) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            var statement = connection.prepareStatement(sql, new String[]{"id"});
            values.setValues(statement);
            return statement;
        }, keys);
        Map<String, Object> generated = keys.getKeyList().get(0);
        Object id = generated.get("id");
        if (id == null) id = generated.get("ID");
        if (id instanceof Number number) return number.longValue();
        throw new IllegalStateException("数据库未返回新记录的 id");
    }

    private void requireApplicationAccess(long id) {
        ApplicationRow application = findApplication(id);
        AppPrincipal principal = currentPrincipal();
        if ("STUDENT".equals(principal.role()) && application.studentId() != principal.id()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "无权查看此申请");
        }
    }

    private Job findJob(long id) {
        List<Job> jobs = jdbc.query("SELECT " + JOB_FIELDS + " FROM job WHERE id = ?", this::jobRow, id);
        if (jobs.isEmpty()) throw notFound("兼职不存在");
        return jobs.get(0);
    }

    private void requireJob(long id) { findJob(id); }

    private ApplicationRow findApplication(long id) {
        List<ApplicationRow> rows = jdbc.query(APPLICATION_QUERY + " WHERE a.id = ?", this::applicationRow, id);
        if (rows.isEmpty()) throw notFound("申请不存在");
        return rows.get(0);
    }

    private Job jobRow(ResultSet rs, int row) throws SQLException {
        return new Job(rs.getLong("id"), rs.getString("title"), rs.getString("description"), rs.getString("location"),
                rs.getString("work_time"), rs.getString("pay_description"), rs.getString("status"),
                time(rs, "created_at"), time(rs, "updated_at"));
    }

    private ApplicationRow applicationRow(ResultSet rs, int row) throws SQLException {
        return new ApplicationRow(rs.getLong("id"), rs.getLong("job_id"), rs.getLong("student_id"),
                rs.getString("student_name"), rs.getString("job_title"), rs.getString("status"),
                time(rs, "applied_at"), time(rs, "updated_at"), rs.getBoolean("feedback_submitted"));
    }

    private static Message messageRow(ResultSet rs) throws SQLException {
        return new Message(rs.getLong("id"), rs.getLong("application_id"), rs.getLong("sender_id"),
                rs.getString("sender_name"), rs.getString("sender_role"), rs.getString("content"), time(rs, "created_at"));
    }

    private static Feedback feedbackRow(ResultSet rs) throws SQLException {
        return new Feedback(rs.getLong("id"), rs.getLong("application_id"), rs.getLong("student_id"),
                rs.getInt("rating"), rs.getString("content"), time(rs, "created_at"));
    }

    private static LocalDateTime time(ResultSet rs, String column) throws SQLException {
        Timestamp timestamp = rs.getTimestamp(column);
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private static void validateJob(JobRequest request) {
        if (request == null || clean(request.title()).isBlank() || clean(request.description()).isBlank() ||
                clean(request.location()).isBlank() || clean(request.workTime()).isBlank() || clean(request.payDescription()).isBlank()) {
            throw badRequest("兼职名称、内容、地点、时间和薪酬说明不能为空");
        }
        if (request.title().trim().length() > 160 || request.description().trim().length() > 10000 ||
                request.location().trim().length() > 160 || request.workTime().trim().length() > 160 ||
                request.payDescription().trim().length() > 160) throw badRequest("兼职信息超出字段长度限制");
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
    private static String upper(String value) { return clean(value).toUpperCase(); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }

    public record Job(long id, String title, String description, String location, String workTime,
                      String payDescription, String status, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record JobRequest(String title, String description, String location, String workTime, String payDescription) {}
    public record StatusRequest(String status) {}
    public record ApplicationRow(long id, long jobId, long studentId, String studentName, String jobTitle,
                                 String status, LocalDateTime appliedAt, LocalDateTime updatedAt, boolean feedbackSubmitted) {}
    public record Message(long id, long applicationId, long senderId, String senderName, String senderRole,
                          String content, LocalDateTime createdAt) {}
    public record MessageRequest(String content) {}
    public record Feedback(long id, long applicationId, long studentId, int rating, String content, LocalDateTime createdAt) {}
    public record FeedbackRequest(int rating, String content) {}
    public record FeedbackSummary(long id, long applicationId, long studentId, String studentName, String jobTitle,
                                  int rating, String content, LocalDateTime createdAt) {}
}
