# Deployment Guide

This guide intentionally uses placeholders. Do not copy production credentials
into the repository.

## 1. Prerequisites

- Linux or Windows server;
- JDK 8 and Maven 3.6+;
- MySQL 5.7 or 8.0;
- Node.js 18+ and npm;
- Nginx or another reverse proxy for production;
- a domain and TLS certificate;
- HBuilderX or DCloud packaging service for native APP releases.

## 2. Database

Create a dedicated database and least-privilege user:

```sql
CREATE DATABASE guokegame CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'guokegame'@'localhost' IDENTIFIED BY 'replace-with-a-strong-password';
GRANT ALL PRIVILEGES ON guokegame.* TO 'guokegame'@'localhost';
FLUSH PRIVILEGES;
```

Import the RuoYi base SQL and then apply GuoKe SQL files in version order. Back
up the database before applying a patch to an existing installation.

## 3. Backend configuration

Create the ignored runtime config:

```powershell
cd 01_backend_admin_h5/backend/RuoYi
Copy-Item ruoyi-admin/src/main/resources/application-druid.example.yml `
  ruoyi-admin/src/main/resources/application-druid.yml
```

Recommended environment variables:

| Variable | Purpose |
| --- | --- |
| `GUOKE_DB_URL` | MySQL JDBC URL |
| `GUOKE_DB_USERNAME` | Database user |
| `GUOKE_DB_PASSWORD` | Database password |
| `GUOKE_DRUID_USERNAME` | Druid console user |
| `GUOKE_DRUID_PASSWORD` | Druid console password |

Review `application.yml` before production. At minimum:

- set `ruoyi.demoEnabled` to `false`;
- enable the required CSRF/CORS strategy;
- disable Swagger when it is not needed;
- restrict or disable the Druid console;
- move uploads to a persistent directory;
- configure log rotation and avoid logging secrets.

Build and run:

```powershell
mvn -pl ruoyi-admin -am -DskipTests package
java -jar ruoyi-admin/target/ruoyi-admin.jar
```

Use a system service in production. Do not run the application as root.

## 4. H5 and uni-app

Create an ignored local environment file:

```powershell
cd 02_app_hbuilder/GuoKeGAME
Copy-Item .env.example .env.local
```

Set:

```dotenv
VITE_API_BASE_URL=https://your-domain.example/api
VITE_DEV_API_BASE_URL=http://127.0.0.1:8081/api
```

Build H5:

```powershell
npm ci
npm run build:h5
```

Publish the generated H5 directory behind Nginx. Route `/api/` to the Spring
Boot service and serve uploaded media from a controlled location.

## 5. Native APP

- Create your own Android application ID and signing key.
- Never reuse or commit the original workspace JKS files.
- Configure only the Android permissions required by your distribution build.
- Verify install, update, download, pause/resume and package-open flows on a
  real device.
- Publish a privacy policy that matches actual data collection and permissions.

## 6. Optional parser service

The parser sidecar runs separately from the main backend. Restrict it to a
private network or authenticated route. Generate your own TLS material or
terminate HTTPS at Nginx; do not store private keys in the source tree.

Cookie-backed integrations must use an account the operator is authorized to
use and must comply with provider terms.

## 7. Production checklist

- [ ] Database password and default admin password changed.
- [ ] Signing keys and TLS private keys are outside the repository.
- [ ] HTTPS enabled and HTTP redirected.
- [ ] CORS, CSRF, upload and proxy rules reviewed.
- [ ] Swagger/Druid/demo endpoints restricted.
- [ ] Backups tested and stored outside the web root.
- [ ] H5 routes and `/api` proxy verified.
- [ ] APP production API and update channel verified.
- [ ] Content sources and download rights reviewed.
- [ ] Logs contain no tokens, cookies or personal data.

