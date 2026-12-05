package passwordmanager;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

public class VaultStorage {
    private static final int SALT_LENGTH = 16;
    private static final String VERSION = "PASSWORD-MANAGER-1";

    private final Path directory;
    private final Path index;
    private final Encryption caesar = new CaesarEncryption();

    public VaultStorage(Path directory) {
        this.directory = directory;
        this.index = directory.resolve("index.enc");
    }

    public boolean exists() {
        return Files.exists(index);
    }

    public void create(char[] password) throws IOException, GeneralSecurityException {
        byte[] salt = new byte[SALT_LENGTH];
        new SecureRandom().nextBytes(salt);
        Encryption aes = new AesEncryption(password, salt);
        writeIndex(salt, aes, List.of());
    }

    public List<PasswordEntry> load(char[] password) throws IOException, GeneralSecurityException {
        byte[] indexData = Files.readAllBytes(index);
        Encryption aes = new AesEncryption(password, readSalt(indexData));
        List<String> files = readIndex(indexData, aes);

        List<PasswordEntry> entries = new ArrayList<>();
        for (String file : files) {
            byte[] data = Files.readAllBytes(directory.resolve(file));
            try {
                readGroup(decrypt(data, aes), entries);
            } catch (GeneralSecurityException e) {
                throw new IOException("Файл с записями повреждён: " + file, e);
            }
        }
        return entries;
    }

    public void save(List<PasswordEntry> entries, char[] password)
            throws IOException, GeneralSecurityException {
        byte[] indexData = Files.readAllBytes(index);
        byte[] salt = readSalt(indexData);
        Encryption aes = new AesEncryption(password, salt);
        List<String> oldFiles = readIndex(indexData, aes);

        Map<String, List<PasswordEntry>> byLabel = new LinkedHashMap<>();
        for (PasswordEntry entry : entries) {
            byLabel.computeIfAbsent(entry.getLabel(), label -> new ArrayList<>()).add(entry);
        }

        List<String> newFiles = new ArrayList<>();
        try {
            for (Map.Entry<String, List<PasswordEntry>> group : byLabel.entrySet()) {
                Path file = Files.createTempFile(directory, "group-", ".enc");
                newFiles.add(file.getFileName().toString());
                byte[] data = writeGroup(group.getKey(), group.getValue());
                Files.write(file, encrypt(data, aes));
            }

            // Новые файлы становятся частью хранилища после замены индекса.
            writeIndex(salt, aes, newFiles);
        } catch (IOException | GeneralSecurityException e) {
            for (String file : newFiles) {
                deleteFile(directory.resolve(file));
            }
            throw e;
        }

        for (String file : oldFiles) {
            deleteFile(directory.resolve(file));
        }
    }

    private byte[] readSalt(byte[] data) throws IOException {
        if (data.length <= SALT_LENGTH) {
            throw new IOException("Индекс хранилища повреждён.");
        }
        return Arrays.copyOf(data, SALT_LENGTH);
    }

    private List<String> readIndex(byte[] data, Encryption aes)
            throws IOException, GeneralSecurityException {
        byte[] encrypted = Arrays.copyOfRange(data, SALT_LENGTH, data.length);
        String[] lines = new String(decrypt(encrypted, aes), StandardCharsets.UTF_8).split("\n");

        if (!VERSION.equals(lines[0])) {
            throw new IOException("Неизвестный формат хранилища.");
        }

        List<String> files = new ArrayList<>();
        for (int i = 1; i < lines.length; i++) {
            if (!lines[i].matches("group-[0-9]+\\.enc")) {
                throw new IOException("Некорректное имя файла в индексе.");
            }
            files.add(lines[i]);
        }
        return files;
    }

    private void writeIndex(byte[] salt, Encryption aes, List<String> files)
            throws IOException, GeneralSecurityException {
        String indexText = VERSION + "\n" + String.join("\n", files);
        byte[] encrypted = encrypt(indexText.getBytes(StandardCharsets.UTF_8), aes);
        byte[] data = ByteBuffer.allocate(salt.length + encrypted.length)
                .put(salt)
                .put(encrypted)
                .array();

        Path temporaryIndex = Files.createTempFile(directory, "index-", ".tmp");
        try {
            Files.write(temporaryIndex, data);
            Files.move(temporaryIndex, index,
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            deleteFile(temporaryIndex);
        }
    }

    private byte[] writeGroup(String label, List<PasswordEntry> entries) throws IOException {
        Properties properties = new Properties();
        properties.setProperty("label", label);
        for (int i = 0; i < entries.size(); i++) {
            PasswordEntry entry = entries.get(i);
            properties.setProperty("service." + i, entry.getService());
            properties.setProperty("login." + i, entry.getLogin());
            properties.setProperty("password." + i, entry.getPassword());
        }

        StringWriter writer = new StringWriter();
        properties.store(writer, null);
        return writer.toString().getBytes(StandardCharsets.UTF_8);
    }

    private void readGroup(byte[] data, List<PasswordEntry> entries) throws IOException {
        Properties properties = new Properties();
        properties.load(new StringReader(new String(data, StandardCharsets.UTF_8)));
        String label = properties.getProperty("label");
        if (label == null) {
            throw new IOException("В файле записей отсутствует ярлык.");
        }

        for (int i = 0; properties.containsKey("service." + i); i++) {
            entries.add(new PasswordEntry(label, properties.getProperty("service." + i),
                    properties.getProperty("login." + i), properties.getProperty("password." + i)));
        }
    }

    private byte[] encrypt(byte[] data, Encryption aes) throws GeneralSecurityException {
        return aes.encrypt(caesar.encrypt(data));
    }

    private byte[] decrypt(byte[] data, Encryption aes) throws GeneralSecurityException {
        return caesar.decrypt(aes.decrypt(data));
    }

    private void deleteFile(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            System.err.println("Не удалось удалить старый файл: " + file.getFileName());
        }
    }
}