package ua.sumdu.frameworks.catalog.core.error;

public class CommentTooOldException extends BusinessRuleException {
    public CommentTooOldException(long commentId) {
        super("Comment " + commentId + " is older than 24 hours and can no longer be deleted");
    }
}
