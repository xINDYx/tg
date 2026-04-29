# Messenger (TG-style)

Простой мессенджер «клиент-сервер» на Java. Внешний вид клиента
максимально приближён к тёмной теме Telegram Desktop. Два независимых модуля
в подкаталогах:

```
.
├── server/   # TCP-сервер + PostgreSQL (Docker)
└── client/   # Swing/FlatLaf клиент
```

## TL;DR — запуск под Windows

1. **Поднять сервер.** Нужен Docker Desktop:
   ```bat
   cd server
   start.bat
   ```
   Контейнеры `messenger-postgres` и `messenger-server` поднимутся,
   Liquibase накатит схему и засеет трёх тестовых пользователей.

2. **Собрать и запустить клиент.** Нужны JDK 17+ и Maven:
   ```bat
   cd client
   start.bat
   ```
   `start.bat` соберёт shade-jar, если его ещё нет, и откроет окно входа.
   Запускайте 2-3 окна одновременно для проверки переписки между разными
   пользователями.

## Тестовые учётные записи

| Логин   | Пароль        |
|---------|---------------|
| alice   | password123   |
| bob     | password123   |
| charlie | password123   |

Создаются миграцией `server/src/main/resources/db/changelog/changes/002-init-users.xml`
через `pgcrypto.crypt(..., gen_salt('bf', 10))` — bcrypt хеши генерируются на стороне
БД, в репозитории нет ни одного захардкоженного хеша.

## Что реализовано (в рамках MVP по ТЗ)

- Авторизация по логину/паролю при каждом запуске (bcrypt верификация на сервере)
- Список доступных пользователей с индикатором онлайна
- Личные текстовые сообщения в реальном времени
- Тёмная тема в стиле Telegram (палитра, скруглённые пузыри, аватары с инициалом,
  плейсхолдер «Select a chat to start messaging», дивайдеры, шкала прокрутки)
- Один сервер обслуживает любое число клиентов

## Что **не** реализовано (исключено ТЗ)

- Регистрация (есть фиксированный список тестовых пользователей)
- Шифрование, изменение/удаление сообщений, оповещения о прочтении
- Серверное хранение сообщений (БД хранит только пользователей)
- Передача чего-либо кроме текста, групповые чаты

## Стек

| Уровень | Технологии |
|---------|------------|
| Сервер  | Java 17, чистые TCP-сокеты, поток-на-клиента, Jackson, HikariCP, Liquibase 4.25, jBCrypt |
| БД      | PostgreSQL 16 + расширение `pgcrypto`, миграции и сидинг через Liquibase |
| Инфра   | Docker, docker-compose (multi-stage Dockerfile, healthcheck Postgres) |
| Клиент  | Java 17, Swing, FlatLaf 3.4 (FlatDarkLaf + UIManager-оверрайды), Jackson |

## Протокол

Line-delimited JSON по TCP, порт 5050. Один универсальный envelope:

```text
client → server   { "type": "LOGIN",   "username": "...", "password": "..." }
client → server   { "type": "MESSAGE", "to": "bob", "text": "..." }

server → client   { "type": "LOGIN_RESULT", "success": true,
                    "username": "alice",
                    "users": [ {"username":"bob","online":false}, ... ] }
server → client   { "type": "MESSAGE", "from": "alice", "to": "bob",
                    "text": "...", "timestamp": 1700000000000 }
server → client   { "type": "USER_STATUS", "username": "bob", "online": true }
server → client   { "type": "ERROR", "text": "..." }
```

Подробнее: см. `server/README.md` и `client/README.md`.

## Проверка вручную

1. `cd server && start.bat`
2. `cd client && start.bat` — войти как `alice / password123`
3. Открыть второе окно `start.bat` — войти как `bob / password123`
4. Из окна alice кликнуть «Bob» в сайдбаре, отправить «hello»
5. В окне bob появится «hello», иконка alice загорится зелёным.
   Ответ улетит обратно так же, в реальном времени.

Останов сервера: `cd server && stop.bat` (контейнеры удаляются, том Postgres
остаётся — повторный запуск не пересоздаёт пользователей повторно благодаря
Liquibase changelog).
