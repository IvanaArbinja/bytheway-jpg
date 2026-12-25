package ba.ivana.fotografija.booking;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class BookingControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsBookingRequest() throws Exception {
        String date = LocalDate.now().plusDays(2).toString();
        String request = """
                {
                  "name": "Test osoba",
                  "email": "test@example.com",
                  "session": "Porodično fotografisanje",
                  "date": "%s",
                  "message": "Fotografisanje u prirodi"
                }
                """.formatted(date);

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Test osoba"))
                .andExpect(jsonPath("$.session").value("Porodično fotografisanje"));
    }

    @Test
    void rejectsInvalidEmail() throws Exception {
        String request = """
                {
                  "name": "Test osoba",
                  "email": "nije-email",
                  "session": "Portret",
                  "date": "%s"
                }
                """.formatted(LocalDate.now().plusDays(2));

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }
}