package org.example.houserentalsystem.ui;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuButton;
import javafx.scene.control.TableView;
import java.util.Collection;
import java.util.Objects;
public final class UiStyle {
    private UiStyle() {
    }
    public static void apply(Collection<Object> namespaceValues) {
        for (Object control : namespaceValues) {
            if (control instanceof TableView<?> table) {
                table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);
                table.skinProperty().addListener((o, before, after) -> alignHeaders(table));
                table.needsLayoutProperty().addListener((o, before, needed) -> {
                    if (!needed) {
                        alignHeaders(table);
                    }
                });
                if (table.getSkin() != null) {
                    alignHeaders(table);
                }
            } else if (control instanceof MenuBar bar && bar.getProperties().containsKey("buttonStyle")) {
                bar.skinProperty().addListener((o, before, after) -> styleMenu(bar));
                if (bar.getSkin() != null) {
                    styleMenu(bar);
                }
            }
        }
    }
    private static void alignHeaders(TableView<?> table) {
        table.lookupAll(".column-header .label").forEach(node -> {
            if (node instanceof Label label) {
                label.setAlignment(Pos.CENTER_LEFT);
            }
        });
    }
    private static void styleMenu(MenuBar bar) {
        Node container = bar.lookup(".container");
        if (container != null) {
            container.setStyle(menuStyle(bar, "containerStyle"));
        }
        bar.lookupAll(".menu-button").forEach(node -> {
            if (!(node instanceof MenuButton button)) {
                return;
            }
            Menu menu = bar.getMenus().stream()
                    .filter(item -> Objects.equals(item.getText(), button.getText()))
                    .findFirst().orElse(null);
            if (menu == null) {
                return;
            }
            Runnable paint = () -> menu.setStyle(menuStyle(bar, "buttonStyle")
                    + (button.isHover() || button.isShowing() ? menuStyle(bar, "activeStyle") : "")
                    + (button.isFocused() ? menuStyle(bar, "focusStyle") : ""));
            button.hoverProperty().addListener((o, before, after) -> paint.run());
            button.showingProperty().addListener((o, before, after) -> paint.run());
            button.focusedProperty().addListener((o, before, after) -> paint.run());
            Node label = button.lookup(".label");
            if (label != null) {
                label.setStyle(menuStyle(bar, "labelStyle"));
            }
            button.lookupAll(".arrow-button, .arrow").forEach(arrow -> arrow.setStyle(menuStyle(bar, "arrowStyle")));
            paint.run();
        });
    }
    private static String menuStyle(MenuBar bar, String name) {
        return Objects.toString(bar.getProperties().get(name), "");
    }
}
