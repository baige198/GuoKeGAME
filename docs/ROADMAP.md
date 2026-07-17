# Roadmap

The roadmap reflects the state reviewed on **2026-07-17**. It is directional,
not a promise of release dates.

## Completed foundation

- RuoYi-based operator console and role/permission system;
- game/application content, category, version and resource models;
- single and batch scraping with source-specific normalization;
- ranking, banners, splash screens, notices and client version management;
- public H5 and uni-app client APIs;
- account, profile, favorites, library, check-in and messages;
- download metadata and native download task interactions;
- optional netdisk parser and login helper;
- open-source documentation, secret exclusions and repository CI.

## Near term

- [ ] Consolidate SQL migrations into a documented, deterministic order.
- [ ] Add service-level tests for authentication, content publishing and user library state.
- [ ] Add parser fixtures and regression tests for each supported source.
- [ ] Replace remaining historical single-file H5 code with maintainable modules.
- [ ] Add Docker Compose for MySQL, backend and optional parser development.
- [ ] Add API examples and an OpenAPI export suitable for client generation.

## Medium term

- [ ] Add idempotent scrape jobs, retry policies and per-source rate limits.
- [ ] Add object-storage abstraction and image processing queues.
- [ ] Improve audit logs for remote operations and download-policy changes.
- [ ] Add metrics, health dashboards and alerting hooks.
- [ ] Improve accessibility and responsive checks for H5 and APP pages.
- [ ] Add release automation for backend artifacts and H5 packages.

## Long term

- [ ] Modularize content, user, scraper and download domains.
- [ ] Support pluggable source adapters with explicit capability metadata.
- [ ] Add localization and region-specific content policy controls.
- [ ] Provide a documented upgrade path from Java 8 / Spring Boot 2.

## Non-goals

- distributing copyrighted games or commercial application packages;
- bypassing provider security, paywalls or access controls;
- bundling private cookies, API credentials or signing certificates;
- promising permanent compatibility with third-party page structures.

