package passwordmanager.cli;

import passwordmanager.VaultStorage;
//2026

import java.io.EOFException;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.GeneralSecurityException;

public class Main {
    public static void main(String[] args) {
        Path directory = Path.of("vault");

        try {
            Files.createDirectories(directory);
            try (FileChannel channel = FileChannel.open(directory.resolve("vault.lock"),
                    StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 FileLock lock = channel.tryLock()) {
                if (lock == null) {
                    System.out.println("Хранилище уже открыто в другом окне.");
                    return;
                }

                VaultStorage storage = new VaultStorage(directory);
                new ConsoleApp(storage).run();
            }
        } catch (EOFException e) {
            System.out.println("Ввод завершён. Менеджер закрыт.");
        } catch (IOException | GeneralSecurityException e) {
            System.err.println("Ошибка хранилища. " + e.getMessage());
        }
    }
}