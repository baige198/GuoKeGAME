# 果壳项目内置解析服务

这个目录下的 `netdisk-fast-download` 已作为果壳项目的独立 sidecar 服务保留。

## 本地启动

Windows:

```powershell
.\start-guoke-parser.ps1
```

Linux:

```bash
chmod +x ./start-guoke-parser.sh ./stop-guoke-parser.sh
./start-guoke-parser.sh
```

## 默认地址

- 服务地址: `http://127.0.0.1:6400`
- 解析接口: `http://127.0.0.1:6400/json/parser`
- 健康检查: `http://127.0.0.1:6400/health`

## 说明

- 当前集成主要为果壳 H5 详情页“在线下载”提供夸克解析能力。
- 夸克资源仍然需要有效登录态 Cookie 才能解析。
- 后台“下载策略 -> 夸克解析配置”已默认兼容这套本地解析服务。
