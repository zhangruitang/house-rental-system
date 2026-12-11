package org.example.houserentalsystem;
import javafx.scene.Parent;
import java.util.HashMap;
import java.util.Map;
public final class PageCache {
    public record Entry(Parent root, Runnable refresh) {
    }
    private final Map<String, Entry> entries = new HashMap<>();
    public Entry get(String key) {
        return entries.get(key);
    }
    public void put(String key, Entry entry) {
        entries.put(key, entry);
    }
    public void clear() {
        entries.clear();
    }
}
