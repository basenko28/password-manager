package passwordmanager;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordManagerTest {
    @Test
    void addsEntryAndTracksUnsavedChanges() {
        PasswordManager manager = new PasswordManager(List.of());
        PasswordEntry entry = new PasswordEntry("Учёба", "Moodle", "student", "demo123");

        assertFalse(manager.hasChanges());
        manager.add(entry);

        assertEquals(List.of(entry), manager.getEntries());
        assertEquals(entry, manager.get(0));
        assertTrue(manager.hasChanges());

        manager.markSaved();
        assertFalse(manager.hasChanges());
    }

    @Test
    void searchesByLabelServiceAndLoginIgnoringCase() {
        PasswordManager manager = new PasswordManager(List.of(
                new PasswordEntry("Учёба", "Moodle", "student", "demo123"),
                new PasswordEntry("Личное", "Steam", "player", "demo456"),
                new PasswordEntry("Учёба", "Почта", "mail@example.com", "demo789")
        ));

        assertEquals(List.of(0, 2), manager.search("УЧЁ"));
        assertEquals(List.of(1), manager.search("STE"));
        assertEquals(List.of(2), manager.search("EXAMPLE"));
        assertTrue(manager.search("Неизвестный сервис").isEmpty());
    }

    @Test
    void removesEntryByIndex() {
        PasswordEntry first = new PasswordEntry("Учёба", "Moodle", "student", "demo123");
        PasswordEntry second = new PasswordEntry("Личное", "Steam", "player", "demo456");
        PasswordManager manager = new PasswordManager(List.of(first, second));

        manager.remove(0);

        assertEquals(List.of(second), manager.getEntries());
        assertEquals(second, manager.get(0));
        assertTrue(manager.search("Moodle").isEmpty());
        assertTrue(manager.hasChanges());
    }
}
