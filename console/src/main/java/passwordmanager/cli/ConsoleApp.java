package passwordmanager.cli;

import passwordmanager.PasswordEntry;
import passwordmanager.PasswordManager;
import passwordmanager.VaultStorage;

import javax.crypto.AEADBadTagException;
import java.io.EOFException;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.List;

public class ConsoleApp {
    private final ConsoleInput input = new ConsoleInput();
    private final VaultStorage storage;

    public ConsoleApp(VaultStorage storage) {
        this.storage = storage;
    }

    public void run() throws IOException, GeneralSecurityException {
        PasswordManager manager = openVault();

        while (true) {
            System.out.println();
            System.out.println("1. Добавить запись");
            System.out.println("2. Показать список");
            System.out.println("3. Найти записи");
            System.out.println("4. Показать пароль");
            System.out.println("5. Удалить запись");
            System.out.println("6. Сохранить");
            System.out.println("0. Выйти");

            String choice = input.readLine("Выберите действие: ").strip();
            switch (choice) {
                case "1" -> add(manager);
                case "2" -> showEntries(manager, manager.search(""));
                case "3" -> {
                    String query = input.readLine("Поиск по ярлыку, сервису или логину: ").strip();
                    showEntries(manager, manager.search(query));
                }
                case "4" -> showPassword(manager);
                case "5" -> remove(manager);
                case "6" -> save(manager);
                case "0" -> {
                    if (confirmExit(manager)) {
                        return;
                    }
                }
                default -> System.out.println("Выберите пункт из меню.");
            }
        }
    }

    private PasswordManager openVault() throws IOException, GeneralSecurityException {
        if (!storage.exists()) {
            System.out.println("Первый запуск. Создайте мастер-пароль.");
            while (true) {
                char[] password = input.readPassword("Новый мастер-пароль: ");
                try {
                    if (password.length == 0) {
                        System.out.println("Введите непустой мастер-пароль.");
                        continue;
                    }

                    char[] repeated = input.readPassword("Повторите мастер-пароль: ");
                    try {
                        if (Arrays.equals(password, repeated)) {
                            storage.create(password);
                            return new PasswordManager(List.of());
                        }
                        System.out.println("Пароли не совпали.");
                    } finally {
                        Arrays.fill(repeated, '\0');
                    }
                } finally {
                    Arrays.fill(password, '\0');
                }
            }
        }

        while (true) {
            char[] password = input.readPassword("Мастер-пароль: ");
            try {
                return new PasswordManager(storage.load(password));
            } catch (AEADBadTagException e) {
                System.out.println("Неверный мастер-пароль или повреждён индекс хранилища.");
            } finally {
                Arrays.fill(password, '\0');
            }
        }
    }

    private void add(PasswordManager manager) throws EOFException {
        String label = input.readLine("Ярлык: ").strip();
        String service = input.readLine("Сервис: ").strip();
        if (label.isEmpty() || service.isEmpty()) {
            System.out.println("Укажите ярлык и сервис.");
            return;
        }

        String login = input.readLine("Логин: ").strip();
        char[] password = input.readPassword("Пароль записи: ");
        try {
            manager.add(new PasswordEntry(label, service, login, new String(password)));
            System.out.println("Запись добавлена.");
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private void showEntries(PasswordManager manager, List<Integer> indices) {
        if (indices.isEmpty()) {
            System.out.println("Записей нет.");
            return;
        }

        for (int index : indices) {
            PasswordEntry entry = manager.get(index);
            System.out.printf("%d. [%s] %s (%s)%n",
                    index + 1, entry.getLabel(), entry.getService(), entry.getLogin());
        }
    }

    private void showPassword(PasswordManager manager) throws EOFException {
        int index = chooseEntry(manager);
        if (index >= 0) {
            System.out.println("Пароль: " + manager.get(index).getPassword());
        }
    }

    private void remove(PasswordManager manager) throws EOFException {
        int index = chooseEntry(manager);
        if (index >= 0) {
            manager.remove(index);
            System.out.println("Запись удалена.");
        }
    }

    private int chooseEntry(PasswordManager manager) throws EOFException {
        List<Integer> indices = manager.search("");
        showEntries(manager, indices);
        if (indices.isEmpty()) {
            return -1;
        }

        String number = input.readLine("Номер записи: ").strip();
        try {
            int index = Integer.parseInt(number) - 1;
            if (index >= 0 && index < indices.size()) {
                return index;
            }
        } catch (NumberFormatException e) {
            // Пустой ввод и любой другой неверный номер обрабатываются одинаково.
        }

        System.out.println("Запись с таким номером отсутствует.");
        return -1;
    }

    private boolean save(PasswordManager manager) throws EOFException {
        char[] password = input.readPassword("Мастер-пароль для сохранения: ");
        try {
            storage.save(manager.getEntries(), password);
            manager.markSaved();
            System.out.println("Хранилище сохранено.");
            return true;
        } catch (AEADBadTagException e) {
            System.out.println("Неверный мастер-пароль или повреждён индекс хранилища.");
        } catch (IOException | GeneralSecurityException e) {
            System.out.println("Не удалось сохранить хранилище. " + e.getMessage());
        } finally {
            Arrays.fill(password, '\0');
        }
        return false;
    }

    private boolean confirmExit(PasswordManager manager) throws EOFException {
        if (!manager.hasChanges()) {
            return true;
        }

        System.out.println("Есть несохранённые изменения.");
        System.out.println("1. Сохранить и выйти");
        System.out.println("2. Выйти без сохранения");
        System.out.println("0. Вернуться в меню");
        String choice = input.readLine("Выберите действие: ").strip();
        return switch (choice) {
            case "1" -> save(manager);
            case "2" -> true;
            default -> false;
        };
    }
}