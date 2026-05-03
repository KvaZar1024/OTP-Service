# OTP-сервис

Backend-приложение на Java для защиты операций с помощью одноразовых кодов (OTP) с ограниченным временем действия. Коды доставляются по Email, SMS (SMPP-эмулятор), через Telegram-бота или сохраняются в локальный файл.

---

## Требования

- Java 17+
- Maven 3.8+
- PostgreSQL 17
- (Опционально) [MailHog](https://github.com/mailhog/MailHog) — эмулятор почтового сервера
- (Опционально) [SMPPsim](http://www.seleniumsoftware.com/user-guide.htm) — эмулятор SMPP-сервера для SMS
- (Опционально) Токен Telegram-бота от [@BotFather](https://t.me/BotFather)

---

## Установка и запуск

### 1. База данных

Создать базу данных в PostgreSQL:

```sql
CREATE DATABASE otpdb;
```

Схема базы данных применяется **автоматически** при первом запуске сервиса.

### 2. Конфигурация

Отредактировать файлы в `src/main/resources/`:

**`db.properties`** — подключение к БД и JWT:
```properties
db.url=jdbc:postgresql://localhost:5432/otpdb
db.user=postgres
db.password=secret
jwt.secret=otp-service-secret-key-32chars!!
jwt.expiration.ms=3600000
server.port=8080
```

**`email.properties`** — для MailHog (по умолчанию, без аутентификации):
```properties
mail.smtp.host=localhost
mail.smtp.port=1025
mail.smtp.auth=false
mail.smtp.starttls.enable=false
mail.from=otp-service@example.com
mail.password=
```

Для Gmail использовать `smtp.gmail.com:587`, установить `mail.smtp.auth=true`, `mail.smtp.starttls.enable=true` и пароль приложения.

**`sms.properties`** — параметры SMPPsim по умолчанию:
```properties
smpp.host=localhost
smpp.port=2775
smpp.system.id=smppclient
smpp.password=password
smpp.source.addr=OTPService
```

**`telegram.properties`**:
```properties
telegram.bot.token=ВАШ_ТОКЕН_БОТА
telegram.chat.id=ВАШ_CHAT_ID
```

Чтобы получить `chat.id`: написать боту любое сообщение, затем открыть в браузере:
`https://api.telegram.org/bot<ТОКЕН>/getUpdates` — нужное значение находится в поле `chat.id`.

### 3. Сборка и запуск

```bash
mvn package
java -jar target/otp-service-1.0-SNAPSHOT.jar
```

Сервис запускается на порту `8080` по умолчанию.

---

## API

### Аутентификация

#### Регистрация нового пользователя
```
POST /api/auth/register
Content-Type: application/json

{
  "login": "alice",
  "password": "secret123",
  "role": "USER"
}
```
- `role` — `"USER"` или `"ADMIN"`. Одновременно может существовать только один администратор.

**Ответ (201):**
```json
{ "id": 1, "login": "alice", "role": "USER" }
```

#### Вход в систему
```
POST /api/auth/login
Content-Type: application/json

{
  "login": "alice",
  "password": "secret123"
}
```

**Ответ (200):**
```json
{ "token": "<JWT-токен>" }
```

Полученный токен передаётся в заголовке `Authorization: Bearer <токен>` во всех последующих запросах.

---

### API пользователя (требуется роль USER)

#### Генерация OTP-кода
```
POST /api/user/otp/generate
Authorization: Bearer <токен>
Content-Type: application/json

{
  "operationId": "transfer-12345",
  "channel": "email",
  "destination": "alice@example.com"
}
```

- `channel` — один из вариантов: `email`, `sms`, `telegram`, `file`
- `destination` — адрес электронной почты / номер телефона / Telegram chat ID (игнорируется для `file`)

**Ответ (200):**
```json
{ "message": "OTP sent via email" }
```

#### Валидация OTP-кода
```
POST /api/user/otp/validate
Authorization: Bearer <токен>
Content-Type: application/json

{
  "operationId": "transfer-12345",
  "code": "483920"
}
```

**Ответ (200):**
```json
{ "valid": true }
```

Возвращает `false`, если код неверный, уже использован или истёк.

---

### API администратора (требуется роль ADMIN)

#### Обновление конфигурации OTP
```
PUT /api/admin/otp-config
Authorization: Bearer <токен-администратора>
Content-Type: application/json

{
  "codeLength": 6,
  "ttlSeconds": 300
}
```
- `codeLength` — длина кода: от 4 до 8 цифр
- `ttlSeconds` — время жизни кода в секундах (положительное число)

**Ответ (200):**
```json
{ "id": 1, "codeLength": 6, "ttlSeconds": 300 }
```

#### Список всех пользователей (без администраторов)
```
GET /api/admin/users
Authorization: Bearer <токен-администратора>
```

**Ответ (200):**
```json
[
  { "id": 1, "login": "alice", "role": "USER" }
]
```

#### Удаление пользователя
```
DELETE /api/admin/users/{id}
Authorization: Bearer <токен-администратора>
```

**Ответ (200):**
```json
{ "message": "User deleted" }
```

Все OTP-коды удалённого пользователя удаляются автоматически.

---

## Примеры тестирования

### Быстрая проверка через `curl`

```bash
# Зарегистрировать администратора
curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"login":"admin","password":"admin123","role":"ADMIN"}'

# Зарегистрировать пользователя
curl -s -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"login":"alice","password":"alice123","role":"USER"}'

# Войти как пользователь и сохранить токен
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"login":"alice","password":"alice123"}' | grep -o '"token":"[^"]*"' | cut -d'"' -f4)

# Сгенерировать OTP в файл
curl -s -X POST http://localhost:8080/api/user/otp/generate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operationId":"op-001","channel":"file","destination":""}'

# Прочитать код из файла
cat otp_codes.txt

# Валидировать OTP (подставить реальный код вместо 123456)
curl -s -X POST http://localhost:8080/api/user/otp/validate \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"operationId":"op-001","code":"123456"}'
```

### Тестирование Email через MailHog

Запустить MailHog:
```bash
MailHog_windows_amd64.exe
```

Открыть веб-интерфейс: `http://localhost:8025`. Сгенерировать OTP с `channel=email` и `destination=test@example.com` — письмо появится в интерфейсе MailHog.

### Тестирование SMS через SMPPsim

1. Скачать и распаковать SMPPsim
2. Запустить `startsmppsim.bat` (Windows) или `startsmppsim.sh` (Linux)
3. Убедиться, что `smpp.system.id` и `smpp.password` в `sms.properties` совпадают с параметрами в `SMPPSim/conf/smppsim.props`
4. Сгенерировать OTP с `channel=sms` и `destination=+79001234567` — сообщение отобразится в консоли SMPPsim

### Тестирование Telegram

1. Создать бота через [@BotFather](https://t.me/BotFather) — сохранить токен
2. Написать своему боту любое сообщение
3. Открыть `https://api.telegram.org/bot<ТОКЕН>/getUpdates` — найти значение `chat.id`
4. Прописать оба значения в `telegram.properties`
5. Сгенерировать OTP с `channel=telegram` и пустым `destination` — бот пришлёт сообщение

---

## Истечение срока действия OTP-кодов

Фоновый поток запускается каждые 60 секунд и переводит все коды со статусом `ACTIVE`, у которых истёк срок действия (`expires_at < NOW()`), в статус `EXPIRED`. Время жизни кода по умолчанию — 300 секунд (5 минут), настраивается через API администратора.

## Логирование

Каждый HTTP-запрос логируется: метод, путь, IP-адрес клиента, заголовки Content-Type и User-Agent, имя пользователя, статус ответа и время выполнения. Логи выводятся в консоль и записываются в файл `logs/otp-service.log` с ежедневной ротацией.
