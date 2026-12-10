package ru.edu.pr10;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class BookingService {
    private static final Duration MIN_DURATION = Duration.ofMinutes(10);
    private static final Duration MAX_DURATION = Duration.ofHours(8);

    private final BookingRepository repo;

    public BookingService(BookingRepository r) {
        if (r == null) {
            throw new IllegalArgumentException("repository must not be null");
        }
        this.repo = r;
    }

    public Booking book(String id, String room, LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (id == null || id.isBlank() || room == null || room.isBlank()) {
            throw new IllegalArgumentException("id and room must not be blank");
        }
        validateInterval(start, end, now);
        if (!isAvailable(room, start, end)) {
            throw new IllegalArgumentException("R3: room is not available");
        }
        Booking booking = new Booking(id, room, start, end);
        repo.save(booking);
        return booking;
    }

    public boolean isAvailable(String room, LocalDateTime start, LocalDateTime end) {
        if (room == null || start == null || end == null) {
            throw new IllegalArgumentException("room, start and end must not be null");
        }
        List<Booking> bookings = repo.findByRoom(room);
        for (Booking b : bookings) {
            if (overlaps(b, start, end)) {
                return false;
            }
        }
        return true;
    }

    boolean overlaps(Booking b, LocalDateTime start, LocalDateTime end) {
        return start.isBefore(b.end()) && b.start().isBefore(end);
    }

    public int addBookingsCount(String room, LocalDate date) {
        if (room == null || date == null) {
            throw new IllegalArgumentException("room and date must not be null");
        }
        int count = 0;
        for (Booking b : repo.findByRoom(room)) {
            if (b.start().toLocalDate().equals(date)) {
                count++;
            }
        }
        return count;
    }

    private void validateInterval(LocalDateTime start, LocalDateTime end, LocalDateTime now) {
        if (start == null || end == null || now == null) {
            throw new IllegalArgumentException("start, end and now must not be null");
        }
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("R1: end must be after start");
        }
        Duration duration = Duration.between(start, end);
        if (duration.compareTo(MIN_DURATION) < 0 || duration.compareTo(MAX_DURATION) > 0) {
            throw new IllegalArgumentException("R2: duration must be between 10 minutes and 8 hours");
        }
        if (start.isBefore(now)) {
            throw new IllegalArgumentException("R5: booking cannot start in the past");
        }
    }
}
