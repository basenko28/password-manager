package passwordmanager;

import java.security.GeneralSecurityException;

public interface Encryption {
    byte[] encrypt(byte[] data) throws GeneralSecurityException;

    byte[] decrypt(byte[] data) throws GeneralSecurityException;
}