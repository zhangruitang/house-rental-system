package org.example.houserentalsystem.ui;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import java.util.ArrayList;
import java.util.List;
public final class TextPager {
    private final Label textLabel;
    private final Label counterLabel;
    private final Button previousButton;
    private final Button nextButton;
    private final List<String> pages = new ArrayList<>();
    private int page;
    public TextPager(Label textLabel, Label counterLabel, Button previousButton, Button nextButton,
                     String fullText, int capacity, int chunk, boolean segmentBreaks) {
        this.textLabel = textLabel;
        this.counterLabel = counterLabel;
        this.previousButton = previousButton;
        this.nextButton = nextButton;
        split(fullText == null ? "" : fullText, capacity, chunk, segmentBreaks);
        paint();
    }
    public int pageCount() {
        return pages.size();
    }
    public void previous() {
        if (page > 0) {
            page--;
            paint();
        }
    }
    public void next() {
        if (page < pages.size() - 1) {
            page++;
            paint();
        }
    }
    private void split(String fullText, int capacity, int chunk, boolean segmentBreaks) {
        String[] lines = fullText.split("\n", -1);
        StringBuilder current = new StringBuilder();
        int count = 0;
        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            String line = lines[lineIndex];
            int units = Math.max(1, (line.codePointCount(0, line.length()) + chunk - 1) / chunk);
            if (count + units > capacity && !current.isEmpty()) {
                pages.add(current.toString());
                current.setLength(0);
                count = 0;
            }
            if (line.isEmpty()) {
                if (count >= capacity) {
                    pages.add(current.toString());
                    current.setLength(0);
                    count = 0;
                }
                current.append('\n');
                count++;
            } else {
                for (int position = 0; position < line.length();) {
                    if (count >= capacity) {
                        pages.add(current.toString());
                        current.setLength(0);
                        count = 0;
                    }
                    int end = line.offsetByCodePoints(position,
                            Math.min(chunk, line.codePointCount(position, line.length())));
                    current.append(line, position, end);
                    if (segmentBreaks || (end == line.length() && lineIndex < lines.length - 1)) {
                        current.append('\n');
                    }
                    count++;
                    position = end;
                }
            }
        }
        if (!current.isEmpty() || pages.isEmpty()) {
            pages.add(current.toString());
        }
    }
    private void paint() {
        textLabel.setText(pages.get(page));
        counterLabel.setText("第 " + (page + 1) + " / " + pages.size() + " 段");
        previousButton.setDisable(page == 0);
        nextButton.setDisable(page >= pages.size() - 1);
    }
}
