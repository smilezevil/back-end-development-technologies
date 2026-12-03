# Лабораторна робота №12 — Reporting: FreeMarker і openhtmltopdf

Клієнт отримує документи про своє бронювання в PDF: підтвердження з актуальних даних і рахунок, який після першої видачі зберігається і більше не змінюється.
Адміністратор отримує PDF-звіт зі списком бронювань і може вивантажити весь список у CSV для роботи в таблицях. Великий обсяг даних не зупиняє сервіс.

Попередні лабораторні роботи лежать у своїх гілках.

```
Booking (entity) ─► BookingDocumentFactory / BookingsReportFactory ─► View (record для друку)
                                                                          │
                          FreeMarker (*.ftlh, _style.ftlh через #include) ┘
                                                                          ▼
                                                 XHTML ─► openhtmltopdf + DejaVu Sans ─► PDF (byte[])

GET /api/bookings/{id}/confirmation.pdf   власник або ADMIN, генерується щоразу
GET /api/bookings/{id}/invoice.pdf        власник або ADMIN, генерується один раз і зберігається
GET /api/reports/bookings.pdf             ADMIN, ліміт рядків, номери сторінок
GET /api/reports/bookings.csv             ADMIN, потоком з бази
```

## 1. Бібліотеки

Версії перевірено на Maven Central перед стартом:

| Бібліотека | Версія | Примітка |
|---|---|---|
| `org.freemarker:freemarker` | 2.3.35 | Spring Boot 3.3.5 дав би 2.3.33, тому версію перевизначено властивістю `freemarker.version` |
| `io.github.openhtmltopdf:openhtmltopdf-pdfbox` | 1.2.2 | працює на PDFBox 3.0.8; старий `com.openhtmltopdf` зупинився на 1.0.10 |

- `commons-logging`, який приходить з PDFBox, виключено, бо Spring уже має сумісну реалізацію (`spring-jcl`).
- `useFastMode()` у 1.2.2 застарілий (швидкий рендерер тепер єдиний), тому не викликається.
- Вбудоване налаштування FreeMarker для HTML-сторінок вимкнено (`spring.freemarker.enabled: false`): FreeMarker використовується лише для PDF, з власною конфігурацією в `report/PdfRenderer`.

## 2. Документи для клієнта

- **Підтвердження бронювання** (`booking-confirmation.ftlh`). Шапка (готель, назва, номер `BK-000012`, час у зоні Europe/Kyiv), таблиця з рядком на кожну ніч, підсумок зі знижкою. Генерується щоразу з поточних даних.
- **Рахунок на оплату** (`invoice.ftlh`). Номер `INV-2026-000001` береться з послідовності `invoice_number_seq`, строк оплати дорівнює даті видачі плюс `invoice-payment-days`. Для скасованого бронювання рахунок не виставляється (409).
- **Доступ.** Документ отримує власник (email у токені збігається з email гостя) або ADMIN. Решта отримують 404, а не 403, щоб перебором номерів не можна було дізнатися, які бронювання існують. Перевірка зроблена в сервісі (`BookingDocumentService.bookingFor`), а не в контролері, тож діє для будь-якого виклику.

## 3. Шаблони і дані для друку

- Шаблони лежать у `src/main/resources/reports`. Стилі винесено в `_style.ftlh`, таблицю рядків і підсумок у `_lines.ftlh`, обидва підключаються через `<#include>`.
- Шаблон отримує не entity, а record для друку (`BookingDocumentView`, `BookingsReportView`) з готовими рядками. Java (`BookingDocumentFactory`, `DocumentFormatter`) рахує:
  - кількість ночей з правильною формою слова («4 ночі», «8 ночей», «21 ніч»);
  - ціну за ніч з `booking.totalPrice` (ціна, зафіксована при бронюванні); залишок від ділення йде в останній рядок;
  - знижку з конфігурації (від 7 ночей мінус 10 %) і підсумок;
  - дати з днем тижня, час видачі в зоні з конфігурації, строк оплати.
- Розширення `.ftlh` вмикає HTML-екранування: `<script>` чи `&` у даних друкуються як текст і не ламають XML.
- Макет зроблено таблицями, бо флексбоксу і гріду рендерер не знає. Номери сторінок задає `@page { @bottom-center { content: "Сторінка " counter(page) " з " counter(pages) } }`, заголовок таблиці повторюють `thead { display: table-header-group }` і `-fs-table-paginate: paginate`.
- Рендереру заборонено завантажувати будь-які зовнішні ресурси (`useExternalResourceAccessControl`), тому шаблон не може змусити сервер піти за адресою у внутрішню мережу (SSRF).

## 4. Шрифт і кирилиця

- У `src/main/resources/reports/fonts` лежать вільні DejaVu Sans і DejaVu Sans Bold 2.37 разом з ліцензією.
- Шрифти вбудовуються в PDF підмножиною (subset).
- `report/ReportFonts` на старті читає обидва файли і через `fontbox` перевіряє, що в шрифті є кожна літера українського алфавіту, апостроф і «№». Якщо файлу немає або це не шрифт, застосунок не стартує і пояснює причину.

## 5. Звіт адміністратора

- `GET /api/reports/bookings.pdf?from=&to=&status=`: альбомна A4, номери сторінок, заголовок таблиці на кожній сторінці.
- Спершу виконується `count`. Якщо записів більше за `documents.report-max-rows`, сервіс повертає 422 з поясненням і даних навіть не вантажить.
- Дані завантажуються одним запитом з `join fetch`, без N+1.
- Необов'язкові дати у фільтрі приведено до типу через `cast(:from as LocalDate)`, інакше PostgreSQL не може визначити тип параметра у виразі `? is null`.

## 6. CSV

- `GET /api/reports/bookings.csv`: `Stream` з бази з `fetch size` 500 у транзакції лише для читання. Hibernate створює легкі `BookingExportRow` замість entity, і кожен рядок одразу пишеться у відповідь (`Transfer-Encoding: chunked`), тож весь список у пам'яті не лежить.
- BOM, роздільник `;`, десяткова кома і дати ISO, щоб файл одразу коректно відкривався в Excel і Numbers.
- Значення з `;`, лапками чи переносом рядка беруться в лапки. Клітинки, що починаються з `=`, `+`, `-`, `@`, отримують апостроф, щоб таблиця не виконала їх як формулу (CSV-ін'єкція).

## 7. Помилки

- FreeMarker налаштовано з `RETHROW_HANDLER`: помилка в шаблоні зупиняє обробку, а не друкується всередині документа.
- PDF спершу повністю будується в пам'яті. Будь-яка помилка шаблону чи рендерингу стає `ReportGenerationException`, і клієнт отримує 500 з поясненням замість напівпорожнього файлу, а повна причина пишеться в лог.

## 8. Ідемпотентність рахунку

- Перший запит генерує рахунок і зберігає його в таблицю `booking_document`: PDF як `bytea`, номер, `sha256`, автор і час.
- Наступні запити, також після перезапуску застосунку, повертають той самий файл. Відповідь містить заголовки `X-Document-Source: stored` і `ETag` з тим самим `sha256`.
- Унікальна пара `(booking_id, type)` не дає створити два рахунки навіть при одночасних запитах: другий запит отримує вже збережений.
- Зовнішнього ключа на `booking` немає: виданий рахунок — юридичний документ і має пережити видалення бронювання.
- Номер не повторюється, але після невдалого рендерингу в послідовності може лишитися пропуск. Нумерація без пропусків — окрема вимога.

## Відповідність завданню

| № | Вимога | Де реалізовано |
|---|---|---|
| 1 | FreeMarker і openhtmltopdf, актуальні версії | `hotel-booking/pom.xml` |
| 2 | Шаблон документа: шапка, таблиця, підсумок; стилі через `#include` | `booking-confirmation.ftlh`, `invoice.ftlh`, `_lines.ftlh`, `_style.ftlh` |
| 3 | DTO замість entity, обчислення в Java | `BookingDocumentView`, `BookingDocumentFactory`, `DocumentFormatter` |
| 4 | Кирилиця: вбудований шрифт, перевірка на старті | `reports/fonts`, `ReportFonts`, `PdfRenderer` |
| 5 | PDF-звіт адміністратора: номери сторінок, заголовок таблиці, ліміт з конфігурації | `bookings-report.ftlh`, `AdminReportService`, `ReportTooLargeException` |
| 6 | Помилка шаблону чи рендерингу дає помилку, а не файл | `PdfRenderer`, `ReportGenerationException`, `GlobalExceptionHandler` |
| 7 | Ще один PDF, збережений для ідемпотентності | рахунок: `BookingDocumentService.invoice`, `BookingDocument`, `007-booking-documents.xml` |
| 8 | Після перезапуску повертається той самий документ | `X-Document-Source: stored`, однаковий `ETag` і `sha256` |
| user story | CSV для таблиць без зупинки сервісу | `BookingCsvWriter`, `AdminReportService.bookingsCsv`, `BookingRepository.streamForExport` |

## Налаштування

```yaml
documents:
  time-zone: Europe/Kyiv
  language-tag: uk-UA
  regular-font: reports/fonts/DejaVuSans.ttf
  bold-font: reports/fonts/DejaVuSans-Bold.ttf
  check-in-time: "14:00"
  check-out-time: "12:00"
  long-stay-nights: 7
  long-stay-discount-percent: 10
  invoice-payment-days: 3
  report-max-rows: 200
```

## Запуск

Потрібно: JDK 21, PostgreSQL (база `hotel_booking`) і Keycloak на порту 9090. Docker для цієї лаби не потрібен.

```
./mvnw -DskipTests package
mkdir -p hotel-booking/target/documents
java -jar hotel-booking/target/hotel-booking-1.0.0-SNAPSHOT.jar
```

Перевірка шрифту на старті:

```
java -jar hotel-booking/target/hotel-booking-1.0.0-SNAPSHOT.jar --documents.regular-font=reports/fonts/Missing.ttf
```

Запити лежать у `hotel-booking/hotel-api.http`, у розділі «13. ДОКУМЕНТИ І ЗВІТИ». Відповіді зберігаються в `hotel-booking/target/documents`. Користувачі Keycloak:

- `bob` — ADMIN;
- `carol` — лише USER, власниця демо-бронювання (гість з email `carol@example.com`).

Збережені рахунки:

```
$(brew --prefix postgresql@16)/bin/psql -d hotel_booking -c "select booking_id, number, length(content), sha256, created_by from booking_document;"
```

## Тести

```
./mvnw verify
```

| Тест | Що перевіряє |
|---|---|
| `ReportFontsTest` | Шрифти з ресурсів завантажуються; відсутній файл або файл, що не є шрифтом, дає зрозумілу помилку |
| `BookingDocumentFactoryTest` | Номер, київський час, дати з днем тижня, форми слова «ніч», рядки, знижка, підсумок, строк оплати, порожня адреса |
| `PdfRendererTest` | Справжній PDF: кирилиця, вбудований DejaVu, екранування, заголовок таблиці й номер на кожній сторінці; зламаний шаблон і дані, які неможливо надрукувати, дають виняток |
| `ReportFilterTest` | Дати навпаки, невідомий статус, нормалізація статусу |
| `BookingCsvWriterTest` | BOM, заголовки, `;`, десяткова кома, лапки, захист від формул |
| `BookingDocumentServiceTest` | Власник, чужий, адмін; рахунок зі сховища без рендерингу, перша генерація з номером, скасоване бронювання, паралельний запит |
| `AdminReportServiceTest` | Перевищення ліміту без завантаження даних, звіт, CSV потоком |
| `BookingDocumentControllerTest` | `application/pdf`, `Content-Disposition`, `X-Document-Source`, `ETag`, 404, 500 з JSON замість файлу, 401 |
| `AdminReportControllerTest` | PDF-звіт за фільтром, 422, 400, 403, CSV як вкладення |