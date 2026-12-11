package org.example.houserentalsystem.ui;
import javafx.beans.binding.Bindings;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.ByteArrayInputStream;
public final class PictureView {
    private PictureView() {
    }
    public static void show(ImageView view, byte[] data, double width, double height) {
        Image image = data == null ? null : new Image(new ByteArrayInputStream(data), width, height, true, true);
        view.setImage(image);
        if (!view.viewportProperty().isBound()) {
            view.setViewport(null);
        }
        visible(view, data != null);
    }
    public static void showCardCover(ImageView view, byte[] data) {
        Image image = data == null ? null : new Image(new ByteArrayInputStream(data), 0, 0, true, true);
        view.setImage(image);
        if (image != null && !image.isError()) {
            double width = image.getWidth();
            double height = image.getHeight();
            double ratio = 156.0 / 104.0;
            double cropWidth = Math.min(width, height * ratio);
            double cropHeight = Math.min(height, width / ratio);
            view.setViewport(new Rectangle2D((width - cropWidth) / 2, (height - cropHeight) / 2, cropWidth, cropHeight));
        } else if (!view.viewportProperty().isBound()) {
            view.setViewport(null);
        }
        visible(view, data != null);
    }
    public static void bindCover(ImageView view) {
        if (view.viewportProperty().isBound()) {
            return;
        }
        view.viewportProperty().bind(Bindings.createObjectBinding(() -> {
            Image image = view.getImage();
            double width = view.getFitWidth();
            double height = view.getFitHeight();
            if (image == null || image.isError() || image.getWidth() <= 0 || image.getHeight() <= 0
                    || width <= 0 || height <= 0) {
                return null;
            }
            double ratio = width / height;
            double cropWidth = Math.min(image.getWidth(), image.getHeight() * ratio);
            double cropHeight = Math.min(image.getHeight(), image.getWidth() / ratio);
            return new Rectangle2D((image.getWidth() - cropWidth) / 2,
                    (image.getHeight() - cropHeight) / 2, cropWidth, cropHeight);
        }, view.imageProperty(), view.fitWidthProperty(), view.fitHeightProperty()));
    }
    public static void visible(Node node, boolean yes) {
        node.setVisible(yes);
        node.setManaged(yes);
    }
}
