# Використання AI у лабораторній роботі №7

## 1. Що просили в AI
- Допомогти спроєктувати архітектуру REST API на базі вбудованого **Jetty 12** (`jetty-ee10-servlet`) без Spring Boot, із розділенням на сервлети (`BorrowerServlet`, `LoanContractServlet`), сервіс серіалізації/валідації (`JsonSupport`), допоміжні класи (`QueryParamHelper`, `ApiError`, `HttpApiException`) та фільтри (`RequestLoggingFilter`, `ErrorHandlingFilter`).
- Допомогти написати набір інтеграційних тестів на базі `java.net.http.HttpClient` для перевірки CRUD-операцій, валідації, сортування, фільтрації, пагінації, невідомих маршрутів та конкурентних запитів з `ExecutorService` + `CountDownLatch`.

## 2. Що AI зробив неправильно
1. **Формат `ApiError` не відповідав вимогам завдання**:
   AI згенерував у `ApiError` поле `List<String> details` (де поле і повідомлення склеювалися в один рядок) та додав зайве поле `Instant timestamp`, замість структурованого списку об'єктів `violations` із полями `{field, message}`.
2. **Вибір компаратора через `switch` замість `Map<String, Comparator<T>>`**:
   У методах `resolveSortedList` обох сервлетів AI використав оператор `switch (sortField)` замість декларативної мапи `Map<String, Comparator<T>>`.
3. **Керування життєвим циклом `ObjectMapper` і `ValidatorFactory`**:
   AI створив `ObjectMapper` та `Validator` безпосередньо всередині конструктора `JsonSupport` і не зберіг посилання на `ValidatorFactory`, через що фабрика валідаторів не закривалася під час зупинки `ApiServer.stop()`.
4. **Поведінка `GenericRepository.replace()` та витік внутрішніх повідомлень винятків**:
   AI змусив `replace()` кидати `NoSuchElementException`, а в `ErrorHandlingFilter` передавав клієнту внутрішній `e.getMessage()` для `IllegalArgumentException`, `NoSuchElementException` та `DuplicateIdentityException` і перехоплював лише `Exception` замість `Throwable`.
5. **Відсутність обробки невідомих маршрутів, query string у логах та URL-кодування `Location`**:
   AI не додав запасний сервлет на `"/"` (тому `/api/unknown` віддавав стандартну HTML-сторінку Jetty 404 замість JSON `ApiError`), не додав `req.getQueryString()` до логу запитів у `RequestLoggingFilter` та не використав `URLEncoder` при формуванні заголовка `Location` у `doPost`.

## 3. Що виправили самостійно
- Привели `ApiError` до точного формату `{status, error, message, path, violations: [{field, message}]}` без зайвих полів.
- Перевели сортування в `BorrowerServlet` та `LoanContractServlet` на `Map<String, Comparator<T>>`.
- Винесли створення `ValidatorFactory` в `ApiServer` із коректним закриттям у `stop()`, а `ObjectMapper` і `Validator` передали в `JsonSupport` через конструктор.
- Змінили сигнатуру `GenericRepository.replace()` на `boolean`, перенісши формування відповіді `404 Not Found` у `doPut` сервлетів.
- Додали `NotFoundServlet` на `"/"`, оновили `ErrorHandlingFilter` (перехоплення `Throwable` та загальні повідомлення українською без витоку деталей винятків), додали логування `queryString` у `RequestLoggingFilter` і кодування ідентифікатора через `URLEncoder` у заголовку `Location`.
- Оновили інтеграційні тести `BankLab7IntegrationTest` під новий формат `violations` та додали перевірку невідомого маршруту `/api/unknown` і URL-кодування `Location`.