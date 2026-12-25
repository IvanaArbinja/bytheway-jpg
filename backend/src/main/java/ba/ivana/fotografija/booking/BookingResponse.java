package ba.ivana.fotografija.booking;

import java.time.LocalDate;

public record BookingResponse(Long id, String name, String session, LocalDate date) {
}