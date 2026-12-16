package ua.sumdu.frameworks.catalog.core.service;

import ua.sumdu.frameworks.catalog.core.error.ValidationException;

/** Field checks shared by the services. */
interface Rules {

    static long positive(String field, long id) {
        if (id <= 0) {
            throw new ValidationException(field + " must be a positive integer");
        }
        return id;
    }

    /** Returns the value without surrounding spaces. */
    static String required(String field, String value, int max) {
        String v = value == null ? "" : value.strip();
        if (v.isEmpty()) {
            throw new ValidationException(field + " is required");
        }
        if (v.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters");
        }
        return v;
    }
}
