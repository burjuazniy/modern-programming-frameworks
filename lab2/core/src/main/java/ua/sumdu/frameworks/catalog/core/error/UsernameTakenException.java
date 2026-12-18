package ua.sumdu.frameworks.catalog.core.error;

public class UsernameTakenException extends BusinessRuleException {
    public UsernameTakenException(String username) {
        super("Username " + username + " is already taken");
    }
}
