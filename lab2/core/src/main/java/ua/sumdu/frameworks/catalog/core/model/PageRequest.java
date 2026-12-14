package ua.sumdu.frameworks.catalog.core.model;

import ua.sumdu.frameworks.catalog.core.error.ValidationException;

/** Page number is 1-based; sort is a field name, prefixed with "-" for descending order. */
public record PageRequest(int page, int size, Sort sort) {

    public static final int DEFAULT_SIZE = 10;
    public static final int MAX_SIZE = 100;

    public PageRequest {
        if (page < 1) {
            throw new ValidationException("page must be >= 1");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new ValidationException("size must be between 1 and " + MAX_SIZE);
        }
        if (sort == null) {
            throw new ValidationException("sort is required");
        }
    }

    public int offset() {
        return (page - 1) * size;
    }

    public record Sort(String field, boolean descending) {

        public static Sort parse(String value) {
            if (value == null || value.isBlank()) {
                throw new ValidationException("sort must not be empty");
            }
            boolean desc = value.startsWith("-");
            return new Sort(desc ? value.substring(1) : value, desc);
        }

        @Override
        public String toString() {
            return (descending ? "-" : "") + field;
        }
    }
}
