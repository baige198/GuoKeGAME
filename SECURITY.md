# Security Policy

## Supported versions

安全修复优先应用于默认分支的最新代码。历史构建、私有部署脚本、APK/JAR 和本地备份不在公开支持范围内。

## Reporting a vulnerability

请不要在公开 Issue 中披露漏洞、凭据或可复现的攻击细节。

优先使用 GitHub 仓库 `Security` 页面中的 **Report a vulnerability** 私密报告入口。报告应包含：

- 受影响模块与版本；
- 复现步骤或最小 PoC；
- 影响范围；
- 建议修复或缓解措施；
- 是否已在其他渠道公开。

维护者会尽快确认报告，并在修复发布前协调披露时间。

## Secrets and private data

以下内容永远不应提交：

- 数据库、Redis、Druid 或服务器密码；
- Cookie、Token、API Key、OAuth 凭据；
- Android/iOS 签名证书和私钥；
- 用户数据、访问日志、数据库备份；
- 网盘账号登录态；
- 生产部署脚本中的 IP、SSH 密钥或控制面板信息。

如果凭据被提交，即使随后删除，也应立即吊销并轮换；仅从最新提交删除并不能清除 Git 历史。

