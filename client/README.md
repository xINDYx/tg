# Messenger Client

Swing/FlatLaf-клиент. Внешне максимально приближен к тёмной теме Telegram Desktop:
сайдбар с контактами, аватары с инициалом, пузыри сообщений со скруглёнными углами,
индикатор онлайна, плейсхолдер «Select a chat to start messaging».

## Стек

- Java 17, Swing
- [FlatLaf](https://www.formdev.com/flatlaf/) 3.4 (FlatDarkLaf) + ручная настройка цветов под Telegram
- Jackson — JSON-протокол
- Maven shade plugin — uber-jar

## Запуск (Windows)

Нужны JDK 17+ и Maven 3.9+ в PATH.

```bat
build.bat   :: mvn package -> target\messenger-client.jar
start.bat   :: запускает javaw -jar
```

`start.bat` сам соберёт jar при первом запуске. Можно открывать сразу несколько
окон — каждое подключается к серверу как отдельный клиент.

## Учётные записи (берутся из миграции сервера)

| Логин   | Пароль        |
|---------|---------------|
| alice   | password123   |
| bob     | password123   |
| charlie | password123   |

В окне входа поле «Server» по умолчанию `localhost:5050` — поменяйте,
если сервер запущен на другом хосте.

## Структура

```
client/
├── build.bat / start.bat
├── pom.xml
└── src/main/java/com/messenger/client/
    ├── ClientApp.java                  # точка входа, ставит тему, открывает Login
    ├── network/
    │   ├── ServerConnection.java       # TCP, sync login + async reader
    │   └── ConnectionListener.java
    ├── protocol/                       # зеркалит DTO сервера
    │   ├── Message.java
    │   ├── MessageType.java
    │   └── UserInfo.java
    ├── model/
    │   ├── ChatModel.java              # контакты + история сессии
    │   ├── ChatMessage.java
    │   └── Contact.java
    └── ui/
        ├── LoginFrame.java             # окно входа
        ├── MainFrame.java              # сайдбар + чат через CardLayout
        ├── UserListPanel.java          # сайдбар (список с заголовком)
        ├── UserListItem.java           # одна строка контакта
        ├── ChatPanel.java              # шапка + сообщения + ввод
        ├── MessageBubble.java          # пузырь со своим word-wrap
        ├── EmptyChatPanel.java         # «Select a chat...»
        ├── AvatarIcon.java             # круглый аватар с инициалом
        └── theme/
            ├── TelegramColors.java     # палитра night theme
            └── TelegramTheme.java      # FlatLaf + UIManager overrides
```

## Архитектурные заметки

- **Сетевой поток.** `ServerConnection` сначала делает синхронный логин (одна
  отправка/одно ожидание строки), а после успеха стартует фоновый reader-поток.
  Уведомления приходят на нём, в `MainFrame.NetworkBridge` все колбэки
  оборачиваются в `SwingUtilities.invokeLater` — мутация модели и UI только на EDT.
- **Эхо отправленных сообщений.** Сервер возвращает копии исходящих сообщений
  отправителю, чтобы у обеих сторон была единая «временная метка». Клиент
  использует optimistic-вставку (мгновенно показывает своё сообщение), а эхо
  фильтрует по `from == self`. Это подходит для MVP: смещение времени между
  локальным `currentTimeMillis()` и серверным крайне мало.
- **Хранение истории.** Сообщения не сохраняются ни на сервере, ни между
  запусками клиента (явное требование ТЗ). История живёт только в `ChatModel`
  на время сессии.
