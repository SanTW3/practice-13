package ru.edu.pr10;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Scanner;

public final class SelfCheck {
    private static final LocalDateTime DEFAULT_NOW = LocalDateTime.parse("2026-10-01T08:00");
    private static int passed;
    private static int failed;

    private static void check(boolean ok) {
        if (!ok) {
            throw new AssertionError("unexpected result");
        }
    }

    private static void test(String name, Runnable run) {
        try {
            run.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL " + name + " " + e);
        }
    }

    private static LocalDateTime dt(String value) {
        return LocalDateTime.parse(value);
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("--interactive")) {
            interactive();
            return;
        }

        // 1-2: Booking record
        test("unit/1", () -> {
            Booking b = new Booking("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"));
            check(b.duration().equals(Duration.ofMinutes(60)) && !b.duration().isNegative() && !b.duration().isZero());
        });
        test("unit/2", () -> {
            Booking b = new Booking("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"));
            check(b.id().equals("B-01")
                    && b.roomId().equals("R1")
                    && b.start().equals(dt("2026-10-01T10:00"))
                    && b.end().equals(dt("2026-10-01T11:00")));
        });

        // 3-6: overlaps
        test("unit/3", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = new Booking("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"));
            check(!svc.overlaps(b, dt("2026-10-01T13:00"), dt("2026-10-01T14:30")));
        });
        test("unit/4", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = new Booking("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"));
            check(svc.overlaps(b, dt("2026-10-01T10:30"), dt("2026-10-01T11:30")));
        });
        test("unit/5", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = new Booking("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"));
            check(!svc.overlaps(b, dt("2026-10-01T11:00"), dt("2026-10-01T12:00")));
        });
        test("unit/6", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = new Booking("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T12:00"));
            check(svc.overlaps(b, dt("2026-10-01T10:15"), dt("2026-10-01T10:45")));
        });

        // 7-9: isAvailable
        test("unit/7", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            check(svc.isAvailable("R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00")));
        });
        test("unit/8", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            svc.book("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            check(!svc.isAvailable("R1", dt("2026-10-01T10:30"), dt("2026-10-01T11:30")));
        });
        test("unit/9", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            svc.book("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            int before = repo.findByRoom("R1").size();
            boolean available = svc.isAvailable("R1", dt("2026-10-01T12:00"), dt("2026-10-01T13:00"));
            check(available && repo.findByRoom("R1").size() == before);
        });

        // 10-18: book rules R1-R5 (adapted for Variant 21: min duration 10 min)
        test("unit/10", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            Booking created = svc.book("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            check(created != null && repo.findByRoom("R1").size() == 1);
        });
        test("unit/11", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            try {
                svc.book("B-01", "R1", dt("2026-10-01T14:00"), dt("2026-10-01T14:00"), DEFAULT_NOW);
                throw new AssertionError("expected R1");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().contains("R1"));
            }
            try {
                svc.book("B-02", "R1", dt("2026-10-01T14:00"), dt("2026-10-01T13:00"), DEFAULT_NOW);
                throw new AssertionError("expected R1");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().contains("R1"));
            }
        });
        test("unit/12", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            try {
                svc.book("B-01", "R1", dt("2026-10-01T09:00"), dt("2026-10-01T09:09"), DEFAULT_NOW);
                throw new AssertionError("expected R2");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().equals("R2: duration must be between 10 minutes and 8 hours"));
            }
        });
        test("unit/13", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            try {
                svc.book("B-01", "R1", dt("2026-10-01T13:00"), dt("2026-10-01T22:01"), DEFAULT_NOW);
                throw new AssertionError("expected R2");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().equals("R2: duration must be between 10 minutes and 8 hours"));
            }
        });
        test("unit/14", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = svc.book("B-01", "R1", dt("2026-10-01T09:00"), dt("2026-10-01T09:10"), DEFAULT_NOW);
            check(b.duration().toMinutes() == 10);
        });
        test("unit/15", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = svc.book("B-01", "R1", dt("2026-10-01T09:00"), dt("2026-10-01T17:00"), DEFAULT_NOW);
            check(b.duration().toHours() == 8);
        });
        test("unit/16", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            try {
                svc.book("B-01", "R1", dt("2020-01-01T10:00"), dt("2020-01-01T11:00"), DEFAULT_NOW);
                throw new AssertionError("expected R5");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().contains("R5"));
            }
        });
        test("unit/17", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            svc.book("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            try {
                svc.book("B-02", "R1", dt("2026-10-01T10:30"), dt("2026-10-01T11:30"), DEFAULT_NOW);
                throw new AssertionError("expected R3");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().contains("R3") && repo.findByRoom("R1").size() == 1);
            }
        });
        test("unit/18", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            svc.book("B-01", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            Booking next = svc.book("B-02", "R1", dt("2026-10-01T11:00"), dt("2026-10-01T12:00"), DEFAULT_NOW);
            check(next != null && repo.findByRoom("R1").size() == 2);
        });

        // 19-24: Variant 21 checks (Part A: 10 min threshold; Part B: addBookingsCount)
        test("unit/19", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = svc.book("B-19", "R2", dt("2026-10-01T09:00"), dt("2026-10-01T09:14"), DEFAULT_NOW);
            check(b.duration().toMinutes() == 14);
        });
        test("unit/20", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            try {
                svc.book("B-20", "R2", dt("2026-10-01T09:00"), dt("2026-10-01T09:09:59"), DEFAULT_NOW);
                throw new AssertionError("expected R2 for 9m59s");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().equals("R2: duration must be between 10 minutes and 8 hours")
                        && repo.findByRoom("R2").isEmpty());
            }
        });
        test("unit/21", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            svc.book("B-1", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            svc.book("B-2", "R1", dt("2026-10-01T11:00"), dt("2026-10-01T12:00"), DEFAULT_NOW);
            svc.book("B-3", "R1", dt("2026-10-02T10:00"), dt("2026-10-02T11:00"), DEFAULT_NOW);
            svc.book("B-4", "R2", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            check(svc.addBookingsCount("R1", LocalDate.of(2026, 10, 1)) == 2
                    && svc.addBookingsCount("R1", LocalDate.of(2026, 10, 2)) == 1
                    && svc.addBookingsCount("R2", LocalDate.of(2026, 10, 1)) == 1);
        });
        test("unit/22", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            check(svc.addBookingsCount("R9", LocalDate.of(2026, 10, 1)) == 0);
        });
        test("unit/23", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            svc.book("B-1", "R1", dt("2026-10-01T23:00"), dt("2026-10-02T01:00"), DEFAULT_NOW);
            check(svc.addBookingsCount("R1", LocalDate.of(2026, 10, 1)) == 1
                    && svc.addBookingsCount("R1", LocalDate.of(2026, 10, 2)) == 0);
        });
        test("unit/24", () -> {
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            svc.book("B-1", "R1", dt("2026-10-01T10:00"), dt("2026-10-01T11:00"), DEFAULT_NOW);
            int before = repo.findByRoom("R1").size();
            int count = svc.addBookingsCount("R1", LocalDate.of(2026, 10, 1));
            check(count == 1 && repo.findByRoom("R1").size() == before);
        });

        // 25-27: Midnight crossover, exact Duration.compareTo, LocalDateTime immutability
        test("unit/25", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            Booking b = svc.book("B-25", "R1", dt("2026-10-01T16:00"), dt("2026-10-02T00:00"), DEFAULT_NOW);
            check(b.duration().toMinutes() == 480);
        });
        test("unit/26", () -> {
            BookingService svc = new BookingService(new BookingRepository());
            try {
                svc.book("B-26", "R1", dt("2026-10-01T10:00:00"), dt("2026-10-01T18:00:01"), DEFAULT_NOW);
                throw new AssertionError("expected R2 for 8h 1s");
            } catch (IllegalArgumentException e) {
                check(e.getMessage().contains("R2"));
            }
        });
        test("unit/27", () -> {
            LocalDateTime start = dt("2026-10-01T10:00");
            LocalDateTime shifted = start.plusMinutes(15);
            check(start.equals(dt("2026-10-01T10:00")) && shifted.equals(dt("2026-10-01T10:15")));
        });

        // Data-driven verification on data/sample.csv
        runDataDriven(Path.of("data/sample.csv"));

        System.out.println("TOTAL PASS=" + passed + " FAIL=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runDataDriven(Path file) throws Exception {
        BookingRepository repo = new BookingRepository();
        BookingService svc = new BookingService(repo);
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        int okCount = 0;
        int failCount = 0;
        int rowIndex = 0;
        for (int i = 1; i < lines.size(); i++) {
            String raw = lines.get(i).trim();
            if (raw.isEmpty() || raw.startsWith("#")) {
                continue;
            }
            rowIndex++;
            String[] parts = raw.split(";", -1);
            String expected = parts.length >= 4 ? parts[3].trim() : "OK";
            boolean actualOk;
            String detail;
            try {
                if (parts.length < 3) {
                    throw new IllegalArgumentException("expected at least 3 fields");
                }
                String room = parts[0].trim();
                LocalDateTime start = LocalDateTime.parse(parts[1].trim());
                LocalDateTime end = LocalDateTime.parse(parts[2].trim());
                svc.book("CSV-" + rowIndex, room, start, end, DEFAULT_NOW);
                actualOk = true;
                detail = "OK";
                okCount++;
            } catch (DateTimeParseException | IllegalArgumentException e) {
                actualOk = false;
                detail = "FAIL (" + e.getMessage() + ")";
                failCount++;
            }
            final boolean matched = (expected.equals("OK") && actualOk) || (expected.equals("FAIL") && !actualOk);
            final String label = "data/row" + rowIndex + " [" + detail + "]";
            test(label, () -> check(matched));
        }

        final int totalOk = okCount;
        final int totalFail = failCount;
        test("data/summary", () -> check(totalOk == 8 && totalFail == 7));
        test("data/countR1", () -> check(svc.addBookingsCount("R1", LocalDate.of(2026, 10, 1)) == 4));
        test("data/countR2", () -> check(svc.addBookingsCount("R2", LocalDate.of(2026, 10, 1)) == 3
                && svc.addBookingsCount("R2", LocalDate.of(2026, 10, 2)) == 1));
    }

    private static void interactive() throws Exception {
        System.out.println("Введите путь к CSV-файлу (например, data/sample.csv) или exit:");
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        while (scanner.hasNextLine()) {
            String input = scanner.nextLine().trim();
            if (input.isEmpty() || input.equalsIgnoreCase("exit")) {
                break;
            }
            Path file = Path.of(input);
            if (!Files.exists(file)) {
                System.out.println("Файл не найден: " + file);
                continue;
            }
            if (!Files.isRegularFile(file)) {
                System.out.println("Указанный путь не является файлом: " + file);
                continue;
            }
            BookingRepository repo = new BookingRepository();
            BookingService svc = new BookingService(repo);
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            int ok = 0;
            int err = 0;
            for (int i = 1; i < lines.size(); i++) {
                String raw = lines.get(i).trim();
                if (raw.isEmpty() || raw.startsWith("#")) {
                    continue;
                }
                int lineNo = i + 1;
                try {
                    String[] parts = raw.split(";", -1);
                    if (parts.length < 3 || parts.length > 4) {
                        throw new IllegalArgumentException("ожидается 3 или 4 поля");
                    }
                    String room = parts[0].trim();
                    LocalDateTime start = LocalDateTime.parse(parts[1].trim());
                    LocalDateTime end = LocalDateTime.parse(parts[2].trim());
                    Booking b = svc.book("INT-" + lineNo, room, start, end, DEFAULT_NOW);
                    ok++;
                    System.out.println("OK line=" + lineNo + " " + b);
                } catch (DateTimeParseException | IllegalArgumentException e) {
                    err++;
                    System.out.println("FAIL line=" + lineNo + " " + e.getMessage());
                }
            }
            System.out.println("SUMMARY OK=" + ok + " FAIL=" + err
                    + " R1(2026-10-01)=" + svc.addBookingsCount("R1", LocalDate.of(2026, 10, 1))
                    + " R2(2026-10-01)=" + svc.addBookingsCount("R2", LocalDate.of(2026, 10, 1))
                    + " R2(2026-10-02)=" + svc.addBookingsCount("R2", LocalDate.of(2026, 10, 2)));
        }
    }
}
