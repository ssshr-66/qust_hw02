package edu.qust.campusjobs.model;

import java.time.LocalDateTime;

public final class Models {
    private Models() {}

    public record User(long id, String username, String passwordHash, String role, String displayName) {}
    public record Job(long id, String title, String description, String location, String workTime,
                      String payDescription, String status, LocalDateTime createdAt, LocalDateTime updatedAt) {}
    public record Application(long id, long jobId, long studentId, String studentName, String jobTitle,
                              String status, LocalDateTime appliedAt, LocalDateTime updatedAt,
                              boolean feedbackSubmitted) {}
    public record Message(long id, long applicationId, long senderId, String senderName, String senderRole,
                          String content, LocalDateTime createdAt) {}
    public record Feedback(long id, long applicationId, long studentId, int rating, String content,
                           LocalDateTime createdAt) {}
    public record FeedbackSummary(long id, long applicationId, long studentId, String studentName, String jobTitle,
                                  int rating, String content, LocalDateTime createdAt) {}
}
