# 为 GuoKe GAME 做贡献

感谢你关注果壳 GAME。

## 开源初心

我把这个项目开源，不是因为它已经“完成”，而是因为我希望它在社区参与下继续变得更完整、更稳定、更优秀。一个内容平台真正的质量，来自长期积累：更清晰的数据模型、更可靠的采集适配、更流畅的 H5/APP 体验、更安全的部署方式，以及能够让后来者少走弯路的文档。

因此，无论你的贡献是一处 Bug 修复、一条测试、一个页面优化、一个合法来源适配器、一份部署说明，还是对架构方向的讨论，都有价值。我们希望通过公开、可审查的协作，让果壳 GAME 成为一个真正可学习、可扩展、可持续维护的开源项目。

## 开始之前

1. 搜索现有 Issue 和 Pull Request，避免重复工作；
2. 较大功能先创建 Feature Request，说明用户场景、方案、数据迁移和验收标准；
3. 安全漏洞不要公开披露，按 `SECURITY.md` 提交；
4. 只提交你有权公开的代码、图片、数据、文档和测试材料；
5. 不要把真实账号、Cookie、Token、邮箱、手机号、数据库备份或第三方受保护内容放入 Issue、日志或截图。

## 推荐贡献方向

- 后端业务、接口、数据一致性和性能改进；
- H5 PC/移动端、APP 和后台管理体验优化；
- 登录、内容、榜单、收藏、游戏库和下载链路测试；
- SQL 迁移、Docker、CI/CD、监控和部署工具；
- 合法合规的来源适配器、Fixture、限速和失败降级；
- 文档、示例、国际化、无障碍和安全基线；
- 内容域、APP 内容池和版本资源模型的统一。

## 本地开发

完整环境、SQL 顺序、路由和故障排查请先阅读 `docs/DEPLOYMENT.md`。

### 后端

```powershell
cd 01_backend_admin_h5/backend/RuoYi
Copy-Item ruoyi-admin/src/main/resources/application-druid.example.yml `
  ruoyi-admin/src/main/resources/application-druid.yml

$env:GUOKE_DB_URL='jdbc:mysql://127.0.0.1:3306/guokegame?...'
$env:GUOKE_DB_USERNAME='guokegame'
$env:GUOKE_DB_PASSWORD='local-password'

mvn -pl ruoyi-admin -am clean package -DskipTests
java -jar ruoyi-admin/target/ruoyi-admin.jar
```

`-am` 必须保留，确保 `ruoyi-system` 等依赖模块同步构建。

### uni-app 客户端

```powershell
cd 02_app_hbuilder/GuoKeGAME
Copy-Item .env.example .env.local
npm ci
npm run dev:h5
```

原生 APP 请使用 HBuilderX 运行。真机调试时，API 地址必须使用电脑局域网 IP，不能使用电脑的 `127.0.0.1`。

### 公开内容检查

```powershell
python scripts/verify_public_tree.py
```

该脚本不能替代人工审查。提交前仍需检查差异、截图、日志和新加入的二进制文件。

## 分支与提交

建议分支：

- 功能：`feat/<short-name>`；
- 修复：`fix/<short-name>`；
- 文档：`docs/<short-name>`；
- 重构：`refactor/<short-name>`；
- 测试：`test/<short-name>`。

提交要求：

- 使用简洁、明确的祈使句；
- 一次提交聚焦一个可解释的目的；
- 不进行与任务无关的大规模格式化；
- 数据库、接口和客户端改动尽量放在同一 Pull Request 中说明完整影响。

## Pull Request 要求

Pull Request 描述至少包含：

1. 要解决的问题和使用场景；
2. 主要实现方式和影响模块；
3. 数据库、环境变量或部署变化；
4. 已执行的测试和验证结果；
5. 风险、兼容性和回滚方式；
6. UI 改动对应的 H5 PC、H5 Mobile、APP 或后台截图；
7. 采集适配器改动的授权边界、限速、Fixture 和失败降级。

提交前确认：

- [ ] 后端使用 `mvn -pl ruoyi-admin -am ...` 构建通过；
- [ ] H5/APP 相关构建或冒烟验证通过；
- [ ] 受影响 SQL 在空库或升级测试库验证；
- [ ] `python scripts/verify_public_tree.py` 通过；
- [ ] 没有提交 `.env.local`、`application-druid.yml`、Cookie、证书、备份、日志、APK/JAR 或构建目录；
- [ ] 截图不包含真实邮箱、手机号、账号、Token、内网敏感信息或未授权内容；
- [ ] 文档已同步更新。

## 数据库变更

- 新功能使用独立、可审查的 SQL 补丁；
- 不修改已经发布的补丁来掩盖新变化；
- SQL 文件名应体现业务范围和顺序；
- 说明全新安装与已有数据库升级的不同步骤；
- 破坏性脚本必须在文件名和文档中明确标注；
- 不提交生产数据库导出、真实用户数据或来源站 Cookie；
- 默认账号和示例数据必须标注用途，并提醒部署后修改。

## 代码与架构约定

### Java / RuoYi

- 保持 Controller / Service / Mapper / Domain 分层；
- 客户端公开 API 放在 `controller/api`，运营管理入口放在 `controller/gk`；
- 后端授权必须是最终判断，不能信任客户端传来的用户状态；
- 网络、采集、图片代理和下载功能必须配置超时、校验和失败降级；
- 避免在日志中输出密码、Cookie、Token、完整个人信息和私有下载地址。

### Vue / uni-app

- API 调用优先放入 `src/services/`；
- 会话、请求和共享逻辑放入 `src/utils/`；
- 运行环境地址由 `src/config/runtime.js` 和 `.env.local` 管理；
- 页面必须覆盖加载、空数据、错误、未登录和弱网状态；
- 同时考虑 H5、Android 和 uni-app 其他平台的差异。

### H5 与后台

- 不在页面中硬编码生产域名、账号和私钥；
- 后台表格、导出和截图必须避免泄露个人数据；
- 内容字段和路由变化同步更新 APP 与公开 API；
- 新增运营配置时说明默认值、权限、审计和回滚方式。

## 采集适配器与内容来源规则

本项目中的采集逻辑和来源适配器仅用于学习、研究、技术交流和合法授权场景。贡献新的适配器时必须：

- 确认数据来源允许访问、测试或使用；
- 遵守网站服务条款、robots 规则和适用法律；
- 不绕过登录、付费墙、验证码、访问控制或安全机制；
- 不提交真实账号、Cookie、Token 或授权后内容；
- 使用脱敏、最小化的 HTML/JSON Fixture 编写测试；
- 提供限速、超时、重试、失败降级和来源变更说明；
- 只解析必要字段，不采集与功能无关的个人信息。

不接受以牟利传播、二次销售、倒卖、贩卖、侵权分发、破解或其他违法目的为目标的贡献。

## 贡献者行为与责任边界

任何贡献都必须符合 `CODE_OF_CONDUCT.md`，并尊重第三方许可证、著作权、商标权和个人信息权益。

提交者对自己提交的代码、数据、图片和文档拥有合法贡献权，并同意项目按仓库许可证分发可授权部分。游戏名称、截图、图标、商标、来源站内容和下载资源不会因为进入 Issue、Pull Request 或测试环境而自动获得 MIT 授权。

任何个人或组织基于本项目进行的部署、修改、内容采集、数据导入、传播、销售、商业经营或违法使用，均由实际行为人自行承担责任；在适用法律允许的范围内，与本开源作者及贡献者无关。
