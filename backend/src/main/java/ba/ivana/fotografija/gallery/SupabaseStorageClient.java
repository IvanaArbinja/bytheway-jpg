package ba.ivana.fotografija.gallery;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class SupabaseStorageClient {
    private final String projectUrl;
    private final String secretKey;
    private final String bucket;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public SupabaseStorageClient(
            @Value("${app.supabase-url:}") String projectUrl,
            @Value("${app.supabase-secret-key:}") String secretKey,
            @Value("${app.supabase-bucket:gallery}") String bucket,
            ObjectMapper objectMapper) {
        this.projectUrl = projectUrl == null ? "" : projectUrl.replaceAll("/$", "");
        this.secretKey = secretKey == null ? "" : secretKey;
        this.bucket = bucket;
        this.objectMapper = objectMapper;
    }

    public boolean enabled() {
        return !projectUrl.isBlank() && !secretKey.isBlank();
    }

    public List<GalleryImage> list() throws IOException, InterruptedException {
        HttpRequest request = request("/storage/v1/object/list/" + bucket)
                .POST(HttpRequest.BodyPublishers.ofString("{\"prefix\":\"\",\"limit\":1000,\"offset\":0,\"sortBy\":{\"column\":\"name\",\"order\":\"asc\"}}"))
                .header("Content-Type", "application/json")
                .build();
        JsonNode files = send(request);
        List<GalleryImage> result = new ArrayList<>();
        files.forEach(file -> {
            // Folderi nemaju id, a Supabase dodaje i skriveni placeholder fajl.
            if (file.hasNonNull("name") && file.hasNonNull("id") && !file.get("name").asText().startsWith(".")) {
                String name = file.get("name").asText();
                result.add(new GalleryImage(name, publicUrl(name)));
            }
        });
        return result;
    }

    public GalleryImage upload(MultipartFile file, String extension) throws IOException, InterruptedException {
        String name = java.util.UUID.randomUUID() + extension;
        HttpRequest request = request("/storage/v1/object/" + bucket + "/" + name)
                .POST(HttpRequest.BodyPublishers.ofByteArray(file.getBytes()))
                .header("Content-Type", file.getContentType())
                .header("x-upsert", "false")
                .build();
        send(request);
        return new GalleryImage(name, publicUrl(name));
    }

    public void delete(String name) throws IOException, InterruptedException {
        HttpRequest request = request("/storage/v1/object/" + bucket + "/" + encode(name))
                .method("DELETE", HttpRequest.BodyPublishers.noBody())
                .build();
        send(request);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create(projectUrl + path))
                .header("Authorization", "Bearer " + secretKey)
                .header("apikey", secretKey);
    }

    private JsonNode send(HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Supabase Storage returned HTTP " + response.statusCode());
        }
        return response.body().isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(response.body());
    }

    private String publicUrl(String name) {
        return projectUrl + "/storage/v1/object/public/" + bucket + "/" + encode(name);
    }

    private static String encode(String name) {
        return UriUtils.encodePathSegment(name, StandardCharsets.UTF_8);
    }
}
