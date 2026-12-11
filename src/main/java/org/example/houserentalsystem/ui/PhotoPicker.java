package org.example.houserentalsystem.ui;
import javafx.scene.image.Image;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
public final class PhotoPicker {
    private PhotoPicker() {
    }
    public static List<byte[]> pickImages(Stage owner, boolean multiple) throws IOException {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("选择图片");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("图片", "*.png", "*.jpg", "*.jpeg", "*.gif"));
        List<File> files;
        if (multiple) {
            files = chooser.showOpenMultipleDialog(owner);
        } else {
            File file = chooser.showOpenDialog(owner);
            files = file == null ? null : List.of(file);
        }
        if (files == null) {
            return List.of();
        }
        List<byte[]> result = new ArrayList<>();
        for (File file : files) {
            if (file.length() > 15_000_000) {
                throw new IOException("图片不得超过 15MB");
            }
            byte[] bytes = Files.readAllBytes(file.toPath());
            Image image = new Image(new ByteArrayInputStream(bytes));
            if (image.isError()) {
                throw new IOException("图片无法读取：" + file.getName());
            }
            result.add(bytes);
        }
        return result;
    }
}
