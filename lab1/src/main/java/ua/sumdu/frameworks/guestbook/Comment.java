package ua.sumdu.frameworks.guestbook;

public record Comment(long id, String author, String text, String createdAt) {
}
