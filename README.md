# Java Backend Course 2026

Лабораторные работы по курсу Java Backend.

## Лабораторная 1

Вариант 23: чтение `type` из CSV, поиск уникальных значений через `HashSet` и запись результата в файл.

Maven удалит старую сборку (`clean`) и соберёт JAR (`package`):

```bash
mvn clean package
java -jar lab-1/target/lab-1-1.0.0-SNAPSHOT.jar
```

Результат: `lab-1/types.txt`.

## Лабораторная 2

Вариант 23: сущность `Item` (`id`, `name`, `quantity`), PostgreSQL и JDBC CRUD. Используются HikariCP и Flyway.

Создай `.env` по образцу `example.env`, укажи пароль и URL `jdbc:postgresql://localhost:5433/items_db`. Затем запусти базу из её папки:

```bash
cd lab-2/infra/database
docker compose up -d
```

Ключ `-d` запускает базу в фоне. Затем запусти `ru.kolosov.lab2.Main` из IDE. Приложение применит миграции и покажет работу CRUD-операций.

## Лабораторная 3

Вариант 23: HTTP API для `Item` на Spring Boot. Цепочка вызовов:

```text
ItemController → ItemService → ItemRepository → PostgreSQL
```

В `lab-3` скопированы JDBC-репозиторий, HikariCP и Flyway из второй лабораторной.
`DefaultItemService` реализует интерфейс `ItemService` и получает репозиторий через конструктор.
Если товар не найден при поиске или обновлении, сервис бросает `ItemNotFoundException`,
а контроллер возвращает `404`. Повторное удаление возвращает `204`.

### Запуск

Нужны JDK 25 или новее, Maven и запущенный Docker. Команды выполняются из корня проекта.
Создай настройки из примера; пароль в примере предназначен для локальной учебной базы:

```bash
cp lab-3/infra/database/example.env lab-3/infra/database/.env
docker compose -f lab-3/infra/database/docker-compose.yml up -d --wait
mvn -pl lab-3 -am clean package
java -jar lab-3/target/lab-3-1.0.0-SNAPSHOT.jar
```

Вместо JAR можно запустить `ru.kolosov.lab3.Main` из IDE с рабочей папкой корня проекта или `lab-3`.
Приложение само читает `.env`, применяет миграцию и запускает сервер на `http://localhost:8080`.
База третьей лабораторной использует порт `5434`, отдельный Docker volume и имя `items_lab3_db`.

### HTTP API

| Метод | Путь | Результат |
| --- | --- | --- |
| POST | `/items` | Создание: `201`, ID в теле и адрес товара в `Location` |
| GET | `/items/{id}` | Поиск по ID: `200` или `404` |
| GET | `/items?name=Тетрадь` | Поиск по имени: `200` или `404`; при совпадениях берётся первый по ID |
| GET | `/items` | Все товары по ID: `200`, JSON-массив |
| PUT | `/items/{id}` | Обновление: `204` или `404` |
| DELETE | `/items/{id}` | Удаление: `204`, включая отсутствующий товар |

POST и PUT принимают JSON с `name` и `quantity`. Имя должно содержать от 1 до 255 символов
и не состоять из пробелов, количество — целое число от 0. Некорректный запрос возвращает `400`.

Пример создания товара:

```bash
curl -i -X POST http://localhost:8080/items \
  -H 'Content-Type: application/json' \
  -d '{"name":"Тетрадь","quantity":10}'
```

Для товара с полученным ID, например `1`:

```bash
curl http://localhost:8080/items/1
curl --get http://localhost:8080/items --data-urlencode 'name=Тетрадь'
curl http://localhost:8080/items
curl -i -X PUT http://localhost:8080/items/1 \
  -H 'Content-Type: application/json' \
  -d '{"name":"Общая тетрадь","quantity":12}'
curl -i -X DELETE http://localhost:8080/items/1
```

### Тесты и баллы

```bash
mvn -pl lab-3 -am test
```

- `DefaultItemServiceTest` — unit-тесты каждого метода сервиса на JUnit и Mockito. Репозиторий подменяется моком, БД не нужна.
- `ItemControllerTest` — `@SpringBootTest` + `MockMvc`: HTTP-операции, ошибки и проверка сохранённых данных.
  Testcontainers поднимает PostgreSQL 18 на свободном порту, Flyway создаёт схему, перед каждым тестом таблица очищается.
  После тестов контейнер удаляется. Пользовательская база не используется.

Только unit-тесты, без Docker:

```bash
mvn -pl lab-3 -Dtest=DefaultItemServiceTest test
```

Реализованы все пункты задания на 20 баллов: сервис и unit-тесты — базовые 10,
Spring Boot — ещё 3, MVC-тесты — 3, Testcontainers — 4. Итоговая оценка зависит от защиты.

Описание подходов: [Spring Boot: тестирование](https://docs.spring.io/spring-boot/reference/testing/spring-boot-applications.html),
[Testcontainers: PostgreSQL](https://java.testcontainers.org/modules/databases/postgres/).
