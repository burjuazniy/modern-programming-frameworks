# Лабораторна робота 5. Spring MVC

Гілка `lab5-spring-mvc`: веб-шар каталогу книг працює на Spring MVC з явною конфігурацією (`WebConfig` з `@EnableWebMvc`), відгуки мають окремий контролер `/comments` з повним CRUD. Попередні версії: сервлети в гілці `main`, Javalin в `lab3-javalin`, перехід на Spring Boot в `lab4-spring-boot`.

Каталог книг з відгуками: багатомодульний Maven-проєкт, де доменна логіка (core), доступ до даних через JDBC/H2 (persistence) і HTTP-інтерфейс (web) розділені на окремі модулі. Архітектурні правила перевіряються тестами ArchUnit.

## Версії

| Компонент | Версія |
|---|---|
| JDK | 25 (компіляція з `release` 21) |
| Maven | 3.9.16 |
| Spring Boot | 4.2.0 (Spring Framework 7.1.0) |
| Tomcat (вбудований) | 11.0.27 |
| HikariCP | 7.1.0 |
| H2 | 2.5.252 |
| Jackson | 3.1.8 |
| JUnit | 6.1.3 |
| ArchUnit (archunit-junit6) | 1.5.1 |

Усі версії, крім ArchUnit, задає BOM `spring-boot-dependencies`, підключений у кореневому `pom.xml`.

## Модулі і залежності

```
catalog (pom)
+-- core         (jar)  домен: Book, Comment, Page, PageRequest; порти; сервіси з бізнес-правилами
+-- persistence  (jar)  JDBC/H2: реалізації портів, схема, демо-дані      depends on: core
+-- web          (jar)  Spring Boot: запуск, контролери, налаштування     depends on: core (compile),
                                                                                      persistence (runtime)
```

- `core` не залежить ні від чого, крім JDK: анотацій Spring у ньому немає, його сервіси стають бінами в `CatalogConfig`.
- `persistence` залежить від `core`, `spring-boot-starter-jdbc` і H2.
- `web` компілюється тільки проти `core`. Модуль `persistence` підключено зі scope `runtime`, його репозиторії знаходить сканування компонентів.

```
lab2/
  pom.xml
  core/src/main/java/ua/sumdu/frameworks/catalog/core/
    model/    Book, Comment, Page, PageRequest
    port/     CatalogRepositoryPort, CommentRepositoryPort
    service/  CatalogService, CommentService
    error/    ValidationException, NotFoundException, BusinessRuleException, DataAccessException
  persistence/src/main/java/ua/sumdu/frameworks/catalog/persistence/
    JdbcCatalogRepository, JdbcCommentRepository (@Repository), SchemaInitializer (@Component)
  web/src/main/java/sumdu/edu/ua/web/
    CatalogApplication   main(), @SpringBootApplication
    CatalogConfig        @Configuration: біни clock, catalogService, commentService
    CatalogProperties    @ConfigurationProperties: секція catalog
    AppInfoService       @Service: дані для /info
    WebConfig            @Configuration, @EnableWebMvc: статична сторінка, перенаправлення з /
    BooksController, CommentsController, InfoController   @RestController
    ApiExceptionHandler  @RestControllerAdvice: єдиний формат помилок
    RequestLogFilter     @Component: лог кожного запиту
    BeanReport           @Component: список власних бінів у лозі після старту
    RouteReport          @Component: список маршрутів у лозі після старту
    Json                 структури JSON-запитів і відповідей
  web/src/main/resources/
    application.yaml, logback-spring.xml, public/index.html
  web/src/test/java/
    sumdu/edu/ua/web/CatalogApplicationTest, StorageFailureTest
    ua/sumdu/frameworks/catalog/ArchitectureTest
```

## Збірка і тести

```
cd lab2
mvn clean install
```

Запускаються модульні тести core і persistence, тести застосунку (`@SpringBootTest` на вільному порту з H2 у пам'яті: склад контексту і справжні HTTP-запити) та архітектурні тести ArchUnit.

## Запуск

```
cd lab2
mvn install
mvn -pl web spring-boot:run
```

або готовий jar:

```
java -jar web/target/catalog-web-1.0-SNAPSHOT.jar
```

Після рядка `Started CatalogApplication` відкрити http://localhost:8080/. У консолі Windows перед запуском варто виконати `chcp 65001`, інакше кирилиця в логах відображається некоректно.

## Spring MVC

- `DispatcherServlet` реєструє Spring Boot на шляху `/`, він приймає всі запити і передає їх методам контролерів.
- `@EnableWebMvc` у `WebConfig` вимикає автоконфігурацію MVC у Spring Boot, зокрема роздачу статичних файлів і стартову сторінку. Тому `/index.html` і перенаправлення з `/` налаштовано в `WebConfig`.
- Після старту `RouteReport` виводить у лог шлях `DispatcherServlet` і таблицю маршрутів.

## Налаштування

Файл `web/src/main/resources/application.yaml`:

| Параметр | Значення | Призначення |
|---|---|---|
| `spring.application.name` | `book-catalog` | назва застосунку |
| `server.port` | `8080` | порт сервера |
| `spring.datasource.url` | `jdbc:h2:file:./data/catalog;AUTO_SERVER=TRUE` | база даних |
| `catalog.title` | `Каталог книг` | власний параметр: назва в `/info` |
| `catalog.default-page-size` | `10` | власний параметр: розмір сторінки, якщо `size` не вказано |

Будь-який параметр можна перевизначити при запуску:

```
java -jar web/target/catalog-web-1.0-SNAPSHOT.jar --server.port=8081 --catalog.default-page-size=5
```

## База даних

- Файл: `lab2/data/catalog.mv.db` (відносно каталогу, з якого запущено jar; `spring-boot:run` налаштовано на `lab2`).
- Схема створюється при старті (`persistence/src/main/resources/db/schema.sql`), порожня база заповнюється 20 книгами і трьома відгуками. Один відгук створено два дні тому, щоб правило 24 годин можна було перевірити одразу.

## Ендпоїнти

| Метод | Шлях | Опис | Успіх |
|---|---|---|---|
| GET | `/info` | Назва, налаштування, кількість книг, час роботи | 200 |
| GET | `/books?q=&page=&size=&sort=` | Список книг: пошук за назвою або автором, сторінки з 1, `size` 1..100, `sort` = `id`, `title`, `author`, `year`, з `-` для спадання | 200 |
| GET | `/books/{id}` | Книга з відгуками | 200 |
| GET | `/comments?bookId=` | Відгуки книги, нові зверху | 200 |
| GET | `/comments/{id}` | Один відгук | 200 |
| POST | `/comments` | Додати відгук, тіло `{"bookId": 2, "author": "...", "text": "..."}` | 201, `Location` |
| PATCH | `/comments/{id}` | Змінити текст, тіло `{"text": "..."}` (лише протягом 24 годин після створення) | 200 |
| DELETE | `/comments/{id}` | Видалити відгук (лише протягом 24 годин після створення) | 204 |

Усі відповіді API мають `Content-Type: application/json;charset=UTF-8`. Помилки повертаються в одному форматі:

```json
{"status": 404, "error": "Not Found", "message": "Book 999 not found", "path": "/books/999", "timestamp": "..."}
```

| Код | Коли |
|---|---|
| 400 | Некоректні параметри або тіло: `page < 1`, недодатний `id`, відсутній `bookId`, невідоме поле `sort`, порожній `author`, текст понад 1000 символів, не JSON |
| 404 | Книги або відгуку не існує |
| 405 | Метод не підтримується для цього шляху |
| 409 | Відгук старший за 24 години і не може бути змінений або видалений |
| 415 | Тіло запиту не `application/json` |
| 500 | Збій бази даних або інша внутрішня помилка (деталі лише в лозі) |

## Логування

- `INFO`: після старту список власних бінів, їхніх залежностей і маршрутів; кожен HTTP-запит; створення, зміна і видалення відгуку.
- `WARN`: кожна відповідь 4xx (код, метод, шлях, причина).
- `ERROR`: кожна відповідь 5xx разом зі стеком винятку.

Звіт автоконфігурації (які конфігурації застосовано і чому) виводиться з параметром `--debug`.

Щоб побачити 500, можна запустити застосунок з наявною базою лише для читання і спробувати додати відгук:

```
java -jar web/target/catalog-web-1.0-SNAPSHOT.jar "--spring.datasource.url=jdbc:h2:file:./data/catalog;ACCESS_MODE_DATA=r"
```

## Правила ArchUnit

- web не залежить від persistence;
- core не залежить від `org.springframework`, `jakarta.servlet`, `java.sql`, `javax.sql`, `org.h2`;
- контролери (`*Controller`) лише у web;
- Spring MVC (`org.springframework.web`) використовується лише у web;
- DAO і репозиторії (`*Dao`, `*Repository`, реалізації портів) лише у persistence;
- шари: web і persistence ніхто не використовує, core використовують лише persistence і web;
- усі конструктори класів core публічні.
