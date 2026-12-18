# Лабораторна робота 10. Обробка винятків, AOP та тестування

Гілка `lab10-aop-testing`: видалення відгуку перевіряє дані в core і кидає власні винятки, глобальні обробники перетворюють їх на JSON або сторінку, аспекти логують виклики сервісів, а поведінку перевіряють тести з Mockito і MockMvc. Попередні версії: сервлети в гілці `main`, Javalin в `lab3-javalin`, Spring Boot в `lab4-spring-boot`, REST на Spring MVC в `lab5-spring-mvc`, сторінки Thymeleaf в `lab6-thymeleaf`, листи FreeMarker в `lab7-freemarker`, JPA і Flyway в `lab8-jpa`, Spring Security в `lab9-security`.

Каталог книг з відгуками: багатомодульний Maven-проєкт, де доменна логіка (core), доступ до даних через JPA/H2 (persistence) і HTTP-інтерфейс (web) розділені на окремі модулі. Архітектурні правила перевіряються тестами ArchUnit.

## Версії

| Компонент | Версія |
|---|---|
| JDK | 25 (компіляція з `release` 21) |
| Maven | 3.9.16 |
| Spring Boot | 4.2.0 (Spring Framework 7.1.0) |
| Spring Security | 7.2.0 |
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
| AspectJ | 1.9.27 |
| Mockito | 5.24.0 |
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

- `core` не залежить від Spring: його сервіси стають бінами в `CatalogConfig`. Він використовує лише стандартні анотації Jakarta: `@Transactional` і `@RolesAllowed`. Spring читає їх: відкриває транзакцію на кожен виклик сервісу і перевіряє роль.
- `persistence` залежить від `core`, `spring-boot-starter-data-jpa`, `spring-boot-starter-flyway` і H2. JDBC напряму не використовує жоден модуль, це перевіряє ArchUnit.
- `web` компілюється тільки проти `core`. Модуль `persistence` підключено зі scope `runtime`, його репозиторії знаходить сканування компонентів.

```
lab2/
  pom.xml
  core/src/main/java/ua/sumdu/frameworks/catalog/core/
    model/    Book, User, Account, Role, Comment, Page, PageRequest
    port/     CatalogRepositoryPort, CommentRepositoryPort, UserRepositoryPort,
              PasswordHashPort, ConfirmationPort
    service/  CatalogService, CommentService, UserService, AccountService
    error/    ValidationException, NotFoundException, BusinessRuleException, UsernameTakenException,
              ConfirmationNotSentException, BookNotFoundException, InvalidCommentDeleteException,
              CommentTooOldException, ForbiddenWordException
  persistence/src/main/java/ua/sumdu/frameworks/catalog/persistence/
    entity/       BookEntity, UserEntity, CommentEntity (@Entity)
    repository/   BookRepository, UserRepository, CommentRepository (Spring Data JpaRepository)
    JpaCatalogStore, JpaCommentStore, JpaUserStore   @Repository: реалізації портів core
    PersistenceConfig    @EnableJpaRepositories, @EntityScan
  persistence/src/main/resources/db/migration/
    V1__init.sql, V2__demo_data.sql, V3__accounts.sql
  web/src/main/java/sumdu/edu/ua/web/
    CatalogApplication   main(), @SpringBootApplication
    CatalogConfig        @Configuration: біни clock і сервіси core
    SecurityConfig       @Configuration: правила доступу, вхід і вихід, BCrypt
    CatalogUserDetailsService   @Service: облікові записи з бази для Spring Security
    AdminInitializer     @Component: перший адміністратор зі змінних середовища
    SecurityAuditListener    @Component: входи, невдалі входи і виходи в лозі
    AccountController    @Controller: вхід, реєстрація, підтвердження
    ConfirmationMailer   @Component: лист з посиланням для підтвердження
    ApiBooksController   @RestController: /api/books
    ApiErrors, ApiExceptionHandler   помилки API у JSON
    ErrorPagesController     @Controller: /403 і /404
    CatalogProperties    @ConfigurationProperties: секція catalog
    AppInfoService       @Service: дані для /info
    WebConfig            @Configuration, @EnableWebMvc: стилі, перенаправлення з /
    BooksController, CommentsController, UsersController   @Controller: сторінки і форми
    BookForm, CommentForm, RegistrationForm   об'єкти форм з правилами перевірки
    InfoController       @RestController: /info у JSON
    MailService          @Service: лист про нову книгу
    EmailTemplateProcessor   @Component: рендеринг шаблонів FreeMarker
    EmailFreemarkerConfig    @Configuration: налаштування FreeMarker для листів
    CatalogMailProperties    @ConfigurationProperties: секція catalog.mail
    ErrorPageHandler     @ControllerAdvice: сторінка помилки
    GlobalApiExceptionHandler    @RestControllerAdvice: помилки дій з відгуками у JSON
    CommentPageExceptionHandler  @ControllerAdvice: те саме для браузера, перенаправлення на /comments/error
    LocaleConfig         @Configuration: українська, якщо клієнт не вказав мову
    aop/ServiceTimingAspect, aop/CommentServiceLoggingAspect   @Aspect: час і виклики сервісів у лозі
    RequestLogFilter     @Component: лог кожного запиту
    BeanReport           @Component: список власних бінів у лозі після старту
    RouteReport          @Component: список маршрутів у лозі після старту
  web/src/main/resources/
    application.yaml, logback-spring.xml
    messages.properties, messages_en.properties   тексти інтерфейсу
    templates/            books, book, book-form, comment-form, comment-error, users,
                          user-comments, error
    templates/auth/       login, register
    templates/fragments/  header (head, заголовок з навігацією), form (поле форми з помилками)
    mail-templates/       new_book.ftl, confirm.ftl, шаблони листів
    static/css/style.css, static/img/logo.png
  web/src/test/java/
    sumdu/edu/ua/web/CatalogApplicationTest, CommentDeleteExceptionIT, CommentDeleteTest, NewBookMailTest, RegistrationTest, SecurityTest,
                         StorageFailureTest, TransactionTest
    ua/sumdu/frameworks/catalog/ArchitectureTest
```

## Збірка і тести

```
cd lab2
mvn clean install
```

Запускаються модульні тести core (частина з моками Mockito), тести persistence (`@DataJpaTest`: міграції Flyway на H2 у пам'яті, звірка сутностей зі схемою, кількість SQL-запитів), тести застосунку (`@SpringBootTest` на вільному порту з H2 у пам'яті: склад контексту і справжні HTTP-запити) та архітектурні тести ArchUnit.

## Запуск

Адміністратора при першому запуску створюють змінні середовища. У репозиторії немає жодного готового пароля. Коли адміністратор уже є в базі, змінні не потрібні.

```
cd lab2
mvn install
$env:ADMIN_USERNAME = "admin"
$env:ADMIN_PASSWORD = Read-Host "Admin password" -MaskInput
mvn -pl web spring-boot:run
```

Пароль: від 8 символів і до 72 байтів (обмеження BCrypt; українська літера займає два байти).

або готовий jar:

```
java -jar web/target/catalog-web-1.0-SNAPSHOT.jar
```

Після рядка `Started CatalogApplication` відкрити http://localhost:8080/. У консолі Windows перед запуском варто виконати `chcp 65001`, інакше кирилиця в логах відображається некоректно.

## Безпека

| Шлях | Гість | USER | ADMIN |
|---|---|---|---|
| `/login`, `/register`, `/confirm`, `/css/**` | так | так | так |
| GET `/books`, `/books/{id}`, `/users/{id}/comments` | на `/login` | так | так |
| додати, змінити, видалити книгу або відгук, `/users` | на `/login` | 403 | так |
| `/h2-console` | на `/login` | 403 | так |
| `/api/**` | 401 | 403 | так |

- `SecurityConfig` має три ланцюжки фільтрів: API (HTTP Basic, без сесії, помилки в JSON), H2 Console і сторінки (форма входу, сесія, CSRF-токен у кожній формі).
- Ті самі обмеження стоять на методах сервісів core (`@RolesAllowed("ADMIN")`), тому помилка в правилах адрес не відкриє зміну даних.
- Паролі зберігаються як хеш BCrypt. Реєстрація завжди дає роль `USER`.
- Після реєстрації обліковий запис вимкнено, доки користувач не відкриє посилання з листа. Код діє 24 години і один раз, у базі лежить лише його SHA-256. Якщо лист надіслати не вдалося, запис не створюється. Тому для реєстрації потрібні змінні `MAIL_*`.
- Користувачі з `V2__demo_data.sql` не мають пароля і увійти не можуть.
- Автор відгуку завжди той, хто увійшов.

API:

```
curl -i http://localhost:8080/api/books
curl -u admin http://localhost:8080/api/books
```

| Метод | Шлях | Відповідь |
|---|---|---|
| GET | `/api/books?q=&page=&size=&sort=` | 200, сторінка книг |
| GET | `/api/books/{id}` | 200 |
| POST | `/api/books` | 201, тіло `{"title", "author", "year"}` |
| PUT | `/api/books/{id}` | 200 |
| DELETE | `/api/books/{id}` | 204 |

## Обробка винятків

Видалення відгуку (`POST /comments/delete`) перевіряє сервіс `CommentService` у core. Він не знає про HTTP і лише кидає винятки:

| Виняток | Коли | Програма (JSON `{"error": "..."}`) | Браузер |
|---|---|---|---|
| `InvalidCommentDeleteException` | недодатний `bookId` або `commentId`, немає `createdAt` | 400 | `/comments/error` з поясненням |
| `CommentTooOldException` | відгук старший за 24 години | 400 | `/comments/error` з поясненням |
| `ForbiddenWordException` | у тексті відгуку є заборонене слово (`CommentService.FORBIDDEN_WORDS`) | 400 | `/comments/error` з поясненням |
| `BookNotFoundException` | книги не існує | 404 | сторінка 404 |

- Вік відгуку перевіряється двічі: спочатку за `createdAt` із запиту, потім за часом у базі. Значення з форми можна підробити, тому вирішує база.
- Відповідь обирає заголовок `Accept`: якщо в ньому є `text/html`, це браузер. Браузер додає в кінець `*/*`, і Spring вибрав би за ним JSON, тому для `/comments` `WebConfig` це відкидає.

## AOP

- `CommentServiceLoggingAspect` пише в лог параметри, час і помилку кожного виклику `CommentService.delete`.
- `ServiceTimingAspect` вимірює всі методи сервісів core разом із транзакцією і перевіркою ролі. Аргументи не логуються, бо серед них є паролі.
- Аспекти діють на біни, викликані ззовні: виклик методу з того ж класу проксі не бачить.

## Spring MVC

- `DispatcherServlet` реєструє Spring Boot на шляху `/`, він приймає всі запити і передає їх методам контролерів.
- `@EnableWebMvc` у `WebConfig` вимикає автоконфігурацію MVC у Spring Boot, зокрема роздачу статичних файлів і стартову сторінку. Тому `/css/**` і перенаправлення з `/` на `/books` налаштовано в `WebConfig`. Thymeleaf і далі налаштовує Spring Boot.
- Після старту `RouteReport` виводить у лог шлях `DispatcherServlet` і таблицю маршрутів.

## Мови

Мова береться із заголовка `Accept-Language`, тобто з налаштувань браузера. Для `en` використовується `messages_en.properties`, для всіх інших мов і запитів без цього заголовка `messages.properties` (українська).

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

Адресу сайту в листі з підтвердженням задає `BASE_URL`, за замовчуванням `http://localhost:8080`.

Без `MAIL_USERNAME` і `MAIL_TO` листи про книги вимкнено, а реєстрація повідомляє, що лист надіслати не вдалося. Решта працює як звичайно. Тести реальних листів не надсилають: вони запускають локальний SMTP-сервер GreenMail.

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
| `catalog.base-url` | `http://localhost:8080` | адреса в листі з підтвердженням |
| `catalog.admin.username`, `catalog.admin.password` | порожньо | перший адміністратор, задаються змінними `ADMIN_USERNAME`, `ADMIN_PASSWORD` |
| `catalog.title` | `Каталог книг` | власний параметр: назва в `/info` |
| `catalog.default-page-size` | `10` | власний параметр: розмір сторінки, якщо `size` не вказано |

Будь-який параметр можна перевизначити при запуску:

```
java -jar web/target/catalog-web-1.0-SNAPSHOT.jar --server.port=8081 --catalog.default-page-size=5
```

## База даних

- Файл: `lab2/data/library.mv.db` (відносно каталогу, з якого запущено jar; `spring-boot:run` налаштовано на `lab2`). Це новий файл: `data/catalog.mv.db` з попередніх лабораторних має таблиці, створені без Flyway, і Flyway відмовився б з ним працювати.
- Схему створює Flyway при старті. `V1__init.sql` створює таблиці `books`, `users`, `comments` із зовнішніми ключами `comments.book_id` і `comments.user_id`. `V2__demo_data.sql` додає 20 книг, трьох користувачів і чотири відгуки. Один відгук створено за два дні до першого запуску, щоб правило 24 годин можна було перевірити одразу. `V3__accounts.sql` додає до `users` пошту, ознаку `enabled` і дані для підтвердження. Застосовані версії записано в таблиці `flyway_schema_history`.
- Нова зміна схеми додається новим файлом `V4__...sql`. Уже застосовані файли змінювати не можна: Flyway порівнює їхні контрольні суми і не запуститься.
- H2 Console: http://localhost:8080/h2-console, JDBC URL `jdbc:h2:file:./data/library;AUTO_SERVER=TRUE`, користувач `sa`, пароль порожній. Відкривається лише після входу як ADMIN.

| Сутність | Таблиця | Зв'язки |
|---|---|---|
| `BookEntity` | `books` | `@OneToMany(mappedBy = "book")` з `CascadeType.ALL` і `orphanRemoval`: видалення книги видаляє її відгуки |
| `UserEntity` | `users` | `@OneToMany(mappedBy = "user")` |
| `CommentEntity` | `comments` | `@ManyToOne(fetch = LAZY)` на книгу і на користувача; власник обох зв'язків |

Списки відгуків завантажуються разом із книгою і користувачем одним SELECT (`@EntityGraph`), без окремого запиту на кожен відгук.

## Сторінки

| Метод | Шлях | Опис | Відповідь |
|---|---|---|---|
| GET | `/login` | Форма входу, сам вхід обробляє Spring Security | `auth/login.html` |
| GET, POST | `/register` | Реєстрація: `username`, `email`, `password` | `auth/register.html`, потім перенаправлення на `/login` |
| GET | `/confirm?code=` | Підтвердження облікового запису | перенаправлення на `/login` |
| POST | `/logout` | Вихід | перенаправлення на `/login?logout` |
| GET | `/books?q=&page=&size=&sort=` | Список книг: пошук за назвою або автором, сторінки з 1, `size` 1..100, `sort` = `id`, `title`, `author`, `year`, з `-` для спадання | `books.html` |
| GET | `/books/add` | Форма нової книги | `book-form.html` |
| POST | `/books/add` | Додати книгу: `title`, `author`, `year` (1000..2100) | перенаправлення на книгу або форма з помилками |
| GET | `/books/{id}` | Книга з відгуками і формою відгуку | `book.html` |
| GET, POST | `/books/{id}/edit` | Змінити книгу | `book-form.html`, потім перенаправлення на книгу |
| POST | `/books/{id}/delete` | Видалити книгу разом з відгуками | перенаправлення на список |
| POST | `/comments` | Додати відгук: `bookId`, `text`; автор той, хто увійшов | перенаправлення на книгу або сторінка з помилками |
| GET, POST | `/comments/{id}/edit` | Змінити текст відгуку (протягом 24 годин) | `comment-form.html`, потім перенаправлення |
| POST | `/comments/delete` | Видалити відгук (протягом 24 годин): `bookId`, `commentId`, `createdAt` | перенаправлення на книгу |
| GET | `/comments/error` | Чому дію з відгуком не виконано | `comment-error.html` |
| GET | `/users` | Список користувачів | `users.html` |
| GET | `/users/{id}/comments` | Відгуки користувача, нові першими, з посиланнями на книги | `user-comments.html` |
| GET | `/info` | Назва, налаштування, кількість книг, час роботи | JSON |

Помилки показує сторінка `error.html` мовою користувача, зі статусом:

| Код | Коли |
|---|---|
| 400 | Некоректні параметри адреси: `page < 1`, недодатний `id`, невідоме поле `sort`, відсутній `bookId` |
| 403 | Бракує ролі або форма застаріла (немає правильного CSRF-токена) |
| 404 | Сторінки, книги, відгуку або користувача не існує |
| 405 | Метод не підтримується для цього шляху |
| 409 | Відгук старший за 24 години і не може бути змінений |
| 500 | Збій бази даних або інша внутрішня помилка (деталі лише в лозі) |

## Логування

- `INFO`: міграції Flyway; після старту список власних бінів, їхніх залежностей і маршрутів; кожен HTTP-запит; створення і видалення книги; надсилання листа; створення, зміна і видалення відгуку; вхід, вихід, реєстрація і підтвердження; час кожного виклику сервісу.
- `DEBUG`: SQL-запити Hibernate (`org.hibernate.SQL`). Значення параметрів не виводяться, бо серед них є хеші паролів і адреси пошти.
- `WARN`: кожна відповідь 4xx (код, метод, шлях, причина); невдалий вхід.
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
- Spring MVC (`org.springframework.web`) і Spring Security (`org.springframework.security`) використовуються лише у web;
- DAO і репозиторії (`*Dao`, `*Repository`, реалізації портів) лише у persistence;
- шари: web і persistence ніхто не використовує, core використовують лише persistence і web;
- усі конструктори класів core, крім enum, публічні.
