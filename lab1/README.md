# Лабораторна робота 1. Книга відгуків (Maven + Jetty + JDBC/H2)

Веб-додаток на Jakarta Servlet: одна сторінка з формою відгуку та списком відгуків, REST-ендпоїнт `/comments`, збереження в H2 через JDBC, логування через SLF4J + Logback.

## Версії

| Компонент | Версія |
|---|---|
| JDK | 25 (компіляція з `release` 21) |
| Maven | 3.9.16 |
| Jetty (jetty-maven-plugin) | 11.0.26 |
| jakarta.servlet-api | 5.0.0 (provided) |
| H2 | 2.5.252 |
| jackson-databind | 2.23.1 |
| slf4j-api / logback-classic | 2.0.20 / 1.5.38 |

## Запуск

```
cd lab1
mvn jetty:run
```

Після рядка `Started Server` відкрити http://localhost:8080/

Зупинка: `Ctrl+C`.

У консолі Windows (кодова сторінка 866) кирилиця в логах відображається некоректно, бо Logback пише UTF-8. Перед запуском перемкніть консоль на UTF-8:

```
chcp 65001
```

## База даних

- URL: `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE`
- Файл: `lab1/data/guest.mv.db` (шлях відносно каталогу, з якого запущено `mvn`)
- Користувач `sa`, пароль порожній.
- Таблиця створюється автоматично при старті:

```sql
CREATE TABLE IF NOT EXISTS comments (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    author     VARCHAR(64)   NOT NULL,
    message    VARCHAR(1000) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL
)
```

## Ендпоїнти

| Метод | Шлях | Опис | Відповідь |
|---|---|---|---|
| GET | `/` | Сторінка з формою і списком відгуків | 200, HTML |
| GET | `/comments` | Список відгуків, останні зверху | 200, JSON |
| POST | `/comments` | Додати відгук (`author`, `text`) | 204 без тіла |

POST приймає як форму (`application/x-www-form-urlencoded`), так і JSON (`application/json`).

Валідація: `author` обов'язковий, не більше 64 символів; `text` обов'язковий, не більше 1000 символів. Пробіли на краях обрізаються.

Коди відповіді POST: 204 (успіх), 400 (помилка валідації або некоректний JSON), 500 (збій БД). Для 400 і 500 у тілі повертається JSON виду `{"error": "..."}`.

Приклад відповіді `GET /comments`:

```json
[
  {"id": 2, "author": "Ivan", "text": "Second comment", "createdAt": "2026-12-14T14:06:51.854391+02:00"},
  {"id": 1, "author": "Олена", "text": "Дуже корисна лабораторна", "createdAt": "2026-12-14T14:06:40.120000+02:00"}
]
```

Перевірка з консолі:

```
curl -i -X POST -H "Content-Type: application/json" -d "{\"author\":\"Ivan\",\"text\":\"Hello\"}" http://localhost:8080/comments
curl http://localhost:8080/comments
```

## Структура проєкту

```
lab1/
  pom.xml
  src/main/java/ua/sumdu/frameworks/guestbook/
    AppInit.java          слухач старту контексту: DataSource + створення таблиці
    CommentsServlet.java  сервлет /comments: doGet, doPost, валідація
    CommentDao.java       JDBC-запити (SELECT, INSERT)
    Comment.java          record для JSON-відповіді
  src/main/resources/logback.xml
  src/main/webapp/index.html
```

## Логування

Після успішного додавання сервлет пише один INFO-запис:

```
14:07:30.316 INFO  [qtp314462083-70] u.s.f.guestbook.CommentsServlet - New comment: id=5, author=Тарас, length=30
```
