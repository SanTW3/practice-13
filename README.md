# Практическая работа № 13

Date Time API и проверка пересечения интервалов. Резвухин Георгий, ЭФБО-17-25, вариант 21.
Требуется JDK 21+. Пакет `ru.edu.pr10` сохранён из материалов преподавателя.

## Запуск
- Linux / macOS: `sh run_selfcheck.sh`
- Windows: `run_selfcheck.bat`
- Интерактивный режим: `sh run_selfcheck.sh --interactive` (введите путь к CSV-файлу, например `data/sample.csv`, выход — `exit` или пустая строка).

## Реализация и вариант 21
- `Booking` — неизменяемый `record` с полями `id`, `roomId`, `start`, `end` и методом `duration()`.
- `BookingRepository` — хранилище в памяти (`save`, `findByRoom`).
- `BookingService` — правила R1–R5 (`book`, `isAvailable`, `overlaps`), сравнение длительности через `Duration.compareTo`.
- Часть А (вариант 21): минимальная длительность бронирования снижена с 15 до 10 минут (`R2: duration must be between 10 minutes and 8 hours`).
- Часть Б (вариант 21): добавлен метод `addBookingsCount(String room, LocalDate date)` для подсчёта бронирований комнаты за указанную дату по дате начала без изменения репозитория.

## Проверки и файлы
- `data/sample.csv` — 15 сценариев в формате `room;start;end;expected` (8 OK, 7 FAIL).
- `SelfCheck` — 27 unit-проверок + 18 data-driven проверок, всего 45 PASS, 0 FAIL.
- `REPORT.docx` — отчёт, `DECISIONS.md` — решения и ответы, `GUIDE.md` — гайд к защите, `diagrams/` — DOT и PNG.

Репозиторий: https://github.com/SanTW3/practice-13
