# Лабораторна робота 3. Каталог книг на Javalin

Гілка `lab3-javalin`: HTTP-рівень (модуль web) проєкту з лабораторної 2 переписано з Servlet API на мікрофреймворк Javalin. Модулі `core` і `persistence` не змінювались. Версія на сервлетах лишається в гілці `main`.

Каталог книг з відгуками: багатомодульний Maven-проєкт, де доменна логіка (core), доступ до даних через JDBC/H2 (persistence) і HTTP-інтерфейс (web) розділені на окремі модулі. Архітектурні правила перевіряються тестами ArchUnit.

## Версії

| Компонент | Версія |
|---|---|
| JDK | 25 (компіляція з `release` 21) |
| Maven | 3.9.16 |
| Javalin | 6.7.0 (вбудований Jetty 11.0.25) |
| H2 | 2.5.252 |
| jackson-databind | 2.23.1 |
| slf4j-api / logback-classic | 2.0.20 / 1.5.38 |
| JUnit | 6.1.3 |
| ArchUnit (archunit-junit6) | 1.5.1 |

Javalin 6, а не 7: у версії 7 маршрути задаються в `config.routes` під час створення, а завдання вимагає `app.get()`, `app.post()`, `app.delete()`, `app.before()`, `app.exception()`.

## Модулі і залежності

```
catalog (pom)
+-- core         (jar)  домен: Book, Comment, Page, PageRequest; порти; сервіси з бізнес-правилами
+-- persistence  (jar)  JDBC/H2: реалізації портів, схема, демо-дані      depends on: core
+-- web          (jar)  Javalin: маршрути, обробники, JSON, логування     depends on: core (compile),
                                                                                      persistence (runtime)
```

- `core` не залежить ні від чого, крім JDK.
- `persistence` залежить лише від `core` і H2.
- `web` компілюється тільки проти `core`. Модуль `persistence` підключено зі scope `runtime`: він є на classpath під час запуску, але класи web не можуть на нього посилатися. Реалізацію портів web отримує через `java.util.ServiceLoader` (інтерфейс `PersistenceProvider` у core, реєстрація в `persistence/src/main/resources/META-INF/services`).

```
lab2/
  pom.xml
  core/src/main/java/ua/sumdu/frameworks/catalog/core/
    model/    Book, Comment, Page, PageRequest
    port/     CatalogRepositoryPort, CommentRepositoryPort, PersistenceProvider
    service/  CatalogService, CommentService
    error/    ValidationException, NotFoundException, BusinessRuleException, DataAccessException
  persistence/src/main/java/ua/sumdu/frameworks/catalog/persistence/
    JdbcPersistenceProvider, JdbcCatalogRepository, JdbcCommentRepository, SchemaInitializer
  web/src/main/java/sumdu/edu/ua/web/
    JavalinBookApp   запуск, маршрути, app.before(), app.exception()
    BooksController  обробники маршрутів (Context)
    Errors           єдиний формат помилок і їх логування
    Json             структури JSON-відповідей
  web/src/main/resources/public/index.html
  web/src/test/java/sumdu/edu/ua/web/JavalinBookAppTest.java
  web/src/test/java/ua/sumdu/frameworks/catalog/ArchitectureTest.java
```

## Збірка і тести

```
cd lab2
mvn clean install
```

Запускаються модульні тести core і persistence, HTTP-тести маршрутів (`JavalinBookAppTest`, справжні запити до застосунку на вільному порту) та архітектурні тести ArchUnit (в модулі web, бо лише його тестовий classpath містить усі три модулі).

## Запуск

```
cd lab2
mvn install
mvn -pl web exec:java
```

Клас запуску: `sumdu.edu.ua.web.JavalinBookApp`. Порт 8080, інший можна задати через `-Dcatalog.port=...`. Після рядка `Listening on http://localhost:8080/` відкрити http://localhost:8080/ (сторінка каталогу з пошуком, сортуванням, пагінацією і сторінкою книги з відгуками).

У консолі Windows перед запуском варто виконати `chcp 65001`, інакше кирилиця в логах відображається некоректно.

## База даних

- URL за замовчуванням: `jdbc:h2:file:./data/catalog;AUTO_SERVER=TRUE`
- Файл: `lab2/data/catalog.mv.db` (відносно каталогу, з якого запущено `mvn`).
- Інший URL можна задати властивістю `-Dcatalog.db.url=...`.
- Схема створюється при старті (`persistence/src/main/resources/db/schema.sql`), порожня база заповнюється 20 книгами і трьома відгуками. Один відгук створено два дні тому, щоб правило 24 годин можна було перевірити одразу.

## Ендпоїнти

| Метод | Шлях | Опис | Успіх |
|---|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | Список книг: пошук за назвою або автором, сторінки з 1, `size` 1..100 (10 за замовчуванням), `sort` = `id`, `title`, `author`, `year`, з `-` для спадання | 200 |
| GET | `/books/{id}` | Книга з відгуками | 200 |
| GET | `/books/{id}/comments` | Відгуки книги, нові зверху | 200 |
| POST | `/books/{id}/comments` | Додати відгук, тіло `{"author": "...", "text": "..."}` | 201, `Location` |
| DELETE | `/books/{id}/comments/{commentId}` | Видалити відгук (лише протягом 24 годин після створення) | 204 |

Усі відповіді API мають `Content-Type: application/json;charset=utf-8`. Помилки повертаються в одному форматі:

```json
{"status": 404, "error": "Not Found", "message": "Book 999 not found", "path": "/books/999", "timestamp": "..."}
```

| Код | Коли |
|---|---|
| 400 | Некоректні параметри або тіло: `page < 1`, невідоме поле `sort`, порожній `author`, текст понад 1000 символів, не JSON |
| 404 | Книги або відгуку не існує |
| 405 | Метод не підтримується для цього шляху |
| 409 | Відгук старший за 24 години і не може бути видалений |
| 500 | Збій бази даних або інша внутрішня помилка (деталі лише в лозі) |

## Логування

- `INFO`: кожен HTTP-запит (`app.before()`); створення і видалення відгуку (id, bookId, author, довжина тексту або час створення).
- `WARN`: кожна відповідь 4xx (код, метод, шлях, причина).
- `ERROR`: кожна відповідь 5xx разом зі стеком винятку.

Щоб побачити 500, можна запустити застосунок з базою лише для читання і спробувати додати відгук:

```
mvn -pl web exec:java "-Dcatalog.db.url=jdbc:h2:file:./data/catalog;ACCESS_MODE_DATA=r"
```

## Правила ArchUnit

- web не залежить від persistence;
- core не залежить від `io.javalin`, `jakarta.servlet`, `java.sql`, `javax.sql`, `org.h2`;
- контролери (`*Controller`) лише у web;
- Javalin використовується лише у web;
- DAO і репозиторії (`*Dao`, `*Repository`, реалізації портів) лише у persistence;
- шари: web і persistence ніхто не використовує, core використовують лише persistence і web;
- усі конструктори класів core публічні.
