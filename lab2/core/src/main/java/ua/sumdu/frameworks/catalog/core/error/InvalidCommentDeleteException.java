package ua.sumdu.frameworks.catalog.core.error;

public class InvalidCommentDeleteException extends ValidationException {

    private final String field;

    public InvalidCommentDeleteException(String field, String problem) {
        super(field + " " + problem);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
