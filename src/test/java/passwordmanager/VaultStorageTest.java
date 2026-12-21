package passwordmanager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.crypto.AEADBadTagException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VaultStorageTest {
    private static final String MASTER_PASSWORD = "test-master-password";

    @TempDir
    Path directory;

    private VaultStorage storage;

    @BeforeEach
    void createVault() throws Exception {
        storage = new VaultStorage(directory);
        storage.create(MASTER_PASSWORD.toCharArray());
    }

    @Test
    void createsEmptyVault() throws Exception {
        assertTrue(storage.exists());
        assertTrue(Files.isRegularFile(directory.resolve("index.enc")));
        assertTrue(storage.load(MASTER_PASSWORD.toCharArray()).isEmpty());
        assertEquals(0, countGroupFiles());
    }

    @Test
    void savesOneFilePerLabelAndRestoresEntries() throws Exception {
        PasswordEntry moodle = new PasswordEntry("Учёба", "Moodle", "студент", "тест=123!");
        PasswordEntry mail = new PasswordEntry("Учёба", "Почта", "student@mail.test", "demo456");
        PasswordEntry steam = new PasswordEntry("Личное", "Steam", "player", "demo789");

        storage.save(List.of(moodle, steam, mail), MASTER_PASSWORD.toCharArray());

        assertEquals(2, countGroupFiles());
        List<PasswordEntry> restored = new VaultStorage(directory).load(MASTER_PASSWORD.toCharArray());
        assertEquals(List.of("Moodle", "Почта", "Steam"),
                restored.stream().map(PasswordEntry::getService).toList());
        assertEquals(List.of("Учёба", "Учёба", "Личное"),
                restored.stream().map(PasswordEntry::getLabel).toList());
        assertEquals("студент", restored.get(0).getLogin());
        assertEquals("тест=123!", restored.get(0).getPassword());
    }

    @Test
    void rejectsWrongMasterPasswordOnLoadAndSave() throws Exception {
        PasswordEntry entry = new PasswordEntry("Учёба", "Moodle", "student", "demo123");
        storage.save(List.of(entry), MASTER_PASSWORD.toCharArray());
        char[] wrongPassword = "wrong-master-password".toCharArray();

        assertThrows(AEADBadTagException.class, () -> storage.load(wrongPassword));
        assertThrows(AEADBadTagException.class, () -> storage.save(List.of(), wrongPassword));

        List<PasswordEntry> restored = storage.load(MASTER_PASSWORD.toCharArray());
        assertEquals(1, restored.size());
        assertEquals("Moodle", restored.get(0).getService());
        assertEquals(1, countGroupFiles());
    }

    @Test
    void removesGroupFileAfterDeletingItsLastEntry() throws Exception {
        PasswordEntry moodle = new PasswordEntry("Учёба", "Moodle", "student", "demo123");
        PasswordEntry steam = new PasswordEntry("Личное", "Steam", "player", "demo456");
        storage.save(List.of(moodle, steam), MASTER_PASSWORD.toCharArray());

        PasswordManager manager = new PasswordManager(storage.load(MASTER_PASSWORD.toCharArray()));
        manager.remove(1);
        storage.save(manager.getEntries(), MASTER_PASSWORD.toCharArray());

        assertEquals(1, countGroupFiles());
        List<PasswordEntry> restored = storage.load(MASTER_PASSWORD.toCharArray());
        assertEquals(1, restored.size());
        assertEquals("Moodle", restored.get(0).getService());
    }

    private long countGroupFiles() throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(file -> file.getFileName().toString().matches("group-[0-9]+\\.enc"))
                    .count();
        }
    }
}
