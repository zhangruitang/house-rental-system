package org.example.houserentalsystem.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.example.houserentalsystem.AppContext;
import org.example.houserentalsystem.exception.BusinessException;
import org.example.houserentalsystem.model.Account;
import org.example.houserentalsystem.model.Company;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.util.Pager;
import org.example.houserentalsystem.util.TimeUtil;
import org.example.houserentalsystem.util.Ui;
import org.example.houserentalsystem.util.XlsExporter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** 管理员房源管理：筛选、增删改、查看详情、导出 xls。 */
public class AdminPropertyController implements PageController, Refreshable {

    @FXML
    private TextField keywordField;
    @FXML
    private ComboBox<String> kindBox;
    @FXML
    private ComboBox<Account> ownerBox;
    @FXML
    private ComboBox<Account> agentBox;
    @FXML
    private ComboBox<Company> companyBox;
    @FXML
    private ComboBox<String> statusBox;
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
    private TableColumn<Property, ?> ownerCol;
    @FXML
    private TableColumn<Property, ?> agentCol;
    @FXML
    private TableColumn<Property, ?> companyCol;
    @FXML
    private TableColumn<Property, ?> statusCol;
    @FXML
    private Label pageLabel;
    @FXML
    private Button editButton;
    @FXML
    private Button deleteButton;
    @FXML
    private Button detailButton;

    private MainController main;
    private final Pager<Property> pager = new Pager<>(10);
    private List<Property> filtered = List.of();

    @FXML
    public void initialize() {
        kindBox.getItems().setAll("不限", "住宅", "公寓", "商业用地");
        kindBox.getSelectionModel().selectFirst();
        statusBox.getItems().setAll("全部", "空置", "在租");
        statusBox.getSelectionModel().selectFirst();
        ownerBox.setConverter(accountConverter("全部房东"));
        agentBox.setConverter(accountConverter("全部中介"));
        companyBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(Company company) {
                return company == null ? "全部公司" : company.getCompanyName();
            }

            @Override
            public Company fromString(String string) {
                return null;
            }
        });

        Ui.text(unitNoCol, Property::getUnitNo);
        Ui.text(locationCol, Property::getLocation);
        Ui.text(kindCol, property -> property.getKind().getLabel());
        Ui.text(layoutCol, Property::getLayoutName);
        Ui.text(areaCol, property -> TimeUtil.area(property.getAreaM2()));
        Ui.text(rentCol, property -> TimeUtil.moneyPerMonth(property.getAskRent()));
        Ui.text(ownerCol, property -> name(AppContext.store().accountById(property.getOwnerId())));
        Ui.text(agentCol, property -> name(AppContext.store().accountById(property.getAgentId())));
        Ui.text(companyCol, property -> {
            Account agent = AppContext.store().accountById(property.getAgentId());
            Company company = agent == null ? null : AppContext.store().company(agent.getCompanyNo());
            return company == null ? "—" : company.getCompanyName();
        });
        Ui.text(statusCol, property -> occupied(property) ? "在租" : "空置");

        table.setRowFactory(view -> {
            javafx.scene.control.TableRow<Property> row = new javafx.scene.control.TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    main.openPropertyDetail(row.getItem().getUnitNo());
                }
            });
            return row;
        });
        editButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        deleteButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
        detailButton.disableProperty().bind(table.getSelectionModel().selectedItemProperty().isNull());
    }

    @Override
    public void init(MainController main) {
        this.main = main;
        refresh();
    }

    @Override
    public void refresh() {
        loadCombos();
        applyFilters();
    }

    private void loadCombos() {
        Integer ownerId = ownerBox.getSelectionModel().getSelectedItem() == null ? null
                : ownerBox.getSelectionModel().getSelectedItem().getAccountId();
        Integer agentId = agentBox.getSelectionModel().getSelectedItem() == null ? null
                : agentBox.getSelectionModel().getSelectedItem().getAccountId();
        String companyNo = companyBox.getSelectionModel().getSelectedItem() == null ? null
                : companyBox.getSelectionModel().getSelectedItem().getCompanyNo();

        ownerBox.getItems().setAll(AppContext.store().accounts(Role.LANDLORD));
        agentBox.getItems().setAll(AppContext.store().accounts(Role.AGENT));
        companyBox.getItems().setAll(AppContext.store().companies());
        selectById(ownerBox, ownerId);
        selectById(agentBox, agentId);
        if (companyNo != null) {
            companyBox.getItems().stream().filter(c -> c.getCompanyNo().equals(companyNo))
                    .findFirst().ifPresent(c -> companyBox.getSelectionModel().select(c));
        }
    }

    private void selectById(ComboBox<Account> box, Integer id) {
        if (id == null) {
            box.getSelectionModel().clearSelection();
            return;
        }
        box.getItems().stream().filter(a -> a.getAccountId() == id).findFirst()
                .ifPresentOrElse(a -> box.getSelectionModel().select(a),
                        () -> box.getSelectionModel().clearSelection());
    }

    @FXML
    private void onSearch() {
        pager.first();
        applyFilters();
    }

    @FXML
    private void onReset() {
        keywordField.clear();
        kindBox.getSelectionModel().selectFirst();
        statusBox.getSelectionModel().selectFirst();
        ownerBox.getSelectionModel().clearSelection();
        agentBox.getSelectionModel().clearSelection();
        companyBox.getSelectionModel().clearSelection();
        pager.first();
        applyFilters();
    }

    @FXML
    private void onAdd() {
        main.openPropertyEditor(null);
    }

    @FXML
    private void onEdit() {
        Property selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一套房产");
            return;
        }
        main.openPropertyEditor(selected.getUnitNo());
    }

    @FXML
    private void onDelete() {
        Property selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一套房产");
            return;
        }
        if (!Ui.confirm(main.window(), "确认删除房产 " + selected.getUnitNo() + "？")) {
            return;
        }
        try {
            AppContext.store().deleteProperty(selected.getUnitNo());
            main.status("房产 " + selected.getUnitNo() + " 已删除");
            refresh();
        } catch (BusinessException ex) {
            Ui.error(main.window(), ex.getMessage());
        }
    }

    @FXML
    private void onDetail() {
        Property selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Ui.warn(main.window(), "请先选择一套房产");
            return;
        }
        main.openPropertyDetail(selected.getUnitNo());
    }

    @FXML
    private void onExport() {
        try {
            List<String> headers = List.of("房产编号", "位置", "性质", "户型", "面积(㎡)",
                    "挂牌月租(元)", "房东", "受托中介", "租赁公司", "出租情况");
            List<List<Object>> rows = new ArrayList<>();
            for (Property property : filtered) {
                Account owner = AppContext.store().accountById(property.getOwnerId());
                Account agent = AppContext.store().accountById(property.getAgentId());
                Company company = agent == null ? null : AppContext.store().company(agent.getCompanyNo());
                rows.add(List.of(property.getUnitNo(), property.getLocation(),
                        property.getKind().getLabel(), property.getLayoutName(),
                        property.getAreaM2(), property.getAskRent(),
                        owner == null ? "" : owner.displayName(),
                        agent == null ? "" : agent.displayName(),
                        company == null ? "" : company.getCompanyName(),
                        occupied(property) ? "在租" : "空置"));
            }
            XlsExporter.export(main.window(), "房屋租赁信息.xls", "房源", headers, rows);
            main.status("已导出 " + rows.size() + " 条房源");
        } catch (IOException ex) {
            Ui.error(main.window(), "导出失败：" + ex.getMessage());
        }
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
        String status = statusBox.getSelectionModel().getSelectedItem();
        Account owner = ownerBox.getSelectionModel().getSelectedItem();
        Account agent = agentBox.getSelectionModel().getSelectedItem();
        Company company = companyBox.getSelectionModel().getSelectedItem();

        filtered = AppContext.store().properties().stream()
                .filter(property -> keyword.isEmpty()
                        || (property.getUnitNo() + property.getLocation()).contains(keyword))
                .filter(property -> kind == null || "不限".equals(kind)
                        || property.getKind() == PropertyKind.ofLabel(kind))
                .filter(property -> owner == null || property.getOwnerId() == owner.getAccountId())
                .filter(property -> agent == null || property.getAgentId() == agent.getAccountId())
                .filter(property -> {
                    if (company == null) {
                        return true;
                    }
                    Account holder = AppContext.store().accountById(property.getAgentId());
                    return holder != null && company.getCompanyNo().equals(holder.getCompanyNo());
                })
                .filter(property -> {
                    if (status == null || "全部".equals(status)) {
                        return true;
                    }
                    boolean occupied = occupied(property);
                    return "在租".equals(status) == occupied;
                })
                .sorted(Comparator.comparing(Property::getUnitNo))
                .toList();
        pager.setData(filtered);
        showPage();
    }

    private void showPage() {
        table.getItems().setAll(pager.pageItems());
        pageLabel.setText(pager.label("套"));
        table.getSelectionModel().clearSelection();
    }

    private boolean occupied(Property property) {
        return AppContext.store().applications().stream()
                .anyMatch(a -> a.getUnitNo().equals(property.getUnitNo())
                        && a.isActiveLease(TimeUtil.today()));
    }

    private String name(Account account) {
        return account == null ? "—" : account.displayName();
    }

    private StringConverter<Account> accountConverter(String emptyText) {
        return new StringConverter<>() {
            @Override
            public String toString(Account account) {
                return account == null ? emptyText : account.displayName();
            }

            @Override
            public Account fromString(String string) {
                return null;
            }
        };
    }
}