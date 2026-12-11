package org.example.houserentalsystem;
import org.example.houserentalsystem.model.Application;
import org.example.houserentalsystem.page.AdminPropertiesController;
import org.example.houserentalsystem.page.AgentPropertiesController;
import org.example.houserentalsystem.page.ApplicationReviewController;
import org.example.houserentalsystem.page.BasicDataController;
import org.example.houserentalsystem.page.HomeController;
import org.example.houserentalsystem.page.LandlordPropertiesController;
import org.example.houserentalsystem.page.LeaseRegistrationController;
import org.example.houserentalsystem.page.MyRentalController;
import org.example.houserentalsystem.page.NoCurrentRentalController;
import org.example.houserentalsystem.page.PropertyHallController;
import org.example.houserentalsystem.page.PropertyEditController;
public final class PageRoutes {
    private PageRoutes() {
    }
    public static void home(AppSession session) {
        if (!session.confirmDiscardChanges()) {
            return;
        }
        session.signOut();
        session.navigator().reset();
        session.navigator().clearShell();
        HomeController.open(session);
    }
    public static void menu(AppSession session, String menu) {
        switch (menu) {
            case "房源大厅" -> PropertyHallController.open(session);
            case "我的租房" -> openMyRental(session);
            case "我的房产" -> LandlordPropertiesController.open(session);
            case "申请审核" -> ApplicationReviewController.open(session);
            case "受托房产" -> AgentPropertiesController.open(session);
            case "成交登记" -> LeaseRegistrationController.open(session);
            case "录入房源" -> session.navigator().openRoot("录入房源", () ->
                    PropertyEditController.openRoot(session,
                            () -> menu(session, "受托房产")));
            case "房源管理" -> AdminPropertiesController.open(session);
            case "基础资料维护" -> BasicDataController.open(session);
            case "申请列表" -> ApplicationReviewController.open(session);
            case "房源查看与管理" -> AdminPropertiesController.open(session);
            case "基础资料管理" -> BasicDataController.open(session);
            default -> throw new IllegalArgumentException("未知菜单：" + menu);
        }
    }
    private static void openMyRental(AppSession session) {
        Application current = MyRentalController.findCurrentRental(session,
                session.account().getAccountId());
        if (current == null) {
            NoCurrentRentalController.open(session);
        } else {
            MyRentalController.open(session, current.getAppId());
        }
    }
}
