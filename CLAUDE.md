# ShipFlow — Claude Code Guide

This file is the entry point for Claude Code (and any AI coding assistant) working on this repository.
Read it before touching any code.

---

## Current Milestone: v1.16.0 — "Time to Value"

**Current version**: v1.15.10 (released 2026-12-01)
**All PRs target**: `main` branch

> **Note on versioning**: v1.10.0 (wiki-linking, drag-and-drop task reordering, target-release for standalone tasks) was fully built and merged on 2026-07-14 but never actually tagged/released — work continued straight into the "Mobile PWA" sessions without cutting a release in between. v1.11.0's release absorbed that gap: the git tag jumps directly from v1.9.1 to v1.11.0. See `CHANGELOG.md`'s `[1.11.0]` entry for the full note. All three Mobile PWA sessions (S57 PWA shell/offline, S58 responsive audit, S59 Web Push + passkey auth) shipped as independent PRs — see the v1.11.0 session map below.

> **Note on the v1.13.0 release**: the S63/S64/S65 session map below is the planned milestone content, but the actual `v1.13.0` tag also bundles several unplanned fixes that landed in the same release-cutting session and were folded into the same version rather than each getting its own patch release: a sign-in activity audit trail, three public-hosting security hardening fixes (self-registration privilege escalation, default-admin resurrection, docker-compose port exposure), an opt-in gate for the login page's demo-credentials hint, a Retro Board merge-visibility/unmerge fix, and two integration bugs (an `ApiKeyService` NPE, a stale test mock) found only after all of the above were merged together and fixed directly on `main` via their own PR before tagging. See `CHANGELOG.md`'s `[1.13.0]` entry for the full detail on each.

> **Note on the v1.14.0 release and the resulting version shift (2026-09-09)**: v1.14.0 shipped its planned S66–S68 content (cycle-summary reliability, RAG hardening, unified prompt context) plus the open-core licensing addition (see the note below) — and then, in the same release-cutting session, absorbed an unplanned Scrum-parity feedback batch from a tester (Sara Jahani): terminology/mis-gating bug fixes, consistent back-navigation, per-tab project isolation, Scrum-native reports (burnup/sprint/release), an Active Sprint Board (Scrum previously had none), AI task-suggestion + Q&A parity for Scrum, a new Project Agreements feature, a design analysis for configurable methodology structure (not implemented — deferred), and a Task Test Cases panel fix. None of this was part of the planned S66–S68 scope, but rather than spin up a separate v1.14.x patch release for it (mirroring how v1.13.0's release-cutting session folded in its own unplanned fixes), it was folded into the same v1.14.0 tag. **Consequence**: this consumed the v1.14.0 version number for meaningfully more than its original planned scope, so every future milestone originally numbered v1.15.0–v1.20.0 in the Future milestones overview below is now v1.16.0–v1.21.0 — shifted up by one, with session numbering (S69 onward) unchanged. See `CHANGELOG.md`'s `[1.14.0]` entry for the full detail on each item.

ShipFlow is **methodology-agnostic** — supports Shape Up + Kanban + Scrum (v1.1.0 shipped). Competitor migration tooling (v1.2.0) shipped. MCP Server Admin & API Keys (v1.3.0) shipped. Enterprise Auth & UX Depth (v1.4.0) shipped. AI Copilot v2 — AI Pitch Writer, Retrospective Summarizer, Proactive Dashboard Insights (v1.5.0) shipped. MCP Ecosystem (v1.6.0) shipped. Workflow Automations — trigger/action engine, 20 templates, full UI (v1.7.0) shipped. Custom Fields & Advanced RBAC, Wiki / Docs Space, and pluggable Object Storage (v1.8.0) shipped. Production-Grade Self-Hosting — Helm chart, OpenTelemetry, Grafana, audit export, and air-gapped AI mode (v1.9.0) shipped. Wiki references (Pitch/Task links), drag-and-drop task reordering, and target-release for standalone tasks (v1.10.0) shipped. Mobile PWA — offline support, responsive audit, Web Push, passkey auth (v1.11.0) shipped. Plugin SDK completion, GitLab + Azure DevOps MCP client integrations (v1.12.0) shipped. Live Presence & Truth — SSE foundation rework, presence indicators + conflict-safe editing, public-page accuracy sweep, public-API hardening (v1.13.0) shipped. AI You Can Trust — cycle-summary reliability, RAG hardening, unified prompt context, open-core licensing, and an unplanned Scrum-parity feedback batch (v1.14.0) shipped. ShipFlow Agent — @mentionable AI teammate, agent actions via MCP write-tools, scheduled agent loops (v1.15.0) shipped. Next: Time to Value — templates, public share links, guest access (v1.16.0).

> **Note on the v1.15.0 release and undoing the version shift (2026-11-03)**: the ShipFlow Agent milestone (S69–S71) was planned and built under the label v1.16.0 (see the 2026-09-09 note above), but no release was ever cut as v1.15.0, so it shipped as **v1.15.0** and the shift was reversed: every later milestone moved back down by one (Time to Value v1.16.0, Dev Loop v1.17.0, Stakeholder View v1.18.0, Platform Trust v1.19.0, Knowledge & Docs Graph v1.20.0). Session numbers are unchanged. Commit/changelog text written before this date may still say "v1.16.0" for the agent work.

> **Note on the v1.14.0 licensing addition (2026-09-07)**: ShipFlow began moving to an open-core model mid-milestone — this public repository stays fully open source as the **Community Edition** (10-active-user / 5-enabled-automation caps), and an uploadable signed licence file unlocks commercial features and lifts those caps. This shipped as its own PR (`feat(license): licence keys, feature gating and Community Edition limits`), not one of the planned S66–S68 sessions, the same way v1.13.0's release-cutting session folded several unplanned fixes into that tag. No existing feature is gated behind a licence yet — this PR is plumbing only (`@RequiresLicensedFeature` + `LicenseFeatureAspect`, unused in production code). See `30-licensing.md` and the Architectural Decisions Log for the full contract.

> **Roadmap revision (2026-08-23)**: v1.13.0 was previously planned as "Collaborative Editing — real-time CRDT co-editing on pitches and retrospectives". A gap/market/competitor analysis re-scoped it: CRDT co-editing is a from-scratch multi-milestone build (no WebSocket transport, no CRDT library, pitches are plain Markdown textareas), no competitor's 2026 story is co-editing (Linear/Atlassian/Asana are all shipping **AI agents that do work inside the tool**), and adoption — not collaboration depth — is ShipFlow's bottleneck. The replacement v1.13–v1.21 roadmap (renumbered 2026-09-09, see the versioning note above) is in the Future milestones overview below; full CRDT co-editing survives only as a demand-gated wiki-only slot in the final Knowledge & Docs Graph milestone (BlockNote's first-party Yjs path). See `ROADMAP.md` and the plan file `~/.claude/plans/i-blive-the-plan-velvety-river.md` for the full rationale.

### v1.3.0 session map

| Session | Task | Status |
|---------|------|--------|
| S31 | MCP server admin toggle + API key management UI — DB-backed runtime toggle, write-tools toggle, API key CRUD with scopes/expiry, admin oversight | ✅ done |

### v1.2.0 session map

| Session | Task | Status |
|---------|------|--------|
| S27 | CSV import backend — `ImportJob` entity, `CsvImportService` (Jira/Linear/Asana/Generic), `ImportController` | ✅ done |
| S28 | CSV import frontend — stepper UI (Upload → Preview → Done), import history page | ✅ done |
| S29 | Linear API import — OAuth2 flow, GraphQL fetch of issues/cycles/projects | ✅ done |
| S30 | Jira API import — Atlassian OAuth 2.0 (3LO), REST API fetch of issues/sprints/epics | ✅ done |

### v0.8.0 session map (sessions S01–S13)

| Session | Task | Status |
|---------|------|--------|
| S01 | Public roadmap page (`/roadmap`) | ✅ done |
| S02 | Demo seed data refresh | ✅ done |
| S03 | Version alignment (pom.xml 0.8.0, java 21, CORS fix) | ✅ done |
| S04 | Spring Boot upgrade 3.2.1 → 3.4.x | ✅ done |
| S05 | Rate limiting (Bucket4j) + CSP headers + startup secret validation | ✅ done |
| S06 | Docker GHCR CI/CD + React.lazy code splitting | ✅ done |
| S07 | File attachments on tasks — backend | ✅ done |
| S08 | File attachments on tasks — frontend | ✅ done |
| S09 | Bulk task operations — backend | ✅ done |
| S10 | Bulk task operations — frontend | ✅ done |
| S11 | @mention triggers notification | ✅ done |
| S12 | CSV export for task backlog | ✅ done |
| S13 | Interactive onboarding tour (wire TourContext + driver.js) | ✅ done |
| S13.1 | Q&A / RAG hardening — entity disambiguation, multi-turn memory, cache isolation | ✅ done |

**v0.8.0 released: 2026-04-05** ✅

### v0.9.0 session map (sessions S14–S26)

| Session | Task | Status |
|---------|------|--------|
| S14 | Saved Filter Views — backend | ✅ done |
| S15 | Saved Filter Views — frontend | ✅ done |
| S16 | Real-time notifications via SSE | ✅ done |
| S17 | Email notifications (SMTP) | ✅ done |
| S18 | MCP Phase 2 write tools | ✅ done |
| S19 | Playwright E2E — auth flow | ✅ done |
| S20 | Playwright E2E — project management flow | ✅ done |
| S21 | Playwright E2E — pitch lifecycle | ✅ done |
| S22 | Playwright E2E — hill chart | ✅ done |
| S23 | Playwright E2E — task management | ✅ done |
| S24 | BacklogPage decomposition | ✅ done |
| S25 | OrganizationSettings decomposition | ✅ done |
| S26 | PitchDetail decomposition | ✅ done |

**v0.9.0 released: 2026-04-14** ✅

### v1.4.0 session map

| Session | Task | Status |
|---------|------|--------|
| S32 | SSO backend — Spring Security SAML2 + OIDC, IdentityProvider entity, Flyway migration | ✅ done |
| S33 | SSO frontend — identity provider config UI in Org Settings, SSO enforcement toggle, login page SSO button | ✅ done |
| S34 | SCIM 2.0 user provisioning — backend endpoint + frontend toggle | ✅ done |
| S35 | Roadmap interactivity — drag-to-move/resize Gantt bars, date range validation, progress indicators | ✅ done |
| S36 | UX polish — inline pitch title editing, retrospective templates (Went Well/Improve/Action Items), i18n interpolation sweep | ✅ done |
| S37 | Navigation hardening — deep-link routing for all sidebar routes, keyboard shortcut cheat sheet overlay | ✅ done |

**v1.4.0 released: 2026-06-07** ✅

### v1.5.0 session map

| Session | Task | Status |
|---------|------|--------|
| S38 | AI Pitch Writer — LLM-powered Shape Up pitch draft from one-sentence problem description, pre-fills pitch form | ✅ done |
| S39 | Retrospective Summarizer — AI-generated cycle retro summary, template fallback, RetroSummaryPanel below board | ✅ done |
| S40 | Proactive Dashboard Insights — DashboardInsightsPanel (overdue pitches, at-risk cycles, scope creep, velocity), Redis cache | ✅ done |

**v1.5.0 released: 2026-06-07** ✅

### v1.6.0 session map

| Session | Task | Status |
|---------|------|--------|
| S41 | Agentic MCP write tools — `update_task` + `update_pitch` (PATCH-semantic full-field MCP write tools) | ✅ done |
| S42 | Plugin SDK — Maven archetype, plugin registry, first-party plugin scaffold | ✅ done |
| S43 | Notion / Confluence MCP clients — read design docs and meeting notes into AI context | ✅ done |
| S44 | Rich link preview (OG metadata) — server-rendered `og:title`/`og:description` for task/pitch/cycle URLs so shared links show meaningful previews in Slack, iMessage, etc. | ✅ done |

**v1.6.0 released: 2026-06-15** ✅

### v1.7.0 session map

| Session | Task | Status |
|---------|------|--------|
| S45 | Workflow Automations backend — TriggerType/ActionType enums, WorkflowAutomation/Template/Execution entities, engine, event listener, action dispatcher, 20 SQL-seeded templates | ✅ done |
| S46 | Shape Up triggers & REST API — HILL_CHART_MOVED, APPETITE_EXCEEDED, SCOPE_CREEP_DETECTED, BETTING_TABLE_LOCKED triggers; WorkflowAutomationController (10 endpoints) | ✅ done |
| S47 | Automations UI — AutomationsPage (Rules + History tabs), AutomationRuleForm, AutomationTemplateGallery, AutomationExecutionLog, sidebar nav, i18n | ✅ done |

**v1.7.0 released: 2026-06-16** ✅

### v1.9.0 session map (shipped)

| Session | Task | Status |
|---------|------|--------|
| S54 | Observability backend — `micrometer-registry-prometheus` + `/actuator/prometheus`, OpenTelemetry OTLP tracing (env-gated), native Spring Boot 3.4 structured JSON logging (`LOG_FORMAT`) with traceId/spanId | ✅ done |
| S55 | Helm chart (`charts/shipflow`) + monitoring stack — Deployment/Service/Ingress/ConfigMap/Secret/HPA/ServiceMonitor; `docker-compose.monitoring.yml` with Prometheus + pre-provisioned Grafana dashboard | ✅ done |
| S56 | Audit export — `GET /api/audit/export` (admin-only, CSV/JSON, entity-type + date-range filter) reusing the `csvEscape` pattern; Org-Settings UI | ✅ done |

### v1.11.0 session map (shipped 2026-07-28)

| Session | Task | Status |
|---------|------|--------|
| S57 | PWA shell + offline support — installable web app manifest (via `vite-plugin-pwa`, `injectManifest` strategy), custom service worker (`frontend/src/sw.ts`) with network-first API/navigation caching and Workbox background sync for queued offline writes, offline banner + sync-complete toast. See `PWA_GUIDE.md`. | ✅ done |
| S58 | Responsive-layout audit across all pages (boards, pitches, hill charts, wiki) — fixed real mobile overflow bugs in the Backlog bulk-action toolbar, Wiki page-tree sidebar/modals, a stat grid, and a task-detail action row, plus a shared `AlertDialog` mobile-margin gap found along the way | ✅ done |
| S59 | Web Push notifications (VAPID via `nl.martijndwars:web-push`) + WebAuthn passkey sign-in (`webauthn4j`) — username-first passkey login issuing the same JWT as password login, self-service passkey management, push subscription + preference toggle on Profile. See `PWA_GUIDE.md`. | ✅ done |

### v1.12.0 session map (shipped 2026-08-20)

| Session | Task | Status |
|---------|------|--------|
| S60 | Plugin SDK completion — real `shipflow-plugin-api` Maven module (`plugin-sdk/shipflow-plugin-api`, moved out of `backend`, aggregated via a new root `pom.xml` reactor; `backend` depends on it as a regular module dependency) and a real `shipflow-plugin-archetype` module (`mvn archetype:generate` verified end-to-end against a scratch project). Corrected `plugin-sdk/README.md`'s and the `12-plugins-mcp.md` help guide's inaccurate "drop a JAR into `plugins/`" runtime-loading claim — plugins still compile into the app as Spring beans (no dynamic runtime loading; out of scope). The admin plugin catalog UI (Organization Settings → Plugins) already existed from v1.6.0/S42 and needed no changes. | ✅ done |
| S61 | GitLab MCP client provider — `GitLabMcpConfig` in `McpConfig` (`MCP_GITLAB_ENABLED`/`MCP_GITLAB_SERVER_URL`); `GitLabMcpProvider implements McpClientService` calling GitLab's REST API v4 directly (`{instance}/api/v4/...`, self-hosted-friendly) rather than a JSON-RPC `tools/call` MCP server — GitLab has no equally ubiquitous MCP-server reference implementation to target, unlike GitHub; PAT auth via GitLab's `PRIVATE-TOKEN` header, token stored via the existing org-settings integration-secret convention (`gitlabAccessToken`, write-only). Automatically enforced by `AirGappedModeValidator`/reported by `SystemStatusService` via their existing `List<McpClientService>` injection; not yet wired into `WiseArchitectureService`'s GitHub-entity-coupled repository scanning (follow-up). | ✅ done |
| S62 | Azure DevOps MCP client provider — `AzureDevOpsMcpConfig` + `AzureDevOpsMcpProvider implements McpClientService`, targeting Azure DevOps REST API 7.1 (Git Items API for list/read, optional Code Search extension for search with a client-side-filtered-listing fallback), PAT via HTTP Basic auth (empty username), registered as a plain `@Service` bean picked up by the existing generic `List<McpClientService>` consumers (not wired into Wise Architecture, which is GitHub/Figma-specific) | ✅ done |

### v1.13.0 session map (shipped 2026-09-06)

| Session | Task | Status |
|---------|------|--------|
| S63 | SSE foundation rework — `NotificationSseManager` reworked to a `Set<SseEmitter>` per user (a second tab/device no longer evicts the first) with Redis pub/sub fan-out (`SseRedisConfig`, `shipflow:sse:notifications`) so delivery works correctly in a multi-replica deployment; `useNotificationStream` reconnect now backs off exponentially with jitter and re-reads the auth token per attempt instead of a flat 5s retry with a stale token | ✅ done |
| S64 | Live presence indicators + conflict-safe editing — presence avatar stack (Redis-backed, ephemeral) on Pitch/Retro/Wiki via the S63 SSE transport; `Pitch`/`RetroItem`/`WikiPage` gain a JPA `@Version` column, updates carry `expectedVersion`, a mismatch returns 409 resolved by a keep-mine/discard-and-reload dialog instead of silent last-write-wins; Pitch/Wiki live-refresh for current viewers on save | ✅ done |
| S65 | Public-page truth sweep (a handful of stale dates/missing entries on `ReleaseNotes.tsx`/`PublicRoadmap.tsx`, not the sprawling rewrite the task name implies — `ROADMAP.md`/`COMPETITOR_ANALYSIS.md` were already accurate) + `/api/v1/public/**` hardening: API keys can now be restricted to one project (`ApiKey.restrictedToProjectId`, enforced by `PublicApiAuthorizationService`), and the prefix gained its own rate-limit bucket where it previously had none | ✅ done |

### v1.14.0 session map (shipped 2026-09-09)

| Session | Task | Status |
|---------|------|--------|
| S66 | Cycle-summary reliability — no hallucinated/conversational persistence, invalidation | ✅ done |
| S67 | RAG hardening — structured cycle context in Q&A widget, honest confidence, help-guide indexing | ✅ done |
| S68 | Unified prompt context — `ProjectSnapshotService` into Risk Advisor/Q&A/Test Gen, per-feature model config, fix dead Create-Selected | ✅ done |
| — | **Out-of-plan**: open-core licensing (licence keys, `@RequiresLicensedFeature` gating plumbing, Community Edition user/automation limits) — see the licensing note above | ✅ done |
| — | **Out-of-plan, unplanned Scrum-parity feedback batch** (tester Sara Jahani) — see the versioning note above and `CHANGELOG.md`'s `[1.14.0]` entry for full detail: Scrum terminology/mis-gating bug fixes, consistent back-navigation + per-tab project isolation, Scrum-native reports (burnup/sprint/release), Active Sprint Board (Scrum previously had none), AI task-suggestion + Q&A parity for Scrum, Project Agreements feature, configurable-methodology-structure design analysis (not implemented, deferred), Task Test Cases panel fix | ✅ done |

### v1.15.0 session map (shipped 2026-11-03)

| Session | Task | Status |
|---------|------|--------|
| S69 | `@ShipFlow` mentionable agent in comment threads — `AgentMentionedEvent` → `AgentMentionListener` → `AgentReplyService`; inactive `shipflow-agent` user (no seat, no login); answers as the requester (project/wiki access check + `SecurityDocumentFilter`); read-only; AI badge + thinking indicator in `Comments.tsx`; help guide `32-shipflow-agent.md` | ✅ done |
| S70 | Agent actions via the existing MCP write-tool layer, propose→confirm (`AgentActionService` → `McpToolDispatcher.executeWriteToolAs`, allow-list in `AgentActionCatalog`, table `agent_action_proposals`, Apply/Dismiss in `AgentProposals.tsx`); plus `projectId` in knowledge-chunk metadata (`KnowledgeProjectResolver`) so `SecurityDocumentFilter` can scope RAG by project — **new chunks only**, existing ones are not relabelled | ✅ done |
| S71 | Agent loops as Workflow Automation action types (`AGENT_STANDUP_DIGEST` / `AGENT_CYCLE_HEALTH_CHECK` / `AGENT_BETTING_PREP`) on a new `SCHEDULE` trigger: `WorkflowSchedule` + `WorkflowScheduler` (claimed via `next_run_at`, multi-replica safe), `service/agent/loop/*` (builders, `AgentLoopNarrator`, `AgentLoopDelivery`), preview + run-now endpoints, schedule/agent sections in the rule form; help guide `33-agent-loops.md`. **All three ShipFlow Agent sessions (S69–S71) are done and shipped as v1.15.0.** | ✅ done |

### v1.16.0 session map (built 2026-12-14, not yet released)

| Session | Task | Status |
|---------|------|--------|
| S72 | Project/pitch templates and clone project | ✅ built |
| S73 | Public read-only share links (pitch, hill chart, roadmap) | ✅ built |
| S74 | Guest access: one project, guest portal, deny-by-default filter | ✅ built |

### Future milestones overview

> **Renumbered 2026-09-09** — see the versioning note above. Session numbers (S69 onward) are unchanged; only the version label each range ships under moved up by one.

| Version | Theme | Sessions |
|---------|-------|----------|
| v1.8.0 ✅ shipped 2026-06-27 | Custom Fields & Advanced RBAC + Wiki / Docs Space + pluggable Object Storage — custom fields on tasks/pitches, project-level permissions, built-in wiki, attachment storage (LOCAL_FS/S3/MinIO) | S48–S53 |
| v1.9.0 ✅ shipped 2026-07-01 | Production-Grade Self-Hosting — Helm chart, OpenTelemetry, Grafana, audit export | S54–S56 |
| v1.10.0 ✅ shipped (untagged; absorbed into v1.11.0) | Wiki references (Pitch/Task links), drag-and-drop task reordering, target-release for standalone tasks — interim session-driven release, not part of the planned milestone sequence | — |
| v1.11.0 ✅ shipped 2026-07-28 | Mobile PWA — offline support, responsive audit, Web Push, passkey auth | S57–S59 |
| v1.12.0 ✅ shipped 2026-08-20 | Plugin SDK completion tooling (`shipflow-plugin-api`/`shipflow-plugin-archetype`), GitLab + Azure DevOps MCP client integrations (originally announced as "Plugin Marketplace" — no marketplace registry was built, only the SDK/archetype) | S60–S62 |
| v1.13.0 ✅ shipped 2026-09-06 | Live Presence & Truth — SSE foundation rework (Redis pub/sub fan-out for `NotificationSseManager`, multi-emitter-per-user, `useNotificationStream` reconnect fix), presence indicators + optimistic-lock conflict dialogs on pitch/retro/wiki + live refresh, public-page truth sweep + `/api/v1/public/**` hardening. See the v1.13.0 session map above for the S63–S65 breakdown and the versioning note above for the additional unplanned fixes bundled into this tag | S63–S65 |
| v1.14.0 ✅ shipped 2026-09-09 | AI You Can Trust — cycle-summary reliability, RAG hardening, unified prompt context (S66–S68), plus open-core licensing and an unplanned Scrum-parity feedback batch bundled into the same tag. See the v1.14.0 session map above and the versioning note above for the full breakdown | S66–S68 |
| v1.15.0 ✅ shipped 2026-11-03 | **ShipFlow Agent** (flagship) — S69: @mentionable agent in comment threads (RAG + structured context, RBAC-scoped agent identity); S70: agent actions via existing MCP write-tool layer with propose→confirm; S71: agent loops (standup digest to Slack/Teams, cycle-health check, betting-table prep) as Workflow Automation action types. Unique wedge: runs fully self-hosted/air-gapped via Ollama | S69–S71 |
| v1.16.0 (current) | Time to Value — S72: project/pitch templates + clone project; S73: tokenized public share links (pitch, hill chart, roadmap; revocable, noindex); S74: guest access (single-project external stakeholders) | S72–S74 |
| v1.17.0 | Dev Loop — S75: GitHub Issues two-way sync; S76: branch/PR status automation (branch→In Progress, PR→In Review, merge→Done); S77: GitLab repo parity (`GitLabRepository` entity, repo picker, Wise Architecture wiring) + Org-Settings tab for GitLab/ADO tokens | S75–S77 |
| v1.18.0 | Stakeholder View — S78: cross-project portfolio rollup + velocity/appetite-accuracy trends; S79: capacity & timesheet rollups over existing `WorkLog` data; S80: goals (OKR-lite) linked to Initiatives/Pitches | S78–S80 |
| v1.19.0 | Platform Trust — S81: OAuth 2.0 for MCP (GAP 11, plan in `MCP_SERVER_MILESTONE.md`); S82: credential encryption at rest (AES-GCM `AttributeConverter` over isolated secret columns); S83: MCP completeness (prompt templates, resource URIs, missing tools) | S81–S83 |
| v1.20.0 | Knowledge & Docs Graph — S84–S85: Knowledge Center providers (GitHub, Confluence, Notion, Google Drive — SPI ready); S86: wiki-only co-editing via BlockNote's first-party Yjs path, **demand-gated** (skip if still no multi-user usage) | S84–S86 |

Dropped / not scheduled: full CRDT co-editing on pitches & retros (no document model, no demand evidence — revisit only after the v1.20 gate), plugin dynamic runtime loading / marketplace registry (sandboxing risk, deliberately out of scope), native app-store mobile app (PWA holds).

Full session prompts (S01–S29 through v1.0.0) are in:
`/Users/farzad/.claude/plans/smooth-shimmying-catmull.md`

### Mandatory end-of-session checklist
Every session must complete ALL of these before creating the PR:

1. Add entry to `CHANGELOG.md` under `[Unreleased]`
2. Update `README.md` if user-visible feature added — **refresh screenshots if UI changed**
3. Update `COMPETITOR_ANALYSIS.md` if this closes a gap vs Linear/Jira/Asana
4. Add highlight card to `frontend/src/pages/ReleaseNotes.tsx`
5. Update relevant `*_GUIDE.md` or `CLAUDE.md` if a new repeatable pattern was introduced
6. Add i18n keys to **both** `en.json` AND `fa.json`
7. Write unit or integration tests (JaCoCo gate: ≥ 50% line coverage — see the v1.13.1 note in the Architectural Decisions Log before assuming "80%"). **The full suite must be at 0 failures** — if your change breaks existing tests (e.g. serialization format change, renamed field), fix those tests in the same commit before pushing.
8. Update `SampleDataInitializer.java` with demo data for the new feature
9. **If UI layout changed**: verify onboarding tour step selectors in `frontend/src/contexts/TourContext.tsx` still target correct elements. Update both the selector and the **Step Inventory** table in `TOUR_GUIDE.md`. See `TOUR_GUIDE.md` for the full maintenance contract.
10. **Help & Guides — mandatory for every new user-facing feature**: add or update a guide in `backend/src/main/resources/knowledgebase/help-guides/`. Name it `{NN}-{feature}.md` (next sequential number). The file is auto-loaded by `HelpGuideAIService` at startup — no registration needed. If an existing feature's UI changed, update the relevant existing guide. **A feature without a help guide is incomplete.**
11. **If in-app help guides reference changed UI**: update the relevant help guide content
12. **Keep public pages in sync** — `ReleaseNotes.tsx` (`/releases`) and `PublicRoadmap.tsx` (`/public-roadmap`) must always match each other. Any feature added to one must appear in the other. Version cards, item titles, descriptions, and milestone status ("upcoming" / "in-progress" / "planned") must be identical across both pages. See the [Public Pages Alignment rule](#public-pages-alignment) below.
13. Create PR targeting `main` using `feat/fix/chore/refactor/test/docs` prefix

---

## Public Pages Alignment

> **Rule**: `ReleaseNotes.tsx` and `PublicRoadmap.tsx` are two views of the same truth. They must always be in sync.

### The two pages

| Page | Route | Audience | File |
|------|-------|----------|------|
| Release Notes | `/releases` | Anyone — changelog-style list, newest first | `frontend/src/pages/ReleaseNotes.tsx` |
| Public Roadmap | `/public-roadmap` | Anyone — phase view with "in-progress / planned / future" | `frontend/src/pages/PublicRoadmap.tsx` (i18n keys in `en.json` / `fa.json`) |

### What must match between them

1. **Every version milestone** must appear in both pages (e.g. if v1.0.0-rc1 is a card in ReleaseNotes, it must be a phase in PublicRoadmap and vice-versa).
2. **Item titles** for each milestone must be the same (or differ only in phrasing, never in substance).
3. **Item count** should be the same for a given milestone — don't add an item to one page and forget the other.
4. **Milestone status** must be consistent: if a version is marked `upcoming: true` in ReleaseNotes it must be `'in-progress'` or `'planned'` in PublicRoadmap's `upcomingPhases` array, not in `recentlyShipped`.
5. **Newly shipped versions** move from "upcoming/in-progress" to the "recently shipped" section in PublicRoadmap and lose the `upcoming: true` flag in ReleaseNotes — both changes in the same PR.

### When releasing a new version

Run this sub-checklist **in addition to** the main end-of-session checklist:

- [ ] Move the version card in **ReleaseNotes.tsx**: remove `upcoming: true`, set `date` to the real release date (e.g. `'April 19, 2026'`).
- [ ] Move the version in **PublicRoadmap.tsx**: remove from `upcomingPhases`, add to `recentlyShipped` with all highlights.
- [ ] Update the i18n `shipped*` keys in **`en.json`** and **`fa.json`** with the correct title and item descriptions.
- [ ] Verify the hero badge in ReleaseNotes now shows the new version as "Latest".
- [ ] Verify the "In Progress" card in PublicRoadmap now points to the next milestone.

### When adding a feature mid-milestone

- Add it to the **current milestone's** highlights in both pages (same session, same PR).
- If the feature uses i18n keys (PublicRoadmap), add the corresponding hardcoded text in ReleaseNotes to match.

---

## What is ShipFlow?

ShipFlow is a full-stack project management platform built around the **Shape Up** methodology by Basecamp.
It supports dual project modes (Shape Up + Kanban), AI-powered features, multi-source MCP integrations, and
enterprise-grade RBAC.

- **Live demo**: https://shipflow.dev
- **Stack**: Spring Boot 3.2.1 (Java 21) + React 18 (TypeScript) + PostgreSQL + Redis

---

## Repository Layout

```
shipflow/
├── backend/          # Spring Boot API (Maven)
│   └── src/main/java/com/github/farzadsedaghatbin/shipflow/
│       ├── controller/   # 65 REST controllers
│       ├── service/      # 86 business-logic services
│       ├── entity/       # 63 JPA entities
│       ├── repository/   # 60+ Spring Data repositories
│       ├── dto/          # request/response DTOs per feature
│       ├── config/       # Spring configs (LLM, Redis, Security…)
│       ├── security/     # JWT + RBAC
│       └── service/mcp/  # MCP client providers (GitHub, Figma)
├── frontend/         # React + Vite + TypeScript
│   └── src/
│       ├── pages/        # 65 page components
│       ├── components/   # 108+ reusable components
│       ├── services/     # API client layer
│       ├── hooks/        # Custom React hooks
│       └── contexts/     # React context providers
├── scripts/          # Utility / generation scripts
├── .github/          # CI workflows + PR/issue templates
└── *.md              # Architecture docs (read these first!)
```

---

## Key Architecture Docs

| File | Topic |
|------|-------|
| `WISE_ARCHITECTURE.md` | AI-powered tech advice feature |
| `RAG_ARCHITECTURE.md` | Retrieval-Augmented Generation + vector stores |
| `PROJECT_TYPE_ARCHITECTURE.md` | Shape Up vs Kanban dual-mode |
| `REDIS_CONFIGURATION_GUIDE.md` | Caching strategy |
| `GITHUB_INTEGRATION_GUIDE.md` | GitHub OAuth + webhooks |
| `PERMISSION_MATRIX.md` | RBAC roles and permissions |
| `ENVIRONMENT_SETUP.md` | Local dev setup |
| `PWA_GUIDE.md` | Service worker, offline caching, background sync (v1.11.0 Mobile PWA) |
| `SEO_GUIDE.md` | Public-page indexing — `useSeo` hook, robots policy, generated sitemap, blog posts |
| `MCP_SERVER_MILESTONE.md` | **Next milestone: ShipFlow as MCP Server** |

---

## Development Setup

### Prerequisites

- Java 21 (Temurin recommended)
- Node 18 LTS
- Docker (PostgreSQL + Redis via `docker compose`)
- Maven 3.9+

### Quick Start

```bash
# 1. Start infrastructure
docker compose up -d   # PostgreSQL + Redis

# 2. Backend
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev

# 3. Frontend
cd frontend
npm install
npm run dev
```

Backend runs on **http://localhost:8080**
Frontend runs on **http://localhost:3000**
Swagger UI: **http://localhost:8080/swagger-ui.html**

### Environment Variables (dev profile)

```bash
# Database (matches docker-compose defaults)
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/shipflowdb
SPRING_DATASOURCE_USERNAME=shipflow
SPRING_DATASOURCE_PASSWORD=shipflow_secret

# Redis
SPRING_DATA_REDIS_HOST=localhost
SPRING_DATA_REDIS_PORT=6379
SPRING_DATA_REDIS_PASSWORD=changeme

# JWT (configured via app.jwt.secret in application.properties)
APP_JWT_SECRET=your-dev-secret

# LLM (pick one)
OLLAMA_BASE_URL=http://localhost:11434          # local
OPENAI_API_KEY=sk-...                          # OpenAI

# MCP clients (optional)
MCP_GITHUB_ENABLED=true
MCP_GITHUB_SERVER_URL=http://localhost:3000
MCP_FIGMA_ENABLED=true
MCP_FIGMA_SERVER_URL=http://localhost:3001
MCP_GITLAB_ENABLED=true
MCP_GITLAB_SERVER_URL=https://gitlab.com   # or your self-hosted instance
```

---

## Build & Test

```bash
# Backend
cd backend
./mvnw verify                  # compile + test + coverage
./mvnw spotless:check          # lint (must pass before commit)
./mvnw spotless:apply          # auto-fix formatting

# Frontend
cd frontend
npm test                       # Vitest unit tests
npm run build                  # production build
npm run storybook              # component explorer
```

**Coverage gate**: 50% line coverage enforced by JaCoCo (lowered from a documented-but-never-actually-enforced 80% in v1.13.1 — see the Architectural Decisions Log). Tests must pass before any PR is merged.

> **100% pass rule**: The full test suite must be at 0 failures before every commit. If an infrastructure change (e.g. adding `@EnableSpringDataWebSupport`, changing a serialization mode, renaming a field) causes existing tests to fail, fix the tests in the same PR — never leave known failures in the suite. `./mvnw verify` must exit with `BUILD SUCCESS` and `Failures: 0, Errors: 0`.

---

## Coding Conventions

### Backend (Java)

- **Formatting**: Spotless (Eclipse formatter — see `backend/pom.xml`). Run `./mvnw spotless:apply` before committing.
- **Layering**: Controller → Service → Repository. Never skip layers.
- **DTOs**: Always use DTOs at the controller boundary. Never expose entities directly.
- **Caching**: Use `@Cacheable` / `@CacheEvict` from Spring Cache. Redis is the production store.
- **Events**: Use Spring `ApplicationEventPublisher` for cross-cutting side effects. **A listener that reads an entity the publisher just created/updated MUST use `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Transactional(propagation = REQUIRES_NEW)`, never a plain `@EventListener`.** Publishers fire events *inside* their `@Transactional` method, so an `@Async @EventListener` runs before the row commits and its `findById` returns empty — the work is silently skipped (see the wiki-page-not-ingested bug). AFTER_COMMIT guarantees the row is visible; because there is no transaction to join after commit, the listener must open its own (`REQUIRES_NEW`) — a plain `@Transactional` fails at startup. Reference: `WikiKnowledgeListener` and `ScopeProgressListener`.
- **Soft delete**: Use logical deletion (`deletedAt` timestamp). Never hard-delete user data.
- **Auditing**: Hibernate Envers is enabled. Entity changes are versioned automatically.
- **LLM calls**: Route through the pluggable LLM provider system in `service/llm/`. Never call HTTP directly.
- **Vector stores**: Route through `service/vectorstore/`. Supports Qdrant, ChromaDB, In-Memory.

### Frontend (TypeScript / React)

- **State**: React Query for server state, React Context for global UI state.
- **Forms**: React Hook Form + Zod validation.
- **Styling**: Tailwind CSS 4 utility classes.
- **Components**: Radix UI primitives. Keep components in `components/`, pages in `pages/`.
- **i18n**: All user-facing strings go through `i18next`. Add keys to `src/i18n/`.
- **API calls**: Use the typed service files in `services/`. Never use `fetch` directly in components.

---

## RBAC — Roles at a Glance

| Role | Capabilities |
|------|-------------|
| `ADMIN` | Full system access — can manage users, settings, and permissions |
| `MANAGER` | Can manage cycles, pitches, teams, and approve bets |
| `MEMBER` | Can create/update own work, contribute to pitches and tasks |
| `READONLY` | Read-only access across all resources |

See `PERMISSION_MATRIX.md` for the full matrix.

---

## Database Migrations

- Managed by **Flyway**. Files live in `backend/src/main/resources/db/migration/`.
- Naming conventions (do **not** rename existing files):
  - **Preferred for new migrations**: `V{YYYY}_{MM}_{DD}_{sequence}__{description}.sql`
    e.g. `V2026_03_24_0001__add_mcp_api_key_scope.sql`
  - **Legacy sequential** (existing files): `V{N}__{description}.sql`
    e.g. `V1__init.sql`, `V99__add_index.sql`
  - **Date-based without underscores** (older files): `V{YYYYMMDD}{seq}__{description}.sql`
- **Never edit an existing migration.** Always add a new file.
- **Use the date-prefixed format for new migrations — NOT bare sequential `V{N}`.** Flyway parses the version numerically, so a sequential `V110` sorts to `110`, which is *lower* than every date-prefixed `V2026_*` migration (e.g. `V2026_03_30_0001` that creates `task_attachments`). On a **fresh** database Flyway applies in version order, so a `V110` that alters a table created by a later-sorting `V2026_*` migration fails. `spring.flyway.out-of-order=true` rescues already-migrated DBs but **not** fresh installs. The legacy `V{N}__` files exist for history only.
- **Tests don't run Flyway** (H2 schema is generated from entities via create-drop), so a broken migration *order* or PostgreSQL-only DDL passes `./mvnw verify` and only fails at real startup — verify new migrations against PostgreSQL.
- H2 is used for tests; PostgreSQL for dev/prod.

---

## MCP Integration (Current State)

ShipFlow currently acts as an **MCP client**, consuming:

- **GitHub MCP** (`service/mcp/GitHubMcpProvider.java`) — reads repo files for Wise Architecture AI feature.
- **Figma MCP** (`service/mcp/FigmaMcpProvider.java`) — reads design context for AI advice.
- **Notion MCP** (`service/mcp/NotionMcpProvider.java`) / **Confluence MCP** (`service/mcp/ConfluenceMcpProvider.java`) — read design docs / wiki pages and meeting notes into AI context.
- **GitLab MCP** (`service/mcp/GitLabMcpProvider.java`, v1.12.0 S61) — reads repository files from gitlab.com or a self-hosted instance. Unlike the four providers above (which proxy through a separate JSON-RPC `tools/call` MCP-server process), this one calls GitLab's REST API v4 directly on the configured instance — see the class Javadoc for why.

All of the above implement the shared `service/mcp/McpClientService` interface and are plain `@Service` beans — no central registry, Spring just autowires each as a provider. `SystemStatusService` and `AirGappedModeValidator` inject `List<McpClientService>` generically (for status reporting / air-gapped enforcement); `WiseArchitectureService` and `FigmaDesignContextService` additionally inject the GitHub/Figma providers concretely for feature-specific, entity-coupled integration (`GitHubRepository`, `Pitch.wireframeLinks`) that the other providers don't yet have an equivalent of.

Config class: `service/mcp/McpConfig.java`
DB settings: `V2026_02_15_0001__add_mcp_organization_settings.sql`

**v0.7.0**: ShipFlow now also acts as an **MCP server** (opt-in via `MCP_SERVER_ENABLED=true`).
External AI tools (Claude Code, Cursor, Claude Desktop) can query and mutate ShipFlow data.
See `MCP_CLIENT_SETUP.md` for client configuration.

---

## AI Features Map

| Feature | Entry Point | Notes |
|---------|------------|-------|
| Wise Architecture | `WiseArchitectureService` | Multi-source context (code + design + roadmap) |
| Risk Analysis | `RiskAnalysisService` | Per-pitch AI risk scoring |
| QA Test Generation | `AITestGenerationService` | Generates test cases from pitches |
| RAG Q&A | `DocumentQAService` | Vector search + LLM answer |
| AI Cache | `AICacheController` | Redis-backed response cache |
| Knowledge Center | `KnowledgeSourceService` + `service/knowledge/source/provider/*` | Pluggable provider SPI; ingested chunks feed Q&A, Wise Architecture, test gen, and risk analysis |

---

## CI / CD

GitHub Actions pipeline (`.github/workflows/ci.yml`):

1. Spotless format check
2. Backend tests (`./mvnw verify`)
3. Frontend tests (`npm test`)

PRs to `main` (via `develop`) must pass all checks. Branch naming follows `CONTRIBUTING.md`:
`feature/*`, `fix/*`, `docs/*` — use `develop` as the integration branch.

---

## Common Tasks for Claude Code

### Add a new REST endpoint

1. Create/update DTO in `dto/<feature>/`
2. Add method to the relevant `*Service`
3. Add method to the relevant `*Controller` with `@PreAuthorize`
4. Add Flyway migration if schema changed
5. Write a service test in `src/test/`
6. Run `./mvnw spotless:apply && ./mvnw verify`

### Add a new MCP tool (server-side)

The MCP server is live as of v0.7.0. To add a new tool:

1. Add the tool method to the relevant `*McpTools` class in `service/mcp/server/tools/`
2. Register it in `McpToolDispatcher` — add to `READ_TOOLS` or `WRITE_TOOLS` map and add a static definition method
3. Map to the existing service layer — **never bypass it**
4. If it is a write tool, ensure `properties.isWriteEnabled()` is checked before dispatching
5. Add unit tests in `McpToolDispatcherTest` (no Spring context needed)
6. Update `MCP_CLIENT_SETUP.md` tool reference table
7. **If the tool should be something the ShipFlow Agent can propose**, add it to `AgentActionCatalog` — the agent's allow-list is deliberately explicit, so a new write tool is NOT agent-proposable by default. Either way add a case to `McpProjectScopeGuard.authorize` (it fails closed), which is also what confines an agent action to its thread's project.

### Add a new agent loop (a scheduled ShipFlow Agent report)

Loops are Workflow Automation actions on the `SCHEDULE` trigger; the machinery lives in `service/agent/loop/`. To add one:

1. Add the value to `ActionType` (no DB change: `action_type` is a plain `VARCHAR`, there is no CHECK constraint).
2. Write a builder (`MyLoopBuilder`) that returns an `AgentLoopReport` — **facts built from repositories/services by code, never by the model** — with `hasFindings=false` when there is nothing worth sending (quiet runs are skipped). Pass any text a person wrote through `OutboundText.line(...)`.
3. Add it to `AgentLoopService.LOOP_ACTIONS`, the `build(...)` switch, `shouldSend`/`quietReason`, and to `WorkflowAutomationActionDispatcher`'s agent case.
4. Validate it in `WorkflowAutomationService.validate(...)` (which triggers it allows; project-type restrictions) and add its template in a new date-prefixed migration (category `Agent`).
5. Frontend: `ActionType` + `AGENT_ACTIONS` in `agentLoopConfig.ts`, the label/`about` i18n keys in **both** `en.json` and `fa.json`, and an icon in `AutomationTemplateGallery`'s `ICON_MAP` if the template uses a new one.
6. Tests for the builder (including a title that tries `<!channel>`), and update `33-agent-loops.md`.

Never let a loop write anything: loops read and post. Changes belong to the propose→confirm path (`AgentActionService`).

### Add a sidebar entry and page from a plugin (UI contribution)

Plugins add UI through **data, never code**: `UiContributionPlugin` (SDK 1.1.0) returns menu items and `PluginPage`s made of `PluginBlock`s, and the frontend renders them (`PluginBlockRenderer`). Do not add plugin-supplied JS/HTML, iframes or a CSP `frame-src` for this.

1. Implement `UiContributionPlugin` as a Spring `@Component` (see `plugin/builtin/PluginShowcasePlugin` and `plugin-sdk/sample-plugin`). `PluginAutoConfiguration` registers it; `PluginStateService` seeds its enabled flag from `isEnabledByDefault()`.
2. **To add a new block type**: add it to `PluginBlock.Type` + a factory, validate/cut it in `PluginUiSanitizer.block(...)` (rebuild the data from checked fields, never pass the map through), add the case to `PluginBlockRenderer.tsx` and the `PluginBlock` union in `pluginService.ts`, and tests for both sides. Unknown types are dropped by the sanitizer, so an old frontend never sees them.
3. **To add an icon**: add the name to `PluginUiSanitizer.ALLOWED_ICONS` **and** `frontend/src/config/pluginIcons.ts` (they must match).
4. Role and project rules are enforced in `PluginUiService`, never only in the frontend. Anything new a plugin returns must go through `PluginUiSanitizer`.
5. **Changing the SDK**: add a new interface or `default` methods — never a new abstract method on a released interface (it breaks every compiled plugin). Bump `shipflow-plugin-api`'s version and the pins in `backend/pom.xml`, `sample-plugin` and the archetype.

### Let outsiders see something new (share links and guests)

Guests (`UserRole.GUEST`) and anonymous share links read through one narrow projection, `SharedViewDTO` / `SharedViewService`. Never hand either of them a normal DTO.

1. Add only fields that are safe for anyone on the internet to read (no people, e-mail addresses, comments, attachments, work logs, task descriptions).
2. For a new guest endpoint, put it under `/api/guest/`, check the guest's own project in the service, and add it to the allow list in `GuestAccessFilter`. Everything not on that list is refused to guests, which is the point: do not widen it with patterns.
3. Extend `GuestAccessTest` (it runs a real token through the real security chain, which the other MockMvc tests do not).

### Add a new public page or blog post

Every public page needs its own title, description, canonical URL, and sitemap
entry, or it cannot rank — the SPA otherwise serves one identical `<title>` for
the whole site. See `SEO_GUIDE.md` for the full contract. In short:

1. Call `useSeo({ title, description, path, keywords, jsonLd })` at the top of the page component.
2. Add the route to `STATIC_ROUTES` in `frontend/scripts/generate-sitemap.mjs`.
3. **Blog posts live in the private `ShipFlow-blog` repo, NOT here** — so a merged PR against this public, source-available repo can't publish an article on shipflow.dev. The `.md` files in `frontend/public/blog/posts/` are build-time copies and get overwritten. Never hand-edit `index.json` (generated). For any local production build use `npm run build:deploy` (= `blog:sync` + `build`); a plain `docker build` skips the CI injection step and silently ships no new posts.
4. Cross-link: a new post needs a "Further reading" section *and* a link to it from an existing post.
5. Never hand-edit `sitemap.xml` (generated) and never reintroduce a blanket `Disallow: /` in `robots.txt` (it once silently blocked the homepage and the entire blog).
6. SEO meta strings are a deliberate exception to the i18n rule — they stay in English at the call site, because public pages serve one URL per page regardless of language.
7. **Name all three methodologies.** ShipFlow is methodology-agnostic (Shape Up + Scrum + Kanban). Shape Up leads in copy because it is the differentiator and the winnable search ground, but never write a description implying it is all ShipFlow does — and keep descriptions ≤160 chars, since the coverage reassurance is what gets truncated first.

### Add a new Knowledge Center provider

The Knowledge Center exposes a `KnowledgeSourceProvider` SPI in `service/knowledge/source/provider/` so a new ingestion source (Confluence, Notion, Google Drive, etc.) is a single Spring bean:

1. Create `service/knowledge/source/provider/MyProvider.java` implementing `KnowledgeSourceProvider`.
2. Set `getType() = KnowledgeProviderType.MY_TYPE` — add the enum value if it doesn't exist yet.
3. Implement `validateConfig(JsonNode)` (throws on bad input) and `ingest(KnowledgeSource, IngestionContext)` returning an `IngestionResult` of `RawChunk`s.
4. Override `supportsRefresh()` if the source can be re-fetched on a schedule (URL-like sources usually yes; one-shot uploads no).
5. No other wiring needed — Spring auto-registers it via `KnowledgeSourceRegistry`. Add a `frontend/src/i18n/.../provider.MY_TYPE` label in `en.json` + `fa.json` so the UI renders the provider name.

### Add a new object-storage provider

Object storage uses the same provider-SPI shape as the Knowledge Center. The `ObjectStorageProvider` SPI lives in `service/storage/` so a new backend (Azure Blob, GCS, etc.) is a single Spring bean. **No controller or service may call a storage SDK directly — everything routes through `ObjectStorageService`** (same discipline as the LLM/vector-store abstractions).

1. Add the enum value in `service/storage/StorageProviderType.java`.
2. Create `service/storage/provider/MyProvider.java` implementing `ObjectStorageProvider` (`getType()`, `validateConfig(JsonNode)`, `store/retrieve/delete`, optional `testConnection`/`presignUrl`). S3-compatible backends can extend the shared AWS-SDK base provider.
3. Reuse `StorageKeyGenerator` for object keys — never inline key logic.
4. No other wiring — Spring auto-registers it via `ObjectStorageRegistry`. Add a `provider.MY_TYPE` i18n label and surface it in the Storage tab of Org Settings.
5. Connection secrets follow the existing integration-secret convention (see the Architectural Decisions Log): stored write-only (never returned in a DTO, never logged); a future `AttributeConverter` can encrypt the isolated secret columns without a schema change.

### Gate a feature behind a commercial licence (v1.14.0 open-core)

ShipFlow's open-core licensing lives entirely in the `license` package (`LicenseService`, `LicenseLimits`, `LicenseFeatureAspect`). To make an existing or new feature commercial-only:

1. Pick a feature name matching (or add to) a licence payload's `features` array convention, e.g. `"sso"`, `"ldap"`, `"white-label"` — see `LicensePayload`'s Javadoc for the current list.
2. Annotate the Spring-bean **service** method (never a controller method directly — this is `@Aspect`-proxied, so it only intercepts calls that go through the Spring proxy, i.e. from a different bean) with `@RequiresLicensedFeature("your-feature-name")`.
3. That's it — `LicenseFeatureAspect` throws `LicenseFeatureException` (mapped to HTTP 403, messageKey `license.feature.required`) when `LicenseService.hasFeature(name)` is false. No manual `if (!licenseService.hasFeature(...))` checks needed at call sites.
4. To gate a **count/limit** instead of a binary feature (like the existing 10-user / 5-automation Community caps), extend `LicenseLimits` with a new cap method rather than hand-rolling a second enforcement mechanism — see `UserService.assertSeatAvailable()` / `WorkflowAutomationService.assertAutomationCanBeEnabled()` for the reference pattern (always check the cap BEFORE the state transition that would exceed it, never react by undoing/deactivating something that already exists).
5. Update the frontend: the Organization Settings → Licence tab already surfaces `features[]` from `GET /api/license/status` — if the gated feature has its own settings UI, disable/hide the relevant control based on that response rather than letting the request round-trip into a 403.
6. As of v1.14.0, **no shipped feature is gated this way yet** — the annotation and aspect exist as plumbing for the first real commercial feature to use.

### Preview a new kind of item in shared links (link previews)

Chat apps (WhatsApp, Slack, iMessage) fetch a shared URL with **no login**, so link previews are public. The contract lives in `LinkPreviewService`: it returns a title and a one-line summary built from **general, non-sensitive facts only** (kind of item, status, priority/severity) — never free text a person wrote (descriptions, problem statements, comments). Soft-deleted items resolve to "not found".

1. Add a `forThing(id)` method to `LinkPreviewService` mapping the entity to a `LinkPreview(title, summary)` — use a not-deleted lookup, and labels only.
2. Add `GET /preview/thing/{id}` to `LinkPreviewController` using `render(...)`, with the entity's canonical SPA path.
3. Add the SPA path to `SocialCrawlerFilter` (`Pattern` + `resolvePreviewUrl`) — it must match the route in `App.tsx` exactly; most list pages deliberately fall through to the generic card; the one exception is `/backlog?project=N` (counts only, see `forBacklog`).
4. Tests: add a case to `LinkPreviewServiceTest` that gives the entity a credential-shaped description and asserts it never appears, plus a path in `SocialCrawlerFilterTest.mapsEveryEntityType`.

### Debug an AI feature

- Check `application-dev.properties` for active LLM provider
- Ollama logs: `ollama logs`
- Redis cache: `redis-cli monitor`
- Vector store: check `VectorStoreConfig` for active profile

---

### On every feature release (checklist for Claude Code)

This project is **public and source-available** (Elastic License 2.0 — see `LICENSE` and `COMMERCIAL_LICENSE.md`) — every significant feature must be documented and visible to contributors and self-hosters. Run this checklist before merging any non-trivial feature PR:

| # | Task | Where |
|---|------|--------|
| 1 | Add entry under `[Unreleased]` or bump version | `CHANGELOG.md` |
| 2 | Add feature to the `✨ Features` list — refresh screenshots if UI changed | `README.md` |
| 3 | Add row to the comparison table if it differentiates vs competitors | `README.md` → `🔀 How ShipFlow Compares` |
| 4 | Add highlight card to the in-app release notes page | `frontend/src/pages/ReleaseNotes.tsx` |
| 5 | Update competitor positioning if relevant | `COMPETITOR_ANALYSIS.md` |
| 6 | Update `CLAUDE.md` if the feature introduces a new repeatable task pattern | `CLAUDE.md` |
| 7 | Add / update guide doc if users need setup instructions | relevant `*_GUIDE.md` or `MCP_CLIENT_SETUP.md` |
| 7a | **Add in-app help guide** for every new user-facing feature — `{NN}-{feature}.md` in `backend/src/main/resources/knowledgebase/help-guides/`. Auto-loaded by `HelpGuideAIService`. **A feature without a help guide is incomplete.** | `knowledgebase/help-guides/` |
| 8 | Add i18n keys to both `en.json` and `fa.json` | `frontend/src/i18n/` |
| 9 | Update `SampleDataInitializer.java` with demo data for the new feature | `src/main/java/.../SampleDataInitializer.java` |
| 10 | If UI layout changed: update `data-tour` selectors in `TourContext.tsx` AND the Step Inventory table in `TOUR_GUIDE.md` | `TOUR_GUIDE.md` |
| 11 | If help guides reference changed UI: update guide content | `knowledgebase/help-guides/` |
| 12 | Tests: ≥ 50% line coverage (v1.13.1 baseline — see Architectural Decisions Log); **0 failures in the full suite** — fix any tests broken by your change (serialization, renamed fields, etc.) in the same PR | `src/test/` |
| 13 | Run `./mvnw spotless:apply && ./mvnw verify` — must exit `BUILD SUCCESS, Failures: 0, Errors: 0` | CI must stay green |
| 14 | Update PR title to reflect implementation scope (not just "docs:") | GitHub PR |

> These steps keep the community informed, help self-hosters evaluate upgrades, and ensure Claude Code has accurate context in future sessions.

---

## Architectural Decisions Log

Key product/architecture decisions recorded here so future Claude Code sessions don't re-debate them.

| Date | Decision | Rationale |
|------|----------|-----------|
| 2026-04-05 | Competitor migration tools ship in **v1.2.0**, after Scrum mode (v1.1.0) | 90% of Jira/Linear users work in Sprints. Without Scrum mode, imported sprint history would be dropped or wrongly mapped to Shape Up cycles. Once v1.1 ships, the mapping is clean: Sprint→Sprint, Epic→Pitch, Issue→Task. Migration sequence: CSV import → Linear API → Jira API. Always import into Kanban project by default; teams adopt Shape Up/Scrum at their own pace. |
| 2026-06-05 | v1.4.0 merges original v1.4 (Enterprise Auth) + v1.5 (UX Depth) into one milestone | SSO and UX polish are both table-stakes before the AI/automation sprint; combining keeps the release train moving without fragmenting small polish fixes into a separate patch version. |
| 2026-06-18 | v1.8.0 attachments go through a pluggable **object-storage SPI** (`service/storage/`, backends LOCAL_FS/S3/MinIO); LOCAL_FS stays the default so nothing breaks out of the box | Self-hosters need S3/MinIO without code changes. Mirrors the Knowledge Center provider pattern (registry over `List<Provider>`). All attachment I/O routes through `ObjectStorageService`; existing local files keep working and are migrated on backend switch (`StorageMigrationService`, copy-verified before source untouched). |
| 2026-06-18 | Storage connection **credentials stored as plaintext TEXT**, consistent with existing integration secrets (Figma/GitHub/Notion/SMTP), rather than introducing at-rest encryption now | Consistency with the current codebase (no encryption subsystem exists yet) per product decision. Compensating controls: secrets never returned in any DTO (`hasSecretKey` boolean only), never logged. Secret columns are isolated so a future AES-GCM `AttributeConverter` can be dropped in with no schema change. |
| 2026-06-25 | Wiki **revision comparison diffs are computed client-side per BlockNote block** (`frontend/src/components/wiki/wikiDiff.ts`: `blocksToLines` → LCS `diffLines`), NOT from the stored `contentText` | `WikiService.extractText` joins every text node with single spaces, so `contentText` is one space-delimited blob with no block/line boundaries — useless for a readable line diff. The fix: a new read-only `GET /wiki/pages/{id}/revisions/{revision}` returns a single revision's full BlockNote `content` JSON; the frontend extracts one line per block (descending into children) and runs an LCS line diff into side-by-side rows (same/added/removed/changed). Future "compare/diff revisions" work should reuse `wikiDiff.ts`, not diff `contentText`. The compare dialog reuses the `["wiki-page", pageId]` React Query cache for the current version (no extra fetch) and renders highlighted text lines rather than mounting a second BlockNote editor (avoids the cost of two live editors). |
| 2026-06-25 | Wiki page **comments reuse the existing polymorphic comment system** (`CommentEntityType.WIKI_PAGE` on `/api/comments`), not a new wiki-specific table | The `Comment` entity is keyed by `(entityType, entityId)` with no FK, so adding a new commentable surface is purely additive — a new enum value, one `validateEntityExists` case, a notification action-URL case (`/wiki/{spaceId}/{pageId}`), and reusing the `Comments.tsx` component. **Gotcha (fixed in `V2026_06_26_0001`):** the `comments` table has a `CHECK (entity_type IN ('TASK','BUG_REPORT'))` constraint from `V64`, so a new enum value REQUIRES a migration to widen it — H2 tests generate the schema from entities (no CHECK) so they pass while real Postgres rejects the insert with a data-integrity violation. Any future commentable entity must both extend the enum AND add a constraint-widening migration. Note: wiki comments are `isAuthenticated()`-only (matching tasks/bugs), NOT gated by per-space wiki ACL — revisit if private-space comment confidentiality becomes a requirement. |
| 2026-06-26 | **ALL persistent file storage routes through `ObjectStorageService`** (not just wiki/task attachments). `DocumentService` (pitch/meeting/cycle/note docs + bug-report media) and the Knowledge Center `FileUploadProvider` were migrated off direct filesystem writes. Transient/streamed flows (CSV/Zephyr imports, report/data exports, avatars-as-URL) persist no downloadable file, so they stay as-is. | Self-hosters expect every uploaded file in their S3/MinIO bucket. Key points future file-handling code MUST follow: (1) Use `ObjectStorageService.store(...)` (validates 10MB + image/PDF/doc MIME allowlist) for general attachments; use `storeWithoutValidation(...)` ONLY when the caller enforces its own broader policy (e.g. bug media allows video + ~50MB — the façade allowlist would wrongly reject it). (2) Buffer the multipart bytes ONCE (`file.getBytes()`) when both storage AND text-extraction consume the stream. (3) Entities that store files carry `storageProvider` (enum) + `storageKey`, with a legacy read/delete fallback while old rows still have only the pre-SPI path. (4) **Object keys follow a grouped folder convention** — `attachments/{task,bug,wiki}/{id}/…`, `documents/{type}/{id}/…`, `knowledge/{sourceId}/…` — generated by the shared `DocumentService.storageKeyHint(entityType, entityId)` helper; reuse it (and keep `StorageMigrationService` calling the same helper) so upload-time and migration-time keys never drift. (5) Knowledge Center file persistence needs NO schema change: `FileUploadProvider` returns `storageKey`/`storageProvider` in `IngestionResult.sourceMetadata`, which the ingest flow merges into the source's `config` JSON. |
| 2026-06-26 | **Knowledge-Center indexing (embedding generation) MUST run in the background, never inline in an upload/save request.** Fixed: `DocumentService.uploadDocument` called `KnowledgeIngestionService.ingestDocument` synchronously — that method is `@Transactional(REQUIRES_NEW)` but was the one `ingest*` method NOT also `@Async`, so a ~1.5 MB doc blocked the HTTP response ~45 s (a large PDF, minutes). | Embedding generation uses a local CPU ONNX model and scales with content size; doing it on the request thread makes uploads look frozen (the file is already stored, so the object appears in the bucket while nothing returns → users re-upload repeatedly). Fix pattern (reuse it for any new "store + index" flow): the upload method only stores + saves + publishes a domain event (e.g. `DocumentUploadedEvent(id)`); a dedicated listener does the indexing with `@Async @TransactionalEventListener(AFTER_COMMIT) @Transactional(REQUIRES_NEW)` — see `DocumentKnowledgeListener` / `WikiKnowledgeListener`. AFTER_COMMIT guarantees the row is visible; `@Async` keeps embedding off the request thread; the `indexedForQA` flag flips when the listener finishes. Keep cheap, response-shaping work (text extraction, which feeds `textExtracted`/`extractedText`) inline; defer only the slow embedding. Note H2 tests don't exercise this latency, so it only shows up at runtime with a real upload — verify upload responsiveness live, not just via unit tests. |
| 2026-07-20 | **MCP URL-embedded-token auth (`/mcp/{api-key}` and `/mcp/{api-key}/sse`, added for claude.ai's hosted connector, which can't send custom headers) grants the key's real configured scope — it is NOT capped to read-only.** Shipped read-only-capped first as the safer default, then explicitly reverted same-day at Farzad's request once it blocked a real use case (wanting write access from claude.ai). | A URL-embedded token can be logged by proxies/browser history — weaker than a header — so read-only-by-default was the cautious first cut. But claude.ai's connector literally cannot send a header, so the URL *is* its only auth channel; forcing read-only there while allowing full scope over headers meant write access was simply unreachable from claude.ai, full stop. Farzad chose to accept the leak risk in exchange for functionality, mitigated operationally (dedicated, short-lived, easily-rotated keys scoped to only what a given connector needs) rather than structurally. **The structural fix is OAuth 2.0** (claude.ai's connectors support DCR + authorization-code + PKCE per Anthropic's own docs — the token would then never appear in a URL at all) — deferred, tracked as `MCP_SERVER_MILESTONE.md` GAP 11, not yet started. Any future change to this capping behavior should treat "grants real scope" as the current intentional state, not a bug to silently re-fix. |
| 2026-07-27 | **Debt/Improvement tasks in Shape Up projects may be created without a cycle** (stored via a direct `projectId` reference, cycle left null); **Pitch Scope tasks in Shape Up still require a cycle.** Confirmed with Farzad as category-scoped, not a blanket relaxation, when he reported the "must pick a cycle" restriction as a regression from earlier behavior. | Debt/Improvement work is opportunistic filler picked up when nothing else is scheduled — forcing an upfront cycle guess produced busywork or wrong-cycle bookkeeping. Pitch Scope tasks are excluded because shaped pitch work must belong to a bet; that discipline is core to Shape Up, not incidental. Backend: `TaskService.createTask`'s existing SCRUM-only "product backlog" no-cycle path (`projectId` present, `cycleId` null) was extended to also allow `SHAPE_UP` projects when the resolved category is `DEBT_IMPROVEMENT` — same mechanism, narrower gate, new `error.task.backlog.unsupported` message covering both. Frontend: two independent gates had to be updated in lockstep — `useBacklogPage`'s dialog-open/validate logic AND `BacklogHeader`'s own separate button-`disabled` calculation (a second, presentation-layer copy of the "needs a cycle" check). Fixing only the first would have left the New Task button inert, since disabled is computed before the click handler ever runs — caught only by live-clicking the button in a browser, not by backend tests or `tsc`. Any future relaxation of cycle requirements should grep for both `useBacklogPage`'s gates and `BacklogHeader`'s `needsCycle` before assuming a fix is complete. |
| 2026-08-05 | **`GitLabMcpProvider` (v1.12.0 S61) calls GitLab's REST API v4 directly on the configured instance, breaking from the JSON-RPC `tools/call`-through-an-MCP-server pattern every other MCP client provider (GitHub/Figma/Notion/Confluence) uses.** `McpConfig.GitLabMcpConfig#serverUrl` is therefore the GitLab *instance* base URL (e.g. `https://gitlab.com` or a self-hosted URL), not an MCP-server endpoint. | GitHub/Figma/Notion/Confluence each proxy through a dedicated MCP-server process that translates a JSON-RPC tool call into a vendor API request; there is no similarly ubiquitous, ready-to-run "GitLab MCP server" to target. GitLab's REST API v4 is stable, well-documented, and directly callable, so `GitLabMcpProvider` talks to it directly (`{serverUrl}/api/v4/projects/:id/repository/tree|files/:path/raw|search`), authenticating with a Personal Access Token via GitLab's own `PRIVATE-TOKEN` header (not `Authorization: Bearer`, which GitLab reserves for OAuth2 tokens). Also **not yet wired into `WiseArchitectureService`'s pitch-level repository scanning**: that integration is coupled to the GitHub-specific `GitHubRepository` entity (persisted owner/repo per pitch, with its own OAuth/webhook machinery — see `GITHUB_INTEGRATION_GUIDE.md`) and a matching frontend repo-picker UI, neither of which has a GitLab equivalent yet. As a `@Service` implementing `McpClientService`, `GitLabMcpProvider` is still a live, non-dead bean today: `SystemStatusService` and `AirGappedModeValidator` both inject `List<McpClientService>` generically (for system-status reporting and air-gapped-mode enforcement respectively), so GitLab is automatically included there with no extra wiring. Full parity with GitHub (a `GitLabRepository` entity + migration + repo-picker UI + `WiseArchitectureService` integration) is real, additional scope — track it as a follow-up session rather than assuming this one covers it. |
| 2026-09-01 | **A hill-chart scope's position must be averaged over EVERY task associated with it — the linked/root task's own status, its subtasks, AND any tasks linked via the independent `Task.scope` field — never a subset.** Two rounds of the same underlying bug class, both reported by Farzad on the same real production pitch (`ship.kixian.com/pitches/55/hill-chart`, deploys straight from `main`, no version tag needed). | **Round 1**: `calculatePositionFromTask`/`calculateSuggestedPosition` only averaged `linkedTask`'s direct children via `findByParentTaskIdNotDeleted` — `TaskRepository.findByScopeId`/`findByScopeIdAndStatus` existed but were never called from the progress path, so a task linked to the scope afterward via `Task.scope` (the "Link to Scope" picker, shown as "linked" in `PitchHillChart.tsx`'s Scope Summary panel) was invisible to the average; editing/adding such a task after scope creation never moved the hill chart. Fixed by unioning `linkedTask`'s subtasks with `taskRepository.findByScopeIdNotDeleted(scopeId)` (new soft-delete-aware query), deduplicated by task ID; also fixed `HillChartService#toDTO`'s "suggested position" preview, which bypassed the scope-aware path via a direct `calculatePositionFromTask(linkedTask)` call. **Round 2 (found live, same day, testing round 1's fix on the real pitch)**: still broken — scope "Event Expense Tracking..." showed 100% while its linked task "3. Money Overview" was BACKLOG and its one subtask "Design" was DONE. Root cause: the linked/root task's *own* status was dropped from the average entirely the instant it had ANY subtasks — `calculatePositionFromTask` computed `average(subtasks only)`, never including the task itself. `average(one DONE subtask) = 100`, regardless of the parent's real status. This is a common real usage pattern here: a root task tracking a whole feature (BACKLOG until all facets — design, backend, mobile, QA — are done) with only a "Design" subtask marked DONE early. Confirmed with Farzad (not obvious which behavior was "correct" — could have gone either way) that the task's own status should count as one of the averaged points, not be dropped: `average(BACKLOG=0, DONE=100) = 50%`. Fixed: `calculatePositionFromTask(Task)` and `collectScopeTasks(HillChartPoint)` now always add the task/linked-task itself to the list being averaged, before adding its subtasks / `Task.scope`-linked tasks. **Any future hill-chart progress code**: always go through `ScopeProgressService`'s scope-aware entry points (`calculateSuggestedPosition(Long)`/`(HillChartPoint)`), never hand-roll a subtask-only average — and remember the averaged set is `{task itself} ∪ {its subtasks} ∪ {Task.scope-linked tasks}`, deduplicated by ID, not any one of those alone. When testing a fix here, verify against real production data if available (`ship.kixian.com`) — the H2 test suite's synthetic scopes didn't happen to exercise a BACKLOG-root-with-one-DONE-subtask case, so round 2 shipped past `./mvnw verify` clean the first time. |
| 2026-09-06 | **`UserService.createUser`'s new registration-hardening checks (forced `app.auth.default-role`, `app.auth.public-registration` gate) apply ONLY to a non-admin caller — an authenticated ADMIN hitting `POST /api/auth/register` is exempt from both, exactly like the pre-existing `isCallerAdmin()` carve-out that already gated auto-project-assignment on this same endpoint.** Found while closing a public-hosting security report ("anyone can self-register as ADMIN"): `UserManagement.tsx`'s "Add User" feature has no dedicated backend endpoint — it POSTs to this exact `/api/auth/register` while authenticated, relying on that pre-existing admin check to get behavior (project auto-assignment) a genuine public caller doesn't. | A literal reading of "ignore the client role" and "gate registration when disabled" would have also broken admin-invoked user creation — on a production instance (where `app.auth.public-registration` defaults `false`), admins would have been unable to create MANAGER/READONLY/ADMIN teammate accounts at all, and even with registration open, every admin-created user would have silently gotten the default role instead of the one picked in the UI. Both new checks reuse the same `isCallerAdmin()` result (computed once in `createUser`, passed into `assignProjectsToNewUser` to avoid a second `findByUsername` lookup) rather than introducing a second admin-detection mechanism. Any future change to this endpoint's authorization must preserve that an authenticated ADMIN caller is a distinct, fully-trusted path — not merely "public registration with extra steps." Related: `DefaultAdminInitializer` was separately fixed the same day so the seeded `admin`/`admin123` account is created only when `userRepository.count() == 0` (a fresh database) and never re-created/re-activated afterwards (the old gate, `existsByUsername("admin")`, let a renamed or deleted admin account resurrect on the next restart); a `WARN` now logs every startup for as long as an "admin"-named account still matches the default password via `PasswordEncoder`. And `docker-compose.yml`/`docker-compose.monitoring.yml`/`docker-compose.ollama.yml` now bind Postgres/Qdrant/Prometheus/Grafana/Ollama to `127.0.0.1` (Redis was already loopback-only in `docker-compose.yml`) — the app's own port is unchanged and still needs a reverse proxy in front per `SECURITY.md`. **Frontend note for future sessions**: there is no public self-registration page in this codebase to put the 403 handling on — `Login.tsx` is sign-in-only (its own `login.*` i18n namespace has no counterpart to the vestigial top-level `auth.signUp`/`auth.noAccount`/`auth.hasAccount`/`auth.confirmPassword` keys, which belong to a registration UI that apparently existed at some point but is gone from the current `Login.tsx`), and `authService.register` has zero callers — the only frontend code that hits this endpoint is User Management's authenticated-admin "Add User" flow (`UserManagement.tsx`, exempt from this gate). So the 403 is instead handled centrally in `services/api.ts`'s shared response interceptor (special-cased on `messageKey === "auth.registration.disabled"`, same pattern as the existing 401/`AUTH_ENDPOINTS` carve-out), which covers every current and future caller without inventing a new public page as part of a security-hardening PR. If a real public sign-up page is wanted, that's a separate product decision. |
| 2026-09-07 | **JaCoCo's 80% line-coverage gate is now genuinely enforced for the first time — and set to 50%, not 80%, because real (now-measured) coverage is ~51%.** The gate had been silently non-functional since it was introduced: `maven-surefire-plugin`'s `<argLine>` was hardcoded to just `-Dnet.bytebuddy.experimental=true`, clobbering (not extending) the `argLine` property `jacoco-maven-plugin`'s `prepare-agent` execution injects to attach its instrumentation javaagent — so the agent never attached, `jacoco.exec` stayed empty, and JaCoCo's `check` goal silently skips evaluation against missing execution data instead of failing loudly. `BUILD SUCCESS` never meant "≥80% covered"; it meant "coverage was never checked." Found and fixed in the v1.13.1 audit pass (`@{argLine}` now composes instead of overwriting). | Fixing the argLine bug alone, with the threshold left at 80%, would have made `./mvnw verify` fail outright on `main` — real coverage is 51%, and closing a 29-point gap is many sessions of test-writing, not a patch-release fix. Farzad chose (explicitly, when asked) to set the gate to today's honest baseline (0.50, just under the real number) rather than either reverting the argLine fix (leaves the gate silently broken again) or blocking the release to write a large volume of tests first. **This is a real, intentional lowering of the enforced bar, not a bug** — any future session should ratchet the JaCoCo `<minimum>` in `backend/pom.xml` back up incrementally as real test coverage grows, never relax it further, and should not be surprised that "the coverage gate" now means 50% rather than the 80% still mentioned in older PRs/commit history from before this date. |
| 2026-09-07 | **v1.14.0 open-core licensing: `LicenseService`/`LicenseLimits`/`LicenseFeatureAspect` (package `license`) verify a licence file's Ed25519 signature over the RAW `payload` JSON node as received — never a re-derived serialization of the `LicensePayload` POJO — and a bad/missing/unverifiable licence always resolves to `MISSING` (Community Edition), logged, never a thrown exception.** `LicenseService.seatLimit()` returns the licensed seat count from the payload itself (0 if none); `LicenseLimits.activeUserCap()`/`enabledAutomationCap()` are the separate, deliberately different concept of the *enforced* cap after applying Community-fallback-or-licensed-buffer logic — callers needing "what's actually allowed right now" always go through `LicenseLimits`, never `LicenseService.seatLimit()` directly. This repo's actual `LICENSE` file (MIT) was deliberately left unchanged — the task's "moving to Elastic License 2.0" framing was treated as business-model *context* for why this feature exists, not a literal instruction to swap the repository's legal licence text, which is a distinct decision for Farzad to make explicitly, not something to fold into a feature PR. | Signing/verifying the raw `JsonNode` (not the POJO) means a future licence-issuer-side field addition never breaks verification on an older ShipFlow build, matching `LicensePayload`'s own `@JsonIgnoreProperties(ignoreUnknown = true)` intent — round-tripping through the POJO first would silently normalize away exactly the bytes the signature was computed over. Splitting "what the licence says" (`LicenseService`) from "what's currently enforced" (`LicenseLimits`) keeps the community-vs-licensed policy (10 users / 5 automations vs `seats × 1.1` / unlimited) in one place rather than duplicated at each of `UserService`/`WorkflowAutomationService`/`LicenseController`'s three call sites. **Mockito gotcha for future sessions** (see the existing "Mockito Service Mock Rule"): this PR added a new `LicenseLimits` constructor dependency to both `UserService` and `WorkflowAutomationService`; `UserServiceTest`/`WorkflowAutomationServiceTest` now carry a `@Mock private LicenseLimits licenseLimits;` field with a lenient default stub in `setUp()` (`activeUserCap()` → `Integer.MAX_VALUE`, `automationsUnlimited()` → `true`) specifically so the ~30 pre-existing, licensing-unrelated tests in those two classes keep passing — Mockito's un-stubbed default for `int` is `0` and for `boolean` is `false`, which would otherwise make every existing `createUser`/`create automation` test spuriously hit the Community cap. Any future test that constructs either service via `@InjectMocks` must add this same mock+stub, not just a bare `@Mock`. Separately, every `@SpringBootTest`-based test elsewhere in the suite that does NOT `@MockBean` `LicenseService`/`UserService`/`WorkflowAutomationService` boots the REAL `LicenseService`, which reads the committed `src/test/resources/license/test-license.json` (signed with a keypair whose public key is in `application-test.properties`; seats 100000, all features, expires 2099) — this is why the seat/automation caps don't spuriously break any other pre-existing integration test in the repo. |
| 2026-09-07 | **`PresenceService`'s Redis calls (v1.13.0's live-presence feature) must never be allowed to propagate an exception out of `heartbeat`/`leave`/`getViewers` — presence is ephemeral/best-effort, and `getViewers` is called synchronously, in-transaction, from `PitchSseService`/`WikiSseService`'s live-refresh broadcast during an ordinary pitch/wiki save.** Found because `main`'s own CI `build-and-test` job had been failing since the v1.13.0 tag (2026-09-06) and nobody had investigated it — `PitchControllerIntegrationTest`/`WikiControllerTest` both failed with `RedisConnectionFailureException: Unable to connect to Redis` bubbling all the way up through `updatePitch`/wiki-page-update into a 500, because CI's `application-test.properties` deliberately runs with no Redis (`spring.cache.type=simple`, `management.health.redis.enabled=false` — see that file's own comments), exactly the condition `PresenceService` didn't handle. Local `./mvnw verify` runs never caught this because local dev has a real Redis running via `docker compose`, masking the bug. | `NotificationSseManager` already established the right pattern for this exact class of dependency — every Redis call wrapped in try/catch, logging a warning and degrading gracefully (a `@Nullable RedisTemplate` for "not configured at all", a caught exception for "configured but unreachable") — specifically because SSE/presence infrastructure is fan-out/best-effort, not data any primary request path should depend on succeeding. `PresenceService` was added later (v1.13.0 S64) and didn't follow that precedent: it calls `StringRedisTemplate` directly with zero exception handling. Fixed by wrapping each method's Redis calls in try/catch (log.warn + safe fallback: no-op for `heartbeat`/`leave`, `List.of()` for `getViewers`) — same shape as `NotificationSseManager`, not a new pattern. **Any future addition to `PresenceService`, or any new service that calls Redis directly (not through the already-guarded `NotificationSseManager`), must follow this same never-let-it-throw discipline** — grep for `StringRedisTemplate`/`RedisTemplate` usages outside `NotificationSseManager` before assuming a new Redis-backed feature is safe to call from a primary save path. |
| 2026-11-03 | **The ShipFlow Agent never writes on its own: it proposes, the requester confirms, and the change then runs AS THE REQUESTER through `McpToolDispatcher.executeWriteToolAs`** (the same tool implementations and service layer external MCP clients use) **under a throw-away `ApiKey` restricted to the thread's project**, so `McpProjectScopeGuard` is what confines it. The agent's tool list is an explicit allow-list (`AgentActionCatalog`: task/bug/pitch tools) — not "all write tools". | Reusing the MCP layer means one set of tool semantics and one project-scope guard instead of a second write path that could drift; running as the requester (their `Authentication`, their project role re-checked at confirm time) means the agent has no authority of its own — it can never do what the person could not. What a person confirms is rendered by the server from the real tool+arguments, not from model text, because model-written summaries can mislead. **Gotchas for future sessions:** (1) `AgentActionProposalReader` (read-only) is separate from `AgentActionService` (runs tools) on purpose: `CommentService` needs the proposals for its DTOs, and `AgentActionService → McpToolDispatcher → CommentMcpTools → CommentService` would be a constructor-injection cycle. (2) `AgentActionService` is deliberately NOT `@Transactional`: the claim, the change and the final status must commit independently so a failed change cannot roll back the record that it failed; the double-run guard is the conditional `UPDATE … WHERE status = PROPOSED` in `AgentActionProposalRepository.transition`. (3) Knowledge chunks only get a `projectId` when they are embedded; old chunks stay project-less, and the admin reindex skips unchanged content — so project-scoped RAG applies to new content only until the vector store is rebuilt. (4) Filtering RAG by `getProjectIdsForUser` (direct assignments) would hide a project's chunks from its owner/team; use `getAccessibleProjectIdsForUser` (`null` = ADMIN, unrestricted). |
| 2026-11-03 | **Scheduled automations are claimed with a conditional UPDATE on `workflow_automations.next_run_at`, not with a lock service, and a slot missed by more than 2 hours is skipped rather than replayed.** `WorkflowScheduler` finds due `SCHEDULE` rules each minute and runs one only if `claimSlot(id, expectedNextRunAt, newNext)` updated a row. | The Helm chart scales ShipFlow horizontally and the older `@Scheduled` jobs run on every replica (harmless because they are idempotent) — a Slack digest is not, and there is no ShedLock. A compare-and-set on the row we are about to run gives "exactly one winner" with no new infrastructure, and was proved against a real database (`WorkflowAutomationRepositoryTest`). Replaying missed slots after downtime would post a Monday-9am digest on Tuesday afternoon; skipping is the better failure. **Gotchas for future sessions:** (1) never `save()` a detached `WorkflowAutomation` after a run — it writes back the stale `next_run_at` and silently undoes the claim; the engine counts runs with `recordExecution` (targeted UPDATE). (2) `nextRunAt` is `@NotAudited` (it changes every run; auditing it would add a revision per run and need an aud-table column). (3) `AgentLoopService.run` throws when no channel received the report so the execution log records FAILURE — Slack/Teams swallow their own errors and report nothing back, so "Sent" only means "handed to a configured, active provider". (4) The agent's summary is optional decoration on code-built facts and is discarded if it quotes a number not in the facts (`AgentLoopNarrator.accept`) — keep the model out of the facts. (5) Event-triggered automations (`engine.fire(trigger, null, ctx)`) currently fire for every project's events; loops guard against a foreign `cycleId` themselves, but the underlying scoping bug is open (queued as its own task). |
| 2026-11-13 | **Plugin UI contributions are declarative data blocks rendered by the host app; a plugin never ships frontend code. Plugin enabled/disabled state is persisted in `plugin_states`.** `UiContributionPlugin` (SDK 1.1.0, a separate interface) returns menu items and pages of `MARKDOWN`/`STAT_CARDS`/`TABLE`/`LINK_LIST`/`ALERT` blocks; `PluginUiService` + `PluginUiSanitizer` serve them under `/api/v1/plugins/ui/**`. | The SDK already rules out dynamic code loading (arbitrary-code-execution/sandboxing risk), and the frontend is a separate Vite bundle, so plugin-supplied React could not be loaded anyway. Iframes would have needed a `frame-src` CSP change and a token-bridge, and a same-origin iframe would share `localStorage` where the JWT lives. Blocks avoid all of that: no CSP change, no token exposure, markdown goes through the sanitising `Markdown` component, link targets are limited to in-app paths and `https://`. Role and project access are enforced server-side because a hidden menu item is not access control. Persisting the flag was required because menu entries must not reappear after a restart (the old in-memory set re-enabled everything). **Gotchas for future sessions:** (1) a new SDK capability must be a new interface, not new abstract methods on the three released ones. (2) The enabled flag is still **not consulted by risk/report/integration plugins** (nothing calls `isEnabled` for them), so toggling those only changes the admin screen — a known gap, not fixed here. (3) `Layout.test.tsx` mocks `usePluginNavItems` because `Layout` now uses React Query; any new test that renders `Layout` or `MobileBottomNav` without a `QueryClientProvider` must do the same. (4) The sidebar "Plugins" section has no `data-tour` id, so the onboarding tour selectors are unaffected. (5) **Plugin id is the identity** — the saved on/off choice (`plugin_states`) is keyed by it, so a new version keeps the same id and a changed id is a new plugin. `PluginRegistry` throws at startup on a duplicate id (any kind), and every SPI interface has an optional `default String getVersion()` shown in the Plugins tab. |

---

## Do Not

- Hard-delete user data (use soft delete)
- Bypass `@PreAuthorize` security annotations
- Add `@Transactional` to controller methods
- Call LLM providers directly (use the plugin system)
- Commit `.env` files or secrets
- Skip Spotless (CI will fail)
- Edit existing Flyway migrations
