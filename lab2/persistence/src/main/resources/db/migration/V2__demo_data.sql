INSERT INTO books (title, author, published_year) VALUES
    ('Clean Code', 'Robert C. Martin', 2008),
    ('Refactoring', 'Martin Fowler', 2018),
    ('Effective Java', 'Joshua Bloch', 2018),
    ('Design Patterns', 'Erich Gamma, Richard Helm, Ralph Johnson, John Vlissides', 1994),
    ('The Pragmatic Programmer', 'David Thomas, Andrew Hunt', 2019),
    ('Domain-Driven Design', 'Eric Evans', 2003),
    ('Patterns of Enterprise Application Architecture', 'Martin Fowler', 2002),
    ('Clean Architecture', 'Robert C. Martin', 2017),
    ('Java Concurrency in Practice', 'Brian Goetz', 2006),
    ('Head First Design Patterns', 'Eric Freeman, Elisabeth Robson', 2004),
    ('Working Effectively with Legacy Code', 'Michael Feathers', 2004),
    ('Test-Driven Development: By Example', 'Kent Beck', 2002),
    ('Implementing Domain-Driven Design', 'Vaughn Vernon', 2013),
    ('Building Microservices', 'Sam Newman', 2021),
    ('Release It!', 'Michael T. Nygard', 2018),
    ('Designing Data-Intensive Applications', 'Martin Kleppmann', 2017),
    ('The Mythical Man-Month', 'Frederick P. Brooks Jr.', 1975),
    ('Code Complete', 'Steve McConnell', 2004),
    ('Structure and Interpretation of Computer Programs', 'Harold Abelson, Gerald Jay Sussman', 1996),
    ('Introduction to Algorithms', 'Thomas H. Cormen, Charles E. Leiserson, Ronald L. Rivest, Clifford Stein', 2022);

INSERT INTO users (username, role) VALUES
    ('Олена', 'USER'),
    ('Andrii', 'USER'),
    ('Ihor', 'USER');

-- Ages are counted from the moment the migration runs. The first comment is two days old,
-- so the 24-hour rule for changing and deleting comments can be seen without waiting.
INSERT INTO comments (book_id, user_id, message, created_at) VALUES
    ((SELECT id FROM books WHERE title = 'Clean Code'), (SELECT id FROM users WHERE username = 'Олена'),
     'Обов''язкова книга для кожного розробника.', DATEADD('DAY', -2, CURRENT_TIMESTAMP)),
    ((SELECT id FROM books WHERE title = 'Clean Code'), (SELECT id FROM users WHERE username = 'Andrii'),
     'Chapter about naming is the best one.', DATEADD('HOUR', -3, CURRENT_TIMESTAMP)),
    ((SELECT id FROM books WHERE title = 'Clean Architecture'), (SELECT id FROM users WHERE username = 'Ihor'),
     'Good companion to Clean Code.', DATEADD('HOUR', -30, CURRENT_TIMESTAMP)),
    ((SELECT id FROM books WHERE title = 'Domain-Driven Design'), (SELECT id FROM users WHERE username = 'Олена'),
     'Єдина мова проєкту змінила наш підхід до моделі.', DATEADD('HOUR', -5, CURRENT_TIMESTAMP));
