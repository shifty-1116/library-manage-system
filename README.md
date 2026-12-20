# 图书借阅管理系统

基于 Java Servlet + JSP 的图书借阅管理系统。前端使用 JSP / HTML / CSS / JavaScript，后端通过 JDBC 访问 SQL Server，提供登录鉴权、图书与读者管理、借还书、图书损失登记以及读者信誉分等功能。

本仓库对应 GitHub 项目：[shifty-1116/library-manage-system](https://github.com/shifty-1116/library-manage-system)。

## 功能概览

- **登录与账号**：验证码登录、读者注册、管理员协助重置密码、读者自行改密、退出登录
- **首页导航**：图书总数、库存、读者人数、借阅统计、逾期与预警数量，以及图书热门排行
- **图书管理**：按编号、书名、作者、分类、馆藏位置检索；支持新增、编辑、删除和批量删除
- **读者管理**：维护读者档案、头像、信誉分与禁借状态
- **分类管理**：维护图书分类及说明
- **借阅记录**：登记借阅、归还、逾期同步；读者只能查看和操作自己的记录
- **图书损失**：管理员或读者上报损坏 / 遗失，记录赔偿金额并扣减库存
- **个人中心**：查看与修改个人信息、头像和密码
- **信誉分**：初始 100 分；逾期扣 5 分，按时归还加 3 分（上限 100）；分数向下跨越 85 / 70 / 60 时分别禁借 3 / 7 / 30 天

系统区分 **管理员** 与 **读者** 两种角色。管理员可管理全库数据；读者主要使用图书浏览、本人借阅、损失上报和个人中心。

## 技术栈

| 类别 | 说明 |
| --- | --- |
| 语言 | Java 21 |
| Web | Jakarta Servlet 6.0、JSP |
| 构建 | Maven（打包为 WAR） |
| 数据库 | Microsoft SQL Server |
| 驱动 / JSON | `mssql-jdbc 12.6.1.jre11`、`gson 2.11.0` |
| 服务器 | 支持 Jakarta EE 10 的 Servlet 容器，例如 Apache Tomcat 10.1+ |

## 目录结构

```text
.
├── pom.xml                          Maven 配置
├── sql/
│   └── add_book_location.sql        为 Books 表补充馆藏位置字段
├── src/main/java/org/example/library/
│   ├── filter/                      编码过滤、登录鉴权
│   ├── model/                       登录用户模型
│   ├── servlet/                     业务接口
│   └── util/                        数据库、JSON、编号、信誉分
├── src/main/resources/
│   ├── database.properties.example  数据库配置示例
│   └── database.properties          本地数据库配置（需自行创建，不纳入版本库）
└── web/                             Web 资源与 JSP 页面
    ├── index.jsp                    登录页
    ├── dashboard.jsp                首页导航
    ├── books.jsp                    图书管理
    ├── readers.jsp                  读者管理
    ├── borrow.jsp                   借阅记录
    ├── categories.jsp               分类管理
    ├── book-loss.jsp                图书损失
    ├── profile.jsp                  个人中心
    ├── css/                         样式
    └── js/                          页面脚本
```

## 环境要求

- JDK 21
- Maven 3.8+
- SQL Server（当前配置默认连接本机 `556` 端口）
- Apache Tomcat 10.1 或更高版本

## 数据库准备

1. 创建数据库 `Uni_2_library`。
2. 准备业务表，至少包括：
   - `Users`：登录账号（用户名、密码、角色）
   - `Readers`：读者档案、信誉分、禁借截止日期
   - `Categories`：图书分类
   - `Books`：图书信息、库存、馆藏位置
   - `Borrows`：借阅记录、应还日期、实际归还日期、状态
   - `BookLosses`：图书损失与赔偿记录
3. 如 `Books` 表还没有 `location` 字段，可执行 `sql/add_book_location.sql`。
4. 复制数据库配置并按本机环境修改：

```powershell
copy src\main\resources\database.properties.example src\main\resources\database.properties
```

`database.properties` 示例：

```properties
db.url=jdbc:sqlserver://localhost:556;databaseName=Uni_2_library;encrypt=false;trustServerCertificate=true
db.username=your_username
db.password=your_password
```

请确保 SQL Server 已启用对应登录账号，且该账号对 `Uni_2_library` 有读写权限。

## 本地运行

### 使用 Maven 打包

```powershell
mvn clean package
```

生成的 WAR 位于 `target/webproject-1.0-SNAPSHOT.war`，可部署到 Tomcat 的 `webapps` 目录。

### 使用 IntelliJ IDEA

1. 用 IDEA 打开本项目，确认 Project SDK 为 JDK 21。
2. 配置 Tomcat 10.1+，将 artifact 部署为 exploded WAR。
3. 启动后访问：`http://localhost:8080/<context-path>/index.jsp`

登录页需要输入验证码。读者可在登录页自行注册；管理员账号需预先写入 `Users` 表，角色值为 `管理员`。

## 主要接口

| 路径 | 说明 |
| --- | --- |
| `/api/login` `/api/register` `/api/logout` `/api/me` | 登录、注册、退出、当前用户 |
| `/api/change-password` `/api/self-change-password` | 重置密码、读者自行改密 |
| `/api/books` | 图书查询与维护 |
| `/api/readers` | 读者查询与维护 |
| `/api/categories` | 分类查询与维护 |
| `/api/borrows` `/api/borrow/return` | 借阅登记、列表与归还 |
| `/api/book-losses` | 图书损失上报与查询 |
| `/api/stats/book-rankings` | 图书借阅热门排行 |

除登录、注册、改密、退出等公开接口外，其余 `/api/*` 请求都需要先登录。未登录时接口返回 `401`。

## 说明

- 页面脚本通过 `window.APP_CONTEXT` 拼接接口地址，因此部署在 Tomcat 子路径下也可以正常访问。
- 本地数据库账号密码只应保存在 `database.properties` 中，不要提交到公开仓库。
