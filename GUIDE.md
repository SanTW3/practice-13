# Гайд по таблице оценивания ПР13

Вариант 21 (Резвухин Георгий, ЭФБО-17-25).
Запуск: `sh run_selfcheck.sh` (45 PASS, 0 FAIL).
Интерактивный режим: `sh run_selfcheck.sh --interactive`, ввести `data/sample.csv`.

## 1. Создание Booking
Показать `Booking.java` и `unit/1`, `unit/2`.
Сказать: `Booking` — неизменяемый `record` с полями `id`, `roomId`, `start`, `end`. Аксессоры генерируются автоматически, `duration()` вычисляет `Duration.between(start, end)` (для 10:00–11:00 это 60 минут).

## 2. overlaps: нет пересечения
Показать `BookingService.overlaps` и `unit/3`.
Сказать: формула `start.isBefore(b.end()) && b.start().isBefore(end)`. Для 10:00–11:00 и 13:00–14:30 первое условие `13:00 < 11:00` ложно, поэтому `false && true = false`.

## 3. overlaps: пересечение
Показать `BookingService.overlaps` и `unit/4`.
Сказать: для 10:00–11:00 и 10:30–11:30 оба строгих неравенства истинны (`10:30 < 11:00` и `10:00 < 11:30`), возвращается `true`.

## 4. overlaps: граничное касание (R4)
Показать `BookingService.overlaps` и `unit/5`.
Сказать: для 10:00–11:00 и 11:00–12:00 `11:00 < 11:00` даёт `false`, поэтому граничное соприкосновение автоматически не считается конфликтом (R4) благодаря строгим неравенствам R3.

## 5. isAvailable: свободна
Показать `BookingService.isAvailable` и `unit/7`.
Сказать: `repo.findByRoom(room)` на пустом репозитории возвращает пустой список, цикл не находит пересечений и возвращает `true`.

## 6. isAvailable: занята
Показать `BookingService.isAvailable` и `unit/8`.
Сказать: метод обходит бронирования комнаты из `findByRoom()` и возвращает `false` сразу на первом конфликте по `overlaps`.

## 7. isAvailable: только чтение
Показать `BookingService.isAvailable` и `unit/9`.
Сказать: вызывается только `repo.findByRoom()`, без `repo.save()`, поэтому размер хранилища до и после вызова не меняется.

## 8. book: корректное бронирование
Показать `BookingService.book` и `unit/10`.
Сказать: сначала `validateInterval` проверяет R1, R2, R5, затем `isAvailable` проверяет R3/R4, и только после успеха создаётся `Booking` и сохраняется через `repo.save()`.

## 9. book: R1 (end <= start)
Показать `validateInterval` и `unit/11`.
Сказать: `!end.isAfter(start)` отклоняет и `14:00–14:00`, и `14:00–13:00` с `IllegalArgumentException("R1: end must be after start")`.

## 10. book: R2 (длительность, вариант 21)
Показать `validateInterval` и `unit/12`, `unit/13`, `unit/14`, `unit/15`.
Сказать: по варианту 21 минимум снижен с 15 до 10 минут, максимум — 8 часов. Границы включены (`compareTo`), 9 мин и 9 ч 1 мин отклоняются с сообщением `R2: duration must be between 10 minutes and 8 hours`.

## 11. book: R5 (в прошлом)
Показать `validateInterval` и `unit/16`.
Сказать: `start.isBefore(now)` отклоняет прошлое (`2020-01-01`). `now` передаётся параметром, а не через `LocalDateTime.now()`, чтобы тесты были детерминированными и воспроизводимыми.

## 12. book: R3 (конфликт)
Показать `BookingService.book` и `unit/17`.
Сказать: если `!isAvailable(room, start, end)`, выбрасывается `IllegalArgumentException("R3: room is not available")`, запись в репозиторий не добавляется.

## 13. Переход через полночь
Показать `unit/25` и строку `R1;2026-10-01T16:00;2026-10-02T00:00;OK` в `data/sample.csv`.
Сказать: `LocalDateTime` хранит дату и время, поэтому `Duration.between` вычисляет ровно 480 минут (8 часов), в отличие от `LocalTime`.

## 14. Duration: проверка R2
Показать `validateInterval` и `unit/26`.
Сказать: сравнение через `Duration.compareTo(MIN_DURATION)` и `Duration.compareTo(MAX_DURATION)` учитывает секунды: 8 ч 1 сек отклоняется, хотя `toMinutes()` дал бы 480.

## 15. LocalDateTime: неизменяемость
Показать `unit/27`.
Сказать: `start.plusMinutes(15)` возвращает новый объект `10:15`, а исходный `start` остаётся `10:00`, поэтому проверки не искажают данные.

## 16. Пробное изменение R2
Показать `MIN_DURATION` в `BookingService.java`.
Сказать: для смены минимума на 30 минут достаточно поменять `MIN_DURATION = Duration.ofMinutes(30)` и текст сообщения R2 (1 класс), обновить ожидания в `SelfCheck` и `sample.csv`. После демонстрации вернуть 10 минут (вариант 21).

## 17. Data-driven режим
Показать `data/sample.csv` и `SelfCheck.runDataDriven`.
Сказать: пропускается заголовок и комментарии, строка разбивается `split(";", -1)`, даты парсятся `LocalDateTime.parse`, перехватывается `DateTimeParseException` и `IllegalArgumentException`, итог: 8 OK и 7 FAIL.

## 18. Интерактивный режим
Показать `SelfCheck.interactive` и `interactive-results.txt`.
Сказать: `Scanner` читает путь из `System.in`, проверяет `Files.exists`/`Files.isRegularFile` и прогоняет файл через тот же `BookingService`.

## 19. SelfCheck: 22+ PASS
Запустить `sh run_selfcheck.sh`.
Сказать: проходят 27 unit-проверок (18 базовых + 6 варианта 21 + 3 граничных) и 18 data-driven проверок — всего 45 PASS, 0 FAIL.

## 20. Вариант 21 (Часть А + Часть Б)
Показать `MIN_DURATION` (10 мин), `addBookingsCount(String room, LocalDate date)` в `BookingService.java` и тесты `unit/19`–`unit/24`, `data/countR1`, `data/countR2`.
Сказать: часть А снижает минимальную длительность до 10 минут в `validateInterval`; часть Б добавляет `addBookingsCount`, который считает бронирования комнаты по `b.start().toLocalDate().equals(date)` без изменения репозитория.
