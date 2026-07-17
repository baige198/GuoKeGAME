<p align="center">
  <img src="docs/assets/hero.svg" alt="GuoKe GAME" width="100%" />
</p>

<p align="center">
  <strong>游戏与应用内容聚合、管理、排行、下载和多端分发平台</strong><br />
  RuoYi / Spring Boot / MySQL / uni-app / Vue 3
</p>

<p align="center">
  <img alt="License" src="https://img.shields.io/badge/license-MIT-00bfa6" />
  <img alt="Java" src="https://img.shields.io/badge/Java-8-0f766e" />
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-2.5.15-6db33f" />
  <img alt="Vue" src="https://img.shields.io/badge/Vue-3-42b883" />
  <img alt="uni-app" src="https://img.shields.io/badge/uni--app-Vite-2b9939" />
</p>

## 项目介绍

**果壳 GAME（GuoKe GAME）** 是一个面向游戏与移动应用内容运营场景的全栈项目。它将内容采集、分类审核、榜单、远程运营、用户账号、收藏与游戏库、客户端下载和 H5/APP 展示整合在一个仓库中。

本仓库按 **Full-stack / Monorepo / Game Content Platform** 类型开源，适合作为以下项目的参考实现：

- 游戏或应用内容聚合站；
- 带后台运营能力的下载与内容分发平台；
- RuoYi 二次开发项目；
- uni-app + Vue 3 多端客户端；
- 多来源采集、清洗、审核和发布系统。

> 本项目不提供任何商业游戏文件、破解内容、账号、Cookie、签名证书或生产密钥。部署者必须确保采集、展示和下载的内容具有合法授权。

## 项目预览

以下界面来自项目当前在线 H5 客户端，分别展示内容发现、排行榜和游戏详情等核心体验。

<table>
  <tr>
    <td align="center"><strong>首页与内容发现</strong></td>
    <td align="center"><strong>游戏排行榜</strong></td>
    <td align="center"><strong>详情与下载入口</strong></td>
  </tr>
  <tr>
    <td><img src="docs/images/h5-home.png" alt="果壳 GAME H5 首页" /></td>
    <td><img src="docs/images/h5-rankings.png" alt="果壳 GAME 游戏排行榜" /></td>
    <td><img src="docs/images/h5-detail.png" alt="果壳 GAME 游戏详情页" /></td>
  </tr>
</table>

在线体验：[guokeyx.com](https://guokeyx.com)

## 核心特点

- **内容运营闭环**：来源配置、单条/批量采集、草稿审核、分类、版本、资源、榜单和发布管理。
- **多端统一数据**：管理后台、H5 和 uni-app 客户端复用同一套 Spring Boot API。
- **用户能力完整**：注册登录、个人资料、收藏、游戏库、签到、消息、隐私设置和账号注销。
- **下载链路增强**：下载元数据、任务进度、暂停/继续/取消、安装/打开，以及可选网盘解析 sidecar。
- **远程运营配置**：APP 启动图、轮播图、公告、客户端版本、友情链接和下载策略可由后台管理。
- **真实运营指标**：访问统计、内容趋势、采集任务与失败原因、在线用户和后台仪表盘。
- **跨端客户端**：H5、Android APP 及 uni-app 支持的其他目标平台构建入口。
- **开源安全基线**：数据库密码、签名文件、Cookie、运行日志、备份和构建产物全部排除在 Git 历史之外。

## 功能模块

| 分区 | 主要能力 |
| --- | --- |
| 内容中心 | 游戏/应用、分类、版本、资源、截图、来源站点、批量采集、审核发布 |
| 排行与发现 | 排行榜、热门内容、分类发现、搜索、首页 Feed、每日内容 |
| 用户系统 | 注册登录、资料、头像、收藏、游戏库、签到、消息、隐私与安全 |
| 下载中心 | 下载元数据、下载策略、网盘解析、客户端更新、在线下载入口 |
| 远程运营 | 启动图、Banner、公告、友情链接、二维码、客户端版本 |
| 管理后台 | RuoYi 权限体系、菜单、角色、日志、任务、监控和业务管理页 |
| APP/H5 | 17 个 uni-app 页面、底部导航、主题、夜间模式和下载任务交互 |

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 后端 | Java 8、Spring Boot 2.5.15、Apache Shiro、MyBatis、Druid、Quartz、Swagger |
| 数据 | MySQL、Redis（RuoYi 可选能力）、SQL 版本化补丁 |
| 管理端 | RuoYi 4.8.3、Thymeleaf、Hplus/jQuery 体系 |
| H5 | 独立 H5 页面与后端静态资源发布 |
| 客户端 | uni-app、Vue 3、Vite 5、JavaScript、SCSS |
| 辅助工具 | Java 网盘解析 sidecar、.NET 8 夸克登录 Shell |
| 工程化 | Maven、npm、GitHub Actions、Python 仓库公开检查 |

## 架构概览

```mermaid
flowchart LR
    Admin["运营管理后台"] --> API["Spring Boot / RuoYi API"]
    H5["Web H5"] --> API
    App["uni-app / Android"] --> API
    API --> DB[("MySQL")]
    API --> Files["上传与静态资源"]
    API --> Sources["授权内容来源"]
    API --> Parser["可选网盘解析服务"]
    Parser --> LoginShell["可选登录 Shell"]
```

完整说明见 [架构文档](docs/ARCHITECTURE.md)。

## 仓库结构

```text
GuoKeGAME/
├─ 01_backend_admin_h5/
│  └─ backend/RuoYi/             Java 后端、RuoYi 管理端、H5 和辅助工具
├─ 02_app_hbuilder/
│  └─ GuoKeGAME/                 uni-app + Vue 3 客户端
├─ docs/                         公开架构、部署和路线图文档
├─ scripts/                      开源仓库检查脚本
└─ .github/                      CI、Issue 和 PR 模板
```

本地工作区中的备份、证书、Cookie、数据库密码、构建产物和运行日志不会进入仓库。

## 快速开始

### 1. 准备环境

- JDK 8；
- Maven 3.6+；
- MySQL 5.7/8.0；
- Node.js 18+ 与 npm；
- HBuilderX（仅原生 APP 调试/云打包需要）。

### 2. 初始化数据库

创建数据库后，先导入 RuoYi 基础 SQL，再按版本顺序执行 `guokegame_core_*.sql` 与 `guokegame_menus_*.sql`：

```text
01_backend_admin_h5/backend/RuoYi/sql/
```

### 3. 配置并启动后端

```powershell
cd 01_backend_admin_h5/backend/RuoYi
Copy-Item ruoyi-admin/src/main/resources/application-druid.example.yml `
  ruoyi-admin/src/main/resources/application-druid.yml

$env:GUOKE_DB_URL='jdbc:mysql://127.0.0.1:3306/guokegame?...'
$env:GUOKE_DB_USERNAME='guokegame'
$env:GUOKE_DB_PASSWORD='your-strong-password'

mvn -pl ruoyi-admin -am -DskipTests package
java -jar ruoyi-admin/target/ruoyi-admin.jar
```

默认服务端口为 `8081`。首次部署后请立即修改初始化管理员密码，并按生产要求关闭演示、Swagger 和不需要的管理入口。

### 4. 启动 uni-app H5

```powershell
cd 02_app_hbuilder/GuoKeGAME
Copy-Item .env.example .env.local
npm install
npm run dev:h5
```

生产构建：

```powershell
npm run build:h5
```

更完整的环境变量、Nginx、数据库和 APP 配置见 [部署指南](docs/DEPLOYMENT.md)。

## 开发节点

| 时间 | 阶段 | 状态 |
| --- | --- | --- |
| 2026-04 | RuoYi 业务扩展、内容模型、采集与后台管理 | 已完成基础版本 |
| 2026-06 | H5/APP 数据打通、账号、榜单、收藏、游戏库与下载任务 | 已完成主要链路 |
| 2026-07 | 多来源采集质量、下载解析、远程运营和部署稳定性 | 持续优化 |
| 2026-07-17 | 移除私有配置、补齐文档、CI 与社区规范 | 开源基线完成 |
| 后续 | 自动化测试、容器化、迁移脚本整理、可观测性 | 规划中 |

详细计划见 [路线图](docs/ROADMAP.md) 和 [变更日志](CHANGELOG.md)。

## 参与贡献

欢迎提交 Bug、文档、测试、适配和功能改进。请先阅读：

- [贡献指南](CONTRIBUTING.md)
- [行为准则](CODE_OF_CONDUCT.md)
- [安全策略](SECURITY.md)

提交内容不得包含第三方账号、Cookie、访问令牌、数据库备份、应用签名或未获授权的资源文件。

## 开源许可与声明

项目自有代码采用 [MIT License](LICENSE)。RuoYi、网盘解析服务及其他第三方组件保留各自许可证与版权，详见 [第三方声明](THIRD_PARTY_NOTICES.md)。

“果壳 GAME” 是社区项目。本仓库与任何游戏发行商、应用商店、网盘服务或内容站点不存在官方隶属或授权关系。所有商标、游戏截图、软件图标和内容数据归其各自权利人所有。
