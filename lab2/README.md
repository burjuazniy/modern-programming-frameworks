# Лабораторна робота 8. JPA, Hibernate і Flyway

Гілка `lab8-jpa`: доступ до даних переведено з JDBC на JPA (Hibernate і Spring Data JPA), схемою бази керують міграції Flyway. Відгуки тепер належать користувачам, а кожен користувач має сторінку зі своїми відгуками. Попередні версії: сервлети в гілці `main`, Javalin в `lab3-javalin`, Spring Boot в `lab4-spring-boot`, REST на Spring MVC в `lab5-spring-mvc`, сторінки Thymeleaf в `lab6-thymeleaf`, листи FreeMarker в `lab7-freemarker`.

Каталог книг з відгуками: багатомодульний Maven-проєкт, де доменна логіка (core), доступ до даних через JPA/H2 (persistence) і HTTP-інтерфейс (web) розділені на окремі модулі. Архітектурні правила перевіряються тестами ArchUnit.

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
| Hibernate ORM | 7.4.15.Final |
| Spring Data JPA | 4.2.0 |
| Flyway | 12.11.0 |
| HikariCP | 7.1.0 |
| H2 | 2.5.252 |
| Jackson | 3.1.8 |
| JUnit | 6.1.3 |
| ArchUnit (archunit-junit6) | 1.5.1 |

Усі версії, крім ArchUnit, задає BOM `spring-boot-dependencies`, підключений у кореневому `pom.xml`.

## Модулі і залежності

```
catalog (pom)
+-- core         (jar)  домен: Book, User, Comment, Page, PageRequest; порти; сервіси з бізнес-правилами
+-- persistence  (jar)  JPA/H2: сутності, репозиторії, міграції Flyway    depends on: core
+-- web          (jar)  Spring Boot: запуск, контролери, налаштування     depends on: core (compile),
                                                                                      persistence (runtime)
```

- `core` не залежить від Spring: його сервіси стають бінами в `CatalogConfig`. Єдина залежність, `jakarta.transaction-api`, дає стандартну анотацію `@Transactional`. Spring читає її і відкриває транзакцію на кожен виклик сервісу.
- `persistence` залежить від `core`, `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway` і H2. JDBC напряму не використовує жоден модуль, це перевіряє ArchUnit.
- `web` компілюється тільки проти `core`. Модуль `persistence` підключено зі scope `runtime`, його репозиторії знаходить сканування компонентів.

```
lab2/
  pom.xml
  core/src/main/java/ua/sumdu/frameworks/catalog/core/
    model/    Book, User, Role, Comment, Page, PageRequest
    port/     CatalogRepositoryPort, CommentRepositoryPort, UserRepositoryPort
    service/  CatalogService, CommentService, UserService
    error/    ValidationException, NotFoundException, BusinessRuleException
  persistence/src/main/java/ua/sumdu/frameworks/catalog/persistence/
    entity/       BookEntity, UserEntity, CommentEntity (@Entity)
    repository/   BookRepository, UserRepository, CommentRepository (Spring Data JpaRepository)
    JpaCatalogStore, JpaCommentStore, JpaUserStore   @Repository: реалізації портів core
    PersistenceConfig    @EnableJpaRepositories, @EntityScan
  persistence/src/main/resources/db/migration/
    V1__init.sql, V2__demo_data.sql
  web/src/main/java/sumdu/edu/ua/web/
    CatalogApplication   main(), @SpringBootApplication
    CatalogConfig        @Configuration: біни clock, catalogService, commentService
    CatalogProperties    @ConfigurationProperties: секція catalog
    AppInfoService       @Service: дані для /info
    WebConfig            @Configuration, @EnableWebMvc: стилі, перенаправлення з /
    BooksController, CommentsController, UsersController   @Controller: сторінки і форми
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
    templates/            books, book, book-form, comment-form, users, user-comments, error
    templates/fragments/  header (head, заголовок з навігацією), form (поле форми з помилками)
    mail-templates/       new_book.ftl, шаблон листа
    static/css/style.css, static/img/logo.png
  web/src/test/java/
    sumdu/edu/ua/web/CatalogApplicationTest, NewBookMailTest, StorageFailureTest, TransactionTest
    ua/sumdu/frameworks/catalog/ArchitectureTest
```

## Збірка і тести

```
cd lab2
mvn clean install
```

Запускаються модульні тести core, тести persistence (`@DataJpaTest`: міграції Flyway на H2 у пам'яті, звірка сутностей зі схемою, кількість SQL-запитів), тести застосунку (`@SpringBootTest` на вільному порту з H2 у пам'яті: склад контексту і справжні HTTP-запити) та архітектурні тести ArchUnit.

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
| `spring.datasource.url` | `jdbc:h2:file:./data/library;AUTO_SERVER=TRUE` | база даних |
| `spring.flyway.locations` | `classpath:db/migration` | де шукати міграції |
| `spring.jpa.hibernate.ddl-auto` | `validate` | Hibernate не змінює схему, лише перевіряє її при старті |
| `spring.jpa.open-in-view` | `false` | сесія Hibernate закривається разом з транзакцією сервісу |
| `spring.h2.console.enabled` | `true` | H2 Console на `/h2-console` |
| `logging.level.org.hibernate.SQL` | `debug` | SQL-запити Hibernate у лозі |
| `catalog.title` | `Каталог книг` | власний параметр: назва в `/info` |
| `catalog.default-page-size` | `10` | власний параметр: розмір сторінки, якщо `size` не вказано |

Будь-який параметр можна перевизначити при запуску:

```
java -jar web/target/catalog-web-1.0-SNAPSHOT.jar --server.port=8081 --catalog.default-page-size=5
```

## База даних

- Файл: `lab2/data/library.mv.db` (відносно каталогу, з якого запущено jar; `spring-boot:run` налаштовано на `lab2`). Це новий файл: `data/catalog.mv.db` з попередніх лабораторних має таблиці, створені без Flyway, і Flyway відмовився б з ним працювати.
- Схему створює Flyway при старті. `V1__init.sql` створює таблиці `books`, `users`, `comments` із зовнішніми ключами `comments.book_id` і `comments.user_id`. `V2__demo_data.sql` додає 20 книг, трьох користувачів і чотири відгуки. Один відгук створено за два дні до першого запуску, щоб правило 24 годин можна було перевірити одразу. Застосовані версії записано в таблиці `flyway_schema_history`.
- Нова зміна схеми додається новим файлом `V3__...sql`. Уже застосовані файли змінювати не можна: Flyway порівнює їхні контрольні суми і не запуститься.
- Користувачі поки без входу в систему: новий автор відгуку стає користувачем з роллю `USER`, поле `password` порожнє.
- H2 Console: http://localhost:8080/h2-console, JDBC URL `jdbc:h2:file:./data/library;AUTO_SERVER=TRUE`, користувач `sa`, пароль порожній. Консоль лише для розробки.

| Сутність | Таблиця | Зв'язки |
|---|---|---|
| `BookEntity` | `books` | `@OneToMany(mappedBy = "book")` з `CascadeType.ALL` і `orphanRemoval`: видалення книги видаляє її відгуки |
| `UserEntity` | `users` | `@OneToMany(mappedBy = "user")` |
| `CommentEntity` | `comments` | `@ManyToOne(fetch = LAZY)` на книгу і на користувача; власник обох зв'язків |

Списки відгуків завантажуються разом із книгою і користувачем одним SELECT (`@EntityGraph`), без окремого запиту на кожен відгук.

## Сторінки

| Метод | Шлях | Опис | Відповідь |
|---|---|---|---|
| GET | `/books?q=&page=&size=&sort=` | Список книг: пошук за назвою або автором, сторінки з 1, `size` 1..100, `sort` = `id`, `title`, `author`, `year`, з `-` для спадання | `books.html` |
| GET | `/books/add` | Форма нової книги | `book-form.html` |
| POST | `/books/add` | Додати книгу: `title`, `author`, `year` (1000..2100) | перенаправлення на книгу або форма з помилками |
| GET | `/books/{id}` | Книга з відгуками і формою відгуку | `book.html` |
| POST | `/books/{id}/delete` | Видалити книгу разом з відгуками | перенаправлення на список |
| POST | `/comments` | Додати відгук: `bookId`, `author` (ім'я користувача), `text` | перенаправлення на книгу або сторінка з помилками |
| GET, POST | `/comments/{id}/edit` | Змінити текст відгуку (протягом 24 годин) | `comment-form.html`, потім перенаправлення |
| POST | `/comments/{id}/delete` | Видалити відгук (протягом 24 годин) | перенаправлення на книгу |
| GET | `/users` | Список користувачів | `users.html` |
| GET | `/users/{id}/comments` | Відгуки користувача, нові першими, з посиланнями на книги | `user-comments.html` |
| GET | `/info` | Назва, налаштування, кількість книг, час роботи | JSON |

Помилки показує сторінка `error.html` мовою користувача, зі статусом:

| Код | Коли |
|---|---|
| 400 | Некоректні параметри адреси: `page < 1`, недодатний `id`, невідоме поле `sort`, відсутній `bookId` |
| 404 | Сторінки, книги, відгуку або користувача не існує |
| 405 | Метод не підтримується для цього шляху |
| 409 | Відгук старший за 24 години і не може бути змінений або видалений |
| 500 | Збій бази даних або інша внутрішня помилка (деталі лише в лозі) |

## Логування

- `INFO`: міграції Flyway; після старту список власних бінів, їхніх залежностей і маршрутів; кожен HTTP-запит; створення і видалення книги; надсилання листа; створення, зміна і видалення відгуку.
- `DEBUG`, `TRACE`: SQL-запити Hibernate (`org.hibernate.SQL`) і значення їхніх параметрів (`org.hibernate.orm.jdbc.bind`).
- `WARN`: кожна відповідь 4xx (код, метод, шлях, причина).
- `ERROR`: кожна відповідь 5xx разом зі стеком винятку; лист, який не вдалося надіслати.

Звіт автоконфігурації (які конфігурації застосовано і чому) виводиться з параметром `--debug`.

Щоб побачити 500, можна запустити застосунок з наявною базою лише для читання і спробувати додати відгук:

```
java -jar web/target/catalog-web-1.0-SNAPSHOT.jar "--spring.datasource.url=jdbc:h2:file:./data/library;ACCESS_MODE_DATA=r"
```

## Правила ArchUnit

- web не залежить від persistence;
- core не залежить від `org.springframework`, `jakarta.servlet`, `jakarta.persistence`, `org.hibernate`, `org.h2`;
- жоден модуль не використовує JDBC напряму (`java.sql`, `javax.sql`, `org.springframework.jdbc`);
- сутності JPA (`@Entity`) лише у persistence;
- контролери (`*Controller`) лише у web;
- Spring MVC (`org.springframework.web`) використовується лише у web;
- DAO і репозиторії (`*Dao`, `*Repository`, реалізації портів) лише у persistence;
- шари: web і persistence ніхто не використовує, core використовують лише persistence і web;
- усі конструктори класів core, крім enum, публічні.
