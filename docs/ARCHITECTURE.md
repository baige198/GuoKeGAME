# Architecture

## 1. System context

GuoKe GAME is a modular monorepo with one primary Spring Boot application and
multiple presentation or helper processes.

```mermaid
flowchart TB
    subgraph Clients["Client layer"]
        Admin["RuoYi admin UI"]
        H5["Game H5"]
        Uni["uni-app / Vue 3"]
    end

    subgraph Backend["Application layer"]
        Controllers["Admin + /api controllers"]
        Services["Business services"]
        Scrapers["Source adapters and normalization"]
        Downloads["Download policy and transfer services"]
    end

    subgraph Data["Data layer"]
        MySQL[("MySQL")]
        Storage["Upload / static storage"]
    end

    subgraph Optional["Optional integrations"]
        Parser["Netdisk parser sidecar"]
        LoginShell["Quark login shell"]
        Sources["Authorized content sources"]
    end

    Admin --> Controllers
    H5 --> Controllers
    Uni --> Controllers
    Controllers --> Services
    Services --> Scrapers
    Services --> Downloads
    Services --> MySQL
    Services --> Storage
    Scrapers --> Sources
    Downloads --> Parser
    Parser --> LoginShell
```

## 2. Backend modules

The backend follows the original RuoYi module boundaries:

- `ruoyi-admin`: application entry, admin controllers, public API controllers,
  templates and static assets;
- `ruoyi-framework`: security, Shiro, configuration and web infrastructure;
- `ruoyi-system`: GuoKe domain models, services, mappers and source adapters;
- `ruoyi-common`: shared utilities, constants and response types;
- `ruoyi-quartz`: scheduled tasks;
- `ruoyi-generator`: RuoYi code generation support.

GuoKe-specific controllers are grouped under `controller/api` for client APIs
and `controller/gk` for operator-facing administration.

## 3. Data flow

1. An operator configures a legal source and starts a single or batch scrape.
2. Source-specific parsing collects metadata, images and download information.
3. The service layer normalizes categories, validates required fields and saves
   drafts or published content.
4. Admin pages review content, versions, ranking entries and remote operation
   settings.
5. H5 and uni-app clients request the public `/api` endpoints.
6. User actions update favorites, library state, messages, check-in or download
   task metadata.

## 4. Client architecture

The uni-app project keeps API access in `src/services`, shared request/session
logic in `src/utils`, and deployment-specific URLs in `src/config/runtime.js`.

The current pages cover boot, home, rankings, library, profile, search, game
detail, authentication, settings and legal/about documents.

## 5. Optional tools

- `tools/netdisk-fast-download`: a separately runnable Java parser sidecar.
- `tools/quark-login-shell`: a small .NET 8 desktop helper for obtaining an
  authorized login state without embedding account credentials in the backend.

These tools are optional and should be deployed with strict access control.

## 6. Trust boundaries

- Public clients are untrusted; backend authorization must remain authoritative.
- Scraped HTML and remote URLs are untrusted input and require validation.
- Parser services and login helpers must never expose raw cookies to browsers.
- Uploaded files need type, size and path validation.
- Production TLS keys, signing keys and database credentials remain outside Git.

