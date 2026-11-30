package org.example.houserentalsystem;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/** 原型的本地演示数据与房源图片。 */
public final class PrototypeFiles implements AutoCloseable {
    private final Path records;
    private final Path photos;
    private final FileChannel session;

    PrototypeFiles(Path directory) throws IOException {
        records = directory.resolve("rental-demo.json");
        photos = directory.resolve("photos");
        Files.createDirectories(photos);
        session = FileChannel.open(directory.resolve("session.lock"), StandardOpenOption.CREATE,
                StandardOpenOption.WRITE);
        try {
            if (session.tryLock() == null) {
                throw new IOException("演示数据正在由另一个房屋租赁系统窗口使用");
            }
        } catch (OverlappingFileLockException error) {
            session.close();
            throw new IOException("演示数据正在由另一个房屋租赁系统窗口使用", error);
        } catch (IOException error) {
            session.close();
            throw error;
        }
    }

    public String readRecords() throws IOException {
        return Files.exists(records) ? Files.readString(records) : null;
    }

    public void saveRecords(String json) throws IOException {
        replaceFile(records, json.getBytes(StandardCharsets.UTF_8));
    }

    public String readPhotos(String unitNo) throws IOException {
        Path file = photoFile(unitNo);
        return Files.exists(file) ? Files.readString(file) : "[]";
    }

    public void savePhotos(String unitNo, String photos) throws IOException {
        Path file = photoFile(unitNo);
        if ("[]".equals(photos)) {
            Files.deleteIfExists(file);
        } else {
            replaceFile(file, photos.getBytes(StandardCharsets.UTF_8));
        }
    }

    private Path photoFile(String unitNo) {
        if (!unitNo.matches("[0-9]{9}")) {
            throw new IllegalArgumentException("无效的房产编号");
        }
        return photos.resolve(unitNo + ".json");
    }

    void installAsset(Path destination, byte[] bytes) throws IOException {
        if (!Files.exists(destination) || !Arrays.equals(bytes, Files.readAllBytes(destination))) {
            replaceFile(destination, bytes);
        }
    }

    private void replaceFile(Path destination, byte[] bytes) throws IOException {
        Path temporary = Files.createTempFile(destination.getParent(), "rental-", ".tmp");
        try {
            Files.write(temporary, bytes);
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    @Override
    public void close() throws IOException {
        session.close();
    }
}
