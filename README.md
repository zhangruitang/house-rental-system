# HouseRentalSystem · 房屋租赁管理系统

基于 **Java 25 与 JavaFX 21** 的房屋租赁桌面应用，面向租客、房东、中介和管理员，演示从查找房源、提交申请、房东审核到中介登记成交的业务流程。

本项目是《数据库综合应用课程设计》中“房屋租赁系统”课题的个人实现，作者为张瑞堂。目前默认运行 **JavaFX WebView 桌面演示版**，同时保留 **原生 FXML 版**，便于对照界面实现与业务分层。

> **当前状态：可本地运行的课程演示项目。** 默认模式将演示记录和图片保存在本地文件；原生模式使用内存数据。SQL Server / JDBC 尚未接入，运行演示无需安装数据库。

## 界面预览

首页与角色入口：

![首页与四角色入口](docs/images/home.png)

租客房源大厅：

![租客房源大厅与多条件筛选](docs/images/property-hall.png)

截图采集于 2026-11-30，展示默认 WebView 模式；无照片房源使用空间示意图，不代表实际户型。

## 主要功能

| 角色 | 功能 |
| --- | --- |
| 租客 | 多条件筛选房源、分页浏览、查看详情、提交租赁申请、查询申请及成交进度 |
| 房东 | 查看名下房产、查看申请与租赁记录、同意或拒绝租赁申请 |
| 中介 | 查看受托房产、录入房源、办理成交登记、查询经办历史 |
| 管理员 | 管理房源，维护租客、房东、中介与租赁公司资料 |

默认桌面版还提供租客与房东注册、头像与房源照片、本地数据持久化，以及黑白灰主题、窄窗口适配和键盘导航。两种模式的账号、数据存储与部分业务规则分别实现，具体区别见下文。

典型演示流程：

1. 以租客身份进入房源大厅，选择房源并提交起租日、退租日。
2. 切换为对应房东，查看并通过申请。
3. 切换为受托中介，填写成交月租并登记成交。
4. 返回租客工作台，查看成交结果。

## 快速开始

### 环境要求

| 组件 | 要求 / 说明 |
| --- | --- |
| JDK | **25**，项目的 `maven.compiler.release` 为 `25` |
| JavaFX | **21**，由 Maven 下载，无需单独安装 SDK |
| Maven | 自带 Maven Wrapper，版本 **3.8.5** |
| 操作系统 | 已在 Windows 上验证；其他平台尚未验证 |
| 图形环境 | 运行应用和 JavaFX 自检需要桌面图形环境 |

首次运行需要联网下载 Maven 与项目依赖。依赖缓存完整后，可在命令中增加 `-o` 使用离线模式。

### Windows / PowerShell

在包含 `pom.xml` 的项目根目录打开终端，先确认 `JAVA_HOME` 指向本机安装的 JDK 25。例如：

```powershell
# 按实际安装位置修改
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.4.7-hotspot'

# 编译并启动默认桌面版
.\mvnw.cmd -DskipTests compile
.\mvnw.cmd javafx:run
```

### IntelliJ IDEA

1. 打开项目根目录，导入 `pom.xml` 并加载 Maven 依赖。
2. 将项目 SDK 与 Maven Runner JRE 设置为 JDK 25。
3. 运行 `org.example.houserentalsystem.Launcher`，或在 Maven 面板执行 `javafx:run`。

### 演示账号

默认 WebView 模式的首页提供四个角色的一键入口，也可以使用下列账号登录：

| 角色 | 登录名 | 默认 WebView 密码 | 原生 FXML 密码 |
| --- | --- | --- | --- |
| 租客 | `tenant` | `123` | `12345678` |
| 房东 | `landlord` | `123` | `12345678` |
| 中介 | `agent` | `123` | `12345678` |
| 管理员 | `admin` | `123` | `12345678` |

登录时请选择对应角色。表中为初始演示口令；默认模式修改账号后会保存修改结果。

## 两种运行模式

| 项目 | 默认 WebView 模式 | 原生 FXML 模式 |
| --- | --- | --- |
| 启动参数 | 无 | `--native-ui` |
| 界面实现 | HTML / CSS / JavaScript + JavaFX WebView | FXML / CSS + Java 控制器 |
| 数据实现 | JavaScript 演示数据，经 Java 桥接写入本地文件 | `DataStore` 接口 + `MemoryStore` |
| 重启后数据 | 保留演示记录、头像和房源照片 | 重新初始化内存演示数据 |
| 密码处理 | 演示账户直接保存在本地 JSON 中 | PBKDF2-SHA256，210000 次迭代 |
| 图片 | 支持头像、房源照片和封面 | 以文字资料为主 |
| xls 导出 | 尚未提供 | 管理员房源列表、中介成交登记 |
| 数据库连接 | 未接入 | 未接入 |

启动原生 FXML 版：

```powershell
.\mvnw.cmd javafx:run '-Djavafx.args=--native-ui'
```

原生版导出的是扩展名为 `.xls` 的 **Excel 2003 XML** 文件；Excel / WPS 的实际打开效果尚未验证。

两种模式尚未统一业务规则。例如，默认模式提交新申请时可能替换已有待审核申请，原生版允许同一租客并行申请。后续接库需统一这些规则；原生版的 PBKDF2 密码处理也不代表默认模式已经具备相同的账户安全实现。

## 本地数据

默认 WebView 模式在 Windows 上使用：

```text
%LOCALAPPDATA%\HouseRentalSystem\
├─ rental-demo.json    演示账户与业务记录
├─ photos/            房源图片数据
├─ session.lock       数据目录使用锁
└─ ...                运行时界面资源
```

未设置 `LOCALAPPDATA` 时，使用用户主目录下的 `.house-rental-system`。

可以指定独立数据目录，用于隔离不同演示或测试：

```powershell
.\mvnw.cmd javafx:run '-Djavafx.args=--data-dir=./demo-data'
```

同一数据目录不能同时被两个应用窗口使用。需要恢复初始演示数据时，关闭程序后备份并移走该数据目录，再重新启动。演示数据、照片及自定义的数据目录无需提交到 GitHub。

## 工程结构

```text
HouseRentalSystem/
├─ README.md
├─ pom.xml
├─ mvnw / mvnw.cmd
├─ .mvn/wrapper/                         Maven Wrapper 配置
├─ docs/images/                          README 界面截图
└─ src/
   ├─ main/
   │  ├─ java/org/example/houserentalsystem/
   │  │  ├─ Launcher.java                启动入口
   │  │  ├─ HouseRentalApplication.java  模式选择与应用生命周期
   │  │  ├─ PrototypeView.java           WebView 与 Java 桥接
   │  │  ├─ PrototypeFiles.java          默认模式本地文件存储
   │  │  ├─ SceneRouter.java             原生界面路由
   │  │  ├─ AppContext.java              原生版用户与数据上下文
   │  │  ├─ controller/                  原生页面控制器
   │  │  ├─ model/                       业务实体与枚举
   │  │  ├─ repo/                        DataStore / MemoryStore
   │  │  └─ util/                        校验、密码、时间、分页、导出
   │  └─ resources/org/example/houserentalsystem/
   │     ├─ prototype/                   HTML、主题 CSS、WebView 兼容脚本
   │     └─ view/                        原生 FXML 与样式
   └─ test/java/org/example/houserentalsystem/
      ├─ FxmlSmokeTest.java              JUnit 界面冒烟测试
      └─ SmokeChecker.java               不依赖 JUnit 的 FXML 检查入口
```

默认模式的业务交互主要位于 `prototype.html`，通过 `PrototypeView`、`PrototypeFiles` 保存本地数据。原生模式按 **FXML → Controller → DataStore → MemoryStore** 分层；`JdbcStore` 尚未实现。

## 验证方式

在项目根目录执行：

```powershell
# 编译
.\mvnw.cmd -DskipTests compile

# 默认入口自检：加载首页后自动退出，成功输出 PROTOTYPE HOME OK
.\mvnw.cmd javafx:run '-Djavafx.args=--self-test'

# 原生入口自检：构造登录窗口后自动退出
.\mvnw.cmd javafx:run '-Djavafx.args=--native-ui --self-test'

# 原生 FXML 的 JUnit 冒烟测试
.\mvnw.cmd test
```

`--self-test` 在默认 WebView 模式未指定 `--data-dir` 时使用临时目录，不覆盖日常演示数据。默认入口自检仅检查首页与兼容层加载，不代表完整业务回归。原生入口自检仅检查登录窗口；完整 FXML 加载检查使用 `FxmlSmokeTest` 或在 IDE 中运行测试目录下的 `SmokeChecker`，后者成功输出 `SMOKE OK`。

2026-11-30 本机复核：JDK 25.0.4 下离线编译成功，默认入口自检输出 `PROTOTYPE HOME OK`。此前已验证四角色主流程及默认模式重启后的数据读回。本机离线缓存缺少 Surefire 的部分依赖，`mvn test` 尚未通过；本次未重新执行完整业务回归。

## 后续计划

- 统一 WebView、原生 FXML 与数据库的申请、审核和成交规则。
- 完成 SQL Server 脚本调整与部署，实现 `JdbcStore` 及默认页面到 Java 数据接口的映射。
- 完成四角色真实数据库联调、导出兼容性验证与测试记录。
- 补充出租统计；备份恢复与操作日志尚未实现。

数据库设计面向 `HouseRentalDB` 的 11 张表：`account`、`person`、`tenant`、`landlord`、`admin_user`、`company`、`agent`、`property`、`application`、`review`、`lease`。共享 SQL 脚本目前位于本工程目录之外，未包含在 `HouseRentalSystem/` 中，也未作为当前启动流程的一部分。
