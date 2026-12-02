package pl.piomin.services.files.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FilesControllerTests {

    @TempDir
    Path tmp;

    Path root;
    FilesController controller;

    @BeforeEach
    void setUp() throws IOException {
        root = Files.createDirectory(tmp.resolve("data"));
        controller = new FilesController();
        controller.root = root.toString();
    }

    @Test
    void createFileInRoot() throws IOException {
        String created = controller.createFile("test.txt");
        assertEquals(root.resolve("test.txt").toString(), created);
        assertTrue(Files.exists(root.resolve("test.txt")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"../evil.txt", "../../evil.txt", "sub/../../evil.txt", "/etc/evil.txt", "..", "."})
    void createFileOutsideRootRejected(String name) {
        var ex = assertThrows(ResponseStatusException.class, () -> controller.createFile(name));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertFalse(Files.exists(tmp.resolve("evil.txt")));
        assertFalse(Files.exists(Path.of("/etc/evil.txt")));
    }

    @Test
    void addLineOutsideRootRejected() throws IOException {
        Files.createFile(tmp.resolve("outside.txt"));
        var ex = assertThrows(ResponseStatusException.class,
                () -> controller.addLine("../outside.txt", "hacked"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        assertEquals("", Files.readString(tmp.resolve("outside.txt")));
    }

    @Test
    void addLineAppends() throws IOException {
        controller.createFile("test.txt");
        controller.addLine("test.txt", "a");
        controller.addLine("test.txt", "b");
        assertEquals("ab", Files.readString(root.resolve("test.txt")));
    }

    @Test
    void addLineToMissingFileFails() {
        assertThrows(UncheckedIOException.class, () -> controller.addLine("missing.txt", "a"));
    }

    @Test
    void listFiles() throws IOException {
        controller.createFile("a.txt");
        controller.createFile("b.txt");
        List<String> files = controller.files();
        assertEquals(2, files.size());
        assertTrue(files.contains(root.resolve("a.txt").toString()));
    }
}
