package passwordmanager;

import org.junit.jupiter.api.Test;

import javax.crypto.AEADBadTagException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class EncryptionTest {
    @Test
    void caesarShiftsBytesAndRestoresOriginal() throws Exception {
        Encryption caesar = new CaesarEncryption();
        byte[] original = {0, 65, (byte) 255};

        byte[] encrypted = caesar.encrypt(original);

        assertArrayEquals(new byte[]{3, 68, 2}, encrypted);
        assertArrayEquals(original, caesar.decrypt(encrypted));
    }

    @Test
    void aesRestoresOriginalBytes() throws Exception {
        Encryption aes = new AesEncryption("test-master-password".toCharArray(), new byte[16]);
        byte[] original = "Пароль! 123".getBytes(StandardCharsets.UTF_8);

        byte[] encrypted = aes.encrypt(original);

        assertArrayEquals(original, aes.decrypt(encrypted));
    }

    @Test
    void aesRejectsModifiedData() throws Exception {
        Encryption aes = new AesEncryption("test-master-password".toCharArray(), new byte[16]);
        byte[] encrypted = aes.encrypt("Тестовые данные".getBytes(StandardCharsets.UTF_8));
        encrypted[encrypted.length - 1] ^= 1;

        assertThrows(AEADBadTagException.class, () -> aes.decrypt(encrypted));
    }
}
