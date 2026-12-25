package ba.ivana.fotografija.gallery;

import ba.ivana.fotografija.auth.AuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/gallery")
public class GalleryController {
    private static final Map<String, String> IMAGE_EXTENSIONS = Map.of(
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private final AuthService authService;
    private final SupabaseStorageClient supabaseStorage;
    private final Path galleryDirectory;

    public GalleryController(AuthService authService, SupabaseStorageClient supabaseStorage,
                             @Value("${app.data-dir}") String dataDir) throws IOException {
        this.authService = authService;
        this.supabaseStorage = supabaseStorage;
        this.galleryDirectory = Paths.get(dataDir, "gallery").toAbsolutePath().normalize();
        Files.createDirectories(galleryDirectory);
    }

    @GetMapping
    public List<GalleryImage> list() throws IOException {
        if (supabaseStorage.enabled()) {
            try {
                return supabaseStorage.list();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("Supabase Storage request interrupted", exception);
            }
        }
        try (var files = Files.list(galleryDirectory)) {
            return files.filter(Files::isRegularFile)
                    .map(path -> new GalleryImage(path.getFileName().toString(), "/api/gallery/" + path.getFileName()))
                    .toList();
        }
    }

    @GetMapping("/{fileName:.+}")
    public ResponseEntity<Resource> file(@PathVariable String fileName) throws MalformedURLException {
        Path file = safePath(fileName);
        if (!Files.exists(file)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        Resource resource = new UrlResource(file.toUri());
        String contentType;
        try {
            contentType = Files.probeContentType(file);
        } catch (IOException exception) {
            contentType = null;
        }
        MediaType mediaType = contentType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(contentType);
        return ResponseEntity.ok().contentType(mediaType).header(HttpHeaders.CONTENT_DISPOSITION, "inline").body(resource);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public GalleryImage upload(@RequestHeader(value = "X-Gallery-Token", required = false) String token,
                               @RequestParam("file") MultipartFile file) throws IOException {
        requireAuth(token);
        // Ekstenzija se bira prema dozvoljenom tipu, nikad prema imenu koje pošalje klijent.
        String extension = file.getContentType() == null ? null : IMAGE_EXTENSIONS.get(file.getContentType().toLowerCase());
        if (file.isEmpty() || extension == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Dozvoljene su samo JPG, PNG, WebP i GIF slike");
        }
        if (supabaseStorage.enabled()) {
            try {
                return supabaseStorage.upload(file, extension);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("Supabase Storage request interrupted", exception);
            }
        }
        String fileName = UUID.randomUUID() + extension;
        Path destination = galleryDirectory.resolve(fileName);
        file.transferTo(destination);
        return new GalleryImage(fileName, "/api/gallery/" + fileName);
    }

    @DeleteMapping("/{fileName:.+}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader(value = "X-Gallery-Token", required = false) String token,
                       @PathVariable String fileName) throws IOException {
        requireAuth(token);
        if (supabaseStorage.enabled()) {
            try {
                supabaseStorage.delete(fileName);
                return;
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException("Supabase Storage request interrupted", exception);
            }
        }
        Files.deleteIfExists(safePath(fileName));
    }

    private void requireAuth(String token) {
        if (!authService.isValid(token)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Prijava je obavezna");
        }
    }

    private Path safePath(String fileName) {
        Path path = galleryDirectory.resolve(fileName).normalize();
        if (!path.startsWith(galleryDirectory)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return path;
    }
}
