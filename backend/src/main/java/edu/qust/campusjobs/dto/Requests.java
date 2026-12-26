package edu.qust.campusjobs.dto;

public final class Requests {
    private Requests() {}

    public record Register(String username, String password, String displayName) {}
    public record Login(String username, String password) {}
    public record UserResponse(long id, String username, String role, String displayName) {}
    public record AuthResponse(String token, UserResponse user) {}
    public record Job(String title, String description, String location, String workTime, String payDescription) {}
    public record Status(String status) {}
    public record Message(String content) {}
    public record Feedback(int rating, String content) {}
}
