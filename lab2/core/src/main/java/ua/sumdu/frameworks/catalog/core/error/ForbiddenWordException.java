package ua.sumdu.frameworks.catalog.core.error;

public class ForbiddenWordException extends ValidationException {

    private final String word;

    public ForbiddenWordException(String word) {
        super("The comment contains a forbidden word: " + word);
        this.word = word;
    }

    public String word() {
        return word;
    }
}
