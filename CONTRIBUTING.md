# Contributing to GuoKe GAME

感谢你参与果壳 GAME。为了让改动可审查、可部署且不会泄露本地环境信息，请遵循以下约定。

## 开始之前

1. 搜索现有 Issue，避免重复工作。
2. 较大功能先创建 Feature Request，说明用户场景、接口和数据迁移影响。
3. 安全问题不要公开提交 Issue，请按 `SECURITY.md` 报告。
4. 仅提交你有权公开的代码、图片、数据和文档。

## 本地开发

### 后端

```powershell
cd 01_backend_admin_h5/backend/RuoYi
Copy-Item ruoyi-admin/src/main/resources/application-druid.example.yml `
  ruoyi-admin/src/main/resources/application-druid.yml
mvn -pl ruoyi-admin -am -DskipTests package
```

### 客户端

```powershell
cd 02_app_hbuilder/GuoKeGAME
Copy-Item .env.example .env.local
npm install
npm run build:h5
```

### 公开内容检查

在提交前先暂存目标文件，然后运行：

```powershell
python scripts/verify_public_tree.py
```

## 分支与提交

- 功能分支：`feat/<short-name>`；
- 修复分支：`fix/<short-name>`；
- 文档分支：`docs/<short-name>`；
- 提交信息使用简洁的祈使句，并保持一次提交聚焦一个目的。

## Pull Request 要求

- 说明改动背景、实现方式和影响范围；
- 列出数据库迁移、配置变化和部署步骤；
- UI 改动提供 H5 与 APP 关键页面截图；
- API 改动同步更新客户端调用与文档；
- 采集规则改动说明来源合法性、失败降级和限速策略；
- 不提交 `application-druid.yml`、`.env.local`、Cookie、证书、备份、日志、APK/JAR 或构建目录。

## 数据库变更

- 新建独立、可重复审查的 SQL 补丁；
- 不修改已发布迁移来掩盖新变化；
- 不提交生产数据导出；
- 默认账号和示例数据必须明确标注，并提示部署后修改。

## 代码风格

- 遵循现有模块和命名方式，避免无关的大规模格式化；
- Java 代码保持 RuoYi 现有分层：Controller / Service / Mapper / Domain；
- Vue 页面优先复用 `services/`、`utils/` 和运行时配置；
- 错误信息应可操作，网络与采集功能必须提供超时和失败降级。

