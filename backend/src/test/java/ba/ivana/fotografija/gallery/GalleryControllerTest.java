package ba.ivana.fotografija.gallery;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class GalleryControllerTest {
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    private final MockMultipartFile image = new MockMultipartFile("file", "slika.html", "image/png", new byte[]{1, 2, 3});

    @Test
    void rejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"urednik\",\"password\":\"pogresna\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresLoginForUploadAndDelete() throws Exception {
        mockMvc.perform(multipart("/api/gallery").file(image)).andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/gallery/slika.png")).andExpect(status().isUnauthorized());
    }

    @Test
    void uploadsServesAndDeletesImage() throws Exception {
        String token = login();
        String body = mockMvc.perform(multipart("/api/gallery").file(image).header("X-Gallery-Token", token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String url = objectMapper.readTree(body).get("url").asText();

        // Ime je "slika.html", ali se mora sačuvati i vratiti kao PNG.
        mockMvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));
        mockMvc.perform(delete(url).header("X-Gallery-Token", token)).andExpect(status().isNoContent());
        mockMvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsSvg() throws Exception {
        mockMvc.perform(multipart("/api/gallery")
                        .file(new MockMultipartFile("file", "x.svg", "image/svg+xml", new byte[]{1}))
                        .header("X-Gallery-Token", login()))
                .andExpect(status().isBadRequest());
    }

    private String login() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"urednik\",\"password\":\"test-lozinka\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("token").asText();
    }
}
