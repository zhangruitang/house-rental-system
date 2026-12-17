# 房屋租赁系统 · house-rental-system

仓库地址：[zhangruitang/house-rental-system](https://github.com/zhangruitang/house-rental-system)

数据库课程设计，使用 JavaFX 21、JDK 25 和 SQL Server 2019。程序启动时连接 HouseRentalDB，业务数据、房屋照片和人员头像均保存在数据库中。

## 提交目录

- `src/main/java/`：启动、页面 Controller（控件、事件、页面 SQL）、数据模型、JDBC 连接和工具类。
- `src/main/resources/`：每个视觉页面对应的完整 FXML（含公共顶栏、侧栏、业务区域）及内联样式，可用 Scene Builder 打开 FXML。
- `sql/`：完整建库、约束、索引、视图、存储过程、触发器、权限、备份及模拟数据脚本。
- `sql/optional/permission_demo.sql`：可选的数据库角色权限演示。
- `db.properties.example`：数据库连接配置模板；复制为本机 `db.properties` 后填写密码，该本机文件不会提交到 Git。
- `pom.xml`、`.mvn/`、`mvnw`、`mvnw.cmd`：Maven 构建配置和 Wrapper。
- `start.cmd`：Windows 双击启动入口。

## 代码结构

一个完整的视觉页面 = 一个完整 FXML（顶栏、侧栏、筛选、表格/详情、按钮、分页都写在同一文件）+ 一个独立 Controller。

- 页面 Controller：`src/main/java/org/example/houserentalsystem/page/`，用 `@FXML` 字段声明控件，用 `handleXxx()` 处理 `onAction`，页面用到的 SQL 直接写在该 Controller 中。
- 页面 FXML：`src/main/resources/org/example/houserentalsystem/view/`，通过 `fx:controller` 指定对应 Controller。
- 页面切换：`Navigator`（层级、返回、页签）与 `PageRoutes`（角色菜单路由）；列表页状态（筛选、页码、选中行）由 `PageCache`/`CachedPage` 保留。
- 公共工具：`Db`（连接）、`Tx`（事务边界）、`RowMappers`（只把 ResultSet 映射成模型，不含 SQL）、`WorkspaceShell`（公共顶栏/侧栏接线）、`ui/*`（表格与菜单样式、弹窗、图片、分页等界面辅助）。
- 不设 Service / DAO / Repository 层；同类 SQL 允许在不同页面 Controller 中重复，便于单页学习。

## 本机启动

1. 确保 SQL Server 正在运行，HouseRentalDB 已部署。
2. 将 `db.properties.example` 复制为 `db.properties`，填写本机数据库的地址、端口、账号和密码；已有本机配置可继续使用。
3. 双击 `start.cmd`。

启动脚本默认使用 `C:\Program Files\Eclipse Adoptium\jdk-25.0.4.7-hotspot`；其他安装路径请先设置 `JAVA_HOME`。脚本使用离线 Maven，本机已缓存依赖即可运行。首次在其他电脑搭建时，先设置 JDK 25 并联网执行 `mvnw.cmd compile` 下载依赖，再使用启动脚本。

命令行启动（在项目根目录执行）：

```powershell
.\mvnw.cmd -o compile javafx:run
```

## 在新环境部署数据库

在 SSMS 中按以下顺序执行：

**01 → 02 → 03 → 04 → 05 → 06 → 07 → 08 → 09 → 10**

| 脚本 | 用途 |
| --- | --- |
| 01_create_tables.sql | 删除旧库、重建 HouseRentalDB 和 16 张表，并在建表时建立全部约束 |
| 02_create_indexes.sql | 6 个普通索引 |
| 03_create_views.sql | 3 个视图 |
| 04_create_procedures.sql | 5 个业务存储过程 |
| 05_create_triggers.sql | 2 个业务触发器 |
| 06_create_users.sql | 填写自己的 `@app_password` 后创建应用连接账号及权限 |
| 07_seed_data.sql | 模拟业务数据及 8 张房源封面 |
| 08_add_room_photos.sql | 16 张配套房间图及房源关联 |
| 09_add_demo_avatars.sql | 8 位演示人物头像 |
| 10_backup_restore.sql | 最后备份，包含完整业务数据、照片和头像 |

**01 会删除已有数据库。已有可用数据库进行日常演示时，直接启动程序，不要重新执行建库脚本。**

图片内容已经嵌入 07、08、09 脚本，无需额外的原始图片文件。默认数据库地址为 `127.0.0.1:1433`，应用连接账号由 06 创建。仓库不提供数据库登录密码：执行 06 前设置自己的 `@app_password`，并将同一密码填入本机 `db.properties`。

## 演示账号

以下演示账号的密码均为 `12345678`：

| 角色 | 账号 | 主要功能 |
| --- | --- | --- |
| 租客 | tenant_01 | 房源筛选、详情、提交申请、我的租房 |
| 房东 | landlord_01 | 我的房产、申请审核 |
| 中介 | agent_01 | 受托房产、登记成交、录入房源 |
| 管理员 | admin | 房源管理、人员和公司维护、数据库备份 |

业务演示主线：租客提交申请 → 所属房东审核通过 → 受托中介登记成交。

## 自检与过程代码

重构期间使用的数据库自检、页面自检和截图对比代码已从交付工程中删除，正常启动和业务功能不依赖它们。`docs/screenshots/` 只作为界面参考截图保留，可自行删除。

## 界面样式

本工程不使用独立 CSS 文件。页面尺寸、间距、边框和表格列样式写在各自页面 FXML 内；每个登录后页面的公共顶栏/侧栏也直接写在页面 FXML 中，由 `WorkspaceShell` 在页面加载时接上身份、导航、页签和菜单动作，`UiStyle` 在原生皮肤创建后应用菜单样式并对齐表头。表头通过公共辅助方法保持左对齐，菜单仍使用原生 MenuBar。

## IDEA 内嵌 Scene Builder

每个 FXML 通过 `fx:controller` 指向 `page` 包下的独立 Controller。表格 FXML 使用兼容 JavaFX 17 的 CONSTRAINED_RESIZE_POLICY，使 IDEA 内嵌 Scene Builder 可以加载；实际运行时由 `UiStyle` 恢复 JavaFX 21 的 CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS，保留原有列宽行为。若修改后原有 Scene Builder 错误标签仍显示，请关闭该 FXML 标签再重新打开。
