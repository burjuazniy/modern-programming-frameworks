CREATE TABLE IF NOT EXISTS books (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title          VARCHAR(200) NOT NULL,
    author         VARCHAR(200) NOT NULL,
    published_year INT          NOT NULL
);

CREATE TABLE IF NOT EXISTS comments (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    book_id    BIGINT        NOT NULL REFERENCES books (id),
    author     VARCHAR(64)   NOT NULL,
    message    VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX IF NOT EXISTS comments_book_idx ON comments (book_id);
