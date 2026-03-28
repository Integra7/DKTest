# DKTest

REST API для задач на Kotlin, Spring Boot 3, WebFlux, JDBC без ORM. База в памяти H2, схема через Flyway.

## Что нужно

- JDK 17 (или новее, совместимый с toolchain в `build.gradle.kts`)

## Запуск приложения

Из корня репозитория:

```bash
./gradlew bootRun
```

Windows (cmd или PowerShell из корня проекта):

```bat
gradlew.bat bootRun
```

Сервер слушает порт **8080** (см. `src/main/resources/application.yml`).

## Тесты

```bash
./gradlew test
```

Windows:

```bat
gradlew.bat test
```

## Примеры запросов

Создать задачу:

```bash
curl -s -X POST http://localhost:8080/api/tasks -H "Content-Type: application/json" -d "{\"title\":\"My task\",\"description\":null}"
```

Список с пагинацией и фильтром по статусу:

```bash
curl -s "http://localhost:8080/api/tasks?page=0&size=10&status=NEW"
```

Одна задача:

```bash
curl -s http://localhost:8080/api/tasks/1
```

Статус:

```bash
curl -s -X PATCH http://localhost:8080/api/tasks/1/status -H "Content-Type: application/json" -d "{\"status\":\"DONE\"}"
```

Удаление:

```bash
curl -s -X DELETE http://localhost:8080/api/tasks/1
```

## Заметки

- В списке обязательны `page` и `size`, `size` не больше 500.
- `title` не пустой, длина от 3 до 100 символов.
- После перезапуска данные в H2 in-memory пропадают.
