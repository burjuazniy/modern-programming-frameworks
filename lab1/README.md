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

## Скріншоти

Сторінка з відгуками:

![Сторінка](docs/page.png)

Лог про новий запис у консолі:

![Лог](docs/log.png)

## Відповіді на питання

### 1. Яка різниця між методами doGet() і doPost() у CommentsServlet?

Обидва методи успадковані від `HttpServlet`; контейнер викликає їх через `service()` залежно від HTTP-методу запиту.

- `doGet()` обробляє `GET /comments`. Він лише читає дані: виконує `SELECT ... ORDER BY id DESC`, серіалізує список через Jackson і повертає JSON з кодом 200. Запит безпечний та ідемпотентний, стан сервера не змінюється.
- `doPost()` обробляє `POST /comments`. Він читає параметри `author` і `text` з тіла запиту (форма або JSON), перевіряє їх, виконує `INSERT` і повертає 204 без тіла. Цей метод змінює стан (додає запис), тому повторний запит створить ще один відгук. Тут же пишеться INFO-лог про новий коментар.

### 2. Як відбувається ініціалізація бази даних? Яку роль відіграє клас AppInit?

`AppInit` реалізує `ServletContextListener` і позначений анотацією `@WebListener`, тому Jetty знаходить його при скануванні класів і викликає `contextInitialized()` один раз під час старту веб-додатку, ще до обробки першого запиту.

У цьому методі `AppInit`:
1. створює `JdbcDataSource` H2 з URL `jdbc:h2:file:./data/guest;AUTO_SERVER=TRUE` (H2 сам створює файл БД, якщо його немає);
2. виконує DDL `CREATE TABLE IF NOT EXISTS comments (...)` з `id ... GENERATED ALWAYS AS IDENTITY`, тому повторний запуск не ламає наявні дані;
3. кладе `DataSource` в атрибут `ServletContext`, звідки його бере `CommentsServlet` у своєму `init()`.

Якщо БД недоступна, `contextInitialized()` кидає виняток і додаток не стартує. Отже `AppInit` є єдиною точкою налаштування інфраструктури: сервлет не знає URL БД і не відповідає за схему.

### 3. Для чого у pom.xml вказано `<packaging>war</packaging>` і як Maven запускає додаток на Jetty?

`war` (Web Application Archive) означає, що результатом збирання є веб-архів зі стандартною структурою: статичні файли з `src/main/webapp`, скомпільовані класи в `WEB-INF/classes`, бібліотеки в `WEB-INF/lib`. Такий архів можна розгорнути в будь-якому servlet-контейнері (Jetty, Tomcat). Залежність `jakarta.servlet-api` має scope `provided`, бо її надає сам контейнер, і в `WEB-INF/lib` вона не потрапляє.

`mvn jetty:run` запускає ціль `run` плагіна `jetty-maven-plugin`. Плагін спершу виконує фази життєвого циклу до `test-compile` (компіляція, копіювання ресурсів), а потім піднімає вбудований Jetty 11 прямо в процесі Maven і розгортає додаток з `target/classes` та `src/main/webapp` без пакування в WAR. Шлях контексту `/` і порт 8080 задані в конфігурації плагіна. Для отримання самого архіву використовується `mvn package` (файл `target/guestbook-1.0-SNAPSHOT.war`).

### 4. Яку відповідь і код статусу сервер повертає при успішному додаванні? Які коди для помилок?

- Успіх: `204 No Content`, тіло порожнє. Клієнт після цього сам перезавантажує список через `GET /comments`.
- `400 Bad Request`: порожній або задовгий `author` (понад 64) чи `text` (понад 1000), або некоректний JSON. Тіло: `{"error": "опис помилки"}`.
- `500 Internal Server Error`: виняток `SQLException` під час роботи з БД. Помилка пишеться в лог на рівні ERROR, клієнт отримує `{"error": "Database error"}`.
