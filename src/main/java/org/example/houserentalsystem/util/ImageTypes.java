package org.example.houserentalsystem.util;
public final class ImageTypes {
    private ImageTypes() {
    }
    public static String of(byte[] data) {
        if (data.length > 8 && (data[0] & 0xFF) == 0x89 && data[1] == 'P') {
            return "image/png";
        }
        if (data.length > 3 && data[0] == 'G' && data[1] == 'I' && data[2] == 'F') {
            return "image/gif";
        }
        return "image/jpeg";
    }
}
