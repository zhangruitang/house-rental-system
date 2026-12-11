package org.example.houserentalsystem.ui;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import java.io.ByteArrayInputStream;
import java.util.List;
public final class PhotoGallery {
    private final ImageView mainPhoto;
    private final Label statusLabel;
    private final Label emptyLabel;
    private final Button previousButton;
    private final Button nextButton;
    private final ToggleButton[] thumbnailButtons;
    private final ImageView[] thumbnailImages;
    private final GridPane thumbnailGrid;
    private final boolean vertical;
    private List<byte[]> photos = List.of();
    private List<Image> previews = List.of();
    private int index;
    private int[] thumbnailIndexes = new int[0];
    public PhotoGallery(ImageView mainPhoto, Label statusLabel, Label emptyLabel,
                        Button previousButton, Button nextButton,
                        ToggleButton[] thumbnailButtons, ImageView[] thumbnailImages,
                        GridPane thumbnailGrid, boolean vertical) {
        this.mainPhoto = mainPhoto;
        this.statusLabel = statusLabel;
        this.emptyLabel = emptyLabel;
        this.previousButton = previousButton;
        this.nextButton = nextButton;
        this.thumbnailButtons = thumbnailButtons;
        this.thumbnailImages = thumbnailImages;
        this.thumbnailGrid = thumbnailGrid;
        this.vertical = vertical;
        if (vertical) {
            PictureView.bindCover(mainPhoto);
            for (ImageView thumbnail : thumbnailImages) {
                PictureView.bindCover(thumbnail);
            }
        }
    }
    public void setPhotos(List<byte[]> loadedPhotos) {
        photos = loadedPhotos == null ? List.of() : loadedPhotos;
        index = 0;
        previews = photos.stream()
                .map(bytes -> new Image(new ByteArrayInputStream(bytes),
                        vertical ? 320 : 100, vertical ? 240 : 70, true, true))
                .toList();
        thumbnailIndexes = new int[thumbnailButtons.length];
        paint();
    }
    public void previous() {
        if (index > 0) {
            index--;
            paint();
        }
    }
    public void next() {
        if (index < photos.size() - 1) {
            index++;
            paint();
        }
    }
    public void selectThumbnail(int slot) {
        if (slot < 0 || slot >= thumbnailIndexes.length) {
            return;
        }
        if (thumbnailButtons[slot].isVisible()) {
            index = thumbnailIndexes[slot];
            paint();
        }
    }
    private void paint() {
        PictureView.show(mainPhoto, photos.isEmpty() ? null : photos.get(index), 960, 640);
        statusLabel.setText((photos.isEmpty() ? 0 : index + 1) + " / " + photos.size());
        statusLabel.setAccessibleText("照片 " + (photos.isEmpty() ? 0 : index + 1) + "，共 " + photos.size() + " 张");
        if (emptyLabel != null) {
            PictureView.visible(emptyLabel, photos.isEmpty());
        }
        previousButton.setDisable(index == 0);
        nextButton.setDisable(index >= photos.size() - 1);
        int slots = thumbnailButtons.length;
        if (slots == 0) {
            return;
        }
        int first = (index / slots) * slots;
        int shown = vertical
                ? Math.min(slots, Math.max(photos.size() == 1 ? 1 : 0, photos.size() - 1))
                : Math.min(slots, photos.size() - first);
        if (vertical) {
            PictureView.visible(thumbnailGrid, shown > 0);
            thumbnailGrid.setVgap(shown > 1 ? 6 : 0);
            for (int i = 0; i < thumbnailGrid.getRowConstraints().size(); i++) {
                thumbnailGrid.getRowConstraints().get(i)
                        .setPercentHeight(shown == 0 ? 100.0 / slots : i < shown ? 100.0 / shown : 0);
            }
        }
        for (int i = 0; i < slots; i++) {
            int at = vertical && photos.size() > 1 ? (index + i + 1) % photos.size() : first + i;
            thumbnailIndexes[i] = at;
            ToggleButton button = thumbnailButtons[i];
            boolean present = i < shown;
            PictureView.visible(button, present);
            if (present) {
                thumbnailImages[i].setImage(previews.get(at));
                button.setSelected(at == index);
                button.setAccessibleText("查看第 " + (at + 1) + " 张照片" + (at == index ? "，当前照片" : ""));
            }
        }
    }
}
