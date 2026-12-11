package org.example.houserentalsystem;
import javafx.scene.Parent;
import java.util.function.Supplier;
public final class CachedPage {
    public record LoadedPage(Parent root, Runnable refresh) {
    }
    private CachedPage() {
    }
    public static void show(AppSession session, String key, Supplier<LoadedPage> loader) {
        PageCache.Entry entry = session.pages().get(key);
        if (entry == null) {
            LoadedPage loaded = loader.get();
            entry = new PageCache.Entry(loaded.root(), loaded.refresh());
            session.pages().put(key, entry);
        }
        session.navigator().display(entry.root());
        entry.refresh().run();
    }
}
