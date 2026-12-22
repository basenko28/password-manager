package passwordmanager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PasswordManager {
    private final List<PasswordEntry> entries;
    private boolean changed;

    public PasswordManager(List<PasswordEntry> entries) {
        this.entries = new ArrayList<>(entries);
    }

    public void add(PasswordEntry entry) {
        entries.add(entry);
        changed = true;
    }

    public void remove(int index) {
        entries.remove(index);
        changed = true;
    }

    public PasswordEntry get(int index) {
        return entries.get(index);
    }

    public List<PasswordEntry> getEntries() {
        return List.copyOf(entries);
    }

    public List<Integer> search(String query) {
        String text = query.toLowerCase(Locale.ROOT);
        List<Integer> matches = new ArrayList<>();

        for (int i = 0; i < entries.size(); i++) {
            PasswordEntry entry = entries.get(i);
            if (contains(entry.getLabel(), text)
                    || contains(entry.getService(), text)
                    || contains(entry.getLogin(), text)) {
                matches.add(i);
            }
        }
        return matches;
    }

    public boolean hasChanges() {
        return changed;
    }

    public void markSaved() {
        changed = false;
    }

    private boolean contains(String field, String text) {
        return field.toLowerCase(Locale.ROOT).contains(text);
    }
}