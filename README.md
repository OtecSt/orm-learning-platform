# ORM Практикум

Локальная платформа для курсов по Hibernate. Здесь можно собрать курс из
модулей и уроков, выдать задание, проверить работу и провести тест.
История записей на курсы, оценки и результаты попыток хранятся в PostgreSQL.

В основе проекта — работа со связями JPA, транзакциями и ленивой загрузкой.
Подробности модели и причины ограничений описаны в [архитектуре](docs/architecture.md).

## Запуск

Нужны Docker Desktop или Docker Engine с Compose. Для локальной сборки
также нужен JDK 21. Порты по умолчанию — 8080 для приложения и 55432 для PostgreSQL.

Скопируйте настройки окружения.

```sh
cp .env.example .env
```

Заполните `DB_PASSWORD` в `.env` случайным значением. Например, его можно
получить командой `openssl rand -hex 24`. Файл `.env` исключён из Git.

```sh
docker compose up --build -d
docker compose logs -f app
```

После запуска откройте нужный адрес.

- [Swagger UI](http://localhost:8080/swagger-ui/index.html)
- [OpenAPI JSON](http://localhost:8080/v3/api-docs)
- [Проверка состояния](http://localhost:8080/actuator/health)

Профиль `dev` создаёт демоданные на пустой базе. Это преподаватель,
два студента и администратор, профили, курс с двумя модулями, уроки,
задание с оценённой работой, тест с результатом и отзыв.
Данные сохраняются в именованном томе. Повторный запуск их не дублирует.

```sh
docker compose down
```

Для запуска приложения из IDE поднимите только БД и настройте окружение
`DB_URL=jdbc:postgresql://localhost:55432/learning`, `DB_USER`, `DB_PASSWORD`.
Используйте профиль `dev`, если нужны демоданные.

```sh
docker compose up -d db
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

## Проверка

Для тестов нужен работающий Docker. Testcontainers сам создаёт отдельную
PostgreSQL на свободном порту и удаляет её после прогона.

```sh
./mvnw --batch-mode clean verify
./scripts/acceptance.sh
```

Первая команда запускает unit-тесты, интеграционные тесты на PostgreSQL,
Spotless и Checkstyle. Вторая собирает Docker-образ, поднимает изолированный
стенд, выполняет учебный сценарий через HTTP и удаляет его контейнеры и том.
Нужны Bash, curl, OpenSSL и Python 3.8+. Стенд использует порты 18089 и 55439.
Их можно изменить переменными `ACCEPTANCE_PORT` и `ACCEPTANCE_DB_PORT`.
Compose использует подсеть `10.231.240.0/24`, приёмочный стенд —
`10.231.241.0/24`. При конфликте с существующей сетью задайте
`LEARNING_SUBNET` в `.env` или `ACCEPTANCE_SUBNET` для проверки.

Для уже запущенного приложения выполните HTTP-сценарий отдельно.

```sh
python3 scripts/smoke-test.py
```

Форматирование проверяется в `verify`. Исправить его можно одной командой.

```sh
./mvnw spotless:apply
```

## API

Все ответы и тела запросов используют JSON. CRUD включает
`POST /api/{resource}`, `GET /api/{resource}`,
`GET /api/{resource}/{id}`, `PUT /api/{resource}/{id}`,
`DELETE /api/{resource}/{id}`.

| Ресурс | Назначение |
|---|---|
| `users`, `profiles` | Пользователи, роли и профили |
| `categories`, `tags` | Категории и теги |
| `courses`, `modules`, `lessons` | Структура обучения |
| `assignments` | Задания и максимальные баллы |
| `quizzes`, `questions`, `answer-options` | Тесты, вопросы и варианты |
| `reviews` | Отзывы записанных студентов |

Списки CRUD поддерживают `page`, `size`, `sort`. Страница начинается с нуля.
DTO используют поля `teacherId`, `categoryId`, `courseId` и аналогичные
идентификаторы связей вместо вложенных JPA-сущностей.

| Метод и путь | Назначение |
|---|---|
| `GET /api/courses/{id}/structure` | Курс, теги, модули, уроки и задания |
| `PUT /api/courses/{id}/tags` | Назначить набор тегов |
| `POST /api/courses/{courseId}/enrollments` | Записать студента |
| `DELETE /api/courses/{courseId}/enrollments/{studentId}` | Отписать студента с сохранением истории |
| `GET /api/courses/{courseId}/enrollments` | Записи студентов курса |
| `GET /api/users/{studentId}/enrollments` | Записи студента на курсы |
| `POST /api/assignments/{assignmentId}/submissions` | Сдать работу |
| `PUT /api/submissions/{id}/grade` | Поставить оценку и комментарий |
| `GET /api/assignments/{assignmentId}/submissions` | Работы по заданию |
| `GET /api/users/{studentId}/submissions` | Работы и оценки студента |
| `GET /api/quizzes/{id}/paper` | Тест без признаков правильности вариантов |
| `POST /api/quizzes/{quizId}/attempts` | Пройти тест |
| `GET /api/quizzes/{quizId}/attempts` | Попытки по тесту |
| `GET /api/users/{studentId}/quiz-results` | Результаты студента |

## Доступ

Участник операции задаётся через `studentId` или `teacherId`. Сервис проверяет
роль и принадлежность преподавателя курсу. Входа с паролем или токеном сейчас
нет — API доверяет переданному ID. Поэтому Compose публикует порты только
на localhost. Для доступа из внешней сети потребуется аутентификация.

## Примеры запросов

Запись на курс

```json
{"studentId": 2}
```

Сдача задания

```json
{"studentId": 2, "content": "Моё решение"}
```

Оценивание

```json
{"teacherId": 1, "score": 90, "feedback": "Работа принята"}
```

Прохождение теста. Ключи объекта `answers` — ID вопросов, значения — ID выбранных вариантов:

```json
{"studentId": 2, "answers": {"1": [1]}}
```

ID выше иллюстрируют формат. Актуальные идентификаторы получите из списков API.

## Структура и правила

- [Модель данных и архитектура](docs/architecture.md)
- [Правила обучения и проверка сценариев](docs/acceptance.md)

Java 21, Spring Boot 3.5, Spring Data JPA, Hibernate, PostgreSQL 17,
Maven Wrapper, Testcontainers, JUnit 5, MockMvc, OpenAPI.
