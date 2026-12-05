# Банківське кредитування (Варіант №12) — Лабораторна робота №7

REST API поверх вбудованого сервера **Jetty 12** (`jakarta.servlet-api` + `jetty-ee10-servlet`) із JSON-серіалізацією через Jackson, перевіркою вхідних даних через Jakarta Validation та єдиною обробкою помилок у форматі `ApiError`.

## 1. Таблиця ендпоінтів REST API

### Сутність 1: Позичальники (`/api/borrowers`)

| HTTP метод | Шлях | Параметри (query / path) | Коди статусів | Опис |
|---|---|---|---|---|
| `GET` | `/api/borrowers` | `sort` (`passportNum`, `fullName`, `monthlyIncome`, `birthDate`), `order` (`asc`, `desc`), `name`, `minIncome`, `maxIncome`, `offset`, `limit` | `200`, `400` | Отримання списку позичальників із фільтрацією, сортуванням та пагінацією |
| `GET` | `/api/borrowers/{passportNum}` | `passportNum` (path) | `200`, `404` | Отримання одного позичальника за номером паспорта |
| `GET` | `/api/borrowers/statistics` | — | `200` | Агрегована статистика доходів позичальників (`count`, `sum`, `average`, `min`, `max`) |
| `POST` | `/api/borrowers` | JSON-тіло `Borrower` | `201`, `400`, `405`, `409`, `415` | Створення нового позичальника; повертає заголовок `Location` |
| `PUT` | `/api/borrowers/{passportNum}` | `passportNum` (path), JSON-тіло `Borrower` | `200`, `400`, `404`, `405`, `415` | Повне оновлення існуючого позичальника |
| `DELETE` | `/api/borrowers/{passportNum}` | `passportNum` (path) | `204`, `404`, `405` | Видалення позичальника за номером паспорта |

### Сутність 2: Кредитні договори (`/api/contracts`)

| HTTP метод | Шлях | Параметри (query / path) | Коди статусів | Опис |
|---|---|---|---|---|
| `GET` | `/api/contracts` | `sort` (`contractId`, `principalAmount`, `termMonths`, `issueDate`), `order` (`asc`, `desc`), `borrowerName`, `minAmount`, `maxAmount`, `loanType`, `offset`, `limit` | `200`, `400` | Отримання списку договорів із фільтрацією, сортуванням та пагінацією |
| `GET` | `/api/contracts/{contractId}` | `contractId` (path) | `200`, `404` | Отримання одного кредитного договору за ідентифікатором |
| `GET` | `/api/contracts/grouped` | — | `200` | Групування та підрахунок договорів за типом кредиту (`LoanType`) |
| `POST` | `/api/contracts` | JSON-тіло `LoanContract` | `201`, `400`, `405`, `409`, `415` | Створення нового кредитного договору; повертає заголовок `Location` |
| `PUT` | `/api/contracts/{contractId}` | `contractId` (path), JSON-тіло `LoanContract` | `200`, `400`, `404`, `405`, `415` | Повне оновлення існуючого кредитного договору |
| `DELETE` | `/api/contracts/{contractId}` | `contractId` (path) | `204`, `404`, `405` | Видалення кредитного договору за ідентифікатором |

### Загальні маршрути

| HTTP метод | Шлях | Коди статусів | Опис |
|---|---|---|---|
| Будь-який | Будь-який невідомий шлях (`/*`) | `404` | Обробляється `NotFoundServlet` і повертає JSON `ApiError` замість стандартної HTML-сторінки Jetty |

---

## 2. Рішення щодо невідомих полів у JSON та невідомих query-параметрів

1. **Невідомі поля в тілі JSON-запиту (`400 Bad Request`)**:
   У `JacksonFactory` налаштовано сувору десеріалізацію (`DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES`), тому передача в запиті зайвих або помилково названих JSON-полей не ігнорується мовчки, а призводить до `JsonProcessingException`, який `JsonSupport` перетворює на відповідь `400 Bad Request` у форматі `ApiError`. Це захищає клієнтів від помилок у назвах полів.
2. **Невідомі query-параметри в URL (`400 Bad Request`)**:
   Кожен сервлет визначає білий список дозволених параметрів (`ALLOWED_QUERY_PARAMS`), який перевіряється у `QueryParamHelper.validateAllowedParams()`. Якщо клієнт передасть невідомий параметр (наприклад, `?unknownParam=1` або друкарську помилку в назві параметра фільтрації), сервер поверне `400 Bad Request` із поясненням, а не проігнорує фільтр і не віддасть зайві дані.
3. **Невідоме значення параметра `sort` (`400 Bad Request`)**:
   Мапінг назв полів на компаратори реалізовано через `Map<String, Comparator<T>>`. Якщо передане поле відсутнє в мапі, повертається `400 Bad Request`.

---

## 3. Як репозиторій витримує паралельні HTTP-запити

Оскільки Jetty обробляє кожен вхідний HTTP-запит в окремому потоці з пулу потоків сервера, спільні екземпляри `BorrowerRepository` та `LoanContractRepository` мають бути потокобезпечними:

1. **Синхронізація всіх мутуючих операцій і читань через приватний монітор `lock`**:
   У `GenericRepository<T>` внутрішня колекція `Map<String, T> storage = new LinkedHashMap<>()` захищена виділеним об'єктом блокування `private final Object lock = new Object()`. Усі методи зміни стану (`add`, `addIfAbsent`, `replace`, `removeByIdentity`) та точкового читання (`findByIdentity`, `size`) виконуються всередині блоків `synchronized (lock)`. Це унеможливлює стан гонитви (race condition) між перевіркою наявності ключа та записом (наприклад, при одночасному `POST` двох однакових сутностей або паралельних `PUT`/`DELETE`).
2. **Незмінні знімки (snapshots) для операцій читання, фільтрації та сортування**:
   Методи `findAll()` та `stream()` під блокуванням `synchronized (lock)` роблять копію поточних значень через `List.copyOf(storage.values())`, після чого блокування одразу звільняється. Уся подальша робота Stream API (сортування за компараторами, фільтрація за діапазонами, групування, підрахунок статистики, пагінація) відбувається над ізольованим незмінним списком без утримання лока і без ризику отримати `ConcurrentModificationException` під час паралельного запису з іншого потоку.