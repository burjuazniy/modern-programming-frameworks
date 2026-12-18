package ua.sumdu.frameworks.catalog.core.port;

import ua.sumdu.frameworks.catalog.core.error.ConfirmationNotSentException;

public interface ConfirmationPort {

    /** Delivers the code to the address; throws {@link ConfirmationNotSentException} when that is impossible. */
    void send(String username, String email, String code);
}
