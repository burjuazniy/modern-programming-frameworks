# Лабораторна робота 7. HTML-листи з FreeMarker

Гілка `lab7-freemarker`: після додавання книги застосунок надсилає HTML-лист, який формує FreeMarker, через SMTP Gmail. Сторінки, як і раніше, формує Thymeleaf. Попередні версії: сервлети в гілці `main`, Javalin в `lab3-javalin`, Spring Boot в `lab4-spring-boot`, REST на Spring MVC в `lab5-spring-mvc`, сторінки Thymeleaf в `lab6-thymeleaf`.

Каталог книг з відгуками: багатомодульний Maven-проєкт, де доменна логіка (core), доступ до даних через JDBC/H2 (persistence) і HTTP-інтерфейс (web) розділені на окремі модулі. Архітектурні правила перевіряються тестами ArchUnit.

## Версії

| Компонент | Версія |
|---|---|
| JDK | 25 (компіляція з `release` 21) |
| Maven | 3.9.16 |
| Spring Boot | 4.2.0 (Spring Framework 7.1.0) |
| Tomcat (вбудований) | 11.0.27 |
| Thymeleaf | 3.1.7 |
| FreeMarker | 2.3.35 |
| GreenMail (тести) | 2.1.18 |
| Hibernate Validator | 9.1.6 |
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
    WebConfig            @Configuration, @EnableWebMvc: стилі, перенаправлення з /
    BooksController, CommentsController   @Controller: сторінки і форми
    BookForm, CommentForm, CommentTextForm   об'єкти форм з правилами перевірки
    InfoController       @RestController: /info у JSON
    MailService          @Service: лист про нову книгу
    EmailTemplateProcessor   @Component: рендеринг шаблонів FreeMarker
    EmailFreemarkerConfig    @Configuration: налаштування FreeMarker для листів
    CatalogMailProperties    @ConfigurationProperties: секція catalog.mail
    ErrorPageHandler     @ControllerAdvice: сторінка помилки
    RequestLogFilter     @Component: лог кожного запиту
    BeanReport           @Component: список власних бінів у лозі після старту
    RouteReport          @Component: список маршрутів у лозі після старту
  web/src/main/resources/
    application.yaml, logback-spring.xml
    messages.properties, messages_en.properties   тексти інтерфейсу
    templates/            books, book, book-form, comment-form, error
    templates/fragments/  header (head, заголовок з навігацією), form (поле форми з помилками)
    mail-templates/       new_book.ftl, шаблон листа
    static/css/style.css, static/img/logo.png
  web/src/test/java/
    sumdu/edu/ua/web/CatalogApplicationTest, NewBookMailTest, StorageFailureTest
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
- `@EnableWebMvc` у `WebConfig` вимикає автоконфігурацію MVC у Spring Boot, зокрема роздачу статичних файлів і стартову сторінку. Тому `/css/**` і перенаправлення з `/` на `/books` налаштовано в `WebConfig`. Thymeleaf і далі налаштовує Spring Boot.
- Після старту `RouteReport` виводить у лог шлях `DispatcherServlet` і таблицю маршрутів.

## Мови

Мова береться із заголовка `Accept-Language`, тобто з налаштувань браузера. Для `en` використовується `messages_en.properties`, для всіх інших мов `messages.properties` (українська).

```
curl -H "Accept-Language: en" http://localhost:8080/books/add
```

## Листи

Лист надсилається після збереження книги. Якщо надіслати його не вдалося, книга все одно додана, а причина є в лозі (`ERROR`).

Для Gmail потрібні двофакторна автентифікація і App Password (Google Account, Security, App Passwords). Логін і пароль передаються лише через змінні середовища, у репозиторій їх додавати не можна:

| Змінна | Призначення | За замовчуванням |
|---|---|---|
| `MAIL_USERNAME` | адреса Gmail, вона ж відправник | порожньо |
| `MAIL_PASSWORD` | App Password, 16 символів | порожньо |
| `MAIL_TO` | отримувач | `MAIL_USERNAME` |
| `MAIL_HOST`, `MAIL_PORT` | SMTP-сервер | `smtp.gmail.com`, `587` |

```
$env:MAIL_USERNAME = "you@gmail.com"
$env:MAIL_PASSWORD = Read-Host "App Password" -MaskInput
mvn -pl web spring-boot:run
```

Без `MAIL_USERNAME` і `MAIL_TO` листи вимкнено, застосунок працює як звичайно. Тести реальних листів не надсилають: вони запускають локальний SMTP-сервер GreenMail.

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

## Сторінки

| Метод | Шлях | Опис | Відповідь |
|---|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | Список книг: пошук за назвою або автором, сторінки з 1, `size` 1..100, `sort` = `id`, `title`, `author`, `year`, з `-` для спадання | `books.html` |
| GET | `/books/add` | Форма нової книги | `book-form.html` |
| POST | `/books/add` | Додати книгу: `title`, `author`, `year` (1000..2100) | перенаправлення на книгу або форма з помилками |
| GET | `/books/{id}` | Книга з відгуками і формою відгуку | `book.html` |
| POST | `/comments` | Додати відгук: `bookId`, `author`, `text` | перенаправлення на книгу або сторінка з помилками |
| GET, POST | `/comments/{id}/edit` | Змінити текст відгуку (протягом 24 годин) | `comment-form.html`, потім перенаправлення |
| POST | `/comments/{id}/delete` | Видалити відгук (протягом 24 годин) | перенаправлення на книгу |
| GET | `/info` | Назва, налаштування, кількість книг, час роботи | JSON |

Помилки показує сторінка `error.html` мовою користувача, зі статусом:

| Код | Коли |
|---|---|
| 400 | Некоректні параметри адреси: `page < 1`, недодатний `id`, невідоме поле `sort`, відсутній `bookId` |
| 404 | Сторінки, книги або відгуку не існує |
| 405 | Метод не підтримується для цього шляху |
| 409 | Відгук старший за 24 години і не може бути змінений або видалений |
| 500 | Збій бази даних або інша внутрішня помилка (деталі лише в лозі) |

## Логування

- `INFO`: після старту список власних бінів, їхніх залежностей і маршрутів; кожен HTTP-запит; створення книги; надсилання листа; створення, зміна і видалення відгуку.
- `WARN`: кожна відповідь 4xx (код, метод, шлях, причина).
- `ERROR`: кожна відповідь 5xx разом зі стеком винятку; лист, який не вдалося надіслати.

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
