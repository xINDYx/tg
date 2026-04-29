# Messenger Server

TCP-сервер обмена сообщениями. Хранит только пользователей в PostgreSQL,
схему накатывает Liquibase, пароли проверяет bcrypt.

## Стек

- Java 17, чистые TCP-сокеты, поток-на-клиента
- Jackson — JSON-протокол (line-delimited)
- HikariCP — пул JDBC-соединений
- PostgreSQL 16 + расширение `pgcrypto`
- Liquibase 4.25 — миграции и сидинг тестовых пользователей
- jBCrypt — верификация паролей

## Структура (layered)

```
src/main/
├── resources/
│   ├── application.properties           # все настройки + ${ENV:default}
│   ├── logback.xml
│   └── db/changelog/                    # Liquibase changesets
│       ├── db.changelog-master.xml
│       └── changes/
│           ├── 001-create-users.xml
│           └── 002-init-users.xml
└── java/com/messenger/server/
    ├── ServerApplication.java           # entrypoint, проводка зависимостей
    ├── config/
    │   ├── ApplicationProperties.java   # типизированный фасад над .properties
    │   └── DataSourceFactory.java       # сборка HikariDataSource
    ├── persistence/
    │   └── MigrationRunner.java         # запуск Liquibase + retry на DB
    ├── repository/
    │   ├── UserRepository.java          # JDBC-чтение users
    │   └── DataAccessException.java
    ├── service/
    │   ├── AuthService.java             # bcrypt verify
    │   └── SessionRegistry.java         # реестр живых сессий + presence
    ├── dto/                             # wire-format
    │   ├── Message.java
    │   ├── MessageType.java
    │   └── UserInfo.java
    └── transport/
        ├── TcpMessengerServer.java      # accept-loop
        └── ClientSession.java           # один TCP-сокет, JSON-протокол
```

## Конфигурация

Все настройки лежат в `src/main/resources/application.properties` и
поддерживают `${ENV_VAR:default}`-плейсхолдеры. В docker-compose
переменные окружения переопределяют дефолты, для локального запуска
достаточно дефолтов.

```properties
server.port                              = ${SERVER_PORT:5050}
datasource.url                           = ${JDBC_URL:jdbc:postgresql://localhost:5432/messenger}
datasource.username                      = ${DB_USER:messenger}
datasource.password                      = ${DB_PASSWORD:messenger}
datasource.pool.max-size                 = ${DB_POOL_MAX:10}
datasource.pool.min-idle                 = ${DB_POOL_MIN_IDLE:2}
datasource.pool.connection-timeout-ms    = ${DB_CONN_TIMEOUT_MS:10000}
datasource.startup.retries               = ${DB_STARTUP_RETRIES:30}
datasource.startup.retry-delay-ms        = ${DB_STARTUP_RETRY_DELAY_MS:1000}
liquibase.changelog                      = ${LIQUIBASE_CHANGELOG:db/changelog/db.changelog-master.xml}
```

## Запуск (Windows)

Нужен Docker Desktop.

```bat
start.bat      :: docker compose up --build -d
logs.bat       :: docker compose logs -f server
stop.bat       :: docker compose down
```

После старта в логах сервера видно ровно то, что произошло:

```
ServerApplication - Starting Messenger server
ServerApplication -   server.port        = 5050
ServerApplication -   datasource.url     = jdbc:postgresql://postgres:5432/messenger
ServerApplication -   datasource.user    = messenger
MigrationRunner   - Running Liquibase migrations from classpath: db/changelog/db.changelog-master.xml
MigrationRunner   - Liquibase migrations applied successfully
ServerApplication - Schema is ready, 3 user(s) loaded from 'users' table: [alice, bob, charlie]
TcpMessengerServer- Messenger TCP server listening on 0.0.0.0:5050
```

## Тестовые пользователи

Создаются миграцией `002-init-users.xml`. Пароли хешируются прямо в БД через
`pgcrypto.crypt('password123', gen_salt('bf', 10))` — bcrypt-формат `$2a$10$…`,
который читает jBCrypt на стороне приложения.

| Логин   | Пароль        |
|---------|---------------|
| alice   | password123   |
| bob     | password123   |
| charlie | password123   |

### Проверка состояния БД руками

```bash
docker exec -it messenger-postgres psql -U messenger -d messenger
\dt                                                  # должны быть users + databasechangelog
SELECT id, username, left(password_hash, 12) FROM users;
```

## Упаковка

Используется **`maven-jar-plugin` + `maven-dependency-plugin`** (НЕ shade).
Причина: Liquibase подгружает парсеры через `ServiceLoader` и хранит
метаданные в `META-INF/services/liquibase.*`; при shading эти ресурсы
сливаются и иногда тихо ломают резолвинг changelog'а — миграции «не
запускаются» без ошибки. Раздельные JAR-ы в `target/lib/` плюс
`Class-Path:` в манифесте — стандартное решение для этого класса задач.

```
target/
├── messenger-server.jar         # ~30 KB, только наши классы + ресурсы
└── lib/
    ├── liquibase-core-…jar
    ├── jackson-databind-…jar
    └── …                        # все runtime-зависимости как есть
```

Запуск: `java -jar target/messenger-server.jar` — Class-Path в манифесте сам
подтянет lib/. Dockerfile копирует обе директории в образ.

## Локальная разработка без Docker

```bat
mvn package
set JDBC_URL=jdbc:postgresql://localhost:5432/messenger
set DB_USER=messenger
set DB_PASSWORD=messenger
java -jar target/messenger-server.jar
```

## Протокол (line-delimited JSON по TCP)

Клиент → сервер:
```json
{"type":"LOGIN","username":"alice","password":"password123"}
{"type":"MESSAGE","to":"bob","text":"Привет"}
```

Сервер → клиент:
```json
{"type":"LOGIN_RESULT","success":true,"username":"alice","users":[{"username":"bob","online":false}, ...]}
{"type":"MESSAGE","from":"alice","to":"bob","text":"Привет","timestamp":1700000000000}
{"type":"USER_STATUS","username":"bob","online":true}
{"type":"ERROR","text":"..."}
```

Сообщения нигде не сохраняются (по ТЗ): доставляются только
онлайн-получателю. Сервер также эхом возвращает сообщение отправителю,
чтобы у обеих сторон была единая серверная временная метка.
