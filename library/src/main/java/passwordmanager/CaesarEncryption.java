package passwordmanager;

public class CaesarEncryption implements Encryption {
    private static final int SHIFT = 3;

    @Override
    public byte[] encrypt(byte[] data) {
        return shift(data, SHIFT);
    }

    @Override
    public byte[] decrypt(byte[] data) {
        return shift(data, -SHIFT);
    }

    private byte[] shift(byte[] data, int amount) {
        byte[] result = new byte[data.length];
        for (int i = 0; i < data.length; i++) {
            result[i] = (byte) (data[i] + amount);
        }
        return result;
    }
}