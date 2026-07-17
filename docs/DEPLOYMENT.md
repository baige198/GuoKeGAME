# GuoKe GAME 部署与运行指南

本文档覆盖本地开发、HBuilderX 调试和生产部署。所有账号、密码、Cookie、证书和真实域名都应通过本地忽略文件或服务器环境变量提供，禁止写入 Git。

## 1. 运行拓扑与启动顺序

```mermaid
flowchart LR
    MySQL[("MySQL 5.7 / 8.0")] --> Backend["RuoYi / Spring Boot :8081"]
    Backend --> Admin["管理后台 /login"]
    Backend --> StaticH5["内置 H5 /game/"]
    Backend --> API["公开与登录 API /api/"]
    API --> UniH5["uni-app H5 :5173"]
    API --> Native["Android / uni-app"]
    Backend --> Optional["可选解析服务"]
```

首次运行必须遵循：

1. 启动 MySQL；
2. 创建数据库并按顺序导入 SQL；
3. 配置数据库环境变量；
4. 构建并启动后端；
5. 验证后台和 API；
6. 再启动 uni-app H5、HBuilderX 或可选辅助服务。

## 2. 环境要求

| 组件 | 本地开发 | 生产建议 |
| --- | --- | --- |
| 操作系统 | Windows 10/11、Linux、macOS | Linux |
| JDK | 8 | 8 或经过验证的兼容 JDK |
| Maven | 3.6+ | 构建机使用 3.6+ |
| MySQL | 5.7 / 8.0 | 8.0，独立账号与定期备份 |
| Node.js | 18+ | 只在构建机需要 |
| HBuilderX | APP 调试/打包需要 | 不直接运行在服务器 |
| Nginx | 可选 | 推荐，负责 TLS、静态文件和反向代理 |

检查命令：

```powershell
java -version
mvn -version
mysql --version
node --version
npm --version
```

如果 Maven 报 `JAVA_HOME environment variable is not defined correctly`，先指向 JDK 8：

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-1.8'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
mvn -version
```

## 3. 数据库初始化

### 3.1 创建数据库与账号

```sql
CREATE DATABASE guokegame CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'guokegame'@'localhost' IDENTIFIED BY 'replace-with-a-strong-password';
GRANT ALL PRIVILEGES ON guokegame.* TO 'guokegame'@'localhost';
FLUSH PRIVILEGES;
```

服务器上的数据库账号应遵循最小权限原则，不要使用 `root` 运行应用。

### 3.2 全新安装的推荐导入顺序

SQL 目录：

```text
01_backend_admin_h5/backend/RuoYi/sql/
```

#### A. RuoYi 基线

1. `ry_20260319.sql`
2. `quartz.sql`（如果基础 SQL 未包含 Quartz 表或需要重建定时任务表）

#### B. 果壳核心数据模型

1. `guokegame_core_v1.sql`
2. `guokegame_core_v2_patch.sql`
3. `guokegame_core_v5_multi_category_patch.sql`
4. `guokegame_core_v6_batch_scrape_patch.sql`
5. `guokegame_core_v7_menu_cleanup.sql`

#### C. 前台 API、远程运营和下载能力

1. `guokegame_core_v8_front_api.sql`
2. `guokegame_core_v8_front_api_patch.sql`
3. `guokegame_core_v9_remote_ops.sql`
4. `guokegame_core_v10_download_hub.sql`
5. `guokegame_core_v8_boot_splash_config.sql`
6. `guokegame_core_v9_front_game_stat_patch.sql`
7. `guokegame_core_v11_front_visit_stat.sql`

#### D. APP 内容池与后续补丁

1. `guokegame_core_v12_app_content.sql`
2. `guokegame_core_v13_app_banner.sql`
3. `guokegame_core_v14_app_scrape_download_url_patch.sql`
4. `guokegame_core_v14_friend_link.sql`
5. `guokegame_core_v18_h5_scrape_quality.sql`

#### E. 菜单和种子数据

按文件编号依次导入全部 `guokegame_menus_*.sql`，最后导入：

1. `guokegame_source_sites_seed.sql`
2. `guokegame_ranking_seed_v1.sql`

`guokegame_content_reset.sql` 和 `guokegame_h5_content_reset_safe.sql` 会删除或重置业务数据，只能在明确需要重建内容时使用，不能放进普通初始化或升级脚本。

### 3.3 已有数据库升级

- 先执行完整备份并验证备份可恢复；
- 不要重新执行 `ry_20260319.sql` 或 `guokegame_core_v1.sql`；
- 只执行当前环境尚未应用的增量补丁；
- 每个补丁执行后检查表结构、菜单、后台页面和 API；
- 在测试环境完成一次升级演练后再操作生产库。

推荐导出方式：

```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe' `
  --host=127.0.0.1 `
  --port=3306 `
  --user=guokegame `
  --password='replace-with-password' `
  --single-transaction `
  --routines `
  --triggers `
  --events `
  --default-character-set=utf8mb4 `
  --set-gtid-purged=OFF `
  --no-tablespaces `
  --result-file=C:\backup\guokegame.sql `
  guokegame
```

在 PowerShell 中不要用 `>` 导出大型 SQL，避免生成带空字节或错误编码的文件。

## 4. 后端配置流程

### 4.1 创建本地配置

```powershell
cd 01_backend_admin_h5/backend/RuoYi
Copy-Item ruoyi-admin/src/main/resources/application-druid.example.yml `
  ruoyi-admin/src/main/resources/application-druid.yml
```

`application-druid.yml` 已在 `.gitignore` 中排除。示例文件使用环境变量：

| 环境变量 | 作用 | 示例 |
| --- | --- | --- |
| `GUOKE_DB_URL` | JDBC 地址 | `jdbc:mysql://127.0.0.1:3306/guokegame?...` |
| `GUOKE_DB_USERNAME` | 数据库账号 | `guokegame` |
| `GUOKE_DB_PASSWORD` | 数据库密码 | 强密码 |
| `GUOKE_DRUID_USERNAME` | Druid 登录账号 | 独立管理账号 |
| `GUOKE_DRUID_PASSWORD` | Druid 登录密码 | 与数据库不同的强密码 |

PowerShell 示例：

```powershell
$env:GUOKE_DB_URL='jdbc:mysql://127.0.0.1:3306/guokegame?useUnicode=true&characterEncoding=utf8&zeroDateTimeBehavior=convertToNull&useSSL=false&serverTimezone=GMT%2B8&allowPublicKeyRetrieval=true'
$env:GUOKE_DB_USERNAME='guokegame'
$env:GUOKE_DB_PASSWORD='replace-with-a-strong-password'
$env:GUOKE_DRUID_USERNAME='druid-admin'
$env:GUOKE_DRUID_PASSWORD='replace-with-another-strong-password'
```

### 4.2 检查通用配置

文件：

```text
ruoyi-admin/src/main/resources/application.yml
```

默认配置：

- 服务端口：`8081`；
- Context Path：`/`；
- 上传目录：`storage/uploadPath`；
- 本地验证码：当前默认关闭。

生产环境至少完成：

- 修改默认管理员密码；
- 关闭演示功能和不需要的 Swagger；
- 限制或关闭 Druid 控制台；
- 配置上传目录到持久化磁盘；
- 设置日志轮转和保留周期；
- 审核 CORS、CSRF、上传类型、图片代理和下载跳转规则；
- 确保日志不记录 Cookie、Token、密码和个人信息。

## 5. 构建与启动后端

### 5.1 构建

```powershell
cd 01_backend_admin_h5/backend/RuoYi
mvn -pl ruoyi-admin -am clean package -DskipTests
```

必须保留 `-am`。果壳业务主要位于 `ruoyi-system`，只构建 `ruoyi-admin` 而不联动依赖模块，可能导致运行 JAR 使用旧业务逻辑。

构建产物：

```text
ruoyi-admin/target/ruoyi-admin.jar
```

### 5.2 启动

```powershell
java -jar ruoyi-admin/target/ruoyi-admin.jar
```

后端启动成功应出现：

```text
Started RuoYiApplication
```

验证：

```powershell
Invoke-WebRequest http://127.0.0.1:8081/login -UseBasicParsing
Invoke-WebRequest http://127.0.0.1:8081/api/app/home/feed/ -UseBasicParsing
```

RuoYi 基础 SQL 的本地初始管理员通常为：

```text
admin / admin123
```

该账号只用于首次登录验证，随后必须修改密码。

## 6. 本地路由表

| 模块 | 本地地址 | 说明 |
| --- | --- | --- |
| 管理后台 | `http://127.0.0.1:8081/login` | RuoYi 登录与果壳运营后台 |
| 运营首页 | `http://127.0.0.1:8081/index` | 登录后的仪表盘 |
| 后端内置 H5 | `http://127.0.0.1:8081/game/` | `static/game` 发布内容 |
| APP 下载页 | `http://127.0.0.1:8081/download/` | 客户端下载与更新入口 |
| APP 首页 API | `http://127.0.0.1:8081/api/app/home/feed/` | 客户端首页数据 |
| APP 登录 API | `http://127.0.0.1:8081/api/auth/login/` | JSON 登录接口 |
| uni-app H5 | `http://127.0.0.1:5173` | `npm run dev:h5` 常见端口 |

如果端口被占用：

```powershell
Get-NetTCPConnection -State Listen | Where-Object LocalPort -in 8081,5173
```

## 7. uni-app H5 配置与运行

### 7.1 创建环境文件

```powershell
cd 02_app_hbuilder/GuoKeGAME
Copy-Item .env.example .env.local
```

```dotenv
VITE_API_BASE_URL=https://www.example.com/api
VITE_DEV_API_BASE_URL=http://127.0.0.1:8081/api
```

- `VITE_API_BASE_URL`：生产 H5 与正式 APP 使用；
- `VITE_DEV_API_BASE_URL`：本地 HBuilderX、浏览器或开发构建使用；
- `.env.local` 只保存本机配置，不提交 Git。

### 7.2 启动与构建

```powershell
npm ci
npm run dev:h5
```

生产构建：

```powershell
npm run build:h5
```

构建目录位于 `dist/`，该目录属于构建产物，不提交仓库。

## 8. HBuilderX 与原生 APP

1. 在 HBuilderX 中导入 `02_app_hbuilder/GuoKeGAME`；
2. 本机 Chrome 调试可使用 `http://127.0.0.1:8081/api`；
3. 真机/模拟器必须使用电脑局域网 IP，例如 `http://192.168.x.x:8081/api`；
4. 确认手机和电脑在同一网络，并放行 Windows 防火墙的 `8081`；
5. 先选择“运行到浏览器 → Chrome”验证页面与 API；
6. 再选择“运行到手机或模拟器”验证原生下载、安装、打开和升级；
7. 正式发行时创建自己的 DCloud AppID、Android 包名、隐私协议和签名证书。

不要提交：

- `.jks`、`.keystore`、`.p12`、`.pem` 等签名或私钥；
- `unpackage/`、`dist/`、APK/AAB/WGT；
- HBuilderX 账号信息、云打包凭据和设备调试数据。

## 9. 生产部署建议

### 9.1 推荐域名划分

| 域名 | 用途 |
| --- | --- |
| `admin.example.com` | 反向代理整个 Spring Boot 后台 |
| `www.example.com` | H5 静态站点，`/api/` 代理后端 |
| `download.example.com` | 可选 APP 下载页或静态安装包 |

### 9.2 Nginx H5 示例

```nginx
server {
    listen 443 ssl http2;
    server_name www.example.com;

    root /www/guokegame/h5;
    index index.html;

    location / {
        try_files $uri $uri/ /index.html;
    }

    location /api/ {
        proxy_pass http://127.0.0.1:8081/api/;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

### 9.3 Nginx 后台示例

```nginx
server {
    listen 443 ssl http2;
    server_name admin.example.com;

    location / {
        proxy_pass http://127.0.0.1:8081;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
```

生产环境启用 TLS，限制管理后台来源 IP，并为图片代理、上传和下载接口配置合理的超时与大小限制。

### 9.4 systemd 示例

环境文件 `/etc/guokegame/guokegame.env`：

```dotenv
GUOKE_DB_URL=jdbc:mysql://127.0.0.1:3306/guokegame?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=GMT%2B8
GUOKE_DB_USERNAME=guokegame
GUOKE_DB_PASSWORD=replace-with-a-strong-password
GUOKE_DRUID_USERNAME=druid-admin
GUOKE_DRUID_PASSWORD=replace-with-another-strong-password
```

服务文件 `/etc/systemd/system/guokegame.service`：

```ini
[Unit]
Description=GuoKe GAME Backend
After=network.target mysql.service

[Service]
User=guokegame
WorkingDirectory=/www/guokegame/backend
EnvironmentFile=/etc/guokegame/guokegame.env
ExecStart=/usr/bin/java -jar /www/guokegame/backend/ruoyi-admin.jar
Restart=on-failure
RestartSec=5
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

```bash
sudo systemctl daemon-reload
sudo systemctl enable --now guokegame
sudo systemctl status guokegame
```

## 10. 可选解析与登录辅助服务

`tools/netdisk-fast-download` 和登录辅助 Shell 不是主后端的必需组件。部署时应：

- 只允许后端或可信内网访问；
- 不向浏览器暴露原始 Cookie；
- 使用部署者本人有权使用的账号；
- 配置限速、超时、失败降级和审计日志；
- 遵守第三方平台条款，不绕过付费、权限或安全控制。

## 11. 常见问题

### 后台无法登录

1. 确认 MySQL 正常运行；
2. 确认 `8081` 正在监听；
3. 检查 `application-druid.yml` 和环境变量；
4. 查看启动日志是否有连接失败或缺表异常；
5. 确认导入了 RuoYi 基线 SQL；
6. 本地初次验证可使用 `admin / admin123`，成功后立即修改。

### APP 一直跳转登录页

- 确认后端 `/api/auth/login/` 可访问；
- 检查 `.env.local` 是否指向正确 API；
- 真机不能使用电脑的 `127.0.0.1`；
- 修改环境变量后重新运行或重新构建 APP；
- 检查浏览器/设备时间、Token 和用户状态。

### 源码更新但接口仍是旧逻辑

执行完整多模块构建并重启旧进程：

```powershell
mvn -pl ruoyi-admin -am clean package -DskipTests
java -jar ruoyi-admin/target/ruoyi-admin.jar
```

不要运行仓库根目录或历史目录中的旧 JAR。

### 图片加载失败

- 检查图片 URL、来源防盗链和 HTTPS 混合内容；
- 检查 `/api/app/image/proxy/` 是否可访问；
- 不要把不可信远程 URL 直接写入内网请求；
- 生产环境配置缓存、超时、文件大小和域名白名单。

### SQL 导入报重复列或重复表

说明补丁可能已经执行。立即停止重复导入，检查当前表结构和迁移记录；不要通过删除生产表来“解决”补丁冲突。

## 12. 上线检查清单

- [ ] 数据库账号最小权限，备份与恢复演练通过；
- [ ] 默认管理员密码已修改；
- [ ] Druid、Swagger、演示入口和后台访问范围已限制；
- [ ] H5 `/api/` 代理、APP 生产 API 和下载页全部验证；
- [ ] TLS、CORS、CSRF、上传和图片代理策略已审核；
- [ ] APK/签名/证书/私钥未进入仓库和 Web 根目录；
- [ ] 采集来源、图片、内容和下载资源具有合法授权；
- [ ] 日志不包含密码、Cookie、Token 和个人信息；
- [ ] APP 登录、首页、分类、搜索、详情、收藏和下载链路通过；
- [ ] 后台内容、采集、榜单、APP 内容池和版本资源页通过。
