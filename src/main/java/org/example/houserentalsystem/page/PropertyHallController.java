package org.example.houserentalsystem.page;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import org.example.houserentalsystem.AppSession;
import org.example.houserentalsystem.Exporter;
import org.example.houserentalsystem.PageLoader;
import org.example.houserentalsystem.WorkspaceShell;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.model.Property;
import org.example.houserentalsystem.model.PropertyKind;
import org.example.houserentalsystem.model.Progress;
import org.example.houserentalsystem.model.Role;
import org.example.houserentalsystem.repo.RowMappers;
import org.example.houserentalsystem.repo.SqlErrors;
import org.example.houserentalsystem.ui.DetailGrid;
import org.example.houserentalsystem.ui.Dialogs;
import org.example.houserentalsystem.ui.Option;
import org.example.houserentalsystem.ui.PictureView;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
public final class PropertyHallController implements PageLoader.SessionAware {
    private AppSession session;
    private WorkspaceShell shell;
    private int page = 1;
    private List<Property> visibleProperties = List.of();
    @FXML
    private GridPane pageRoot;
    @FXML
    private TextField keywordField;
    @FXML
    private ComboBox<Option<PropertyKind>> kindFilter;
    @FXML
    private ComboBox<Option<String>> layoutFilter;
    @FXML
    private TextField areaMinField;
    @FXML
    private TextField areaMaxField;
    @FXML
    private TextField rentMinField;
    @FXML
    private TextField rentMaxField;
    @FXML
    private DatePicker startDatePicker;
    @FXML
    private DatePicker endDatePicker;
    @FXML
    private GridPane cards;
    @FXML
    private Label empty;
    @FXML
    private Label messageLabel;
    @FXML
    private Label pageInfoLabel;
    @FXML
    private TextField pageNumberField;
    @FXML
    private Button previousPageButton;
    @FXML
    private Button nextPageButton;
    @FXML
    private TitledPane card0Title;
    @FXML
    private ImageView card0Photo;
    @FXML
    private GridPane card0Summary;
    @FXML
    private Button card0OpenButton;
    @FXML
    private Button card0ApplyButton;
    @FXML
    private TitledPane card1Title;
    @FXML
    private ImageView card1Photo;
    @FXML
    private GridPane card1Summary;
    @FXML
    private Button card1OpenButton;
    @FXML
    private Button card1ApplyButton;
    @FXML
    private TitledPane card2Title;
    @FXML
    private ImageView card2Photo;
    @FXML
    private GridPane card2Summary;
    @FXML
    private Button card2OpenButton;
    @FXML
    private Button card2ApplyButton;
    @FXML
    private TitledPane card3Title;
    @FXML
    private ImageView card3Photo;
    @FXML
    private GridPane card3Summary;
    @FXML
    private Button card3OpenButton;
    @FXML
    private Button card3ApplyButton;
    @Override
    public void attachSession(AppSession appSession) {
        session = appSession;
    }
    public static void open(AppSession session) {
        session.navigator().openRoot("房源大厅", () ->
                org.example.houserentalsystem.CachedPage.show(session, "房源大厅", () -> {
                    PageLoader.Loaded<PropertyHallController> loaded =
                            PageLoader.load("tenant-property-hall.fxml", session);
                    PropertyHallController page = loaded.controller();
                    return new org.example.houserentalsystem.CachedPage.LoadedPage(loaded.root(), page::refresh);
                }));
    }
    @FXML
    private void initialize() {
        Option.fill(kindFilter, List.of(PropertyKind.values()));
        Option.fill(layoutFilter, allProperties().stream().map(Property::getLayoutName).distinct().toList());
        shell = new WorkspaceShell(session, pageRoot, "房源大厅", this::handleExport);
        shell.install();
        refresh();
    }
    @FXML
    private void handleSearch() {
        page = 1;
        refresh();
    }
    @FXML
    private void handleReset() {
        keywordField.clear();
        areaMinField.clear();
        areaMaxField.clear();
        rentMinField.clear();
        rentMaxField.clear();
        kindFilter.getSelectionModel().selectFirst();
        layoutFilter.getSelectionModel().selectFirst();
        startDatePicker.setValue(null);
        endDatePicker.setValue(null);
        page = 1;
        refresh();
    }
    @FXML
    private void handlePreviousPage() {
        page--;
        refresh();
    }
    @FXML
    private void handleNextPage() {
        page++;
        refresh();
    }
    @FXML
    private void handleJump() {
        try {
            int number = Integer.parseInt(pageNumberField.getText().trim());
            if (number < 1) {
                throw new NumberFormatException();
            }
            page = number;
            refresh();
        } catch (NumberFormatException failure) {
            notice("页码须为正整数");
        }
    }
    @FXML
    private void handleOpenCard0() {
        openCard(0);
    }
    @FXML
    private void handleApplyCard0() {
        applyCard(0);
    }
    @FXML
    private void handleOpenCard1() {
        openCard(1);
    }
    @FXML
    private void handleApplyCard1() {
        applyCard(1);
    }
    @FXML
    private void handleOpenCard2() {
        openCard(2);
    }
    @FXML
    private void handleApplyCard2() {
        applyCard(2);
    }
    @FXML
    private void handleOpenCard3() {
        openCard(3);
    }
    @FXML
    private void handleApplyCard3() {
        applyCard(3);
    }
    private void openCard(int index) {
        if (index < visibleProperties.size()) {
            Property property = visibleProperties.get(index);
            PropertyDetailController.open(session, property);
        }
    }
    private void applyCard(int index) {
        if (index < visibleProperties.size()) {
            RentalApplicationDialogController.open(session, visibleProperties.get(index));
        }
    }
    @FXML
    private void handleExport() {
        try {
            List<String> headers = List.of("房产编号", "完整位置", "房产性质", "户型", "面积", "月租", "出租状态");
            List<List<String>> rows = new ArrayList<>();
            for (Property property : allProperties()) {
                if (!canSee(property)) {
                    continue;
                }
                rows.add(List.of(property.getUnitNo(), property.getLocation(), property.getKind().getLabel(),
                        property.getLayoutName(), property.getAreaM2().toPlainString(),
                        property.getAskRent().toPlainString(), property.isOccupied() ? "在租" : "空置"));
            }
            String file = Exporter.save(session.stage(), "房源大厅", headers, rows);
            if (file != null) {
                Dialogs.info(session.stage(), "已导出：\n" + file);
            }
        } catch (Exception failure) {
            Dialogs.error(session.stage(), "导出失败：" + failure.getMessage());
        }
    }
    private void refresh() {
        try {
            List<Property> all = houses();
            int size = 4;
            int max = Math.max(1, (all.size() + size - 1) / size);
            page = Math.clamp(page, 1, max);
            List<Property> rows = all.subList((page - 1) * size, Math.min(page * size, all.size()));
            visibleProperties = rows;
            fillCards(rows);
            PictureView.visible(cards, !rows.isEmpty());
            PictureView.visible(empty, rows.isEmpty());
            empty.setText(rows.isEmpty() ? "暂无符合条件的房源" : "");
            pageInfoLabel.setText("共 " + all.size() + " 条 · " + page + " / " + max + " 页");
            previousPageButton.setDisable(page <= 1);
            nextPageButton.setDisable(page >= max);
            notice("");
        } catch (Exception failure) {
            notice(failure.getMessage());
        }
    }
    private void fillCards(List<Property> rows) {
        TitledPane[] titles = {card0Title, card1Title, card2Title, card3Title};
        ImageView[] photos = {card0Photo, card1Photo, card2Photo, card3Photo};
        GridPane[] summaries = {card0Summary, card1Summary, card2Summary, card3Summary};
        Button[] openButtons = {card0OpenButton, card1OpenButton, card2OpenButton, card3OpenButton};
        Button[] applyButtons = {card0ApplyButton, card1ApplyButton, card2ApplyButton, card3ApplyButton};
        for (int i = 0; i < titles.length; i++) {
            boolean present = i < rows.size();
            PictureView.visible(titles[i], present);
            if (!present) {
                continue;
            }
            Property property = rows.get(i);
            titles[i].setText(property.getUnitNo() + " · " + property.getLocation());
            String summary = "房产性质：" + property.getKind()
                    + "\n户型：" + property.getLayoutName()
                    + "\n面积：" + property.getAreaM2() + " ㎡"
                    + "\n月租：" + property.getAskRent() + " 元 / 月"
                    + "\n当前出租：" + (property.isOccupied() ? "在租" : "空置");
            DetailGrid.fill(summaries[i], summary);
            List<byte[]> photosOfProperty = photos(property.getUnitNo());
            PictureView.showCardCover(photos[i], photosOfProperty.isEmpty() ? null : photosOfProperty.getFirst());
            openButtons[i].setDisable(false);
            applyButtons[i].setDisable(false);
        }
    }
    private void notice(String message) {
        messageLabel.setText(message == null ? "" : message);
        PictureView.visible(messageLabel, message != null && !message.isBlank());
    }
    private List<Property> houses() {
        BigDecimal low = bound(areaMinField.getText());
        BigDecimal high = bound(areaMaxField.getText());
        BigDecimal rentLow = bound(rentMinField.getText());
        BigDecimal rentHigh = bound(rentMaxField.getText());
        if (low != null && high != null && low.compareTo(high) > 0
                || rentLow != null && rentHigh != null && rentLow.compareTo(rentHigh) > 0) {
            throw new IllegalArgumentException("范围最低值不能大于最高值");
        }
        LocalDate start = startDatePicker.getValue();
        LocalDate end = endDatePicker.getValue();
        if ((start == null) != (end == null) || start != null && !start.isBefore(end)) {
            throw new IllegalArgumentException("请填写完整有效的租期");
        }
        PropertyKind kind = Option.value(kindFilter);
        String layout = Option.value(layoutFilter);
        List<Application> applications = applications();
        return allProperties().reversed().stream()
                .filter(this::canSee)
                .filter(property -> (property.getUnitNo() + property.getLocation()).contains(keywordField.getText().trim()))
                .filter(property -> kind == null || property.getKind() == kind)
                .filter(property -> layout == null || property.getLayoutName().equals(layout))
                .filter(property -> low == null || property.getAreaM2().compareTo(low) >= 0)
                .filter(property -> high == null || property.getAreaM2().compareTo(high) <= 0)
                .filter(property -> rentLow == null || property.getAskRent().compareTo(rentLow) >= 0)
                .filter(property -> rentHigh == null || property.getAskRent().compareTo(rentHigh) <= 0)
                .filter(property -> start == null || applications.stream().noneMatch(application ->
                        application.getUnitNo().equals(property.getUnitNo())
                                && application.getProgress() == Progress.LEASED
                                && start.isBefore(application.getEndOn())
                                && application.getStartOn().isBefore(end)))
                .toList();
    }
    private static BigDecimal bound(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            BigDecimal value = new BigDecimal(text.trim());
            if (value.signum() < 0) {
                throw new NumberFormatException();
            }
            return value;
        } catch (NumberFormatException failure) {
            throw new IllegalArgumentException("面积和月租须为有效的非负数");
        }
    }
    private boolean canSee(Property property) {
        Role role = session.role();
        return role == Role.TENANT || role == Role.ADMIN
                || role == Role.LANDLORD && property.getOwnerId() == session.account().getAccountId()
                || role == Role.AGENT && property.getAgentId() == session.account().getAccountId();
    }
    private List<Property> allProperties() {
        List<Property> properties = new ArrayList<>();
        String sql = "select * from v_property order by unit_no";
        try (Statement statement = session.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                properties.add(RowMappers.property(rs));
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return properties;
    }
    private List<Application> applications() {
        List<Application> applications = new ArrayList<>();
        String sql = "select * from v_application order by applied_at desc, app_id desc";
        try (Statement statement = session.connection().createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                applications.add(RowMappers.application(rs));
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return applications;
    }
    private List<byte[]> photos(String unitNo) {
        List<byte[]> photos = new ArrayList<>();
        String sql = "select i.content from property_photo p join image i on i.image_id = p.image_id "
                + "where p.unit_no = ? order by p.is_cover desc, p.photo_no";
        try (PreparedStatement ps = session.connection().prepareStatement(sql)) {
            ps.setString(1, unitNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    photos.add(rs.getBytes(1));
                }
            }
        } catch (SQLException failure) {
            throw SqlErrors.failure(failure);
        }
        return photos;
    }
}
