package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.util.Pager;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.function.Predicate;

/** 租客房源大厅：筛选、分页、查看详情。 */
public class TenantHallController implements PageController, Refreshable {

    @FXML
    private TextField keywordField;
    @FXML
    private ComboBox<String> kindBox;
    @FXML
    private ComboBox<String> layoutBox;
    @FXML
    private TextField areaMinField;
    @FXML
    private TextField areaMaxField;
    @FXML
    private TextField rentMinField;
    @FXML
    private TextField rentMaxField;
    @FXML
    private DatePicker startPicker;
    @FXML
    private DatePicker endPicker;
    @FXML
    private TableView<Property> table;
    @FXML
    private TableColumn<Property, ?> unitNoCol;
    @FXML
    private TableColumn<Property, ?> locationCol;
    @FXML
    private TableColumn<Property, ?> kindCol;
    @FXML
    private TableColumn<Property, ?> layoutCol;
    @FXML
    private TableColumn<Property, ?> areaCol;
    @FXML
    private TableColumn<Property, ?> rentCol;
    @FXML
    private Label pageLabel;
    @FXML
    private Button detailButton;

    private MainController main;
    private final Pager<Property> pager = new Pager<>(10);

    @FXML
    public void initialize() {
        kindBox.getItems().setAll("不限", PropertyKind.RESIDENTIAL.getLabel(),
                PropertyKind.APARTMENT.getLabel(), PropertyKind.COMMERCIAL.getLabel());
        kindBox.getSelectionModel().selectFirst();
        layoutBox.getItems().add("不限");
        layoutBox.getSelectionModel().selectFirst();

        Ui.text(unitNoCol, Property::getUnitNo);
        Ui.text(locationCol, Property::getLocation);
        Ui.text(kindCol, property -> property.getKind().getLabel());
        Ui.text(layoutCol, Property::getLayoutName);
        Ui.text(areaCol, property -> TimeUtil.area(property.getAreaM2()));
        Ui.text(rentCol, property -> TimeUtil.moneyPerMonth(property.getAskRent()));

        table.setRowFactory(view -> {
            javafx.scene.control.TableRow<Property> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    main.openPropertyDetail(row.getItem().getUnitNo());
                }
            });
            return row;
        });
        detailButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        refresh();
    }

    @Override
    public void refresh() {
        List<Property> properties = AppContext.store().properties();
        LinkedHashSet<String> layouts = new LinkedHashSet<>();
        properties.forEach(property -> layouts.add(property.getLayoutName()));
        String selectedLayout = layoutBox.getSelectionModel().getSelectedItem();
        layoutBox.getItems().setAll("不限");
        layoutBox.getItems().addAll(layouts);
        if (selectedLayout != null && layoutBox.getItems().contains(selectedLayout)) {
            layoutBox.getSelectionModel().select(selectedLayout);
        } else {
            layoutBox.getSelectionModel().selectFirst();
        }
        applyFilters();
    }

    @FXML
    private void onSearch() {
        BigDecimal areaMin = parse(areaMinField);
        BigDecimal areaMax = parse(areaMaxField);
        BigDecimal rentMin = parse(rentMinField);
        BigDecimal rentMax = parse(rentMaxField);
        if (areaMin != null && areaMax != null && areaMin.compareTo(areaMax) > 0) {
            Ui.warn(main.window(), "面积最低值不能大于最高值");
            return;
        }
        if (rentMin != null && rentMax != null && rentMin.compareTo(rentMax) > 0) {
            Ui.warn(main.window(), "月租最低值不能大于最高值");
            return;
        }
        boolean hasStart = startPicker.getValue() != null;
        boolean hasEnd = endPicker.getValue() != null;
        if (hasStart != hasEnd) {
            Ui.warn(main.window(), "期望租期需要同时填写起租日和退租日");
            return;
        }
        if (hasStart && !startPicker.getValue().isBefore(endPicker.getValue())) {
            Ui.warn(main.window(), "起租日必须早于退租日");
            return;
        }
        pager.first();
        applyFilters();
    }

    @FXML
    private void onReset() {
        keywordField.clear();
        areaMinField.clear();
        areaMaxField.clear();
        rentMinField.clear();
        rentMaxField.clear();
        startPicker.setValue(null);
        endPicker.setValue(null);
        kindBox.getSelectionModel().selectFirst();
        layoutBox.getSelectionModel().selectFirst();
        pager.first();
        applyFilters();
    }

    @FXML
    private void onDetail() {
        Property selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一条房源");
            return;
        }
        main.openPropertyDetail(selected.getUnitNo());
    }

    @FXML
    private void onPrev() {
        pager.previous();
        showPage();
    }

    @FXML
    private void onNext() {
        pager.next();
        showPage();
    }

    private void applyFilters() {
        String keyword = keywordField.getText() == null ? "" : keywordField.getText().trim();
        String kind = kindBox.getSelectionModel().getSelectedItem();
        String layout = layoutBox.getSelectionModel().getSelectedItem();
        BigDecimal areaMin = parse(areaMinField);
        BigDecimal areaMax = parse(areaMaxField);
        BigDecimal rentMin = parse(rentMinField);
        BigDecimal rentMax = parse(rentMaxField);
        LocalDate start = startPicker.getValue();
        LocalDate end = endPicker.getValue();
        List<Application> applications = AppContext.store().applications();

        Predicate<Property> predicate = property -> {
            String text = property.getUnitNo() + property.getLocation();
            if (!keyword.isEmpty() && !text.contains(keyword)) {
                return false;
            }
            if (kind != null && !"不限".equals(kind)
                    && property.getKind() != PropertyKind.ofLabel(kind)) {
                return false;
            }
            if (layout != null && !"不限".equals(layout)
                    && !layout.equals(property.getLayoutName())) {
                return false;
            }
            if (areaMin != null && property.getAreaM2().compareTo(areaMin) < 0) {
                return false;
            }
            if (areaMax != null && property.getAreaM2().compareTo(areaMax) > 0) {
                return false;
            }
            if (rentMin != null && property.getAskRent().compareTo(rentMin) < 0) {
                return false;
            }
            if (rentMax != null && property.getAskRent().compareTo(rentMax) > 0) {
                return false;
            }
            if (start != null && end != null) {
                boolean occupied = applications.stream().anyMatch(a -> a.getProgress() == Progress.LEASED
                        && a.getUnitNo().equals(property.getUnitNo())
                        && start.isBefore(a.getEndOn()) && a.getStartOn().isBefore(end));
                if (occupied) {
                    return false;
                }
            }
            return true;
        };

        List<Property> filtered = new ArrayList<>(AppContext.store().properties().stream()
                .filter(predicate).toList());
        filtered.sort(java.util.Comparator.comparing(Property::getUnitNo));
        pager.setData(filtered);
        showPage();
    }

    private void showPage() {
        table.getItems().setAll(pager.pageItems());
        pageLabel.setText(pager.label("套"));
        table.getSelectionModel().clearSelection();
    }

    private BigDecimal parse(TextField field) {
        String text = field.getText();
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(text.trim());
            return value.compareTo(BigDecimal.ZERO) < 0 ? null : value;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}