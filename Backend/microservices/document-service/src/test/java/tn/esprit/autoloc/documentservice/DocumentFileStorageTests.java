package tn.esprit.autoloc.documentservice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.autoloc.documentservice.service.DocumentFileStorage;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentFileStorageTests {

    @TempDir
    Path temporaryDirectory;

    @Test
    void storesAllowedFileAndCalculatesSha256() throws Exception {
        DocumentFileStorage storage = new DocumentFileStorage(temporaryDirectory.toString(), 10, "pdf,txt");
        MockMultipartFile file = new MockMultipartFile("file", "document.pdf", "application/pdf", "abc".getBytes());

        DocumentFileStorage.StoredFile stored = storage.store(file);

        assertEquals(3, stored.size());
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", stored.sha256());
        assertTrue(Files.isRegularFile(temporaryDirectory.resolve(stored.storageKey())));
    }

    @Test
    void rejectsUnsupportedExtensionAndOversizedFile() {
        DocumentFileStorage storage = new DocumentFileStorage(temporaryDirectory.toString(), 3, "pdf");
        MockMultipartFile unsupported = new MockMultipartFile("file", "script.exe", "application/octet-stream",
                new byte[]{1});
        MockMultipartFile oversized = new MockMultipartFile("file", "large.pdf", "application/pdf",
                new byte[]{1, 2, 3, 4});

        assertThrows(ResponseStatusException.class, () -> storage.store(unsupported));
        assertThrows(ResponseStatusException.class, () -> storage.store(oversized));
    }
}