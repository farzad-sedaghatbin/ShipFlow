# Changelog

All notable changes to this project will be documented in this file.

## [Unreleased]

### Fixed
- **The Health Overview "days left" card no longer shows garbled text.** Three labels used ICU plural syntax, which the app's i18next setup does not parse; they now use i18next plural keys, and the two Scrum at-risk/critical story messages are now translated into Persian. `scripts/validate-i18n.js` recognises plural keys. Test: `CycleHealthSummary.test.tsx`.

## [1.16.0] - 2026-12-24

### Fixed
- **Zip files can be attached again.** Wiki uploads now fall back to the file extension when the browser reports a generic type (`application/octet-stream`), the shared storage allowlist also accepts `application/x-zip` and `multipart/x-zip`, and bug-report attachments allow `.zip`. Pitch/meeting documents and planning attachments are unchanged.
- **A wiki space linked to a project is now restricted to that project's people.** Previously any role with global wiki permission could open every space; now a project-linked space needs access to that project (direct, owner or team). Admins and explicit per-space grants are unaffected. Test: `WikiPermissionServiceTest`.
- **Logging time on a task that has not been started now moves it to In Progress**, so time logged and task status no longer disagree. Test: `WorkLogServiceTest`.
- **A fresh database with `app.sample-data.enabled=true` now gets the whole demo data set.** The seeder added the Scrum demo first and then skipped everything else because cycles existed, so a new install got only the Scrum project (and the Template and Guest demo data never ran). The check now happens before anything is seeded and also looks at projects, so an existing install (projects or cycles present) is never reseeded. The demo tasks also failed on PostgreSQL with a not-null violation on `tasks.project_id` once that check was passed; they now record their project. `QASampleDataInitializer` and `KnowledgeSeeder` now run after the seeder they depend on (they ran before it). Installs that already have the Scrum-only data are unchanged; use a new database to get the full demo. Tests: `SampleDataFreshInstallTest`, `SampleDataInitializerTest`.
- **A pitch created inside a project now remembers that project.** Before it was bet, a new pitch stored no project at all (the create request had no field for one), so it could not be attributed to the project it was made in. `POST /api/pitches` accepts an optional `projectId`, and the pitch board sends the current project. Pitches created earlier are unchanged; move them to a project or bet them.

### Added
- **Guest access.** Admins and managers can add an external stakeholder to one project from **Project Settings → Guests**. A guest signs in to their own portal with that project's shaped pitches, their progress and the roadmap, read-only; ideas, drafts, tasks, comments and people are not shown, and every other endpoint refuses them (deny by default). Guests are never emailed about internal work and take a licence seat. New role `GUEST` (no migration), endpoints `GET/POST/DELETE /api/projects/{id}/guests` and `/api/guest/**`. Public share links and the guest portal now leave idea and draft pitches out of the roadmap. Tests: `GuestAccessTest`, `GuestPortal.test.tsx`.
- **Public share links.** Admins and managers can publish a read-only link to a pitch, a hill chart or a project roadmap from its **Share** button, with an optional expiry, and switch it off at any time. The page needs no sign-in, is never indexed or cached, and shows only the plan itself: no people, comments, attachments, work logs or task descriptions. Only a hash of each token is stored. Operators can turn the feature off with `PUBLIC_SHARING_ENABLED=false`. New endpoints `GET/POST/DELETE /api/share-links` and `GET /api/public/share/{token}`; migration `V2026_12_14_0001`. Tests: `ShareLinkServiceTest`, `SharedViewContent.test.tsx`.
- **Project and pitch templates, and project cloning.** Admins and managers can clone a project (epics, pitches, tasks and custom fields, all reset to not started) or mark it as a template that **New Project** offers under **Start from template**. A pitch's shaping fields and appetite can be saved as a pitch template and used to pre-fill a new pitch; only empty fields are filled. Members, comments, attachments, work logs and automations are never copied. New endpoints `POST /api/projects/{id}/clone`, `PUT /api/projects/{id}/template` and `GET/POST/DELETE /api/pitch-templates`; migration `V2026_12_13_0001`. Tests: `ProjectCloneServiceTest`, `CloneProjectDialog.test.tsx`, `pitchTemplate.test.ts`.
- **AI task generation for Kanban projects.** Generating tasks with AI only existed for Shape Up pitches and Scrum sprints, so a Kanban project had no such button at all. The Backlog page of a Kanban project now has a **Suggest tasks with AI** button: describe what you want tasks for (optional; empty infers it from the project's name, description and the cards already on the board), review the suggestions and create the ones you pick. The tasks are created directly in the project, no cycle needed. New endpoints `POST /api/ai/project-task-suggestions/{projectId}/generate` and `GET .../status`; `POST /tasks/bulk-create` now accepts `projectId` instead of `cycleId`. Tests: `ProjectTaskSuggestionServiceTest`, `ProjectTaskSuggestionControllerTest`, `TaskServiceTest`, `SuggestedProjectTasksPanel.test.tsx`.
- **Task numbers are visible in more places.** The Kanban board cards, the subtask lists (task page and task preview), the tasks listed under an epic and the pitch task list now show the task number (`KEY-12`).
- **Add dependency can be searched by task number.** The picker is now a searchable list that shows each task's number; type `KEY-12`, `12` or part of the title. Test: `TaskDependencies.test.tsx`.

### Fixed
- **Line breaks in a task description were lost when reading it.** Pressing Enter worked in the editor, but the displayed description (task page, subtask preview and subtask lists) merged the lines into one paragraph. They are now shown as typed (HTML is still sanitised). Test: `markdown.test.tsx`.
- **Backlog: "New Task" no longer fails right after a Kanban board opens.** The button was enabled before the project's cycle had loaded, so an early click showed "No default cycle found for this project". It now stays disabled until the cycle is there, and a slower "All Projects" request can no longer overwrite the project's cycles. Test: `useBacklogPageNewTask.test.tsx`.
- **The Playwright end-to-end job passes again.** The main cause was the passkey prompt added in v1.11.1, which holds the sign-in page until it is answered. The tests now dismiss it (and one new test covers it). The suite also needed a higher sign-in rate limit in the `dev` profile (60 → 600 a minute; `prod` is unchanged) and fixes to its project selection, selectors and project keys.

## [1.15.10] - 2026-12-01

### Added
- **Every install keeps 30 days of application logs in a file.** Until now logs went only to the container's stdout, which is thrown away whenever the container is recreated (every upgrade), so a problem reported days later could not be diagnosed. The app now also writes a rolling file `./logs/shipflow.log` (`/app/logs` in Docker): rolled daily and at 100 MB, gzipped, deleted after `LOG_RETENTION_DAYS` (default **30**) or when the folder passes `LOG_TOTAL_SIZE_CAP` (default 5 GB). `docker-compose.yml` mounts it as the `logs_data` volume and the Helm chart gains `logPersistence` (a PVC mounted at `/app/logs`). Set `LOG_FILE=` (empty) to switch it off when everything is shipped to Elastic/OpenSearch, and `LOG_FILE_FORMAT=logstash` to write the file as JSON. **On a self-built or custom compose file you must add the `/app/logs` volume yourself**, otherwise the logs live only inside the container. Test: `LogRetentionConfigTest`.
- **Refused requests are now logged.** A request rejected with 400 (for example Organization Settings refusing to save because a stored bug status is not UPPER_SNAKE_CASE) or 403 (missing permission) left no line in the log, which made "Failed to update settings" / "unexpected error" reports impossible to trace. Both now log one `WARN` line with the method, path, user and reason.

### Fixed
- **A second account for the same person broke assignee names and task creation for everyone.** Add User offered people who already had an account and the server accepted the link; every later request that loaded people then failed with `More than one row with the given identifier was found`. The server now refuses it and names the existing account (a deleted account gives up its link), Add User lists only people without an account, creating an account from People shows the username (it is the email address), and one failing list no longer empties the others on the Backlog page. **An install that already has a duplicate still needs it removed by hand**: `select person_id, count(*) from users where person_id is not null group by person_id having count(*)>1;`, then set `person_id = NULL` on the account you do not keep.
- **Deleting a task with an auto-created hill-chart scope failed with "unexpected error".** Deleting a task also deletes the scope created for it, but the task still pointed at that scope, so Hibernate refused the save (`TransientObjectException: persistent instance references an unsaved transient instance`) and the request returned HTTP 500 — seen on Kixy task 670, which has such a scope. The task now drops its reference to the scope before the scope is deleted. Test: `TaskSoftDeleteTest`.
- **A newly created epic never appeared on the roadmap.** The roadmap only draws epics that have a start date (and fall in the visible range), and silently dropped every other epic, so an epic created without dates was invisible. Epics with no start date are now listed in a separate **Epics without dates** section on the roadmap (each links to the epic's edit page to set dates). Test: `RoadmapServiceTest`.
- **A task's epic could not be changed after creation.** The task page showed no epic at all and its edit form had no epic field, so once a task was created you could not move it to another epic (the epic could only be picked in the create dialog). The task page now has an **Epic** picker (change or clear, saved immediately) for tasks that are not tied to a pitch and are not subtasks.
- **Editing a task no longer demands a cycle.** The edit dialog on the task page marked **Cycle** as required and refused to save without one, although a task may have no cycle (a backlog item, or a task whose pitch is not bet yet), so such a task could not be edited without being pushed into a cycle. The cycle is now optional there: a task without a cycle is saved with its project reference (the server needs a cycle, a project or a pitch), and its pitch picker lists all pitches instead of an empty list. Test: `taskEditForm.test.ts`.
- **The Backlog Release filter showed only some of a release's tasks.** The filter ran in the browser over the one page of 10 tasks the server had returned, so it listed only the matches that happened to be on that page: with **All Cycles** and a release chosen, a project showed 2 tasks while a single cycle of the same project showed more. The filter is now applied by the server: `releaseId` is a new optional parameter on `GET /tasks`, `/tasks/my`, `/tasks/my/cycle/{id}`, `/tasks/search`, `/tasks/cycle/{id}/filter`, `/tasks/project/{id}/filter` and `/tasks/export` (so the CSV export follows the filter too), and the page count under the list is the real number of matching tasks. The **Epic** and **Dependencies** filters had the same flaw in the list view and stay browser-side, so the list now loads the whole set (up to 500 tasks) while one of them is on and pages the filtered result itself. Tests: `TaskReleaseFilterRepositoryTest` (real database, matches beyond the first page), `taskService.test.ts`, `backlogPaging.test.ts`.

## [1.15.9] - 2026-11-21

### Fixed
- **Claude Code could not reconnect to the MCP server (and showed "Couldn't sign in" / "JSON Parse error").** After a server restart an MCP client has to reconnect; Claude Code first looks for OAuth metadata at `/.well-known/oauth-authorization-server` and `/.well-known/oauth-protected-resource`. ShipFlow answered those with the web app's HTML page (the single-page-app fallback returned `index.html` with status 200 for every unknown path), so the client choked on the HTML and never fell back to the configured API key. Unknown `/.well-known/` paths now return 404, which clients treat as "no OAuth, use the key". Real files under `/.well-known/` are still served. Test: `SpaWebConfigTest`.

## [1.15.8] - 2026-11-21

### Added
- **Insert a table in descriptions.** The Markdown editor (task, bug, pitch, epic descriptions) rendered tables but gave no way to create one; a new **Insert table** toolbar button adds a 3-column GFM table template at the cursor. Test: `MarkdownEditor.test.tsx`.
- **MCP now has full control of test cases.** Over MCP you could read test cases and record runs, but not create, edit or delete a test case. New write tools `create_test_case`, `create_test_cases` (atomic batch), `update_test_case` (any field, including lifecycle status) and `delete_test_case` (soft delete) reuse `TestCaseService`, so validation, keys and history match the UI. `get_test_cases` also lists a whole project (`projectId`) and takes a `status` filter. Project-restricted API keys are confined: links must be inside the key's project, an unanchored test case is pinned to it, and `scopeId`/`teamId` (which cannot be tied to a project) are refused. Tests: `TestCaseMcpToolsTest`, `McpProjectScopeGuardTest`. Not agent-proposable (not added to `AgentActionCatalog`).

## [1.15.7] - 2026-11-20

### Fixed
- **The Backlog calendar (and Gantt and board views) showed only 10 tasks outside a Kanban project.** The list view's pager (10 rows per page) was also what these views asked the server for, and none of them has a pager, so in **All Projects**, in a Shape Up project and in My Tasks they drew just the first 10 tasks. In All Projects those were the 10 newest, which happened to have no due date, so the calendar looked empty while the side list said "No due date (10)". A single Kanban/Scrum project was unaffected because it already loaded up to 500. The calendar, Gantt and board views now load up to 500 tasks, like the Kanban project path; the list view still pages. The rule lives in `hooks/backlogPaging.ts` with a unit test (the hook itself is too large to mount in a test, which is how this went unnoticed).
- **Backlog/roadmap/attachment feedback batch.** Backlog gains a **Release** filter (also in shared links); the **No epic** filter no longer lists subtasks of epic'd tasks (new `parentEpicId` on `TaskDTO`); Roadmap epic and initiative bars/dots now follow the legend (status derived from progress, custom initiative colour dropped); HTML, CSV, XLS and XLSX can be attached (type also inferred from the extension when the browser sends `application/octet-stream`); image attachments open in a preview dialog instead of downloading.
- **Creator filter returned nothing for users without a Person profile.** `createTask` silently saved the task with no creator when the account had no linked `Person` (found on production: 43 Kixy tasks). It now creates (or reuses, by e-mail) and links a `Person` first, so the creator is always recorded. Tasks already saved without a creator cannot be recovered.

## [1.15.6] - 2026-11-14

### Fixed
- **Organization Settings → Plugins said "failed to load plugins", and plugin sidebar entries never appeared.** The plugin controllers are mounted under `/api/v1` (`/api/v1/admin/plugins`, `/api/v1/plugins/ui/**`) but `pluginService.ts` called `/api/admin/plugins` and `/api/plugins/ui/**`, so every request returned 404 on a real server. This has been broken since the Plugins tab was added in v1.6.0 (the v1.15.5 plugin pages hit the same wrong path). `pluginService.test.ts` mocked the API client and asserted the same wrong paths, which is why the suite never noticed; the paths and the test are corrected and the test now also covers listing plugins.

## [1.15.5] - 2026-11-14

### Added
- **Plugins can add a sidebar entry and a page.** The Plugin SDK was backend-only: a plugin could score risk, build a report or call an integration, but could not appear in the UI. SDK `shipflow-plugin-api` 1.1.0 adds `UiContributionPlugin` — a **new** interface (so plugins built against 1.0.0 keep working) with `getMenuItems()` (labels per language, an icon from an allow-list, a required role `ANY`/`MANAGER`/`ADMIN`) and `getPage(pageKey, context)`, which returns **data blocks** — markdown, stat cards, table, link list, alert — that ShipFlow renders with its own components. A plugin never ships JavaScript or HTML, so there is no CSP change and no token exposure. New authenticated endpoints `GET /api/v1/plugins/ui/menu` and `GET /api/v1/plugins/ui/{pluginId}/pages/{pageKey}?projectId=`; the frontend shows a "Plugins" section in the sidebar and the mobile More menu and one `/plugins/:pluginId/:pageKey` route. Enforcement is server-side: a disabled plugin is invisible, a caller below the item's required role gets 403 even by direct URL, a `projectId` the caller cannot access is refused, a plugin that throws only breaks its own page (502), and everything a plugin returns is validated first (ids, icons, link targets limited to in-app paths and `https://`, size caps). A built-in `Plugin Showcase` plugin (off by default) demonstrates every block type. Help guide `34-plugin-pages.md`; `plugin-sdk/README.md`, the sample plugin and the archetype cover the new interface. Tests: `PluginUiSanitizerTest`, `PluginUiServiceTest`, `PluginUiControllerIntegrationTest`, `PluginBlockRenderer.test.tsx`, `usePluginMenu.test.tsx`.
- **Plugins can state a version, and two plugins with the same id are refused at startup.** All four plugin interfaces gain an optional `getVersion()` (a `default` method, so existing plugins still compile and run); Organization Settings → Plugins shows it as `v1.2.0` next to the name (trimmed, capped at 40 characters, hidden when absent), so an admin can tell which build is running after an upgrade. Plugin ids are the identity for the saved on/off choice, so `PluginRegistry` now fails startup with a message naming both classes when an id is reused — across all four kinds, e.g. an old and a new build of the same plugin both on the classpath — instead of silently listing the plugin twice with duplicate sidebar entries. Tests: `PluginRegistryTest` (duplicate id same kind and across kinds, blank id, version cleaning), `PluginsSettingsTab.test.tsx`.
- **A plugin's enabled/disabled choice now survives a restart.** It lived only in memory (every restart re-enabled every plugin). New table `plugin_states` (migration `V2026_11_13_0001`) and `PluginStateService`; a plugin seen for the first time starts as `isEnabledByDefault()` says. **Known gap, not changed here:** the flag is still not consulted by risk, report or integration plugins, so toggling those only changes what the admin screen shows.
- **Convert a task to a subtask (and add an existing task as a subtask), Jira-style.** Until now a subtask could only be born as one (`Add Subtask` created a new task) or be re-parented through the full edit form, with no rule about depth. New `PATCH /api/tasks/{id}/parent` (`{ "parentTaskId": 5 }`; `null` makes a subtask top-level again) plus two search endpoints that list only tasks the server would accept: `GET /api/tasks/{id}/parent-candidates?q=` and `GET /api/tasks/{id}/subtask-candidates?q=` (title or numeric id, same project, 20 results). **Rules:** hierarchy is two levels deep, so a task that already has live subtasks cannot become a subtask and a subtask cannot be a parent; same project only; a task that owns a hill chart scope (`HillChartPoint.linkedTask`) is refused instead of orphaning the scope. **What converting changes** (and the picker previews): the task moves into the parent's cycle, takes the parent's pitch if it has one, and leaves Backlog for To Do (subtasks are never in Backlog); the parent's and the old parent's auto-progress scopes are resynced, and detaching a pitch task creates its own scope exactly as creating a top-level one does. **UI (Task detail):** a *Make subtask* button opens a search palette (title or ID, arrow keys, Enter to select, Enter again to confirm) with a live "this task becomes a subtask of …, moves into Sprint 3, Backlog → To Do" preview; the button is disabled with an explanation when the task has subtasks. A subtask gets a *Parent task* menu (change parent / make top-level). The Subtasks card is now always shown for a top-level task, with *Add existing task*, an empty state, and a detach button per subtask. Every change shows a toast with **Undo**, which restores the parent, the cycle and the status from a snapshot taken before the change. i18n in `en` + `fa`; help guide `08-dashboard-backlog.md` updated. **Not done:** drag-and-drop nesting in the Backlog list and bulk conversion. Tests: `TaskConvertSubtaskTest` (12), `TaskHierarchyCandidatesRepositoryTest` (JPQL on H2), `TaskHierarchyPicker.test.tsx`, `useTaskHierarchy.test.tsx`.

### Fixed
- **Deleting a cycle now warns you what it will take with it.** The confirm dialog only said it would delete "pitches and work logs" — it never mentioned tasks, yet deleting a cycle is a hard delete that cascades (database `ON DELETE CASCADE`) to every task in it, their history and AI narratives, plus its pitches and retrospectives. An accidental delete of a cycle wiped its Debt/Improvement backlog. The dialog now loads the real impact first — new read-only `GET /api/cycles/{id}/delete-impact` (`CycleDeleteImpactDTO`: tasks, how many are done, pitches, retrospectives; ADMIN, like the delete) — lists it in a red warning with advice to move anything worth keeping, and for any non-empty cycle requires typing the cycle's name before **Delete** enables. An empty cycle deletes with one click as before; while the impact is loading, or if it fails to load, delete stays blocked / assumes the cycle is not empty. i18n in `en` + `fa` (the misleading sentence is gone). **Known gap, deliberately not changed here:** the delete itself is still permanent; making cycle delete a soft delete (`deletedAt`, like tasks and pitches) would let it be undone and is the better long-term fix. Tests: `CycleServiceTest`, `CycleControllerIntegrationTest`, `CycleList.deleteImpact.test.tsx`.

## [1.15.4] - 2026-11-09

### Fixed
- **Organization Settings → Email no longer shows editable boxes that did nothing.** Its SMTP host/port/user/from fields and the "Email Notifications Enabled" switch were stored in the database but nothing read them when sending (only the `SMTP_*` environment variables are used), so a server that was sending fine showed an empty form. The page is now a read-only status view fed by the new admin-only `GET /api/admin/settings/email-status` (host, port, login user, sender, reply-to, link base, whether STARTTLS is required — never the password; "Email is off" when `SMTP_HOST` is unset). *Send test email* now sends immediately and returns the mail server's real reason when it fails (`IEmailNotificationService.sendTest`), instead of the page showing "Email not configured" for every error, and is disabled when email is off. The unused database columns are left in place (no migration). Tests: `EmailStatusServiceTest`, `EmailNotificationServiceTest`, `EmailSettingsTab.test.tsx`.
- **Email notifications failed at runtime with a lazy-loading error (found the first time it was tried on a real server).** v1.15.3 read the recipient's address from `user.getPerson()`, but the address lives on the lazy `Person`, and the code paths that send mail — the Organization Settings *Send test email* endpoint and automation actions — run with no open database session (open-in-view is off, and `WorkflowAutomationEngine.execute`'s `@Transactional` does not apply to the self-invocation from `fire`/`runScheduled`), so reading it threw `LazyInitializationException` ("Could not initialize proxy [Person#4] - no session"); the settings page then showed its generic "Email not configured" toast. Unit tests with mocked users could not see this. New `EmailRecipientService.forUserId` loads the user inside its own read-only transaction and returns the address and greeting name; the notification service, the automation dispatcher and the test-email endpoint now use it by user id. `EmailRecipientServiceTest` runs with no surrounding transaction and asserts both that a detached user's person really is unreadable and that the service still resolves it. Lesson recorded: anything that must read an association from an entity handed to it, outside a request/transaction, should look it up by id.

## [1.15.3] - 2026-11-09

### Added
- **Email notifications now actually reach people, and automations can email.** The code to email on task assignment and @mention existed but could not work on a typical install, for four reasons, all fixed: (1) it only used `users.email`, which is almost always empty — the address lives on the linked person — so `EmailAddressResolver` now falls back to the person's address and treats placeholder domains (`.local`, `.invalid`, `.example`, `example.com`) and malformed values as "no address" instead of handing them to the mail server; (2) the button in every email used a relative link (`/backlog/12`), which does nothing in a mail client — links are now made absolute from `APP_BASE_URL`; (3) the *Notify Assignee* / *Notify Project Members* automation actions only created the in-app bell notification — they now also email the recipient; (4) the *Send Email* automation action was recognised but only logged — it now works: `subject` and `body` (with `{{placeholders}}`, filled after the JSON is parsed so a title containing a quote cannot break it) and an optional `to` of `assignee`, `project_members` (default), `project_managers`, an address, or a list mixing them, capped at 25 recipients. It fails loudly (a FAILURE in the execution log, with the reason) when SMTP is not configured or nobody has a usable address, rather than reporting success. New `automation-triggered` email template. The two seeded *Email* templates (cycle ended, appetite exceeded) now do something. Pitch-status emails still have no caller and are unchanged.
- **Mail hygiene for a shared sender mailbox.** `SMTP_FROM` accepts `Display Name <address>`; new `SMTP_REPLY_TO`; every message carries `Auto-Submitted: auto-generated` and `Precedence: bulk` so out-of-office replies do not go to a mailbox nobody reads; subjects are forced to one line (header-injection guard). Sending is now `@Async`, so assigning a task or posting a comment never waits on the mail server, and JavaMail connect/read/write timeouts (10 s / 15 s / 15 s) replace its default of waiting forever. Tests: `EmailNotificationServiceTest`, `EmailAddressResolverTest`, `WorkflowAutomationActionDispatcherTest`, `DashboardNotificationServiceTest`. New help guide `34-email-notifications.md`; `13-automations.md` corrected.

## [1.15.2] - 2026-11-09

### Changed
- **Task detail dialog is editable in place.** In the Backlog/Kanban task dialog, status, priority, assignee, pair assignee, estimate, actual hours and due date can now be changed directly without opening the Edit form (status/priority/assignee use their quick-change endpoints; the rest use the normal task update with the task's other fields unchanged). The dialog also gets **Copy link** and **Open full page** buttons at the top, and shared links use the key form `/backlog/MARK-100`; the full task page now accepts both `/backlog/100` and `/backlog/MARK-100`. Tests: `BacklogViewDialog.test.tsx`.

### Added
- **The Backlog shows each task's epic and can filter by it.** Kanban/Scrum list rows and board cards now carry an epic badge that links to the epic, and a new **Epic** filter (All epics / No epic / one epic) sits with the other filters. The choice is kept in the shareable link as `?epic=` and cleared by *Clear filters*. Shape Up projects are unaffected (their epics hold pitches, not tasks). Tests: `TaskEpicBadge.test.tsx`.
- **Full wiki control over MCP.** The MCP server had no wiki tools (only `add_comment` could touch a wiki page). New `WikiMcpTools` adds 7 read tools (`list_wiki_spaces`, `get_wiki_tree`, `get_wiki_page`, `search_wiki_pages`, `get_wiki_page_history`, `get_wiki_revision`, `list_wiki_permissions`) and 10 write tools (create/update/delete space; create/update/move/delete page; `restore_wiki_revision`; grant/revoke space permission). Every call goes through `WikiService` as the key's user, so per-space wiki ACLs, the optimistic-lock `expectedVersion` check, mentions, events and Knowledge Center re-indexing behave exactly as in the app. Page bodies can be sent as light `markdown` (converted to BlockNote blocks) or raw BlockNote `content`. `McpProjectScopeGuard` covers every tool: a project-restricted key only reaches spaces whose `projectId` is its project, `list_wiki_spaces` is narrowed, `create_wiki_space` is pinned to the project, and space-less search is refused. Not added to the ShipFlow Agent's allow-list. Tests: `WikiMcpToolsTest`, wiki cases in `McpProjectScopeGuardTest`.

### Fixed
- **Shared backlog filter link opened on the active cycle instead of "All cycles".** The address bar left `cycle` out of the URL while "All cycles" was selected, and a link with no `cycle` means "use the project's active cycle", so the recipient saw a different list than the sender. "All cycles" is now written as `?cycle=all` (the page already read it back). The read/write rules live in `utils/backlogCycleParam.ts`. Tests: `backlogCycleParam.test.ts`.
- **Notification bell: read vs unread, remove, clear all.** Unread notifications were indistinguishable from read ones and the per-row buttons were pushed out of the dropdown by long titles (so there was no visible way to remove one). Unread rows now have a dot, a stronger background and a bold title while read rows are dimmed; the list scrolls in a plain container so rows stay inside the menu and their *Mark as read* / *Delete* buttons are always visible; and a new **Clear all** (second click confirms) calls `DELETE /api/dashboard/notifications`, which removes every notification of the current user. The component's strings are now translated (`notificationCenter.*`, en + fa). Tests: `NotificationCenter.test.tsx`, `DashboardNotificationServiceTest`, `DashboardNotificationControllerIntegrationTest`.
- **Link previews missing for some shared URLs.** The key-style task links the task dialog's *Copy link* now produces (`/backlog/MARK-100`), a trailing slash (`/backlog/42/`), and the pitch/cycle sub-pages people actually share (`/pitches/{id}/hill-chart`, `/pitches/{id}/test`, `/cycles/{id}/hill-chart`, `/cooldown`, `/circuit-breaker`, `/qa-dashboard`) fell through to the generic site card; they now show the item's own card, and epics (`/epics/{id}`) get one too. The `/preview/**` handlers also no longer demand `Accept: text/html` — a fetcher sending `image/*` or `application/json` got a 406/500 and so no preview at all. Tests: `SocialCrawlerFilterTest`, `LinkPreviewControllerTest`, `LinkPreviewServiceTest`.

## [1.15.1] - 2026-11-06

### Fixed
- **Usernames are no longer case-sensitive.** A user whose account was `hooman` could not sign in typing `Hooman` (phones and browsers often capitalise the first letter) and got the generic bad-credentials error, which looks exactly like a wrong password. `UserRepository.findByUsername` / `findByUsernameWithPerson` now match ignoring case, and `existsByUsername` does too, so registration, SCIM and SSO can no longer create `Hooman` next to `hooman`. Safeguards: an exact-case match always wins, so an install that already holds two accounts differing only by case keeps resolving each correctly; if a typed spelling matches several accounts and none exactly, nobody matches (never "pick one"). The stored spelling stays canonical — the token's subject and every later lookup use it, and `AuthController.login` now reads it from the authenticated principal instead of echoing what was typed. **No migration:** a unique index on `lower(username)` was deliberately not added because it would fail to apply on an existing install that already has a case-only duplicate; the service-level check plus the tests below carry the guarantee. Email addresses still only work as a login where the username *is* the email address. Tests: `UserRepositoryUsernameCaseTest` (exact-wins, ambiguity, email-style names, null), `AuthControllerIntegrationTest` (mixed-case login returns the stored username).
- **Links shared in Microsoft Teams showed the generic ShipFlow card instead of the item's preview.** The preview hand-off only recognised a fixed list of chat-app crawlers, and Teams fetches links as `SkypeUriPreview` / `MicrosoftPreview`, which weren't on it, so it got the normal page. Both are now recognised. Chat apps cache previews, so re-share a link (or add `?x=1`) to see the new card.

## [1.15.0] - 2026-11-03

The **ShipFlow Agent** milestone (S69–S71): a mentionable AI teammate, agent actions you confirm, and scheduled agent loops. Originally labelled v1.16.0 in the planning docs; it ships as v1.15.0 because no release was cut under that number, and the following milestones move back down by one (Time to Value is now v1.16.0).

### Added
- **Link previews for the Backlog list.** A shared `/backlog?project=5` link (exactly what the Backlog list's copy-link button copies) used to show the generic site card ("Self-Hosted Project Management…") in WhatsApp, which made previews look broken. It now gets its own card via `/preview/backlog?project=N`: "Backlog: 13 open tasks · 3 in progress · 6 done", built from per-status counts only (new `TaskRepository.countByStatusForProject`) — no task titles and not the project's name. Only forwarded for a numeric `project` parameter; an unknown project previews as not found. The Bug Reports list and other list pages still show the generic card.
- **Epics and initiatives can now have image and video attachments.** Both only had a text description, so a mock-up or screenshot had to live somewhere else. The epic and initiative detail pages have a new **Attachments** section (drop area, thumbnails, full-size/video viewer, download, remove) for JPG/PNG/GIF/WEBP/SVG and MP4/WEBM/MOV/AVI, up to 20 MB each, checked in the browser before upload. Backend: `PlanningAttachmentService` plus `GET|POST /api/documents/planning/{epic|initiative}/{id}/attachments` and `DELETE …/{attachmentId}`. It reuses the media path bug reports use (`DocumentService.uploadMediaAttachment` → `UploadedDocument` rows keyed `EPIC`/`INITIATIVE`, stored through the object-storage SPI), so there is **no migration**, S3/MinIO works, and nothing is text-extracted or indexed. Access follows the project: viewing needs project access, adding/removing needs contributor rights, an epic/initiative with no project is refused for non-admins, and delete verifies the attachment really belongs to that epic/initiative so a contributor cannot delete an arbitrary document by id. Known limit, shared with every other attachment type: `GET /api/documents/{id}/download` only requires a login, not project access. Tests: `PlanningAttachmentServiceTest` (10), `PlanningAttachments.test.tsx`. Help guide `09-releases-bugs-roadmap.md` updated.
- **ShipFlow Agent, part 3 (S71): scheduled agent loops — a daily standup digest, a cycle-health check and betting-table prep, delivered to Slack, Teams or in-app.** Set them up from **Automations** (three new templates in an **Agent** category, or New Rule → an *Agent* action). **Scheduling is new to the engine:** a `SCHEDULE` trigger carries `{"cron":"0 0 9 * * MON-FRI","timezone":"Europe/Berlin"}` (six-field Spring cron; five-field accepted; refused if it fires more than once an hour) and the new column `workflow_automations.next_run_at` (migration `V2026_11_03_0002`, which also seeds the templates; the full chain re-verified on PostgreSQL 16). `WorkflowScheduler` ticks every minute and **claims** each due run with a conditional `UPDATE … WHERE next_run_at = :seen`, so with several replicas exactly one runs it and a digest is never posted twice; a slot missed by more than two hours (downtime) is skipped, not replayed; a broken schedule is parked instead of retried every minute. **What each loop does:** *Standup digest* (all methodologies) lists finished/in-progress/blocked/overdue tasks and new bugs; *Cycle health* compares share done to share of time elapsed (behind when it trails by more than 15 points) plus blocked/overdue tasks and, for Shape Up, high-risk pitches from `PitchHealthService`; *Betting prep* (Shape Up only) lists shaped pitches, the next cycle and its capacity from `BettingTableService`. Quiet runs are skipped ("nothing to report" / "no risks found"). **Trust:** the facts are built by code from the database; the model only adds one or two sentences, which `AgentLoopNarrator` throws away if the model fails, adds a link/@mention, runs long, or **quotes any number that isn't in the facts**; people-written titles pass through `OutboundText` so `@channel`/`<!here>`/Slack link syntax can't turn into a ping or disguised link. **Honest results:** the engine now records the action's own description (`Sent to Slack; skipped: Teams (not configured)`), and a run that reaches no channel is a FAILURE, not a success. Slack and Teams report nothing back, so "Sent" means handed to the configured, active provider. **Preview and Run now:** `POST /api/automations/{id}/preview` (builds the message, sends nothing) and `/run-now`, with buttons on the rule card; both need ADMIN/MANAGER and membership of the project, as does creating a loop (they read a project and post it to chat). UI: the rule form gets Schedule and Agent-loop sections (presets → cron, timezone, channels, look-back, AI toggle) instead of raw JSON, the rule card shows the next run. Engine change worth knowing: a run is now counted with a targeted `UPDATE` (`recordExecution`) instead of saving the whole detached automation, which would have written back a stale `next_run_at` and undone the claim. Tests: `WorkflowScheduleTest`, `WorkflowSchedulerTest`, `WorkflowAutomationRepositoryTest` (the claim proved against a real database), `WorkflowAutomationEngineTest`, the three builders, `AgentLoopNarratorTest`, `AgentLoopDeliveryTest`, `AgentLoopServiceTest`, `WorkflowAutomationServiceAgentLoopTest`, and frontend `agentLoopConfig`, `AutomationRuleForm.agent`, `AgentLoopPreviewDialog`, `AutomationsPage.agent`. New help guide `33-agent-loops.md`; `13-automations.md` updated.
- **ShipFlow Agent, part 2 (S70): the agent can propose changes — and nothing happens until you confirm.** Ask `@ShipFlow mark this done`, `…assign this bug to Sara`, `…create a task "X"` and, instead of acting, it replies with a **Proposed changes** list; the person who asked sees **Apply** / **Dismiss** under the comment. Apply runs the change *as that person* through the existing MCP write-tool layer — `McpToolDispatcher.executeWriteToolAs(...)`, the same tool implementations and service layer external tools use — under `McpProjectScopeGuard` with a throw-away key restricted to the thread's project, so a change cannot reach another project. **Allow-list:** `create_task`, `update_task`, `update_task_status`, `update_task_assignee`, `create_bug`, `update_bug_status`, `update_bug_assignee`, `update_pitch`, `update_pitch_status` (`AgentActionCatalog`, built from the live MCP tool definitions); anything else the model emits is dropped. **Controls, each tested:** only the requester can confirm or cancel; a conditional `PROPOSED→CONFIRMED` status update makes a double click or second tab run it once; proposals expire after 24 h (`app.agent.actions.ttl-hours`); the requester must be able to write in the project (not a READONLY account, contributor-or-better, owner or admin) both when it is offered and again when it is confirmed; at most 3 per reply; oversized arguments are rejected; a failure is stored on the proposal instead of thrown. The line shown for each change is rendered by the server from the real tool and arguments (never from model text), and is also written into the comment so it is visible in emails/MCP too. The model is only told about actions when the requester could make them. New table `agent_action_proposals` (migration `V2026_11_03_0001`, applied together with the whole 156-migration chain on a fresh PostgreSQL 16 to check order and DDL). New endpoints `POST /api/agent/actions/{id}/confirm|cancel`; `CommentDTO` gains `proposals`. Off switch for changes only: `app.agent.actions.enabled=false` (the agent keeps answering). Tests: `AgentActionServiceTest`, `AgentActionParserTest`, `AgentActionCatalogTest`, new cases in `AgentReplyServiceTest` and `McpToolDispatcherTest`, frontend `AgentProposals.test.tsx`. Help guide `32-shipflow-agent.md` updated.
- **Knowledge chunks now carry the project they belong to, so retrieval can be scoped by project.** Until now no embedded chunk ever had a `projectId` in its metadata, so `SecurityDocumentFilter`'s project check never fired and the Q&A widget's project isolation rested on team ids alone. New `KnowledgeProjectResolver` derives the project when a chunk is embedded — cycle, pitch (direct or via cycle), epic, initiative, release, meeting, wiki page (via its space), knowledge source, and uploaded documents (via the pitch/meeting/cycle they hang off), falling back to the item's pitch then cycle; content with no determinable project (reference documents, org-wide notes) stays project-less and visible as before. To make the filter correct rather than just stricter, the Q&A widget and the agent now filter with `UserService.getAccessibleProjectIdsForUser` (direct assignment **and** ownership **and** team access; `null` = unrestricted for ADMIN) instead of direct assignments only — filtering with the narrower set would have hidden a project's chunks from its own owner and team. **Known limit:** only content embedded from now on is labelled. Already-indexed chunks keep no label and stay visible until their source is embedded again (the admin reindex skips unchanged content by design, and the in-memory store cannot delete old vectors); see the help guide for what to do. Tests: `KnowledgeProjectResolverTest`, `KnowledgeIngestionServiceProjectMetadataTest`, `UserServiceTest`.
- **ShipFlow Agent, part 1 (S69): `@ShipFlow` in a comment thread now gets an AI reply.** Mention it on a task, bug report or wiki page and it answers as a comment with an **AI** badge, grounded in the item itself (read from the database, not the vector store), the last 10 comments, the `ProjectSnapshotService` project context and Knowledge Center chunks. The reply is produced in the background: `CommentService.createComment` publishes an `AgentMentionedEvent`, and `AgentMentionListener` (`@Async` + `AFTER_COMMIT` + `REQUIRES_NEW`, the `WikiKnowledgeListener` pattern) hands it to `AgentReplyService`, so the comment POST never waits on an LLM. **Access:** the agent has none of its own and answers *as the person who mentioned it* — no project access (or no wiki-space read) means no reply; retrieved chunks go through the Q&A widget's `SecurityDocumentFilter` with the requester's team/project ids, and if that filter is unavailable no retrieved content is used at all. **Read-only in this part:** it posts one comment and changes nothing (S70 adds propose→confirm, below). **Identity:** a `shipflow-agent` `User` created lazily on first use — *inactive* (cannot sign in, and `countByIsActiveTrueAndDeletedAtIsNull` means it takes no Community Edition seat) with a random unusable password, role `READONLY`; no migration needed. **Safety:** the agent's own replies are saved directly and never go through `createComment`, plus an `isAgent` guard, so threads cannot loop; the prompt tells the model to treat comment text as data and to answer only from the supplied context; no configured LLM, an empty question and an LLM failure each produce a short, honest comment instead of silence. The `@` picker offers ShipFlow first; the comments UI shows an AI badge and a "ShipFlow is thinking…" line that polls (3 s, stops after ~90 s) until the reply lands. Works with Ollama and Air-Gapped Mode like every other AI feature. Off switch: `app.agent.enabled=false`. Known limit, inherited from the Q&A widget: knowledge chunks carry team/cycle/pitch metadata but no `projectId`, so `SecurityDocumentFilter` cannot yet exclude another project's chunks that have no team — tightening that is tracked as follow-up work for S70. Tests: `AgentIdentityServiceTest`, `AgentReplyServiceTest` (access, silence cases, grounding, requester-scoped retrieval), `CommentServiceTest` (event publishing, loop guard, mention search), frontend `Comments.agent.test.tsx`. Help guide `32-shipflow-agent.md`.

### Fixed
- **Fixed: "Related" tasks showed up as blockers, and "Depends on" was shown backwards.** `TaskDependencyService.getDependenciesForTask` (and `TaskService.toDTO`, which feeds the backlog badges, the Kanban board and MCP) sorted links purely by direction — "source" = blocking, "target" = blocked by — and ignored the link type. So `A related to B` put A under B's orange **Blocked By** with a red "1 Blocker" badge, and `A depends on B` showed A as the blocker of B instead of the other way round (the reorder check already read it correctly, so the two disagreed). New `TaskDependencyPerspective` interprets every row from one task's point of view (BLOCKS: source blocks target; DEPENDS_ON: target blocks source; RELATED_TO: nobody blocks anybody) and is now the only place that decides it, including for reorder validation. `GET /api/tasks/{id}/dependencies` returns a third list, `related`, and every row carries `otherTaskId`/`otherTaskTitle` (the task on the far end from the asker's side — clients should show this instead of choosing source or target themselves); `blockedByCount`/`isBlocked` now count real blockers only, and `TaskDTO` gains `relatedTasks`. **Cycle detection** now follows blocking direction only: `RELATED_TO` can no longer be reported as "circular", a real loop through a `DEPENDS_ON` link (`A blocks B`, `B blocks C`, `A depends on C`) is now caught, and a harmless one is no longer rejected; it also runs iteratively. One link is allowed per pair of tasks whichever way round (a reverse blocking link still reports "circular", a repeat relation "already exists"). Linking tasks that have no cycle (backlog / debt work) no longer throws a NullPointerException; they only need to share a project. The task page's Dependencies card has a **Related** section, and its text and the type picker are translated (en + fa) instead of hard-coded English and raw enum names. The unused `findBlockingDependenciesByTaskId`/`findBlockedByDependenciesByTaskId` repository queries (their names said the opposite of what they returned) are gone. Tests: `TaskDependencyServiceTest`, `TaskDependencyControllerIntegrationTest`.
- **The Workflow Automations guide described actions as working that only log.** `SEND_WEBHOOK`, `SEND_EMAIL`, `ADD_COMMENT`, `CHANGE_TASK_STATUS` and `CREATE_TASK` are accepted and logged by `WorkflowAutomationActionDispatcher` but not carried out (its own Javadoc says so); the help guide `13-automations.md` presented them as working. It now says which actions actually run. Not fixed here: event-triggered rules fire for every project's events, not just their own (found while building S71; queued as its own task).
- **The cycle summary's "What We Bet On" (and the other narrative cards) showed raw `**bold**` asterisks.** `CycleSummaryPanel` printed the narrative text as plain text, but both the template and the AI write Markdown (`• **Instant Transfer UI** (14 days)`). It now renders through the shared `Markdown` component — the same one the retrospective summary already used — with line breaks preserved so the one-bet-per-line layout of the template text is unchanged, and with the component's HTML sanitising, which plain text never needed but AI-written content now benefits from. New `CycleSummaryPanel.test.tsx` uses the text from the report.
- **The "New task" button on an epic page looked disabled.** In Kanban/Scrum epics it was greyed out until a title was typed, with nothing saying why, so it read as broken. It is now always clickable: with an empty (or whitespace-only) title it shows "Type a title for the new task first" and puts the cursor in the title box instead of silently doing nothing. New `EpicTasksSection.test.tsx`. Note that Shape Up epics hold pitches, not tasks, so they have no New task control by design.


## [1.14.6] - 2026-11-02

### Fixed
- **Bug report links copied from the address bar showed the generic ShipFlow card instead of the bug.** The bug page settles on the bug-key URL (`/qa/bug-reports/BUG-150`), but `SocialCrawlerFilter` only matched a numeric id, so the URL people actually copy was never previewed. It now matches the key as well as the id (`LinkPreviewService.forBug` resolves either, by the same rule the bug page uses), and the legacy `/tasks/{id}` and `/bugs/{id}` links still found in older notifications preview too. A bug reference that is neither an id nor a key is refused by the preview route, and the preview page now HTML-escapes the `og:url` it prints. A new `LinkPreviewEndToEndIntegrationTest` fetches every shareable URL shape with a WhatsApp user agent through the real server (security chain, filter forward, controller), which MockMvc cannot do since it never dispatches a forward.
- **Wiki, initiative and roadmap links showed the generic ShipFlow card in WhatsApp/Slack previews.** `SocialCrawlerFilter` only recognised task, bug report, pitch and cycle URLs, so `/wiki/{spaceId}`, `/wiki/{spaceId}/{pageId}`, `/initiatives/{id}` and `/roadmap` fell through to the SPA's site-wide meta tags. They now get their own cards from `LinkPreviewService`, keeping its general-details-only rule: a wiki space shows its name and page count (`Wiki space · 3 pages`), a wiki page its title and space (`Wiki page · Engineering`), an initiative its name and status (`Initiative · Planned`), and the roadmap a fixed "Roadmap" card, since its URL carries no project. A wiki space with per-space grants (the same "restricted" test the Knowledge Center uses) previews only as "Wiki space" / "Wiki page", without names. A wiki page id from a different space, and deleted spaces/pages/initiatives, preview as not found. Help guide `12-plugins-mcp.md` updated.
- **Pages sat "pending" and felt slow on servers behind plain HTTP/1.1.** The service worker sent the never-ending notification stream (`GET /api/notifications/stream`) through the same network-first cache route as ordinary API reads. Workbox copies each response into the cache, which waits for a body that never ends, and when the page aborted and reconnected, the worker's own upstream request was not cancelled. Each reconnect left another open connection behind; browsers allow only 6 per origin over HTTP/1.1, so everything else queued. The stream now has its own network-only route registered ahead of the cache route. (A deployment should also serve HTTP/2, which removes the 6-connection ceiling: `http2 on;` in the nginx `server` block.)
- **Links in wiki pages looked like plain text.** They were clickable but had no color or underline, because the wiki editor ships no link styling and the app's base styles reset every `<a>` to inherit the surrounding text. Links inside the wiki editor now use the primary color with an underline and a pointer cursor; links elsewhere in the app are unchanged.

## [1.14.5] - 2026-10-30

### Added
- **MCP: roadmap tools.** `get_roadmap`, `get_epics` (read) and `create_initiative`, `create_epic`, `update_epic`, `add_epic_dependency`, `link_task_to_epic` (write). Until now the MCP server had no initiative, epic or dependency tools at all, so when a user gave Claude a picture of their roadmap and asked it to build it, the only thing it could do was call `create_task` and fill the backlog. The new tools' descriptions point a model at them for roadmap work and away from `create_task`, which gains an optional `epicId`. `add_epic_dependency`: `epicId` blocks `targetEpicId`. Like every existing MCP tool, these check project access for the key's user but do not apply an API key's single-project restriction and since #645 a project-restricted key is limited to its own project for these tools too (snake_case argument aliases are folded before the check, so they can't bypass it).

### Security
- **MCP now honours a project-restricted API key.** `ApiKey.restrictedToProjectId` was enforced only under `/api/v1/public/**`; the MCP server ignored it, so a key restricted to one project could still list and read every other project's tasks, pitches, bugs, cycles and test cases over MCP, and write into them — despite the in-app help guide saying otherwise. A new `McpProjectScopeGuard`, called by `McpToolDispatcher` before every tool and on every list result, closes this centrally. For a restricted key: `list_projects` returns only its project; list tools called without a `projectId` are narrowed to it; a task, pitch, cycle, bug (by id or `bugKey`), test case, epic or bug attachment is resolved to its project and refused if it is elsewhere; write tools with a foreign project/cycle/pitch/task reference are refused; and every refusal is the same generic "not found or not accessible" error whether or not the id exists, so ids cannot be probed. `create_pitch` requires an `epicId` in the key's project; wiki-page comments and `wise_architecture_get_files` (no project link) are refused. The guard is **fail-closed**: a tool with no rule is refused for restricted keys, so a future tool cannot bypass the restriction by omission — new MCP tools must add a case to `McpProjectScopeGuard.authorize`. Unrestricted keys are unchanged. Tests: `McpProjectScopeGuardTest` (every tool, own vs foreign vs unknown id, unrestricted passthrough, result filtering) plus restricted/unrestricted cases in `McpToolDispatcherTest`. `MCP_CLIENT_SETUP.md` and help guide `12-plugins-mcp.md` updated.

### Fixed
- **A task couldn't get an attachment while it was being created, and Kanban/Scrum tasks couldn't be put under an epic from the task dialog.** Reported on a Kanban project: the New Task dialog had no attachments at all (the Attachments card only existed once the task did, in its view dialog), so a screenshot meant creating the task and then opening it again, even though the help guide already said files added before creation are queued and uploaded. And although tasks gained an epic in the previous change, the Backlog's create/edit dialog had no field for it. The New Task dialog now has an Attachments drop zone; picked files (several at once, same 10 MB and type rules as the Attachments card, checked on pick) are uploaded right after the task is created, and if any fail the task is still saved and the failed files are named. The Edit dialog shows the task's Attachments card. In Kanban and Scrum projects the dialog has an **Epic** field for top-level tasks; clearing it on edit calls `PATCH /api/tasks/{id}/epic`, because a null `epicId` on a task update means "unchanged".
- **Kanban and Scrum epics showed "pitches" under them on the roadmap and had no way to hold the project's own work.** Reported on a Kanban project: expanding an epic on the roadmap listed pitches, and the epic page offered only pitch controls (quick idea, AI Pitch Writer, start shaping). Tasks had no link to an epic at all. Tasks now carry an optional epic (`tasks.epic_id`, migration `V2026_10_27_0001__add_epic_id_to_tasks`, checked against PostgreSQL 16). In Kanban and Scrum projects the roadmap expands an epic into its top-level tasks (with a due-date marker), the epic page shows a Tasks section (link an existing task, create one in the epic, unlink), and a task's detail view gets an Epic field. Shape Up projects are unchanged and keep pitches. Epic progress now counts done pitches and done top-level tasks together; the status-based fallback still applies to an epic with neither. Deleting an epic unlinks its tasks. New endpoints: `GET /api/epics/{id}/tasks`, `PATCH /api/tasks/{id}/epic`. The roadmap response gains `projectType`, `projectName` (declared before but never filled), and per-epic `tasks`.
- **Epic dependencies never appeared on the roadmap.** They were saved and shown on the epic page, but the timeline response did not include them and the page drew nothing; adding or removing a dependency also did not evict the cached roadmap. The response now carries a `dependencies` list (only pairs where both epics are in the project and not deleted), the roadmap draws an arrow from the blocking epic's bar to the blocked one (red when the blocked epic starts before the blocker ends), each epic row shows a "Blocked by / Blocks" indicator, and a legend switch hides the arrows. Dependency changes and task changes now evict the roadmap cache.
- **Link previews now show only general, non-sensitive details — and cover bug reports.** Link previews are served to chat-app crawlers with no login, so what they return is readable by anyone with (or able to guess) the URL. `LinkPreviewController` used to read straight from the repositories and put the first 160 characters of a task's description (or a pitch's problem statement) into `og:description`, and its own test locked that in. That was never the intent: previews are meant to come from a lightweight lookup of general fields. A new `LinkPreviewService` is now that lookup. It returns the title plus a one-line summary built from the kind of item and status-style labels only — `Task · Backlog · Urgent`, `Bug report · High · Open`, `Pitch · In Progress`, and the existing cycle summary — and never any free text a person wrote. Soft-deleted tasks and pitches now preview as not found (they previously still resolved by id, so deleting something did not withdraw its preview). Bug reports (`/qa/bug-reports/{id}`) get previews too, via a new `/preview/bug/{id}` handler and a `SocialCrawlerFilter` pattern. **Behaviour change:** a preview no longer contains description text. List links such as `/backlog?project=5` still show the general ShipFlow card, by design — only a link to a single item can be described — and the copy-link button on the Backlog and Bug Reports lists copies exactly that list URL, which is how a list link gets shared when a task was meant. The help guide section on link previews is corrected accordingly (it previously promised "title and description" and listed bug reports as having a copy-link button they do not have), and `CLAUDE.md` gains a short "preview a new kind of item" recipe. Tests: 10 new `LinkPreviewServiceTest` cases (including a credential-shaped description that must never appear), the controller tests rewritten around the service with every host/proxy/escaping/not-found case kept, and the crawler-filter test extended.
- **The ShipFlow logo had a fake "transparent" checkerboard painted into its pixels, so it appeared in every link preview and icon.** The master `icon.png` and every PNG derived from it (`android-chrome-192x192`, `android-chrome-512x512`, `apple-touch-icon`) were opaque images whose grey squares were literal pixel data — the usual result of exporting an image from a tool that shows transparency as a grid. It showed up as a checkerboard behind the arrows in WhatsApp/Slack previews (the 512px file is the default `og:image` for the site, the SEO helper, and every task/bug/pitch/cycle preview), on the Android and Apple home-screen icons, and as the in-app logo tile in the sidebar and login page (where it was served as a 7.8 MB, 2048px download for a ~32px image). The arrows are now cut out of the original with a real alpha channel — same design — and the shipped icons are the logo on solid white: `android-chrome-*` at 62% of the canvas so the 512 stays inside the maskable safe zone the PWA manifest declares, `apple-touch-icon` opaque as iOS requires, and `icon.png` (the in-app tile) a 512px white tile so the dark-navy arrow keeps its contrast on dark themes. Total icon weight drops from ~8.3 MB to ~0.15 MB. A transparent 1024px source is kept at `frontend/brand/logo-master-1024.png`, outside `public/` so it is not shipped. Note the default `og:image` in `index.html` is an absolute `https://shipflow.dev/...` URL, so a self-hosted instance's generic link card still pulls its image from shipflow.dev until that host serves the new file.
- **On a phone, the Kanban boards now scroll sideways when you swipe on a card.** The backlog board and the bug-report board only moved horizontally if the finger started in the gap between two lanes; a swipe that started on a card or anywhere inside a lane went nowhere. Each lane's card list is a `ScrollArea`, and its viewport carried `overscroll-contain`, which stops a gesture from passing to the scroller around it — so the board never saw the sideways swipe. `ScrollArea` gains an optional `viewportClassName` (the default is unchanged), and both boards pass `overscroll-y-contain overscroll-x-auto`: the lane still keeps its own vertical scroll contained, while sideways swipes now reach the board.

## [1.14.4] - 2026-10-21

### Fixed
- **Managers could open People but not add or edit anyone.** `PersonController` create and update require `USER:CREATE` / `USER:UPDATE`, but migration `V58` gave `MANAGER` only `USER:READ` ("Manager can read users"), while the People page showed **Add Person** and the edit buttons to every role. A manager clicking either got "You don't have permission to perform this action." Found on a production instance. The `USER` resource gates exactly those two endpoints and nothing else (managing login accounts is a separate ADMIN-only rule: `UserController` is `hasRole('ADMIN')` and `POST /api/auth/register` exempts only an admin from the registration gate), so the new migration `V2026_10_21_0001__grant_manager_person_create_update` grants `MANAGER` create and update on people and nothing wider; it is idempotent against the unique `(role, resource_type, permission_type)` constraint, was run twice against PostgreSQL 16 to confirm, and takes effect immediately because `PermissionService.hasPermission` reads the table directly rather than a cache. On the page, Add Person and both Edit buttons now show only for ADMIN and MANAGER, and the **Create user account** option shows only for ADMIN — previously a manager who could add a person would still have hit a failure on the account step. The role rules live in a small tested helper, `utils/peoplePermissions.ts`, so the page and its test cannot drift. `PERMISSION_MATRIX.md` updated (MANAGER now ✅ for `USER` create/update) with a note that this resource covers people, not login accounts.

## [1.14.3] - 2026-10-20

### Fixed
- **A project created by a MANAGER saved with a success message and then never appeared for them.** `ProjectController` lets MANAGERs create projects, but non-admins only see a project they own, are assigned to via `user_projects`, or reach through a team — and `ProjectService.create()` granted the creator none of those (it only set an owner if the request named one). The project existed in the database with no assignment, so it was missing from the creator's project list and switcher and direct navigation was refused. Found on a production instance where a manager created "Marketing" and could not see it. `create()` now gives a non-admin creator `MANAGER` access to the new project (ADMINs need no row; if the creator is the named owner nothing extra is written; creation outside a request, e.g. a seeder, is unaffected). Projects created before this fix are not backfilled and need the creator added from User Management → Project Access.
- **Every non-admin got a red "You don't have permission to perform this action" toast on the Meetings page, and managers silently got the wrong cycle defaults.** `MeetingList` and `CycleForm` both fetched `GET /api/admin/settings`, which is `hasRole('ADMIN')`. Each caught the resulting 403 so the component carried on, but the app's global response interceptor toasts any 403 before that `.catch` runs, so the message appeared on every visit even though nothing the user did was wrong. `MeetingList` now uses `/admin/settings/meeting-types` (already open to any authenticated user). `CycleForm` had no non-admin source for the default cycle/cooldown/sprint lengths and fell back to hard-coded 6/2/2 weeks, ignoring the organization's configured values; new `GET /api/admin/settings/cycle-defaults` (any authenticated user) returns only those three numbers, so the full settings endpoint stays admin-only. Denied requests are still not logged server-side — `GlobalExceptionHandler` returns the 403 without writing a line — which is why this took tracing the frontend rather than reading logs.

## [1.14.2] - 2026-10-18

### Added
- **MCP: `get_comments` read tool.** Reads the comment thread on a task or bug report (by `entityId`, or `bugKey` for a bug). Until now MCP clients could post a comment with `add_comment` but not read the thread. It is a read tool, so it works without write scope. An entity that doesn't exist returns an error rather than an empty list.
- **Bug Reports: "No release" option in the release filter** — lists bugs without a target release (shareable as `release=none`).
- **Backlog: shareable filtered views** — the Backlog's filters (cycle, search, status, priority, assignee, creator, dependency, category, "my tasks", sort) are now kept in the URL, and a new copy-link button next to Export CSV copies it. The link also carries `project=`, so the recipient opens it in the right project.
- `PATCH /api/qa/bug-reports/{id}/assignee`: sets or clears a bug's assignee, mirroring the existing `/qa-assignee` endpoint.

### Fixed
- **"Create user account for this person" on the People page never created the account — and reported success anyway.** The form validated the password length and role when the box was ticked, then POSTed the whole form to `/api/persons` and showed "Person and user account created successfully". But `CreatePersonRequest` on the backend has only `name`/`email`/`avatarUrl`/`department`/`skills`/`bio`/`isActive`, so Spring silently discarded `createUser`/`username`/`password`/`userRole`, and `PersonService.createPerson` only ever saves a Person — `/api/auth/register` was never called from this page at all. The green toast made it look like it had worked, so the gap was only noticed on a production instance after two people had been onboarded with no login. `handleSave` now makes the second call explicitly, passing the newly-created `personId` so the account is linked to the right person, and reports the partial state (new `peopleManagement.personCreatedUserFailed`) when the person saves but the account does not, instead of a blanket success. The person POST now also sends only Person fields — the plaintext password was previously included in the `/api/persons` request body, where it was discarded but needlessly exposed. 4 regression tests.
- **The app served its entire frontend uncompressed, so every cold load pulled ~2.1 MB over the wire.** Reported as "it takes long to load everything" and confirmed by measurement against a production instance: `GET /assets/index-*.js` returned 1,940,546 bytes with no `Content-Encoding` header *even when the client sent `Accept-Encoding: gzip, deflate, br`*, plus 207 KB of CSS the same way, and there is no reverse proxy in front adding compression. The cause is simply that Tomcat ships with compression disabled and the app never turned it on — the server itself was blameless (load average 0.05, app CPU 0.2%, 2.5 ms to serve that bundle locally), which is why this never looked like a server problem. Enabled `server.compression` for the text types the app actually serves, with a 1 KB floor. Measured on the real bundle: **2102 KB -> 580 KB, a 72% reduction** on every first visit and after every deploy (hashed asset names are immutable-cached, so a deploy re-downloads them). Note `text/javascript` had to be listed explicitly — that's what Vite's bundle is served as, and a MIME type missing from the list is silently sent raw. New `ResponseCompressionIntegrationTest` asserts the header and the on-the-wire byte count using the JDK HTTP client (`TestRestTemplate` transparently decompresses, which would make the test pass whether or not compression was on); verified it fails with the setting disabled.
- **A bug report could be created with no project at all, which made it invisible in every bug list, board and backlog view — it could only ever be opened by its direct URL.** Found on a production instance where 29 bug reports had silently accumulated in this state: `GET /qa/bug-reports/{id}` returned them fine (no project scoping), while the list view never showed them, because `BugReportSpecification` matches on `project_id = ? OR cycle.project_id = ?` and an unscoped bug matches neither — so the bugs existed, were assigned, and were simply unreachable unless the viewer happened to switch to "All Projects". Root cause: `BugReportService.createBugReport` derived the project from an explicit `projectId`, from the pitch's cycle, or from the cycle, and then accepted whatever it ended up with — including nothing. The UI's own Report Bug button is disabled in All Projects mode, but the REST endpoint and the `create_bug` MCP write tool (whose schema described every association scope as optional) had no such guard. Fixed on three fronts: (1) the project is now also derived from the linked task (directly, else via the task's cycle) and from the linked test run (its cycle, else its pitch's cycle), so more callers resolve one automatically; (2) a bug that still has no project after all derivation is rejected with `error.bug.project.required` rather than saved as an orphan, and `create_bug`'s tool description/schema now states that a project is required and how it is derived; (3) new Flyway migration `V2026_09_16_0001__backfill_bug_report_project.sql` backfills `project_id` for existing orphans from their cycle, pitch, task or test run. Orphans with no linked scope at all can't be derived and are left alone — the Bug Reports list now shows a Project column in the All Projects view, marking those rows "No project" so they can be found and reassigned with the detail dialog's existing "Move" action.
- **Moving a bug report to another project returned HTTP 500 even though the move had already succeeded**, so the UI reported a failure on an action that actually worked. `BugReportService.moveBugReportToProject` was the only mutating method in that service without `@Transactional`; with `spring.jpa.open-in-view=false` (production), each repository call ran in its own short transaction, so building the response DTO dereferenced the bug's lazy `reporter`/`assignee` associations with no open session and threw `LazyInitializationException` *after* the commit — the same failure mode as v1.14.1's `SprintTaskSuggestionService` bug. Found while using this exact endpoint to recover the project-less bug reports described above. New `BugReportServiceMoveLazyLoadingIntegrationTest` reproduces it with a real Hibernate session lifecycle (no test-level `@Transactional`, which would hold the session open and hide the bug).
- **Bug tags weren't saved** when a tag was typed but not confirmed with Enter before clicking Save. The modal now includes any pending tag text (comma-separated) in the saved list, and also adds it when the tag field loses focus.
- **The assignee disappeared in the bug detail view.** The inline picker only listed project members, but a bug can be assigned to any person, so a non-member assignee matched no option and showed up blank. The current assignee and QA assignee are now always in the list. Picking "Unassigned" there now actually clears the assignee; the full update ignores a null `assigneeId`, so it goes through the new PATCH endpoint.
- **The bug detail view never showed the release**, although the edit form did. The detail view now shows the target release, and the fixed-in release when one is set.
- **A link to another project's item opened under your own last-selected project.** Detail pages (bug, task, pitch, cycle, epic, initiative, release, test case) now switch the tab to the item's project, via `ProjectContext.followEntityProject` / `useFollowEntityProject`. Only the current tab changes; the default project for new tabs stays as it was. Also fixed the Bug Reports page's filter-to-URL sync: it ran before ProjectContext had read `?project=` and removed the parameter, so shared filtered bug links opened in the wrong project.

## [1.14.1] - 2026-09-10

### Fixed
- **The global Q&A widget couldn't reliably answer even the most basic documentation questions** ("what is a hill chart", "what happens at the Community Edition user limit") **despite the content existing in the help guides** the widget's own suggested prompts explicitly invite ("Find docs about a feature", "What does a specific term mean?"). Root cause: for a generic, non-entity-scoped question, `QAService` ran one plain similarity search across the *entire* shared vector store — help-guide chunks competed unfiltered against every embedded business chunk (cycles, pitches, risk summaries, wiki pages...), and on a non-trivial org, business chunks statistically crowd the on-topic guide content out of the top-K. The dedicated Help & Guides feature (`HelpGuideAIService`) already solved this for its own search path with a `source=help-guide` metadata-filtered query; `QAService` never got the same treatment. Fixed by merging in a dedicated help-guide-filtered search (mirroring `HelpGuideAIService#searchHelpGuideChunks`'s exact two-tier approach — metadata filter first, over-retrieve-then-filter fallback if the store doesn't support it) whenever a question isn't already scoped to a specific cycle/pitch/team, so guide content always gets a fair chance to surface alongside business context.
- **A bug report could occasionally get created twice from a single submission.** Root cause: the PWA's service worker queues every non-GET `/api/**` request for background-sync retry (`sw.ts`), with no distinction between idempotent and non-idempotent calls — if a `POST /api/qa/bug-reports` request actually succeeded server-side but appeared to fail client-side (dropped connection, backgrounded tab), the service worker later replayed the exact same request once connectivity returned, creating a second row. Fixed with a client-generated idempotency key: `BugReportModal` mints one UUID per "open the modal to report a new bug" session and sends it with the create request; `BugReportService` now checks for an existing bug report with that key before creating a new one, and the `bug_reports.idempotency_key` column carries a DB-level unique constraint as a backstop against a genuinely concurrent replay. Also closed a smaller, secondary gap while investigating: the submit button's `disabled={loading}` state doesn't take effect until the next render, so two clicks landing before that render could both slip through — replaced the state-based check with a `useRef`-backed synchronous guard, which a state read can't provide (confirmed by a test that reproduces the race and would have failed against the old state-only guard).
- **The context-aware Q&A button on Cycle Detail, Pitch Detail, and Sprint Planning was completely unreachable — every click actually opened the generic, project-wide Knowledge Center Q&A instead.** `Layout.tsx` renders a global `QAFloatingButton contextType="knowledge"` at a fixed position on every page with no route check, and it painted on top of (and silently intercepted every click meant for) the page-specific `contextType="cycle"`/`"pitch"` button each of those three pages renders at the identical position — so asking "what's the goal of this sprint" from a Cycle Detail page got a generic, ungrounded answer citing unrelated cycles instead of that sprint's actual data. Found by validating v1.14.0's "Grounded Q&A" claim live rather than assuming a passing merge meant it worked as described. Fixed by hiding the global button on the three routes that render their own (`/cycles/:id`, `/pitches/:id`, `/sprint-planning`); every other route is unaffected. New `Layout.test.tsx` coverage asserts the correct button is shown per route.
- **`POST /api/ai/sprint-task-suggestions/{cycleId}/generate` (Sprint Planning's "Suggest Tasks with AI", shipped in v1.14.0) returned HTTP 500 on every call in production.** Found by validating the live v1.14.0 release end-to-end rather than assuming a clean merge meant a working feature — the equivalent pitch-based suggestion endpoint worked fine on the same instance, isolating the bug to the new Sprint code path rather than the LLM provider config. Root cause: `SprintTaskSuggestionService.suggestTasks()` loaded the `Cycle` via a plain `cycleRepository.findById()`, then read the lazy `cycle.getProject()` association after that repository call's own transaction had already closed (`spring.jpa.open-in-view=false` in production, no ambient transaction on the service call) — throwing `LazyInitializationException`, caught only by the generic 500 handler. Every other caller of `cycle.getProject()` outside a guaranteed-open session already used `CycleRepository.findByIdWithProject` (an existing `LEFT JOIN FETCH` query); `SprintTaskSuggestionService` is now consistent with that pattern. The existing unit test suite couldn't catch this — it mocks the repository to return an already-fully-built POJO, which has no real Hibernate proxy to fail on — so a new `SprintTaskSuggestionServiceLazyLoadingIntegrationTest` exercises the real repository and service with no test-level `@Transactional`, matching production's session lifecycle; verified it reproduces the exact exception without the fix and passes with it.
- **Public Roadmap's "Long-Term Vision" section still showed pre-shift version numbers after the v1.14.0 roadmap renumbering.** When the Scrum-parity feedback batch absorbed the v1.14.0 slot and every later milestone shifted up by one (see the v1.14.0 versioning note in `CLAUDE.md`), the `upcomingPhases` entry was correctly renumbered, but five `futureVision` card titles ("Time to Value (v1.16)", "Dev Loop (v1.17)", "Stakeholder View (v1.18)", "Platform Trust (v1.19)", "Knowledge & Docs Graph (v1.20)") and the section subtitle ("...after v1.15's ShipFlow Agent...") were missed — they read from separate i18n string literals that embed the version number in the text rather than deriving it, so nothing caught the drift. Found by validating the live production site after release rather than assuming a successful merge/tag meant every claim was actually correct. Now read v1.17/v1.18/v1.19/v1.20/v1.21 and "v1.16's ShipFlow Agent", matching `CLAUDE.md`'s Future milestones table.

## [1.14.0] - 2026-09-09

### Added
- **ShipFlow is moving to an open-core model: this public repository is now the Community Edition, and a signed licence file unlocks commercial features and lifts Community limits.** Licence files are `{"payload": {...}, "signature": "<base64 Ed25519 signature>"}`, verified with the JDK's built-in Ed25519 support (`java.security.Signature`, no third-party crypto library) against a public key configured via `app.license.public-key` (env `APP_LICENSE_PUBLIC_KEY`, base64 X.509 SubjectPublicKeyInfo) — unset means the licence can never be verified and every instance runs as Community Edition, logged once as a WARN. A licence can be uploaded via `POST /api/license` (admin-only, replacing the single `license_file` DB row) or dropped at `app.license.file` (default `./config/shipflow.license`); an uploaded row always wins over the file. Status is `MISSING` / `VALID` / `GRACE` (expired under 30 days) / `EXPIRED`, re-checked at startup and daily, and never throws on a bad file — a malformed or unverifiable licence degrades to Community Edition rather than crashing. New `LicenseService`/`LicenseLimits` in the `license` package; a `@RequiresLicensedFeature("name")` annotation + AOP aspect throws `LicenseFeatureException` (403 `license.feature.required`) for future gated features — no existing feature is gated by this release. **Community Edition limits**: max 10 active users (creating or reactivating an 11th returns 409 `license.seats.exceeded`, never deactivates anyone) and max 5 enabled workflow automation rules (409 `license.automations.exceeded`); a VALID/GRACE licence raises the seat cap to `licensedSeats × 1.1` and removes the automation cap entirely. New `GET /api/license/status` (any authenticated role), `POST /api/license` and `DELETE /api/license` (admin-only); a "Licence" tab in Organization Settings shows status, licensee, seats used, features, and dates, with upload (file or paste) and remove, plus a dismissible admin banner during the grace period or after expiry. New Flyway migration `V2026_09_07_0001__license_file.sql`. Help guide `30-licensing.md`.
- **Scrum projects now have a board — the "Active Sprint Board", a new Sprint Board page that was simply missing.** `scrumWorkspaceItems` filtered the Shape Up Pitch Board and Betting Table out of Scrum's sidebar (correctly — neither concept applies to Scrum) but never added anything back, so Scrum projects had no board of any kind. New `SprintBoardPage.tsx` (route `/sprint-board`) is a Kanban-style board scoped to whichever sprint is currently active, reusing the existing `KanbanBoard` component; an empty state links to Sprint Planning when no sprint is active. Viewing or editing a task opens the regular Task Detail page rather than a new dialog, matching how the per-pitch Kanban board already works. Help guide `17-project-types-scrum-kanban.md` updated.
- **Scrum projects now get their own Reports page instead of falling through to the Shape Up pitch/appetite report, which didn't apply to them.** New "Sprint" tab (per-sprint burndown, a new burnup chart tracking completed points against total scope, and a new Sprint Report card — completion rate, planned vs. completed points, a task breakdown by status, and a callout when tasks were added to the sprint after it started) and "Releases" tab (project-wide velocity plus a new release report table — task/point completion and target vs. actual date per release). Burndown and velocity moved here from Sprint Planning, which now stays focused on backlog grooming and capacity planning. New backend: `BurnupService`/`BurnupController` (`GET /api/cycles/{cycleId}/burnup`), `SprintReportService`/`SprintReportController` (`GET /api/cycles/{cycleId}/sprint-report`), `ReleaseReportService`/`ReleaseReportController` (`GET /api/projects/{projectId}/release-report`) — all mirror the existing `BurndownService`/`VelocityService` conventions and read from existing `Task`/`Cycle`/`Release` data, no schema change. Scrum demo project (`ScrumDemoInitializer`) now also seeds two releases so the new Release Report has real data out of the box. Help guide `07-reports-ai-other.md` updated.
- **AI task suggestions and the Q&A assistant now have Scrum parity with Shape Up, closing a gap where both AI features only worked on pitches.** Sprint Planning gets its own "Suggest Tasks with AI" (new `SprintTaskSuggestionService`/`SprintTaskSuggestionController`, `POST /api/ai/sprint-task-suggestions/{cycleId}/generate`), grounded in the selected sprint's goal, name, and existing tasks (to avoid obvious duplicates) rather than pitch appetite/rabbit-holes/Figma context, which don't apply to Scrum; suggestions carry a new `SuggestionSource.SPRINT` value and a "Sprint" badge. Accepted suggestions are created directly under the sprint with no pitch — `BulkCreateTaskRequest.pitchId` is now optional, and `TaskService.bulkCreate` categorizes pitch-less tasks as `DEBT_IMPROVEMENT` (opportunistic work not tied to a pitch) rather than `PITCH_SCOPE`. Sprint Planning also gets the same per-context `QAFloatingButton` (`contextType="cycle"`) that Pitch Detail and Cycle Detail already have — the Backlog page didn't need one added since `Layout.tsx` already renders a global Q&A button on every page. Help guide `24-ai-task-suggestions.md` updated.
- **Project Agreements — a per-project log for "we agreed X" decisions that aren't work items.** A tester's feedback noted that not everything discussed in a meeting belongs on the Task board — a review cadence, an on-call ownership split, a scope boundary are agreements, not deliverables, and logging them as tasks pollutes the backlog while logging them nowhere gets them forgotten. New `ProjectAgreement` entity: title, agreement text, agreed date (defaults to today), and an optional link to the `Meeting` it originated from — most agreements won't have one, which is fine. `GET/POST /api/projects/{projectId}/agreements`, `PUT/DELETE .../{agreementId}` (soft delete only), gated by the existing `PROJECT` permission resource (same pattern as `TagController` — the `MEETING` resource type exists in the enum but has no seeded permission rows anywhere, so using it would have silently locked everyone out). New "Project Agreements" section on the Meetings page. New Flyway migrations `V2026_09_09_0001__add_project_agreements.sql` / `_0002__add_project_agreements_aud.sql` (Envers audit table). Help guide `31-project-agreements.md`.
- **SSO and SCIM user provisioning now also respect the Community Edition seat cap.** `SsoService`'s first-login auto-provisioning and `ScimService`'s user creation / PATCH-driven reactivation previously wrote `User` rows directly, bypassing the same seat-cap check `UserService` already enforced on registration and admin reactivation. Both now call the same shared `LicenseLimits.assertSeatAvailable(long)` rather than a second, hand-rolled check: reaching the cap fails SSO login with the existing 409 `license.seats.exceeded` (no user created) and refuses SCIM create/PATCH-reactivate the same way; SCIM deactivation and patching an already-active user are never blocked. A follow-up pass found the same gap in SCIM's PUT-based `replaceUser` — `findActiveUserById` filters only on `deletedAt`, so an inactive-but-not-soft-deleted user (e.g. after `UserService#deactivate`) could be reactivated via PUT with no seat check at all — and closed it the same way, with replacing an already-active user or deactivating still never blocked.
### Fixed
- **Scrum-project UI leaked Shape Up vocabulary in several places, and two unrelated cross-cutting bugs — found in a tester's feedback pass.** Fixes: (1) the AI-Suggested Deliverable Tasks dialog's "Create Selected" button silently disabled with no explanation whenever the pitch had no cycle yet — it now shows an inline note explaining a cycle is required (the requirement itself is correct per the existing Pitch-Scope-tasks-need-a-cycle decision, only the missing explanation was the bug); (2) the Sprints page's search box and phase filter dropdown ("Shaping & Building" / "Betting & Cooldown") rendered unconditionally even for Scrum projects, which have no such phases — search now reads "Search sprints..." and the phase filter is hidden entirely for Scrum; (3) Sprint Detail's Notes panel was titled "Cycle Notes" for Scrum projects (this page doubles as both Cycle Detail and Sprint Detail) — now reads "Sprint Notes" when viewing a Scrum project; (4) the Reports page had no Scrum-specific gating and fell through to the Shape Up pitch/appetite report table, which doesn't apply to Scrum — it now shows the same "not available" empty-state treatment Kanban already had, pending dedicated sprint-native reports; (5) Retrospective item text rendered pasted URLs (e.g. a Wiki page link) as plain text instead of a clickable link — items now render through the same markdown + `remark-gfm` auto-linkify pipeline already used by Comments; (6) the Kanban board's "view task" dialog had no attachments or comments UI at all, unlike the full task detail page — both are now included, matching what the full page already renders.
- **Back-navigation was inconsistent across ~15 detail/form pages, and switching projects in one browser tab could silently change the project shown in another already-open tab.** Back buttons split between `navigate(-1)` (browser history — breaks when the page was opened via a deep link, notification, or a fresh tab with no history entry to pop) and a hardcoded parent route (always discards whatever filter/tab/sort state the user had on the list page they came from). Both are replaced by a shared `useBackNavigation(fallbackPath)` hook: list/parent pages now navigate in with `state: { from: <current path+search> }`, and the detail/form page's back action returns there if present, falling back to the same fixed parent route as before when it's absent (deep link, notification, fresh tab) — so today's working case never regresses, and the common in-app case (click into a filtered list, then go back) now actually returns to that filtered view. Rolled out to Epic/Release/Initiative list+detail+form pages, Task Detail, Pitch Detail, Cycle/Sprint Detail, Test Case Detail, Bug Report Detail, Advice History, Wise Architecture, Pitch Comparison, and the MCP Usage Report. Separately, `ProjectContext`'s active-project selection moved from `localStorage` (shared across every tab on the origin) to `sessionStorage` (per-tab); a brand-new tab still seeds itself from the last selection made anywhere (via `localStorage`, mirrored into its own `sessionStorage` on first read) but from then on tracks its own project independently — switching projects in one tab can no longer bleed into another tab on its next reload.
- **A Task's Test Cases panel had a dead end past its first 5 items.** Unlike the Pitch variant (which links out to a real `/pitches/:pitchId/test` list page), the Task variant's "+N more" text under a >5-item list wasn't clickable at all, and its one button was always "Add Test Case" — there was no way to see a task's full test-case list short of going to the global `/qa/test-cases` page, which has no task filter at all and would show every test case in the project. Fixed by expanding the list in place instead (the full set is already fetched client-side): the overflow text is now a "Show N more" button that reveals the rest of that task's test cases without navigating anywhere. Pitch's existing "View All" behavior is unchanged.
### Changed
- **ShipFlow moves from the MIT License to the Elastic License 2.0 (ELv2), effective with the next release after v1.13.1.** The maintainer made this change so ShipFlow stays free to use, modify, and self-host, while preventing third parties from reselling it as a hosted/managed service or circumventing license-key-protected functionality (a separate, upcoming PR adds the license-key subsystem itself; ELv2's no-circumvention clause is what covers it going forward). **Nothing changes for the overwhelming majority of users**: self-hosting for your own team or organization, modifying the code, building plugins/integrations, and using ShipFlow internally at a for-profit company all remain fully free, exactly as under MIT. What newly requires a commercial license is narrow: operating ShipFlow as a hosted or managed service for third parties (SaaS resale, white-label offerings), and removing or bypassing license-key gating. Every release up to and including v1.13.1 remains MIT-licensed and unaffected — see the new `LICENSE-MIT` file; forks taken from those versions are unaffected. `LICENSE` now holds the ELv2 text (licensor: Farzad Sedaghatbin; software: ShipFlow), and `COMMERCIAL_LICENSE.md` was rewritten into a plain-language "Licensing" doc covering what's free, what isn't, how to get a commercial license (farzad@shipflow.dev), and an FAQ. This PR also swept every "open source" / "MIT" claim across the repo (README, COMPETITOR_ANALYSIS.md, CLAUDE.md, CONTRIBUTING.md, GOVERNANCE.md, docs site, plugin SDK README, `pom.xml`/`package.json`/`Chart.yaml`/`Dockerfile` license metadata, the backend's Swagger/OpenAPI license info, and the public landing/release-notes/roadmap/compare/blog pages — meta tags, JSON-LD schemas, the PWA manifest, footers, and their `en.json`/`fa.json` i18n strings) so nothing overstates ShipFlow's license as unconditionally "open source" going forward — historical changelog/release-notes entries describing past MIT-era releases (e.g. the v1.0.0 "First Open Source Release" milestone name) were left as accurate historical record. New contributions are accepted under ELv2 with a DCO sign-off (`git commit -s`); see `CONTRIBUTING.md` and `COMMERCIAL_LICENSE.md`.

## [1.13.1] - 2026-09-07

### Security
- **Two `QAController` admin endpoints (`POST /api/qa/admin/reindex`, `POST /api/qa/admin/process-pending`) had no `@PreAuthorize` at all** — despite both being documented "(admin only)" in their Javadoc/OpenAPI `@Operation` description and the source literally containing a `// Note: In a real app, you'd check for admin role here` comment, any authenticated user of any role could trigger a full knowledge-base reindex or force pending-embedding processing. Both now require `hasRole('ADMIN')`, matching every other admin-only controller in the codebase.

### Fixed
- **The JaCoCo coverage gate (`./mvnw verify`'s 80% line-coverage `check`) has been silently measuring nothing since it was introduced.** `maven-surefire-plugin`'s `<argLine>` was hardcoded to `-Dnet.bytebuddy.experimental=true`, which completely overrides (rather than extends) the `argLine` property that `jacoco-maven-plugin`'s `prepare-agent` execution injects to attach its instrumentation javaagent — so the agent never attached, `jacoco.exec` stayed empty, and JaCoCo's `report`/`check` goals silently skip evaluation against missing execution data instead of failing loudly. `BUILD SUCCESS` never meant "≥80% covered"; it meant "coverage was never checked." Fixed by prefixing surefire's `argLine` with `@{argLine}` so the two compose instead of one clobbering the other. With the agent actually attached, real coverage measured **51%** — nowhere near the documented 80%, closing that gap is a many-session test-writing effort, not part of this patch. The gate's `<minimum>` is set to **0.50** (today's honest baseline, not the previous silently-unenforced 0.80) so `verify` reflects reality instead of either failing outright on `main` or continuing to lie; see the `2026-09-07` entry in `CLAUDE.md`'s Architectural Decisions Log. Also fixed `NotificationProviderContractTest.interfaceDeclares_expectedMethods`, the one test that broke once coverage instrumentation was actually running: it asserted an interface's exact declared-method list without excluding synthetic methods, and JaCoCo injects a synthetic `$jacocoInit()` into instrumented classes.
- **Any request carrying `?lang=` (the app's own documented locale-switch mechanism, e.g. `?lang=fa`) crashed with an uncaught 500.** `I18nConfig` paired `LocaleChangeInterceptor` (which calls `localeResolver.setLocale(...)` on every `lang` query param) with `AcceptHeaderLocaleResolver`, whose `setLocale` throws `UnsupportedOperationException` by design — nothing caught it. Switched to `CookieLocaleResolver`, which supports `setLocale` (persists the choice in a cookie) and falls back to the `Accept-Language` header when no cookie is set, same default behavior as before.
- **A controller/service throwing `ResponseStatusException` to signal a specific HTTP status (used by SCIM, CSV/Linear/Jira import, the MCP SSE/Streamable-HTTP controllers, and `BurndownService`) always came back as a generic 500**, discarding the actual status and reason, because `GlobalExceptionHandler` had no handler for it and it fell through to the catch-all `RuntimeException` handler. Added a dedicated `@ExceptionHandler(ResponseStatusException.class)` that preserves the original status code and reason.
- **RAG Q&A search-term extraction and AI-generated test-case validation silently dropped every non-Latin-script word**, breaking retrieval and duplicate/similarity checks for Persian, Arabic, and any other non-`[a-z0-9]` script — a real gap given the app ships full Farsi/RTL support. `QAService`'s term-extraction punctuation-stripping (`^[^a-z0-9]+` / `[^a-z0-9]+$`) collapsed an entire non-Latin word to an empty string instead of just trimming surrounding punctuation, so it was silently discarded before ever reaching search. `TestCaseValidator`'s title/description-similarity and scenario-normalization helpers had the same `[^a-z0-9]`-only pattern, which collapsed non-Latin titles and descriptions to two empty strings that then compared as identical, producing a false "description too similar to title" suggestion on every non-Latin test case regardless of actual content. All four call sites now use Unicode-aware `\p{L}`/`\p{N}` character classes instead of `a-z0-9`.
- **Workflow Automations' action dispatcher was entirely non-functional behind misleading comments.** All 7 action types (`NOTIFY_ASSIGNEE`, `NOTIFY_PROJECT_MEMBERS`, `SEND_WEBHOOK`, `SEND_EMAIL`, `ADD_COMMENT`, `CHANGE_TASK_STATUS`, `CREATE_TASK`) only logged a line — despite comments on each handler claiming things like "routed through IEmailNotificationService" or "dispatches to the SSE notification bus" that never actually happened. `NOTIFY_ASSIGNEE` and `NOTIFY_PROJECT_MEMBERS` — the two most commonly used action types in the seeded automation templates — now actually deliver, via a new `DashboardNotificationService.notifyAutomationTriggered` reusing the existing in-app/SSE notification bus (resolves the task's assignee's linked `User` account for `NOTIFY_ASSIGNEE`; resolves all `UserProject` members of the automation's project for `NOTIFY_PROJECT_MEMBERS`). The other 5 action types (webhook HTTP dispatch, email, comment creation, task status change, task creation) remain unimplemented — real execution needs, at minimum, an HTTP client with SSRF-safe URL validation for webhooks — but their handler comments now say so plainly instead of describing behavior that doesn't exist. Tracked as a follow-up.
- **A genuinely fresh database (first boot, zero existing users) never got the "Mobile App — Scrum Demo" (MAS) Scrum sample project**, despite `SampleDataInitializer`'s own log line claiming it did. `seedScrumDemoProjectIfAbsent()` runs unconditionally at the top of `run()`, before any users exist on a fresh DB, so it deferred with "will be seeded by the full initializer" and returned — but nothing later in `run()` ever called `seedScrumDemoProject` again. Now called once the seed users (`sara`/`ali`/`mina`) actually exist.
- **The full Spring context / H2 test profile failed schema generation on `custom_field_values`** (`Table "CUSTOM_FIELD_VALUES" not found` cascading from an earlier syntax error) because its `value` column was left unquoted — `VALUE` is a reserved keyword in H2 (though not in PostgreSQL, so production was unaffected). `CustomFieldValue.value` now maps to a backtick-quoted `` `value` `` column name, which Hibernate quotes correctly per-dialect without changing the actual physical column name or requiring a new migration.
- **Editing/saving a pitch or wiki page failed with a 500 whenever Redis was unavailable — reproduced on `main`'s own CI (`build-and-test` has been red since the v1.13.0 tag, never previously investigated) and would equally break any self-hosted deployment during a Redis blip.** v1.13.0's live-presence feature (`PresenceService`) calls `StringRedisTemplate` directly with no exception handling, and `PitchService.updatePitch`/wiki page save call `PitchSseService`/`WikiSseService`'s live-refresh broadcast — which calls `PresenceService.getViewers` — synchronously, in the same request/transaction, unlike `NotificationSseManager`'s existing Redis calls (all already wrapped in try/catch, degrading gracefully). A `RedisConnectionFailureException` from `getViewers` propagated straight up through the save itself. `PresenceService.heartbeat`/`leave`/`getViewers` now catch and log instead of throwing — presence is ephemeral/best-effort and must never be able to break the pitch/wiki save it's piggybacking on, the same principle `NotificationSseManager` already followed.
- **`userManagement.changeRoleFor`'s English string carried a dead `{{username}}` interpolation placeholder** that the call site never actually populated (the username is rendered separately, right after this string, in its own `<strong>`) — English admins saw the literal text "Change role for {{username}}". Removed the placeholder; the Persian translation never had this bug.
- **Org Settings' risk-threshold range labels showed no numbers for the Medium and High bands in English** ("Medium Risk Range" / "High Risk Range" with nothing else), while Low and Critical showed their configured thresholds correctly and the Persian translation showed all four correctly. The call site always passed `min`/`max`; the English strings for the middle two bands just never had `{{min}}`/`{{max}}` placeholders to consume them. Added, matching the existing Low/Critical/Persian pattern.
- **`scripts/validate-i18n.js` (`npm run validate:i18n`) reported Vitest test descriptions as missing translation keys.** Its `useTranslation.*?t\(['"]...` pattern (meant to catch `t('key')` calls near a `useTranslation()` mock) had no word-boundary before `t\(`, so with the `dotall`/lazy flags it happily matched the `t(` tail-substring of the next unrelated `it('some test description', ...)` call anywhere later in the file, and reported that sentence as a missing key. Added the missing `\b`.
- **`CLAUDE.md`'s RBAC table listed a stale six-role model** (`ADMIN`/`PROJECT_MANAGER`/`DEVELOPER`/`QA`/`PRODUCT`/`VIEWER`) that hasn't matched the real four-role `UserRole` enum (`ADMIN`/`MANAGER`/`MEMBER`/`READONLY`, current since the V57 migration) or `PERMISSION_MATRIX.md` in some time. Corrected to match.

## [1.13.0] - 2026-09-06

### Security
- **v1.13.0 S65 — `/api/v1/public/**` (the external integration API) had no rate limiting and no project-level authorization, despite requiring a valid `X-API-Key` on every call.** Any valid key — however narrowly it was intended to be scoped — could read (and with WRITE scope, mutate) every pitch, project, task, bug, release, cycle, and roadmap item in the entire deployment, and bulk-export/import full project data, completely bypassing the app's own Project-Level Permissions feature (v1.8.0). `/api/v1/public/` calls could also be hit at unlimited request rates, including unthrottled `X-API-Key` brute-force attempts. Fixed: (1) API keys can now optionally be restricted to a single project (`ApiKey.restrictedToProjectId`, new migration `V2026_09_06_0002`) — every `controller/publicapi/*` endpoint and `DataManagementController`'s export endpoints now enforce it via a new `PublicApiAuthorizationService`, denying cross-project access as 404 (not 403, to avoid confirming a resource's existence to a caller not authorized to see it) and filtering list endpoints at the query level rather than in memory; bulk import is denied entirely for a project-restricted key, since its target project is embedded in the uploaded file itself rather than known from a path variable up front. Existing keys are unaffected (`restrictedToProjectId = NULL` = today's unrestricted behavior, unchanged). (2) `/api/v1/public/` now has its own rate-limit bucket (100 req/min by default, `app.rate-limit.public-api.capacity`), matching the existing per-prefix pattern in `RateLimitFilter`. Also fixed a smaller inconsistency found in the same review: `PublicProjectController.getProject` now excludes archived projects, matching `listProjects()`'s existing filter (an archived project was previously excluded from the list but still individually fetchable by ID).
- **Closed three public-hosting gaps found on live self-hosted deployments: self-registration could mint ADMIN accounts, the default admin account came back on every restart, and docker-compose published Postgres/Qdrant on 0.0.0.0.** (1) `POST /api/auth/register` is `permitAll` and honoured whatever `role` the client supplied, so anyone hitting a public instance could self-register as ADMIN. `UserService.createUser` now ignores the client-supplied role for any non-admin caller and always assigns the new `app.auth.default-role` (env `APP_AUTH_DEFAULT_ROLE`, default `READONLY`; `ADMIN` is rejected at startup by the new `AuthDefaultRoleValidator`, mirroring `AirGappedModeValidator`'s fail-fast pattern). A second new property, `app.auth.public-registration` (env `APP_PUBLIC_REGISTRATION`, default `false` in the base and prod config, `true` in dev/test), gates the endpoint entirely — disabled returns `403` with error code `auth.registration.disabled` (new `RegistrationDisabledException`). Both checks are skipped for an authenticated ADMIN caller: `UserService` already distinguished "genuine public self-registration" from "an admin creating a user" (via the pre-existing `isCallerAdmin()` check that gates auto-project-assignment) because User Management's "Add User" feature reuses this exact same endpoint while authenticated — without that carve-out, closing the public hole would have also broken admins' ability to create MANAGER/READONLY/ADMIN accounts for teammates. (2) `DefaultAdminInitializer` re-created/could re-activate the seeded `admin`/`admin123` account on every restart because its gate was `existsByUsername("admin")` — renaming, deactivating, or deleting that account didn't stick if the row didn't literally still exist under that exact username. It now gates purely on `userRepository.count() == 0` (a genuinely fresh database) and never touches an existing admin row again afterwards; a loud `WARN` is now logged on every startup for as long as an "admin"-named account still encodes to the default password (checked via `PasswordEncoder.matches`, not a plaintext comparison), so operators get a repeated nudge instead of silent resurrection. `APP_ADMIN_AUTO_CREATE` keeps its existing meaning (turns the whole initializer off). (3) `docker-compose.yml` published PostgreSQL (5432) and Qdrant (6333/6334) on `0.0.0.0`; both are now bound to `127.0.0.1` (Redis was already loopback-only). Same fix applied to `docker-compose.monitoring.yml` (Prometheus 9090, Grafana 3001 — the latter ships a default `admin`/`admin` credential) and `docker-compose.ollama.yml` (11434, unauthenticated inference). The app's own port (8080) and all healthchecks are unchanged. On the frontend, `api.ts`'s shared response interceptor now special-cases this 403 (checking `messageKey === "auth.registration.disabled"`, the same way it already special-cases 401s on auth endpoints) and shows a friendly, translated message (new `errors.domain.auth.registrationDisabled` key in `en.json`/`fa.json`) instead of the generic "you don't have permission" toast every other 403 gets — this is the endpoint's only unauthenticated caller today, since the bundled frontend has no public self-registration page (`Login.tsx` is sign-in-only; `authService.register` exists but is currently unused — `POST /api/auth/register` is otherwise only ever called by User Management's authenticated-admin "Add User" flow, which this gate exempts). Adding an actual public sign-up page is a separate product decision, out of scope here.

### Added
- **v1.13.0 S64 — Live presence indicators and conflict-safe editing on pitches, retro items, and wiki pages.** A small avatar stack now shows who else is currently viewing the same pitch, retro board item, or wiki page (ephemeral, Redis-backed, no persistence — reuses the SSE notification stream from S63, no new transport). More importantly, `Pitch`, `RetroItem`, and `WikiPage` now carry a JPA `@Version` column and every update request threads an `expectedVersion` field: if someone else already saved a change since you loaded the page, the server now returns 409 instead of silently last-write-wins overwriting their edit, and the frontend shows a "keep mine / discard mine and reload" dialog instead of losing either side's work. Pitches and wiki pages also now live-refresh for anyone currently viewing them when someone else saves (retro boards already did this since v0.9.0's `RetroSseService`, unchanged here). New migration `V2026_09_06_0001` backfills the version column to `0` for all existing rows — required, not optional, since a JPA optimistic-lock check against a `NULL` version column would spuriously fail every pre-existing row's very first edit (SQL `NULL = NULL` is never true). New help guide: `28-live-presence-and-conflict-safe-editing.md`.
- **Sign-in activity audit trail** (`Organization Settings → Sign-in Activity`, admin-only). Every authentication attempt is now recorded with the real client IP, country, a readable device summary, the username *as supplied*, the outcome, and a failure reason. Added after a password change on a live instance proved impossible to attribute to anyone: logins were recorded nowhere, and Envers does not audit the `users` table, so the only surviving evidence was an `updated_at` timestamp.
  - Recording hooks Spring Security's own `AuthenticationSuccessEvent` / `AbstractAuthenticationFailureEvent` rather than instrumenting individual controllers, so every authentication path is covered by construction and a future endpoint cannot silently skip the audit.
  - `username` is stored as supplied and deliberately **not** a foreign key — a failed attempt against a non-existent account is one of the more informative things the table can hold, and a FK would make it unstorable.
  - `AuthAuditService` writes in `REQUIRES_NEW` and swallows its own exceptions: a failed login has no transaction to join, and an audit trail that can take the login endpoint down with it is worse than none.
  - Failure reasons record the exception *type*, never its message, which can echo submitted input back into the log.
  - `UserAgentSummary` renders "Chrome on macOS", "Safari on iPhone", "curl", "Bot" with no new dependency. Ordering is load-bearing — Edge and Opera both claim to be Chrome, Chrome claims to be Safari, and Android's identifier contains "Linux" — and each of those orderings is pinned by a test.
  - New `GET /api/audit/auth` (ADMIN), filterable by username / IP / outcome / date range, paginated, newest first. Migration `V2026_09_03_0001__create_auth_audit_log.sql` with indexes for newest-first listing, per-account and per-IP lookup, and failure-over-a-window queries.
  - Help guide `29-sign-in-activity-audit.md`; i18n keys in `en.json` and `fa.json`.
- **Opt-in demo-login hint on the login page**, gated by a new `app.demo-mode.enabled` flag (`APP_DEMO_MODE`, default `false`). The "Use admin / admin123 for demo" hint used to show unconditionally on every deployment, including a self-hoster's real production instance — it's now hidden unless explicitly enabled, intended for a deliberately public demo deployment like shipflow.dev. New anonymous `GET /api/public/config` endpoint (separate from the API-key-authenticated `/api/v1/public/**` integration API) exposes this and any future pre-login config flags.

### Changed
- **Client-IP resolution is now owned by a single `ClientIpService` bean.** The trusted-proxy setting had been duplicated as a `@Value` field in `MaliciousHeaderFilter` and `RateLimitFilter`; adding a third copy for auth auditing would have made a silent disagreement between them inevitable, and two components disagreeing about who a request came from is the exact bug `ClientIpResolver` was extracted to fix. Both filters now delegate to the shared bean, and their tests construct a real (not mocked) instance so they still exercise the true resolution path.

### Fixed
- **Retro Board's "merge items" indicator was invisible on touch devices, and there was no way to undo a merge from the UI.** Reported as "when items merge in retro no way to see what are merged." The `RetroItemDTO`/`RetroItem` already carried full non-destructive merge data (`mergedIntoId`, `mergedItemIds`) and `retroService.unmergeItem` already worked — the only gap was in `RetroBoard.tsx`. The `"+N merge"` indicator was a Radix `Tooltip` (hover-only, no click/tap affordance), so on tablet/phone there was no way to see it at all. It's now a click-to-expand `Popover` (reusing the existing `components/ui/popover.tsx` primitive, already used elsewhere e.g. `KanbanBoard.tsx`) listing each merged-away item's **full, untruncated** content and author — the previous tooltip truncated every item to 50 characters and appended `...` unconditionally, even when the content was shorter. Each listed item now also gets an "Unmerge" action (gated by the same `canManageRetro` permission check as the merge button, and only while the retro is `OPEN`) that calls the previously-unused `retroService.unmergeItem`, mirroring the existing merge handler's state-update pattern. New i18n keys `retroBoard.unmergeItem`, `retroBoard.unmergeSuccess`, `retroBoard.unmergeFailed`, `retroBoard.viewMergedItems` added to both `en.json`/`fa.json`, alongside the pre-existing but previously-orphaned `retroBoard.mergedItems` heading key (now reused).
- **v1.13.0 S65 — public-page truth sweep.** `ReleaseNotes.tsx`'s v1.9.0 card was missing a highlight for Air-Gapped AI Mode (present on `PublicRoadmap.tsx` but absent from the more detailed changelog page); `PublicRoadmap.tsx`'s shipped-versions list skipped v1.2.1 entirely (jumped from v1.3.0 straight to v1.2.0); and three ship dates were off by a day in both pages relative to this changelog's own dated headers (v1.7.0: June 15→16, v1.2.0: May 23→24, v1.1.0: May 19→20, all 2026). `ROADMAP.md` and `COMPETITOR_ANALYSIS.md` were both checked and found already accurate — no changes needed there.
- **v1.13.0 S63 — Opening the Knowledge Center could silently kill the notification bell's live stream, or vice versa, for the same user.** `NotificationSseManager` enforced "at most one active SSE stream per user," evicting and completing any existing emitter the instant a new `subscribe()` call arrived — but `NotificationCenter.tsx` (global) and `KnowledgeCenter.tsx`'s `useKnowledgeSourceEvents()` both independently open their own connection to `GET /api/notifications/stream` for the same user, so visiting `/knowledge` while the app shell was already streaming notifications silently dropped one of the two. The manager now tracks a `Set<SseEmitter>` per user instead of a single emitter — every stream a user opens stays open and receives every event, with per-emitter send-failure handling so one dead connection never affects its siblings.
- **Notifications created on one backend pod never reached a user whose SSE connection happened to land on a different pod**, in any multi-replica deployment (the Helm chart's default `replicaCount: 2`) — `NotificationSseManager` delivered purely from an in-process map with no cross-pod awareness, a live correctness bug rather than a theoretical scaling concern. Delivery is now two-tiered: always local-first (unchanged, zero-Redis behavior for single-instance/dev/test), and additionally published over a new Redis pub/sub channel (`shipflow:sse:notifications`, wired in `SseRedisConfig`, gated the same way as the existing cache config) so every other pod relays it to its own locally-held emitters. An origin-instance tag on each published message prevents a pod from redelivering its own broadcast back to itself.
- **The notification stream's reconnect logic retried on a flat 5-second delay forever**, and re-authenticated with whatever token was in `localStorage` at the moment the component first mounted — a token rotated or refreshed later (without a full page reload) was never picked up. `useNotificationStream` now backs off exponentially with jitter (capped at 30s, matching native `EventSource`'s own infinite-retry behavior — no give-up state) and re-reads the auth token on every reconnection attempt, so it also now stops retrying cleanly once a user logs out instead of continuing to hit an endpoint it's no longer authorized for.

## [1.12.2] - 2026-09-02

### Changed
- **Task attachments now accept JSON and ZIP files**, in addition to the existing images (JPEG, PNG, GIF, WebP, SVG) and documents (PDF, DOC, DOCX, TXT, MD). Extended `ObjectStorageService.ALLOWED_CONTENT_TYPES` (`application/json`, `application/zip`, plus the `application/x-zip-compressed` alias some browsers send for ZIP) and the matching frontend `ALLOWED_TYPES`/`accept` list in `TaskAttachments.tsx`. Same 10 MB limit applies.

### Fixed
- **A hill chart scope's position silently ignored tasks that weren't direct subtasks of the scope's originally-created task, and could jump to "Done" from a single completed subtask even while other work on the scope was still open.** Reported as: the scope's progress seems tied to the first task ever created for it and doesn't update after later edits, and completing one subtask sometimes pushed the whole scope to Done. Root cause: `HillChartPoint.linkedTask` binds once, at scope-creation time, to whichever task first triggered the auto-created Scope-Task Bridge; `ScopeProgressService.calculatePositionFromTask`/`calculateSuggestedPosition` only ever averaged that one task's direct-child subtasks (`TaskRepository.findByParentTaskIdNotDeleted`). Tasks linked to the same scope afterward via the independent `Task.scope` field (the "Link to Scope" picker on any task, root or subtask — already shown as "linked" in the Scope Summary panel on `PitchHillChart.tsx`) were never included in the average, despite `TaskRepository.findByScopeId`/`findByScopeIdAndStatus` existing for exactly this and going unused. So (a) linking/editing a task's scope after the fact never moved the hill chart, and (b) if the only task the (buggy, narrow) calculation happened to see was one lone completed subtask, its average was 100 — pushing the scope's dot to the "Done" end of the hill even though other `Task.scope`-linked work was still outstanding. Fixed by computing the position from the union of both linkage mechanisms (linked-task subtasks ∪ `Task.scope`-linked tasks, deduplicated by task ID, new `findByScopeIdNotDeleted` query) in `ScopeProgressService`, and fixed `HillChartService#toDTO`'s "suggested position" preview (used for the auto-progress diff shown in the UI) which had the same narrow-average bug via a direct `calculatePositionFromTask(linkedTask)` call that bypassed the scope-aware path entirely.
- **Follow-up to the fix above, found live on a production pitch after deploying it:** a scope's linked/root task still jumped straight to 100% ("Done") from a single completed subtask even after the fix above, because `calculatePositionFromTask`/`collectScopeTasks` dropped the linked task's *own* status from the average entirely the moment it had any subtasks — averaging only the subtasks. Reproduced live: root task "3. Money Overview" still BACKLOG, its only subtask "Money Overview Design" DONE, scope showing 100%. Confirmed with Farzad that the task's own status should count alongside its subtasks (and any `Task.scope`-linked tasks) rather than being dropped — `average(BACKLOG=0, DONE=100) = 50%`, not 100%. `ScopeProgressService.calculatePositionFromTask` and `collectScopeTasks` now always include the task/linked-task itself as one of the averaged data points.
- **A Kanban-only organization's dashboard and mobile navigation were full of dead Shape-Up controls.** Standing up a second white-label deployment (Gold Origins) whose only active project was Kanban surfaced that the product wasn't actually context-aware about project type in the places a new user sees first: the mobile bottom nav's two main tabs were "Cycles" and "Pitches" (`MobileBottomNav.tsx` never imported `useProject` at all — a completely separate, hand-duplicated copy of the desktop nav that had already drifted, with no Scrum "Sprints" relabeling either), the Dashboard's Quick Links always offered "New Cycle"/"View Pitches" (`QuickLinks.tsx`, `useKeyboardShortcuts.ts` — two more independent static lists, neither project-type-aware), and the "Completed"/"In Progress" pitch-status stat cards rendered unconditionally even for Kanban (inconsistent with the adjacent Active Cycles/Total Pitches cards, which *were* already gated by `!isKanbanProject`). The root cause ran deeper than any single component: `ProjectContext`'s `isShapeUpProject` defaults to `true` whenever "All Projects" is selected (`currentProject === null`) — the default landing state for any new user — regardless of what project types the org actually has, so a Kanban-only org got Shape-Up-flavored UI by default everywhere that leaned on this "legacy compatibility" flag, including the desktop sidebar's own Kanban-hiding logic (`Layout.tsx`'s `showCycleWorkspace = !isKanbanProject || isAllProjectsSelected`). Fixed by introducing a single source of truth, `frontend/src/config/projectTypeCapabilities.ts`, describing what each of the three project types (Shape Up, Kanban, Scrum) supports — nav items, mobile tabs, quick links, keyboard shortcuts, and dashboard widget/stat visibility — plus `resolveOrgCapabilities`/`resolveCapabilities`, which resolve "All Projects" mode from the org's *actual* distinct project types (derived from the `projects` list `ProjectContext` already holds, no new API call) instead of hardcoding Shape Up; a mixed-type org resolves to the richest type present so no active project's features are hidden, and a brand-new org with zero projects yet falls back to a minimal generic baseline. `Layout.tsx` (desktop sidebar) and `MobileBottomNav.tsx` (bottom tabs + "More" drawer) both now read the same `capabilities` object instead of maintaining separate nav-item lists, so they can no longer drift from each other the way mobile had. `QuickLinks.tsx`/`useKeyboardShortcuts.ts` now filter to `capabilities.quickLinkIds`/`shortcutIds` (Scrum gets "New Sprint" relabeling); `Dashboard.tsx`'s four stat cards are consistently gated by `capabilities.dashboard.show*Stat`. The Dashboard "Overview" tab, which previously rendered nothing at all for Kanban (`DashboardTabs.renderOverviewWidgets` hard-`return null`ed), now reuses the six already-generic, already-task-based widgets that existed only on the separate Activity tab (`OVERDUE_TASKS`, `BLOCKED_TASKS`, `UPCOMING_DEADLINES`, `MY_TASKS`, `TEAM_WORKLOAD`, `RECENT_ACTIVITY`) — real content instead of a blank tab, no new backend work. "Customize Widgets" (`DashboardCustomizer.tsx`) no longer offers widget types that can never render for the org (filtered by org-wide, not just current-project, capabilities — a user's widget preferences apply on every dashboard view regardless of which project happens to be selected), and a brand-new user's default widget set (`DashboardWidgetService.createDefaultWidgets`, backend) is now seeded based on the project types actually active in the deployment (new `ProjectRepository.findDistinctActiveProjectTypes()` query) instead of unconditionally including all 12 widget types — existing users' rows are untouched, this only changes what's seeded for someone with none yet. Along the way, found and fixed two more confirmed drift bugs: `CycleProgressWidget` computed its "X of Y completed" numbers from Pitch data only, which is meaningless for Scrum (Scrum "stories" are Task entities — see `cycle.taskCount` vs `cycle.pitchCount` in `CycleList.tsx`) — it now branches per cycle, using `taskService.getMy` and `t.status === 'DONE'` for Scrum sprints ("stories," new `widgets.stories` i18n key) and the existing Pitch-based path for Shape Up, so `CYCLE_PROGRESS` is back in Scrum's widget set instead of excluded; and `ProjectDetail.tsx`'s delete-guard only checked `SHAPE_UP` for its "can't delete a project with active cycles" block, while `Projects.tsx`'s equivalent check already correctly covered `SHAPE_UP` and `SCRUM` — a Scrum project with active sprints could be deleted from one page but not the other. Also closed a pre-existing Farsi-translation gap found while fixing that: `projects.cannotDeleteWithCycles`/`deleteDisabledScrum`, `projectDetail.deleteDisabledScrum`, and `widgets.stories` existed (or were newly added) in `en.json` but were missing from `fa.json`. `PROJECT_TYPE_ARCHITECTURE.md` (stale since Scrum shipped in v1.1.0 — it only ever documented Shape Up and Kanban) is rewritten to describe the current three-type reality and the new capability-config pattern, including a "Reproducing an org-type-pure fixture locally" section. New `KanbanDemoInitializer` (opt-in via `app.kanban-demo.auto-create`, off everywhere by default including the dev profile — its purpose is a regression fixture, not everyday dev variety, since `SampleDataInitializer` already seeds a Kanban project for that) seeds a standalone "Customer Support — Kanban Demo" (`SUP`) project with a hidden Continuous Flow cycle and tasks, so combined with `app.sample-data.enabled=false` and `app.scrum-demo.auto-create=false` against a fresh database, the exact Kanban-only-org scenario that surfaced this whole bug class can now be reproduced locally. The Scrum-only equivalent needed no new code — `app.sample-data.enabled=false` with the existing `app.scrum-demo.auto-create=true` already produces one, since `ScrumDemoInitializer` falls back to any existing user when its preferred demo user is absent.

### Changed
- **Task attachments now accept JSON and ZIP files**, in addition to the existing images (JPEG, PNG, GIF, WebP, SVG) and documents (PDF, DOC, DOCX, TXT, MD). Extended `ObjectStorageService.ALLOWED_CONTENT_TYPES` (`application/json`, `application/zip`, plus the `application/x-zip-compressed` alias some browsers send for ZIP) and the matching frontend `ALLOWED_TYPES`/`accept` list in `TaskAttachments.tsx`. Same 10 MB limit applies.

## [1.12.1] - 2026-08-28

### Changed
- **Revised the v1.13.0 → v1.20.0 roadmap.** A gap analysis (repo docs), competitor research (Linear Agent, Atlassian Rovo, Asana AI Teammates — all GA mid-2026), and market-demand research (55% of PM software buyers now name AI capability as their top purchase trigger) found that the previously planned v1.13.0 "Collaborative Editing" (real-time CRDT co-editing on pitches/retros) was under-scoped relative to its actual build cost (no WebSocket transport, no CRDT library, pitches aren't even on a rich-document model) and was not aligned with either competitive pressure or ShipFlow's own adoption bottleneck (zero real signups as of Aug 2026, plus live AI-reliability defects a demo visitor would hit immediately). v1.13.0 is re-scoped to "Live Presence & Truth" (presence indicators + conflict-safe editing on the existing SSE infrastructure, plus a public-page accuracy sweep); the freed CRDT ambition is deferred to a demand-gated wiki-only slot in v1.20.0. The new roadmap adds v1.14.0 "AI You Can Trust" (fixes for the July 2026 AI audit's hallucination/reliability defects) and the flagship v1.15.0 "ShipFlow Agent" — a mentionable, action-taking AI teammate that, unlike every competitor's agent, runs fully self-hosted/air-gapped. See `CLAUDE.md`, `ROADMAP.md`, and `COMPETITOR_ANALYSIS.md` for the full milestone breakdown, and `frontend/src/pages/PublicRoadmap.tsx` / `ReleaseNotes.tsx` for the public-facing update (also fixes several stale "Future Vision" cards that were advertising already-shipped v1.1–v1.4 features).

### Fixed
- **Selecting a current Claude model made every AI feature fail with a 500.** `AIConfig` applied the shared `app.ai.temperature` (default `0.3`) to every provider, but Anthropic deprecated the parameter on `claude-sonnet-5` and newer — those models do not ignore it, they reject the request outright with ``invalid_request_error: `temperature` is deprecated for this model``. Reproduced on a live deployment: with `AI_PROVIDER=anthropic` and `claude-sonnet-5`, the AI Pitch Writer returned 500, the call reaching Anthropic and authenticating before being rejected. Confirmed against the API that `claude-sonnet-5` rejects `temperature` while `claude-sonnet-4-6` accepts it. Anthropic now reads its own `app.ai.anthropic.temperature`, unset by default so the parameter is omitted (`AnthropicLLMProvider` already skips a null); set it only for older models that still accept it. Other providers keep the shared default, so ollama/openai/runpod behaviour is unchanged.
- **The frontend test suite was red on `main`.** `taskService.test.ts` asserted an exact `params` object for `getAll`/`getMy`, but both gained `statuses`/`priorities`/`assigneeIds`/`creatorIds`/`category`/`exclude` when the Backlog Creator filter shipped, so the unused params rode along as `undefined` and failed the assertion. Both specs had been failing since 2026-08-24, violating the repo's 0-failures rule. Now asserted with `objectContaining` on the pagination/sort contract those specs actually cover — suite back to 49 files / 410 tests, 0 failures.
- **A clean production install was seeded with a "Mobile App — Scrum Demo" (MAS) demo project, and archiving that project made the application fail to start.** Found on a fresh self-hosted v1.12.0 deployment (PostgreSQL, prod profile, `app.sample-data.enabled=false`). Two linked defects in `ScrumDemoInitializer`, which had no property gate at all. (1) Its documented guard — "only seed when a user already exists, because a fresh database is handled by `SampleDataInitializer` instead" — could never hold, because `DefaultAdminInitializer` (`@Order(1)`) unconditionally creates the `admin` user before it runs; so on every clean prod database the user check passed, `SampleDataInitializer` was correctly skipped, and MAS was seeded anyway with 3 cycles and 10 tasks. The seeder is now opt-in via `app.scrum-demo.auto-create` (default `false`, enabled in the dev profile). (2) Its absence check used `existsByProjectKeyNotDeleted`, defined as `... WHERE projectKey = :key AND isActive = true`, while `projects.project_key` carries a plain unique index with no partial filter — so archiving MAS reported it as missing while the key was still taken, and the next startup re-INSERTed it and died with `duplicate key value violates unique constraint "projects_project_key_key"`. Because a `CommandLineRunner` exception aborts the context, the container crash-looped, and since ShipFlow soft-deletes by policy, archiving a project is an ordinary user action whose consequence only appeared at the next restart. The check now uses `existsByProjectKey`, ignoring `isActive`/soft-deletion. Note neither defect is reachable from the existing suite: tests run on H2 with the schema generated from entities, so the unique index and these startup runners never participate — both were reproduced and verified against real PostgreSQL.
- **Passkey sign-in required three separate steps (click "Sign in with a passkey", type a username, click again) before the biometric prompt appeared — no automatic prompt like modern passkey UX.** Added a second, additive login mode alongside the existing username-first flow: on a supporting browser, the login page now fires a passive WebAuthn "conditional UI" request on mount (`PublicKeyCredential.isConditionalMediationAvailable()`, `navigator.credentials.get({mediation: 'conditional'})`), so the browser can offer a passkey suggestion directly in the username field's autofill dropdown — no button click needed. New usernameless backend endpoint `POST /api/auth/passkeys/login/options/discoverable` (`PasskeyService.beginDiscoverableLogin`) issues a challenge with an empty `allowCredentials`; `finishLogin` resolves the account from the authenticator-returned `userHandle` and locates the pending challenge by its own value (via webauthn4j's `CollectedClientDataConverter`) instead of by username hint, for this case only — the existing username-first path is unchanged. Passkey registration's `residentKey` changed from `"discouraged"` to `"preferred"` so new passkeys are discoverable; **passkeys registered before this change need re-registering** (Profile page) to appear in autofill, though they keep working via the explicit "Sign in with a passkey" button regardless. See `PWA_GUIDE.md`.
- **A Task Detail page's "related test cases" card never showed anything, even after the Pitch Detail equivalent was fixed to correctly associate test cases (previous entry, pitch/test-case-association fix).** The task-level card (`TestCasesSection.tsx`, added in a prior session) and its backend query (`TestCaseRepository.findByTaskId`, `GET /api/qa/test-cases/task/{taskId}`) were both already correct — the actual gap was demo data: `SampleDataInitializer` seeded test cases linked only to pitches, none to any task, so there was nothing for the task-level card to ever display. `createTask` now returns the persisted `Task` (previously `void`; every existing call site already discarded the return value as a bare statement, so this is a non-breaking signature change) so one seeded test case (`MBA-TC-002`) can be linked to a real task ("E2E tests — transfer flow") via `.task(...)`. Also hardened `findByTaskId` to filter `deletedAt IS NULL`, matching `findByPitchIdNotDeleted`'s existing soft-delete-aware pattern (it was the only such traceability query missing it — a latent bug, not the cause of this report, since it made the query over- not under-inclusive). Help guide `25-related-test-cases-on-pitch.md` extended to also document the Task Detail card.
- **A stray "0" rendered next to every task's title in the Pitch Detail task list and the Kanban board** (reported on a customer deployment running v1.12.0). Both `PitchTaskList.tsx` and `KanbanBoard.tsx` computed `isBlocked`/`isBlocking` as `task.blockedByCount && task.blockedByCount > 0` — a classic React footgun: when `blockedByCount` is exactly `0` (the default for almost every task), `&&` short-circuits at the first falsy operand and returns the *number* `0`, not `false`. `{isBlocked && <Badge/>}` then renders that literal `0` as visible text, since React only suppresses `false`/`null`/`undefined` children, not `0`. Fixed by comparing with `> 0` directly (`(task.blockedByCount ?? 0) > 0`) so the result is always a real boolean. Added a regression test asserting no stray "0" renders for a task with zero blocked/blocking counts.

## [1.12.0] - 2026-08-20

### Fixed
- **Bumping `@blocknote/core` to ^0.54.0 broke the production build.** `WikiEditor.tsx`'s `editor.replaceBlocks(editor.document, blocks)` call stopped typechecking — the newer version no longer infers the bare, schema-less `PartialBlock[]` type returned by `parseBlockNoteContent` (deliberately schema-less so the function stays usable in unit tests that don't mount an editor) as assignable to the live editor's schema-bound block type, even though the two are structurally identical at runtime. `tsc` therefore failed inside the Dockerfile's `npm run build` step, which would have blocked every image build. Fixed with a type assertion at that one call site rather than widening the exported function's public return type.
- **Code-review follow-ups for the login-redirect (#522) and social-link-preview (#523) fixes**, all pre-existing bugs found in code review before either PR's regression could reach production. Login redirect (`frontend/src/lib/redirect.ts`, `services/api.ts`, `contexts/AuthContext.tsx`, `pages/SsoCallbackPage.tsx`): `sanitizeRedirect`'s open-redirect guard checked only the *raw* input for a leading `//`/`/\`, but `new URL()`'s dot-segment normalisation could turn an input that passed that check (e.g. `/.//evil.com`) into a scheme-relative pathname anyway — now the *normalised* pathname is re-checked too. The 401 interceptor's "skip while already on an auth page" guard was accidentally suppressing token/ETag cleanup as well as the redirect, so a genuinely invalid token could linger in storage while sitting on `/login` — cleanup now always runs, only the toast + redirect is skipped there. `clearAuth()` (shared by explicit logout and the 401 auto-logout path) now also clears the pending SSO-redirect `sessionStorage` stash — previously only the explicit `logout()` path did, so an auto-logout could leave a stale destination to hijack an unrelated later sign-in; `SsoCallbackPage` now clears that stash unconditionally too, regardless of which channel resolves the destination. Social link previews (`SocialCrawlerFilter.java`, `LinkPreviewController.java`, `PitchRepository.java`): responses now carry `Cache-Control: no-store`, since forwarding (rather than redirecting) serves the crawler-only OG stub at the same URL a real browser uses — without this a CDN caching the first response it sees could serve the stub to real visitors. A 404'd preview's `og:url` now reflects the actually-requested entity path instead of a generic list fallback. `currentOrigin()` now honours `app.base-url` when configured, matching the override pattern already used for GitHub OAuth callbacks and webhook URLs, so self-hosters not running the `prod` Spring profile don't get an `http://` origin baked into their previews. `PitchRepository.countByCycleIdNotDeleted` now matches `findByCycleIdNotDeleted`'s definition of "belongs to this cycle" (direct assignment OR a `BettingSlot`) — previously it missed pitches betted in from another cycle, which also fixes `CycleService`'s reported `pitchCount` since it shares the same query. `SocialCrawlerFilter` is now `@Order`-pinned to run after `ForwardedHeaderFilter` and Spring Security's chain instead of relying on unpinned default filter precedence.
- **Security filters banned the proxy instead of the caller.** `MaliciousHeaderFilter.getClientIp` read `X-Forwarded-For` whole and unsplit. Requests arrive via Cloudflare then Caddy, each appending itself to that header, so the value reads `<real-client>, <cloudflare-edge>` — and the filter keyed its suspicious-request counter and auto-bans on the proxy. In production this produced 112 auto-bans of which **91 hit Cloudflare edge addresses and 2 hit `127.0.0.1`** (Caddy itself); only 19 hit a real attacker. Banning a Cloudflare edge blocks every visitor routed through that PoP for an hour, and banning loopback blocks the entire site. Client-IP resolution is now a single shared `ClientIpResolver` used by both `MaliciousHeaderFilter` and `RateLimitFilter`, so the two can no longer disagree about who a request is from. It prefers `CF-Connecting-IP` (written by Cloudflare, always a single address), falls back to the first hop of `X-Forwarded-For`, then `X-Real-IP`, then the peer address — and, matching the rate limiter's existing behaviour, honours forwarding headers **only** when the direct peer is a configured trusted proxy (`app.rate-limit.trusted-proxies`, default loopback), so a header cannot be forged to evade a ban or to get a third party banned. 9 new unit tests cover the chain, the Cloudflare header, spoofing from an untrusted peer, and the loopback case.
- **Test cases created via a Pitch's own "Add Test Case" button could silently lose their pitch association.** That button navigated to `/qa/test-cases/new?pitchId=...`, but `TestCaseFormPage`'s mount effect only ever read the `taskId` query param, never `pitchId` — the form's Pitch dropdown loaded on "None" regardless, so submitting without manually re-picking the pitch saved the test case with `pitch_id = NULL`. Both "filter Test Cases by pitch" and the Pitch Detail page's "related test cases" card key off that same `pitch.id` column (`TestCaseRepository.findByPitchIdNotDeleted` / `getTestCasesWithFilters`), so such a test case was invisible in the Pitch Detail card even though it *looked* created from that pitch — this is what read as "the pitch's related-test-cases list is empty" even though the underlying queries were correct. Fixed by prefilling `formData.pitchId` from the `pitchId` query param on mount, mirroring the existing `taskId` prefill.
- **Backlog "Task Overview" showed a misleading "% Complete" figure.** Unlike a Release or Cooldown (`TaskStatisticsCard`, a fixed scope that genuinely progresses toward 100%), the Backlog is a continuously-growing inventory — new items keep arriving, so a completion ratio never reaches "done" and mostly just sits low, reading as a stalled project. Removed the "% Complete" tile and progress bar from `BacklogStatistics`; the other per-status counts (Total/To Do/In Progress/Blocked/In Review/Done) are unaffected.

### Added
- **Backlog "Creator" filter**: the Backlog page's filter bar gained a searchable multi-select Creator filter (`persons` list, mirroring the existing Assignee filter) alongside Status/Priority/Assignee, so tasks can be narrowed by who created them. Threaded through end-to-end: `Task.createdBy` was already tracked and exposed via `TaskDTO.createdById`/`createdByName`, but no filter existed to query on it — `creatorIds` is now accepted by the cycle/project filter endpoints (`GET /tasks/cycle/{cycleId}/filter`, `GET /tasks/project/{projectId}/filter`) and CSV export (`GET /tasks/export`, which also gained a Creator column).

### Fixed
- **The new Backlog Creator filter (and the pre-existing Assignee/Status/Priority filters) only actually filtered on the server when a specific cycle was selected and you weren't on the "My Tasks" tab.** `useBacklogPage`'s `loadTasks` sent `creatorIds`/`assigneeIds`/`statuses`/`priorities` to the backend solely via `getTasksWithFilters` (`GET /tasks/cycle/{cycleId}/filter`); every other branch — the default "All cycles" view, "My Tasks", Kanban projects, and search — fetched one plain paginated/capped page and ran `applyCommonFilters` on just that page client-side. Since "All cycles" is the default view for most users, picking a creator would silently miss matching tasks outside the currently-loaded page while pagination totals still reflected the server's *unfiltered* count. Fixed by extending `TaskRepository`/`TaskService`/`TaskController`'s `getAllTasks`, `getMyTasks`, `getMyTasksByCycle`, and `searchTasks` with the same `statuses`/`priorities`/`assigneeIds`/`creatorIds`/`exclude` filtering already proven on the cycle/project filter endpoints (new `findAllWithFilters`/`findByPersonIdWithFilters`/etc. queries, mirroring the existing inclusion/exclusion JPQL pattern), and switching the Kanban branch to the project filter endpoint whenever a filter is active. The frontend now passes every active filter through on every branch.
- **Browser sign-in and passkeys were silently broken on any real domain.** `docker-compose.yml` explicitly sets `CORS_ALLOWED_ORIGINS`, `WEBAUTHN_RP_ID` and `WEBAUTHN_RP_ORIGIN`, falling back to localhost values when `.env` does not define them — and an explicitly-set environment variable overrides the wider, correct defaults in `application.properties`. Deploying to a real domain therefore left every browser-facing security setting configured for a dev machine. The symptoms were actively misleading: a missing public origin makes every browser `POST` fail with `403 Invalid CORS request`, which the login form renders as **"Invalid username or password"** — indistinguishable from a wrong password, and not reproducible with `curl` because CORS only applies to requests carrying an `Origin` header. A localhost `rp-id` makes the browser refuse passkey registration before the request ever reaches the server, surfacing only as "Failed to add passkey". New `PublicOriginConfigValidator` (prod profile, `ApplicationRunner`) now logs a prominent warning at startup naming the exact variable, the symptom and an example value for each misconfigured setting. It warns rather than failing fast — unlike `StartupSecretValidator` — because running the prod profile against localhost is legitimate for smoke tests and an API-only deployment never exercises either setting. `.env.example` now ships both blocks uncommented and flagged as required, and `docker-compose.yml` documents the failure mode inline. 7 new unit tests, including loopback detection across `localhost` / `127.0.0.1` / bracketed IPv6 `[::1]:8080`, and a guard that `localhost.example.com` is not mistaken for loopback.

### Fixed
- **Pitch Detail page's task Kanban board had broken scroll and made a pitch's main tasks hard to find.** `PitchTasksSection`'s `KanbanBoard` inherited two Backlog-page-only assumptions: each column's `ScrollArea` was a fixed `h-[calc(100vh-280px)]`, sized against the full viewport rather than the space actually available inside a `Card` partway down the pitch page, and the mobile edge-bleed scroll trick (`-mx-4 px-4`) assumed 1rem page padding rather than the Card's own 1.5rem padding — both fought the page's own scroll and broke horizontal scrolling on mobile. `KanbanBoard` gained `columnScrollClassName`/`edgeToEdgeMobileScroll` props (Backlog page keeps the old defaults; the pitch-scoped board now passes a fixed `420px` height and disables the edge-bleed trick). Separately, the board scattered a task's sub-tasks across whichever status column each one happened to be in, indistinguishable from top-level tasks at a glance. New `PitchTaskList` component (`components/pitchDetail/PitchTaskList.tsx`) adds a List view — now the section's default — showing only top-level tasks as rows, with sub-tasks collapsed underneath until expanded; a List/Board toggle switches to the existing Kanban board.
- **`robots.txt` was blocking the homepage and every blog post from search engines.** The file opened with a blanket `Disallow: /` followed by an allow-list of four paths (`/compare`, `/releases`, `/public-roadmap`, `/login`). Neither `/` nor `/blog` was on that list, so the landing page and all four published articles — the pages the site most needs indexed — were forbidden to every crawler, while `sitemap.xml` simultaneously advertised those same blog URLs to Google. That combination (URL known, content unreadable) is why Shape Up queries showed impressions with no clicks: the pages could be listed but never read, ranked, or given a snippet. `robots.txt` is now allow-by-default with an explicit disallow list covering the authenticated app routes, `/api/`, `/actuator/`, `/mcp`, and `/sso-callback`, plus explicit `Allow` blocks for AI crawlers (GPTBot, ClaudeBot, PerplexityBot, Google-Extended). A comment in the file records why a blanket disallow must not be reintroduced.
- **Every route served the same `<title>` and meta description.** ShipFlow is a single-page app served from one static `index.html`, so search engines had effectively one indexable document for the entire site and no page could rank for its own topic. New `useSeo` hook (`frontend/src/hooks/useSeo.ts`, zero new dependencies) sets title, description, canonical URL, robots directive, Open Graph, and Twitter Card tags per route, and is wired into Landing, Blog, BlogPost, CompetitorsComparison, PublicRoadmap, ReleaseNotes, and Login. `/login` is `noindex` — a sign-in form has nothing to rank for.
- **`sitemap.xml` was hand-maintained and had drifted**: `lastmod` dates were frozen at April 2026, and the published `what-is-shape-up` post had never been added, so Google was never told it existed. It is now generated at build time by `frontend/scripts/generate-sitemap.mjs` from the route list plus `public/blog/index.json` and each post's frontmatter date, wired into `npm run build`. Adding a post to the index is now enough — the sitemap follows.
- **The blog index ignored post dates** and rendered in whatever order `index.json` happened to list, so a newly added post could appear in the middle of the list. Now sorted newest-first.
- **Stale claim in the `what-is-shape-up` post**: it advertised Scrum support as "on our roadmap for v1.1". Scrum shipped in v1.1.0.

### Added
- **JSON-LD structured data on public pages**: `SoftwareApplication` (with `offers`, `featureList`, and a `disambiguatingDescription` separating ShipFlow from the unrelated shipping/freight/naval-CFD products that share the name), `Organization`, and `WebSite` on the landing page; `BlogPosting` + `BreadcrumbList` on each post; `Blog` + `BreadcrumbList` on the index; `BreadcrumbList` on the remaining public pages. Structured data is removed on unmount so a stale block can never describe the next route.
- **Four blog posts** covering topics that had search demand but no page to answer them: [Shape Up Software: What to Look For](/blog/shape-up-software), [The Shape Up Process, Step by Step](/blog/the-shape-up-process), [What Is a Betting Table?](/blog/what-is-a-betting-table), and [Running Shape Up, Scrum, and Kanban in One Workspace](/blog/shape-up-scrum-kanban-together). All existing posts gained a "Further reading" section so the blog forms a linked cluster instead of eight dead ends.
- **Public-page copy now reflects that ShipFlow is methodology-agnostic, not Shape-Up-only.** Every meta description names all three modes (Shape Up, Scrum, Kanban) within the first 150 characters — Google truncates around 160, and the coverage reassurance is exactly the half that was getting cut. Landing-page keywords and `SoftwareApplication.featureList` gained Scrum and Kanban entries; the schema's `disambiguatingDescription` and the `Organization` description were broadened to match. Shape Up still leads in copy because it is the differentiator and the winnable search ground — `SEO_GUIDE.md` documents which Scrum/Kanban terms are worth targeting (the open-source/self-hosted long tail) and which are not (head terms like "scrum software", unwinnable against Jira and monday.com).
- 14 unit tests for `useSeo` covering canonical construction, noindex, article-tag isolation between routes, and structured-data cleanup.
- **Plugin SDK completion (v1.12.0 S60)**: the v1.6.0 Plugin SDK advertised a distributable `shipflow-plugin-api` jar and a `shipflow-plugin-archetype` Maven archetype in `plugin-sdk/README.md`, but neither actually existed — the SPI interfaces (`RiskCalculatorPlugin`, `ReportGeneratorPlugin`, `IntegrationProviderPlugin`) were just files inside the monolithic `backend` module, and `mvn archetype:generate` for `shipflow-plugin-archetype` would 404. This session closes that gap with real, verified tooling:
  - **`shipflow-plugin-api`**: a new standalone Maven module (`plugin-sdk/shipflow-plugin-api`, artifact `com.github.farzadsedaghatbin.shipflow:shipflow-plugin-api:1.0.0`) containing the 3 SPI interfaces, *moved* (not copied) out of `backend`. A new root `pom.xml` aggregates `shipflow-plugin-api` and `backend` into a proper Maven reactor; `backend/pom.xml` now depends on the real artifact instead of holding its own copy, so the interfaces live in exactly one place. `backend`'s own build is otherwise unchanged (`cd backend && ./mvnw verify` still works standalone) as long as `shipflow-plugin-api` has been `mvn install`ed into the local repo first — the `Dockerfile` backend-builder stage and both `.github/workflows/ci.yml` jobs that build the backend now do this automatically.
  - **`shipflow-plugin-archetype`**: a new, real Maven archetype module (`plugin-sdk/shipflow-plugin-archetype`) that scaffolds a plugin project — `pom.xml` pre-wired with the `shipflow-plugin-api` dependency plus one sample `RiskCalculatorPlugin` implementation, both Velocity-templated by `groupId`/`artifactId`/`version`/`package`. Verified end-to-end: `mvn archetype:generate -DarchetypeGroupId=com.github.farzadsedaghatbin.shipflow -DarchetypeArtifactId=shipflow-plugin-archetype -DarchetypeVersion=1.0.0 -DgroupId=com.example -DartifactId=my-test-plugin -DinteractiveMode=false` in a scratch directory produces a project that compiles cleanly.
  - Plugins still compile into the ShipFlow backend build as Spring beans (no dynamic runtime JAR loading — deliberately out of scope, see the SDK README) — this session closes the SDK tooling gap, not the loading model.
  - `plugin-sdk/README.md` and the in-app help guide (`12-plugins-mcp.md`) corrected: both previously described dropping a JAR into a `plugins/` directory for automatic pickup, which was never true. Now documented accurately as generate → implement → add as a `backend` build dependency → rebuild/restart. The help guide's built-in-plugins list also dropped the already-removed "GitHub Integration" entry (removed in a prior fix, the doc was never updated).
  - The browsable admin plugin catalog UI (Organization Settings → Plugins: list grouped by type, enable/disable toggle wired to `PATCH /api/v1/admin/plugins/{pluginId}/enabled`) already existed from v1.6.0/S42 and needed no changes — confirmed still correct against the real SDK tooling above.
- **MCP `create_bug` and `update_bug_assignee` write tools**: the MCP server could already create and reassign tasks (`create_task`, `update_task_assignee`) but had no bug-domain equivalent — only `update_bug_status` existed for writes. `create_bug` creates a bug report (title, description, severity required; optional project/pitch/cycle/task association, repro fields, assigneeUsername), with the calling MCP user set as reporter. `update_bug_assignee` reassigns or unassigns a bug's general assignee (by `assigneeUsername`, `assigneeId`, or `mine: true`), mirroring `update_task_assignee`'s semantics; a new `BugReportService.updateBugReportAssignee` service method backs it (`BugReportService.updateBugReport`'s PATCH semantics ignore `null` fields, so it can't clear an assignee — the existing `updateBugReportQaAssignee` precedent was mirrored for the general assignee field instead). Both tools go through `BugReportMcpTools`, registered in `McpToolDispatcher`.
- **GitLab MCP client provider** (v1.12.0 "Plugin Marketplace" S61): ShipFlow can now pull repository code context from GitLab (gitlab.com or a self-hosted instance) for AI features like Wise Architecture, alongside the existing GitHub/Figma/Notion/Confluence MCP clients. Unlike those four, which proxy through a separate JSON-RPC `tools/call` MCP-server process, `GitLabMcpProvider` calls GitLab's REST API v4 directly (`{instance}/api/v4/...`) — there's no similarly ubiquitous "GitLab MCP server" to target, but GitLab's REST API is stable and well-documented enough to call directly, authenticating with a Personal Access Token via GitLab's own `PRIVATE-TOKEN` header. Implements `listFiles` (repository tree, paginated, 10-minute cache mirroring `GitHubMcpProvider`), `readFile` (raw file content), `searchFiles` (advanced search API scoped to blobs), and `getResourceContext` (project metadata). Context map keys: `projectId` (numeric ID or URL-encoded `namespace/project` path) and optional `ref` (defaults to `main`). Config: `McpConfig.GitLabMcpConfig` (`MCP_GITLAB_ENABLED` / `MCP_GITLAB_SERVER_URL` / `MCP_GITLAB_TIMEOUT`); PAT stored via the existing org-settings integration-secret convention (`gitlabAccessToken` on `OrganizationSettings`, write-only — never returned in a DTO, only a `hasGitlabAccessToken` presence flag). As a `McpClientService` bean it's automatically picked up by `SystemStatusService`'s and `AirGappedModeValidator`'s existing `List<McpClientService>` injection, so it's enforced by air-gapped mode and reported in system status with no extra wiring — it is not yet wired into `WiseArchitectureService`'s pitch-level repository scanning, which is coupled to the GitHub-specific `GitHubRepository` entity; that parity is tracked as follow-up UI/entity work, not part of this backend session.
- **Azure DevOps MCP client provider** (v1.12.0 "Plugin Marketplace" S62): `AzureDevOpsMcpProvider` implements `McpClientService` — reads repository files and code from Azure Repos (both Azure DevOps Services `dev.azure.com` and self-hosted Azure DevOps Server, since organization/project/repository routing is passed as tool arguments rather than baked into the configured server URL) into AI feature context, following the exact same JSON-RPC `tools/call` pattern as `GitHubMcpProvider`/`FigmaMcpProvider`/`NotionMcpProvider`/`ConfluenceMcpProvider`. `listFiles` uses a single `azuredevops_get_items` call with `recursionLevel=Full` (Azure DevOps' Items API returns the whole tree in one call, unlike GitHub's Contents API which is one directory level per call, so no manual recursive walk is needed); `readFile` uses `azuredevops_get_item_content`; `searchFiles` calls `azuredevops_search_code` and falls back to a client-side filtered `listFiles` when that tool errors or returns no matches, since Azure DevOps Code Search is a separate, optional extension not guaranteed to be installed on a given organization. Auth: Azure DevOps REST API 7.1's documented PAT convention — HTTP Basic auth with an empty username and the Personal Access Token as the password — unlike the Bearer-token auth the other three providers use. New `organization_settings.azure_devops_access_token` column (`V2026_08_05_0002`), `OrganizationSettingsService.getAzureDevOpsAccessToken()` (plaintext, internal-only, never returned in a DTO — only a `hasAzureDevOpsAccessToken` presence flag), `MCP_AZURE_DEVOPS_ENABLED`/`MCP_AZURE_DEVOPS_SERVER_URL`/`MCP_AZURE_DEVOPS_TIMEOUT` env vars. Registered as a plain `@Service` bean — automatically picked up by the existing generic `List<McpClientService>` consumers (`SystemStatusService`'s air-gapped status list, `AirGappedModeValidator`'s air-gapped enforcement), the same wiring Notion/Confluence already use; not wired into Wise Architecture's multi-source context, which is GitHub/Figma-specific and out of scope for this session. **Caveat**: there is no single de-facto-standard "Azure DevOps MCP server" this was validated against (unlike the well-established community GitHub MCP server) — the `azuredevops_*` tool names/argument shapes are this provider's own design, modeled directly on the Azure DevOps REST API 7.1 Git Items / Code Search operations; a future integration with a real third-party Azure DevOps MCP server may need adjusting to match its actual tool contract.

### Fixed
- **Shared task/pitch/cycle links showed no social preview at all — the Open Graph pages shipped in v1.6.0 were unreachable in practice.** `SocialCrawlerFilter` answered crawlers with `sendRedirect("/preview/task/{id}")`, and a servlet container turns a relative redirect into an absolute `Location` built from *the request's own scheme*. Behind a TLS-terminating proxy that scheme is `http`, so a crawler that fetched `https://shipflow.dev/backlog/1` was handed `Location: http://shipflow.dev/preview/task/1` — an HTTPS→HTTP downgrade — and then a second hop from the edge back up to HTTPS. Crawlers that refuse to follow a protocol downgrade (Twitterbot and WhatsApp among them) gave up there, which is why a pasted link rendered as bare text. The filter now **forwards** to the preview handler instead, so the OG page is served at the shared URL itself: one hop, one scheme, and `og:url` is already canonical. Two supporting fixes: (1) `server.forward-headers-strategy=framework` is now set in the prod profile, so `X-Forwarded-Proto` is honoured and every absolute URL the app builds carries the real public scheme — verified against the shape Cloudflare sends (plain HTTP to the container, `X-Forwarded-Proto: https`, no forwarded port), where Spring's `ForwardedHeaderFilter` normalises the port away and yields a clean `https://host`. (2) The bounce-to-the-SPA `<script>` is omitted when the page is served in place; left in, it would have pointed at the URL already being displayed and reloaded it forever for any crawler that executes JavaScript (Googlebot renders pages).
- **Cycle link previews returned a 500 and have never once rendered** (reproduced against the live demo: `GET /preview/cycle/1` answers with the generic error JSON). `LinkPreviewController.cyclePreview` built its description from `cycle.getPitches().size()`, but that collection is `LAZY` and the controller runs outside any transaction, so every call threw `LazyInitializationException`. Replaced with the existing `PitchRepository.countByCycleIdNotDeleted` query — no transaction needed on a controller (which the project's rules forbid anyway), and as a side benefit the count no longer includes soft-deleted pitches.
- **Self-hosted instances advertised the public demo's host in their link previews.** `og:url` and `og:image` were hardcoded to `https://shipflow.dev`, so a preview of a private instance's task linked to the demo and pulled the demo's image (or 404'd on an air-gapped network). Both are now derived from the request, i.e. whatever origin the instance is actually served on, with no new configuration to set.
- **Opening a deep link while signed out (or with an expired session) dropped the destination — you always landed on the dashboard after logging in.** Three separate gaps, all now closed by a single shared helper (`frontend/src/lib/redirect.ts`). (1) The axios 401 interceptor did `window.location.href = '/login'`, discarding the current URL entirely — this is the common case, because a *stale* token passes `ProtectedRoute` (which only checks that a token exists), so the page mounts, its first API call 401s, and the hard redirect wipes the address bar. It now sends the user to `/login?redirect=<path>`; since that's a full page load from outside the router, the query string is the only channel available. (2) `Login.tsx` read only `location.state.from.pathname`, silently discarding `?query` and `#hash` — so a link to a filtered/tabbed view came back stripped. It now resolves the destination from router state, `?redirect=`, or a `sessionStorage` stash, keeping search and hash intact. (3) SSO deep links were lost across the hand-off to the identity provider, where neither router state nor the login URL survives — `Login` now stashes the destination in `sessionStorage` before redirecting to the IdP and `SsoCallbackPage` reads it back (its already-documented `?redirect=` param still wins when the backend supplies one). `ProtectedRoute` now sends the destination in *both* router state and `?redirect=`, so a reload of, or a copy/pasted, login URL keeps working. Every value read back from these channels goes through `sanitizeRedirect`, which rejects absolute and scheme-relative targets (`https://evil.com`, `//evil.com`, `/\evil.com`), anything containing whitespace or control characters, and the auth routes themselves — so a crafted `?redirect=` can't turn the login page into an open redirect or a loop. Logging out clears the stash so a stale destination can't hijack the next sign-in, and the 401 interceptor now also skips its redirect for failed passkey sign-ins (`/auth/passkeys/login/*`, which the previous `/auth/login`-only check missed) and for any 401 raised while already on an auth page, both of which used to reload the login page out from under the error message.

## [1.11.2] - 2026-08-05

### Changed
- **No task requires a cycle at creation anymore — a pitch-linked task's cycle is derived automatically from the pitch's current bet, and follows the pitch as it's re-bet.** Previously `PITCH_SCOPE` tasks in Shape Up projects were the one remaining case that *required* picking a cycle up front (per the 2026-07-27 Debt/Improvement relaxation, which stopped short of Pitch Scope tasks). That forced-choice check is now gone entirely: creating a task with only a `pitchId` derives both `cycle` and `project` from the pitch (`cycle = pitch.getCycle()`, which may be `null` if the pitch hasn't been bet yet — that's fine now) via the same `cycle → pitch → epic` project-resolution fallback chain `PitchService#toDTO` already used for pre-cycle pitches (now also reused for task creation, closing a gap where most unbet pitches have `pitch.project == null`). Explicit `cycleId`/`projectId` still win when supplied — this only relaxes the no-cycle-given case. Editing a task's `pitchId` (with no explicit `cycleId` in the same request) now re-derives its cycle from the new pitch too, instead of leaving it pointed at the old pitch's stale cycle.
- **Betting, un-betting, and re-betting a pitch onto a cycle now automatically carries its tasks along.** New `PitchCycleAssignmentService.applyCycleToPitch`, called from all 8 places a pitch's cycle is assigned/cleared (`BettingTableService.assignPitchToSlot`/`removePitchFromSlot`, `PitchService.assignToCycle`/`unassignFromCycle`/`updatePitch`/`updateStatus`/`movePitchToProject`/`markAsShaped`), batch-updates every non-deleted task linked to the pitch to match the pitch's new cycle (and project, when a cycle is assigned — un-betting leaves a task's project reference untouched, since the task hasn't moved projects). Runs synchronously in the same transaction as the pitch mutation, not via an event listener — this is a direct write, not a listener reading back a row the same transaction just wrote.
- **New `task_cycle_history` audit trail** records one snapshot row (cycle, status, source, timestamp) every time a task is created, its status changes, or its cycle changes (manually or via pitch propagation) — for future reporting on "which cycle was this task in, in which cycle did it complete." `GET /api/tasks/{id}/cycle-history` exposes it. `Task.cycle` itself stays `@NotAudited` (unchanged); this table is a purpose-built, always-current alternative to querying Envers revision history for cycle changes specifically.
- `TaskMcpTools`'s `create_task` MCP tool now accepts `pitchId` or `projectId` as alternatives to `cycleId` (previously `cycleId` was the only way in), matching the same 3-way location choice as the REST API.
- **Frontend: the "must pick a cycle" gates are gone from every task-creation surface, matching the backend relaxation above.** `BacklogHeader`'s New Task button is now only disabled when no project is selected (the `needsCycle`/`canSkipCycle` Debt/Improvement carve-out from the 2026-07-27 fix no longer applies to anything, since no category ever needs it now); `useBacklogPage`'s dialog-open guard and form validation no longer block on a missing `cycleId`, and new tasks stop force-populating `cycleId` from the header's cycle filter for non-Kanban projects (Kanban's own hidden-cycle derivation, needed because Kanban has no visible cycle picker, is unchanged). The Pitch Detail page's "Create Task" button and its submit guard no longer require `cycleId` either — a pitch that hasn't been bet yet can now get tasks logged against it directly from its own page, not just via the Backlog. If a pitch is in the rare unresolvable state (no cycle, no direct project, no epic-with-project), Create Task is disabled with a tooltip explaining why instead of the request 400ing.
- **Backlog page: "Pitch Tasks" / "Debt & Improvements" tabs replaced with a Category filter.** The tab switcher (already hidden for Kanban since the 1.11.1 fix) is now removed for every project type — the Backlog always shows one merged task list. The same category distinction is still available, now as a `<Select>` (All / Pitch Tasks / Debt & Improvements) in `BacklogFilters` alongside Status/Priority/Dependencies. `useBacklogPage`'s `activeCategory` tab state (and its `?category=` URL sync) is replaced by a `categoryFilter` state threaded through the existing optional `category` param on every task-fetch endpoint; CSV export and the task-create payload were updated to match (create no longer sends `category` at all — the backend already derives `PITCH_SCOPE` vs. `DEBT_IMPROVEMENT` from whether `pitchId` is set).
- **Pitch Detail page: the task list is now a Kanban board.** `PitchTasksSection`'s `@dnd-kit` drag-to-reorder list (`sortOrder`-based, unrelated `BacklogTaskTable`/`PATCH /tasks/reorder` reordering elsewhere is untouched) is replaced with the existing project-level `KanbanBoard` component, scoped to the pitch's own tasks. Dragging a card between columns calls `PATCH /tasks/{id}/status` and patches local state via a new `onTaskUpdated` callback. `KanbanBoard`/`KanbanCard` gained an optional `hidePitchBadge` prop (set only from the pitch-scoped board, since repeating "this pitch" on every card of its own board is redundant) and `KANBAN_COLUMNS` gained the previously-missing `CANCELLED` column, so a cancelled pitch task is now visible instead of disappearing from every Kanban board in the app. Native HTML5 drag-and-drop has no touch-device support, unlike the `@dnd-kit` setup it replaces here — the same known limitation the project-level Kanban board already has, not a new regression.

### Fixed
- **`bulkUpdate` NPE regression risk**: `TaskService.bulkUpdate`'s same-project validation assumed every task had a non-null cycle (`t.getCycle().getProject().getId()`), which would NPE the moment a bulk action touched a cycle-less `PITCH_SCOPE` task now that those are common. Fixed to use the existing `resolveProjectId(task)` helper, matching every other method in the class.
- **Subtasks could be set to "Backlog" status**: a subtask (`parentTask != null`) is meant to be actioned right away — `TaskService.createTask` already defaulted a subtask's status away from `BACKLOG` when unspecified, but an explicit `BACKLOG` value was never rejected. Now blocked at all four places a task's status can be set: `createTask`, `updateTask` (including a request that both assigns a parent *and* sets `BACKLOG` in the same call), the dedicated `PATCH /tasks/{id}/status` endpoint, and `applyBulkAction`'s `CHANGE_STATUS` case — each throws `BadRequestException` (`error.task.subtask.backlog.invalid`). Frontend defense-in-depth: `BACKLOG` is filtered out of the editable status dropdowns on Task Detail and the Backlog task dialog whenever the task being edited/created is a subtask, and dragging a subtask card onto the Kanban board's Backlog column is now blocked client-side with an explanatory toast instead of silently failing against the backend rejection.
- **Backlog page pagination could strand users on an empty page**: switching the All/My Tasks tab, the cycle filter, or the dependency filter didn't reset the page index — only some of the filter setters called `setPage(0)`, and none of those three did. A user on page 3 who switched to a filter with fewer results could land on a blank page despite matching tasks existing. Replaced the scattered manual `setPage(0)` calls with one centralized `useEffect` in `useBacklogPage.ts` that resets the page whenever any filter (cycle, tab, status, priority, assignee, release, search, dependency) changes. Also fixed a related count bug: since `dependencyFilter` is applied client-side only (never sent to the backend), `totalElements` used to reflect the server's unfiltered total whenever it was active, making "Page N of M" wrong — it now falls back to the client-filtered array length in that case, in every branch of `loadTasks()`.

## [1.11.1] - 2026-07-30

### Added
- **Post-login passkey setup nudge**: after signing in with a password, users with no registered passkey now see a one-time, dismissible dialog offering to set one up for faster sign-in next time (reusing the existing WebAuthn registration ceremony from Profile). Users who just signed in *with* a passkey are never shown this, since they already have one. Skipped (or completed) once, it won't ask again — tracked via a `localStorage` flag, not a server-side preference. Frontend-only: `components/PostLoginPrompts.tsx`, wired into `Login.tsx`'s post-login flow.
- **PWA install prompt after mobile login**: on mobile, right after login, ShipFlow now offers to install itself to the home screen instead of relying on the browser's own (often invisible) install affordance. `lib/pwa.ts` captures the `beforeinstallprompt` event so the app can trigger it at a moment of its own choosing; shown at most once, dismissible, sequenced after the passkey prompt above (never both at once). Chromium-based mobile browsers only — iOS Safari never fires `beforeinstallprompt`, a platform limitation with no app-side workaround.
- **Sub-task grouping for Kanban-mode backlogs**: Kanban projects have no Pitch concept, so Debt/Improvement (and all) backlog tasks previously had no structural grouping at all — every task sat flat regardless of relationship. The existing `parentTaskId`/sub-task hierarchy (already used to *create* sub-tasks) is now also used to *group* them: in the Backlog list view, a sub-task always renders directly under its parent regardless of the active sort field (new shared `utils/taskHierarchy.ts#groupTasksByParent`, reused by drag-to-reorder so persisted `sortOrder` matches what's shown); on the Kanban board, sub-tasks group under their parent when they share a status column, and — since a sub-task can be in a different column/status than its parent — parent cards additionally show a "N subtasks" badge (with a tooltip listing them) and sub-task cards show a "Sub-task of ..." caption, so the relationship stays visible across columns.

### Fixed
- **Long task names had no hover tooltip**: Kanban board cards (and the visually identical Bug Kanban board cards) truncate long titles with `line-clamp-2` but never exposed the full text on hover, unlike the same pattern already used correctly in the Calendar and Gantt backlog views. Added a native `title` attribute to both, plus to the truncated task description line in the Backlog list view, which had the same gap.
- **"Feature Tasks" / "Debt & Improvements" category tabs on the Backlog page weren't meaningful for Kanban projects**: that split reflects a Shape Up-specific distinction (pitch-scoped bet work vs. opportunistic filler) — Kanban has no Pitch concept, so every task landed under one tab or the other for no reason a Kanban user could see, while the other tab silently hid real tasks. The tab switcher is now hidden entirely for Kanban projects, and `useBacklogPage`'s Kanban fetch path calls the existing category-agnostic `taskService.getByProjectIdPaged` instead of filtering by `activeCategory`, so the Backlog/Kanban board simply shows every task for the project. Shape Up and Scrum projects are unaffected — the category split still applies there, since it reflects a real methodological distinction for them.
- **Sharing a filtered Bug Reports view could silently drop the active project, and separately lose its cycle/pitch/release filters even with the project fixed**: two compounding bugs. First, `pitch`/`cycle`/`release` filters are project-scoped IDs, but the "Copy shareable link" URL never encoded *which* project they belonged to — opening the link applied those IDs against whatever project happened to be active for whoever opened it (often a different one, especially in a fresh tab/session), returning zero results with no obvious explanation. Fixed by having `BugReportsPage`'s URL-sync effect also write `project=<id>`, reusing the exact deep-link param `ProjectContext` already reads on load for "open project in new tab". Second — and this alone was enough to break every such link even once the right project loaded — a "reset cycle/pitch/release filters when the project changes" effect didn't distinguish `ProjectContext` resolving the deep-linked project for the *first time* after mount from a genuine later switch, so it wiped those same URL-restored filters within the same tick they were ever applied. Fixed with a resolved-once guard gated on `ProjectContext`'s own `loading` flag, so the reset now only fires on an actual subsequent project switch.

## [1.11.0] - 2026-07-28

> **Note**: v1.10.0's changelog section below was finalized (features merged, version bumped) but never actually tagged/released — work continued straight into this milestone without cutting a release in between. This release absorbs that gap: the git tag jumps directly from v1.9.1 to v1.11.0, and everything below (including the untagged v1.10.0 entries two sections down) ships together as one release.

### Added
- **Web Push notifications + WebAuthn passkey sign-in**: two independent features shipped together as the final session (S59) of the v1.11.0 "Mobile PWA" milestone.
  - **Web Push**: turn on push notifications from your Profile page to get native OS notifications for mentions, assignments, and cycle events even when ShipFlow isn't open in a tab — no app-store install required. Backend: `push_subscriptions` table (one row per browser/device), `IPushNotificationService`/`WebPushNotificationService` (using `nl.martijndwars:web-push` for all RFC 8291 payload encryption and RFC 8292 VAPID signing — no hand-rolled crypto) with a `NoOpPushNotificationService` fallback when no VAPID keys are configured, mirroring the existing email-notification service pattern. Wired into the existing notification pipeline via a new `NotificationCreatedEvent` + `@Async @TransactionalEventListener(AFTER_COMMIT)` listener (per this repo's cross-cutting-side-effect convention) rather than a direct call, so the existing SSE/email delivery paths are untouched. A per-user `pushEnabled` preference (default on) lets you opt out. `POST /api/push/subscribe` / `DELETE /api/push/unsubscribe` / `GET /api/push/vapid-public-key`. Frontend: `services/pushService.ts`'s `enablePushNotifications()`/`disablePushNotifications()` orchestrate the browser's `PushManager` API and the S57 service worker (`frontend/src/sw.ts`), which now has `push`/`notificationclick` listeners (shows a native notification from the payload, click focuses/opens the relevant page).
  - **Passkey (WebAuthn) sign-in**: register a passkey from your Profile page and sign in with Face ID, Touch ID, Windows Hello, or a security key instead of a password. Backend: `PasskeyService` wraps `webauthn4j`'s `WebAuthnManager` for all attestation/assertion cryptographic verification — a username-first flow (not usernameless/discoverable credentials), with the challenge lifecycle mirroring the existing `PasswordResetToken` pattern (DB-backed, single-use, expiring — no new Redis dependency). An unknown username during login still returns a normal 200 with an empty credential list rather than a 404, to avoid a status-code username-enumeration oracle. `POST /api/auth/passkeys/login/{options,verify}` (unauthenticated ceremony, issues the same JWT the password flow does) and `/api/passkeys/**` (authenticated self-service register/list/delete, following the same "no RBAC needed, it's your own data" convention as `UserPreferenceController`). Frontend: `lib/webauthn.ts` wraps `navigator.credentials.create()/get()` with base64url encode/decode helpers and cancellation-aware error handling; a new "Sign in with a passkey" option on the Login page and a "Passkeys" management card on Profile.
  - See `PWA_GUIDE.md` for the Web Push implementation notes (added alongside the existing S57 offline/service-worker documentation).
- **Installable app + offline support (PWA shell)**: ShipFlow can now be installed like a native app (desktop "Install" icon in the address bar, mobile "Add to Home Screen") and keeps working for already-visited pages when connectivity drops. Frontend: `vite-plugin-pwa` (`injectManifest` strategy) generates the web app manifest and bundles a hand-written service worker (`frontend/src/sw.ts`) — `NetworkFirst` for navigations and `GET /api/**` (falls back to the last good response offline), `CacheFirst` for images/fonts, and `NetworkOnly` + Workbox `BackgroundSyncPlugin` for `POST/PUT/PATCH/DELETE /api/**`: a write made while offline is queued in IndexedDB and replayed automatically once connectivity returns, rather than being dropped. A custom `onSync` handler notifies open tabs once queued writes actually replay (`{type: 'shipflow-sync-complete'}`), surfaced as a toast (`frontend/src/lib/pwa.ts`); the axios response interceptor (`services/api.ts`) distinguishes "queued because offline" from a real network failure so users see "this change will be sent automatically" instead of a generic error. A persistent `OfflineBanner` (not a dismissible toast — connectivity is ongoing state) shows across the top of the app while offline (`useOnlineStatus` hook). See `PWA_GUIDE.md` for the full implementation (caching strategy, background-sync design, dev-workflow notes) — this is S57 of the v1.11.0 "Mobile PWA" milestone (S59 Web Push + passkey auth, above, and S58 responsive audit, tracked separately, complete it).
- **URL-embedded-token MCP auth now grants the key's real scope, not a forced read-only downgrade**: the previous two entries capped both URL-token transports (`/mcp/{api-key}/sse` and `/mcp/{api-key}`) to `SCOPE_READ` regardless of the key's configured scope, as a safety default given the token sits in a URL that can be logged by proxies/browser history. That default blocked a real use case — using claude.ai's connector (which can't send custom headers, so the URL *is* its only auth channel) for write access too. `McpAuthFilter` now grants path-token auth exactly the scopes the key was created with, identical to header auth; the mitigation for the URL-exposure risk shifts to key hygiene (create a dedicated, short-lived, easily-rotated key scoped to only what you want that connector to do) rather than a blanket server-side downgrade. A proper OAuth 2.0 authorization flow — where the token never appears in a URL at all — is the long-term fix for this transport and is tracked as a follow-up (see `MCP_SERVER_MILESTONE.md` GAP 11); it hasn't been built yet.
- **Streamable HTTP MCP transport (MCP spec 2025-06-18)**: production testing of the URL-embedded-token connector (previous entry) revealed that claude.ai's "Add custom connector" feature is built against the newer single-endpoint Streamable HTTP transport, not the legacy two-endpoint HTTP+SSE transport ShipFlow's MCP server exclusively spoke — a raw `curl` proved the legacy endpoints responded correctly, but claude.ai's client still failed to connect, because a spec-compliant client POSTs an `InitializeRequest` directly to the configured URL and (per the transport spec's own backwards-compatibility guidance) isn't guaranteed to fall back to the old transport on a 404/405. Added a new endpoint, `POST/GET/DELETE /mcp` (plus `/mcp/{api-key}` for the URL-token variant, same forced-read-only behavior as before), implementing the Streamable HTTP transport alongside the untouched legacy transport: `initialize` returns a session via the `Mcp-Session-Id` response header, subsequent requests include it as a request header, `POST` returns a synchronous `application/json` response (no SSE stream), `GET` responds `405` (server-to-client push not implemented — optional per spec), `DELETE` terminates a session. `McpToolDispatcher.dispatch` was refactored into a `process()` method that computes and returns the JSON-RPC response (used synchronously by the new transport) plus a thin `dispatch()` wrapper that pushes it over SSE (used unchanged by the legacy transport) — no duplicated dispatch logic. Also fixes a related `McpAuthFilter` bug this new endpoint would otherwise have hit: the filter's `shouldNotFilter` only matched paths starting with `/mcp/` (trailing slash), so the new bare `/mcp` endpoint would have bypassed authentication entirely. The claude.ai connector URL changes from `/mcp/{api-key}/sse` to the bare `/mcp/{api-key}` — the old `/sse`-suffixed URL is the wrong shape for claude.ai specifically and is now called out as the most common cause of "could not connect" in the docs.
- **URL-embedded-token MCP connection for hosted/free-tier clients**: claude.ai's connector settings don't allow a custom `Authorization` header, so the existing Bearer-token flow couldn't be used from claude.ai. Added a secondary connection route, `/mcp/{api-key}/sse` (and its `/mcp/{api-key}/messages` counterpart), where the API key travels in the URL path instead of a header — paste one URL, no headers, works immediately on the free tier. `McpAuthFilter` now accepts either transport; connections authenticated via the path-token route are **always forced to read-only** regardless of the underlying key's configured scope, since a URL-embedded token can be logged by reverse proxies, load balancers, and browser history. The existing header-based flow (Claude Code, Claude Desktop, Cursor, Windsurf) is unchanged. The API Keys tab's show-once key dialog now also displays a ready-to-copy connector URL alongside the raw key. See [MCP Client Setup Guide](MCP_CLIENT_SETUP.md#claudeai-hosted-chat-free-tier-connectors).
- **AI-recommended deliverable tasks for a Pitch**: a "Suggest Tasks with AI" button on the Pitch Detail page generates a batch of deliverable task suggestions grounded in the pitch's problem/solution/appetite/rabbit-holes/no-gos, and — when the org's Figma access token is configured and the pitch's wireframe links contain a parseable Figma URL — Figma design context too (reusing the same `FigmaMcpProvider.extractFigmaFileReferences`/`getDesignContext` pattern as Wise Architecture). Each suggestion is tagged with the disciplines needed to deliver it (Design, Backend, Mobile, QA — most deliverables span multiple, since teams ship full-stack) and whether it drew on Figma content. Users multi-select suggestions and create them in one transactional call (`POST /api/tasks/bulk-create`, mirroring the existing `bulk-update` shape) rather than one-by-one. Backend: `PitchTaskSuggestionService` (LLM JSON generation, same pattern as `AIPitchWriterService`), `POST /api/ai/pitch-task-suggestions/{pitchId}/generate` + `GET /status`. Works pitch-only when Figma isn't configured — never blocks on it.
- **Related Test Cases section on Pitch Detail**: a new "Test Cases" card on the Pitch Detail page lists the test cases already linked to that pitch (key, title, type/priority/status badges, pass rate) and links out to the full QA test-management page (`/pitches/{id}/test`) to view, add, or AI-generate more. The backend endpoint (`GET /api/qa/test-cases/pitch/{pitchId}`) and the dedicated per-pitch test page already existed — they just weren't discoverable from the Pitch Detail view itself.
- **Related Test Cases section on Task Detail**: same card as the Pitch Detail one now also appears on Task Detail, listing test cases linked directly to that task and offering an "Add Test Case" shortcut (pre-fills the task on the create form via a `?taskId=` param). Backend: new `GET /api/qa/test-cases/task/{taskId}` endpoint — `TestCaseService.getTestCasesByTask` already existed for MCP tools but had no REST route.
- **MEMBER role can now create Initiatives**: previously only ADMIN/MANAGER could create an Initiative (`InitiativeController.createInitiative`), while MEMBER could only read them — members reported being unable to create one at all. `@PreAuthorize` now includes `MEMBER`, and a new permission row (`MEMBER`/`INITIATIVE`/`CREATE`) was added for the DB-backed RBAC check (`PermissionService`/`@RequirePermission`), which enforces independently of the Spring Security role check. Update/status/dates/reorder/delete remain ADMIN/MANAGER-only. `PERMISSION_MATRIX.md` updated to match.

### Fixed
- **Creating a Debt/Improvement task in a Shape Up project always demanded picking a specific cycle, even when "All Cycles" was selected**: opportunistic filler work (technical debt, small improvements) is picked up when nothing else is scheduled and often isn't tied to a bet yet, but the Backlog page's "New Task" button was unconditionally disabled — and `handleOpenDialog`/`validateTaskForm` blocked submission — whenever no specific cycle was selected, for both task categories alike. `DEBT_IMPROVEMENT` tasks in Shape Up projects can now be created without a cycle (stored via a direct project reference, the same mechanism SCRUM's product backlog already used); `PITCH_SCOPE` tasks are unchanged and still require a cycle, since shaped pitch work must belong to a bet. Backend: `TaskController`/`TaskService`/`TaskRepository`'s `getAllTasks`/`getMyTasks`/`getMyTasksByCycle` now accept an optional `category` and allow a null `cycleId` for this one category+methodology combination (new `error.task.backlog.unsupported` message otherwise). Frontend: `CreateTaskRequest.cycleId` is now optional (with a `projectId` counterpart), and `useBacklogPage`'s new `canSkipCycleForDebtImprovement` flag is threaded through to `BacklogHeader`'s separate button-disabling logic — missing that second gate during testing would have left the fix inert, since the button itself blocked the click before the dialog's own logic ran.
- **Backlog pagination showed the wrong total page count and could render short/empty pages when a category tab (Pitch Tasks vs. Debt & Improvements) was active with "All Cycles" selected**: `/api/tasks`, `/api/tasks/my`, and `/api/tasks/my/cycle/{cycleId}` had no `category` filter, so the Backlog page fetched a server-paginated page across *all* categories and then filtered it down to the active tab's category client-side — after pagination had already happened — while `totalElements` still reflected the unfiltered count. Added an optional `category` query param to all three endpoints (mirroring the existing `/cycle/{cycleId}/filter` pattern), filtering at the SQL layer before pagination; the frontend now trusts the server's `totalElements` instead of re-deriving it from a partial, already-sliced page.
- **Deleting a task from a Pitch left its Hill Chart scope behind**: `TaskService.deleteTask` (and the bulk-delete `DELETE` action) only soft-deleted the `Task` row and never touched the auto-created `HillChartPoint` scope linked to it (`HillChartPoint` has no soft-delete of its own — unlike `Task`, it's a pure display/tracking mirror with no independent lifecycle). Deleting a task now also removes its linked scope (`TaskService.removeLinkedScope`); the Hill Chart's scope-fetching queries (`findByPitchIdOrderByUpdatedAtDesc`, `findByPitchCycleId`) additionally now exclude scopes whose linked task is soft-deleted, so any scopes orphaned by this gap before the fix stop appearing immediately, without a data migration.
- **Responsive-layout audit (v1.11.0 S58)**: fixed several places that overflowed or became unusable on a narrow (~375px) viewport. `BulkActionBar` (the floating toolbar shown when selecting Backlog tasks) had six ungrouped actions with no wrap or width cap — it ran off both edges of the screen on mobile; it now spans the viewport with a horizontally-scrolling, icon-first (labels hidden below `sm`) button row. `WikiPage`/`WikiSpace` rendered a fixed 256px page-tree sidebar with no mobile fallback, leaving almost no room for content; it's now hidden below `lg` with a Sheet drawer (opened via a new menu button next to the breadcrumbs) providing the same navigation on mobile. Five hand-rolled wiki modals (`WikiInsertLinkDialog`, `WikiPermissionsDialog`, and the create-page/create-space/delete-space dialogs in `WikiSpace`/`WikiSpaceList`) bypassed the shared `Dialog`/`AlertDialog` components and so missed the app-wide mobile fullscreen fallback — migrated to the shared components, which also fixed a fixed `pt-24`/`pt-20` top offset that ate a large fraction of a short mobile viewport. Along the way, found and fixed a **latent gap in the shared `AlertDialog` itself**: unlike `Dialog`, `AlertDialogContent` had no mobile-safe width — a `fixed` + centered element with `w-full` resolves against the viewport, so every `AlertDialog` in the app (not just wiki's) sat flush against both screen edges with zero gutter on mobile; added a `calc(100%-2rem)` mobile width so there's now a consistent margin. Also fixed: `BugReportsPage`'s 5-column stat grid (no breakpoint override, columns crowded to ~55px on mobile) and `TaskDetailPage`'s task-header action row (up to 5 buttons, no wrap) now step down/wrap responsively. Live-verified at 375px in a production build turned up one more: `PublicRoadmap.tsx`'s sticky header had two secondary nav buttons ("What's New", "Compare to Competitors") with **no breakpoint hiding at all** — unlike every other header in the app — so they visibly overlapped the "ShipFlow" logo text on a phone; they're now hidden below `sm`, keeping only the primary "Get Started" CTA, matching `Landing.tsx`'s pattern. See the audit notes in the PR for pages reviewed and confirmed already responsive, and lower-priority gaps (a dense 10-column bug table and a 7-column calendar view that degrade gracefully rather than break) intentionally left for a future pass.
- **Test Case creation asked for both "Scope" and "Task" as if they were unrelated, mandatory-feeling fields**: for Shape Up pitches, the create/edit form showed a "Scope" dropdown and a separate "Related Task" dropdown with no link between them, even though the data model already pairs them (`HillChartPoint.linkedTask` — "unified Scope-Task tracking"). The Task dropdown is now hidden for Shape Up (non-Kanban) projects; selecting a Scope auto-fills the linked task behind the scenes, and the remaining field is relabeled "Scope / Task (optional)" to make clear it's a single optional link. Kanban projects (no scope concept) are unaffected — they still show the standalone Task picker as before.
- **AI Test Case Generation ignored Figma design context and team notes**: the generator's prompt only contained pitch fields, meeting notes, and the free-text "Additional Context" — the pitch's wireframe link was passed as a bare URL (which the LLM can't fetch), and the manual notes QA specialists/team members attach to a pitch (decisions, data contracts, edge cases) never reached the prompt at all. `QATestGenerationService` now (1) fetches real Figma design context for the pitch's wireframe links via the new shared `FigmaDesignContextService` — the same guard chain (parseable Figma URL → org token configured → content returned) used by AI task suggestions, extracted out of `PitchTaskSuggestionService` instead of duplicating it a third time — and injects it as a "DESIGN CONTEXT (from Figma)" section with an instruction to cover the design's screens/components/states in UI-facing tests; and (2) includes the pitch's manual notes as an authoritative "TEAM NOTES" section (notes with `includeInKnowledge=false` excluded, capped at 10 notes / 1,500 chars each so one verbose note can't crowd out the pitch). The response now reports `figmaContextUsed`, and the Test Management panel shows whether design context was actually included (mirroring the task-suggestions notice), with new `aiTestGeneration.*` i18n keys in both locales.
- **AI Risk Advisor could falsely group pitches under the wrong team**: the "EPIC & ROADMAP" and "CYCLE LOAD" context fed to the LLM (and its "SAME TEAM" flags, e.g. "Team B1 is carrying three concurrent in-progress pitches") were computed from `pitch.getTeam()` — a field also written directly by the standalone assign-team endpoint, the pitch edit form, and pitch creation, and never cleared when a pitch is removed from a Betting Table slot. It can drift from the pitch's actual current-cycle team, which is what the Betting Table UI itself renders from `BettingSlot` rows. `RiskAnalysisService.buildEpicAndInitiativeContext` now resolves each pitch's team from its `BettingSlot` assignment (same source of truth as the Betting Table) instead of the stale `pitch.team` field, so sibling/cycle-load team groupings in AI insights match what's actually shown on the Betting Table.
- **AI Risk Advisor still misattributed other pitches to the analyzed pitch's team even with a correct `BettingSlot` lookup**: fixing the `pitch.team` drift above (previous entry) wasn't enough — when a sibling/cycle-mate pitch was on a genuinely *different* team, `buildEpicAndInitiativeContext` printed nothing at all about its team (no name, no marker), since the code only ever appended a "SAME TEAM" tag or left the line bare. With zero team information for those pitches and the analyzed pitch's own team stated once near the top of the prompt, the LLM had nothing to stop it from assuming every pitch listed belonged to that same team — producing insights like "Team B1 is simultaneously running X and Y" for pitches actually assigned to A1/C1. Every listed sibling/cycle-mate now always states its actual team (`[Team: A1]`) when it differs, instead of omitting it.
- **AI-suggested tasks list couldn't be scrolled**: in the "Suggest Tasks with AI" dialog on Pitch Detail, suggestions beyond the visible area were clipped with no way to scroll to them. The list used the Radix-based `ScrollArea` with only a `max-height` — Radix's inner viewport is sized `h-full`, which resolves against the whole content height when the root has no explicit height, so the root just clipped the overflow instead of scrolling. Replaced with a plain `max-h` + `overflow-y-auto` container, which also avoids a fixed-height empty box when few suggestions are returned.
- **Video attachments stored on S3/MinIO could appear stuck at 0:00 and never play**: `DocumentService.downloadDocument` wrapped object-storage-backed files in an `InputStreamResource`, whose `contentLength()` always returns `-1`, so no `Content-Length` header was ever sent for S3/MinIO-hosted attachments (legacy local-disk rows were unaffected — `UrlResource` reports its real length automatically). Without `Content-Length`, browsers can't determine a `<video>` element's duration or seek range, so playback silently fails regardless of codec. `downloadDocument` now propagates the size reported by the storage SPI (`DownloadResource.sizeBytes`) into the response headers for both S3 and MinIO. Separately, the bug-report attachment preview modal (`BugViewDialog.tsx`) now shows an explicit "can't be played — likely an unsupported codec" message with a Download prompt instead of leaving a dead player on screen when a video genuinely can't be decoded (e.g. HEVC/H.265 Microsoft Teams recordings).
- **AI Risk Advisor's refresh button didn't actually re-run the analysis**: the refresh icon on the Pitch Detail risk panel (and the Cycle risk overview) called the same cache-first endpoint used on initial page load, so clicking it just re-served the cached `PitchRiskDTO`/`CycleRiskOverviewDTO` with no new LLM call — misleading given the default-infinite cache TTL. `POST /api/risk/async/pitch/{pitchId}/analyze` and `.../cycle/{cycleId}/analyze` now accept a `force=true` query param that evicts the cached result (`AICacheService.invalidatePitchRiskCache`/`invalidateCycleRiskCache`) before starting a fresh async analysis job; both panels' refresh buttons now pass it.
- **AI Risk Advisor still narrated other-team pitches as this pitch's team's workload even after the prior two fixes landed correct `[Team: X]` data**: the underlying context string was correct (verified by existing tests), but the prompt's STRICT RULES never told the LLM what the tag meant or how to use it, so it kept generating insights like "Team B1 is carrying two other in-progress pitches" for pitches genuinely on A1/C1 — a prompt-following gap, not a data bug. The tag is now the more emphatic `[DIFFERENT TEAM: X]` (was `[Team: X]`), and a new STRICT RULE explicitly forbids attributing a `DIFFERENT TEAM` pitch's workload to this pitch's team, directing the LLM to describe it as a cross-team dependency/scope-conflict risk instead. Also fixed `buildAIPrompt`'s own "Team: " header line, which still read the stale `pitch.getTeam()` field instead of resolving from the `BettingSlot` like the rest of the context does.

## [1.10.0] - 2026-07-14

### Added
- **Linked Wiki Pages on Pitches and Tasks**: reference research/documentation without uploading a file. A new "Linked wiki pages" card on the Pitch Detail and Task Detail pages lets you search and attach an existing wiki page, and unlink it later. Backend: polymorphic `EntityWikiLink` (`entityType`/`entityId`, mirroring the existing `UploadedDocument`/`Comment` pattern) with a real FK to `WikiPage`, `GET/POST/DELETE /api/wiki-links/{entityType}/{entityId}`. Scoped to Pitch and Task only — bug reports keep file attachments only, since reproduction evidence (screenshots/logs) isn't the same use case as reference docs.
- **Drag-and-drop task reordering within a Pitch**: tasks under a pitch can now be manually reordered by drag handle, reusing the existing `sortOrder` field and `PATCH /api/tasks/reorder` endpoint (already used by the Backlog table). Until a task list is manually reordered it displays in priority order (Urgent > High > Medium > Low) by default; subtasks reorder only among their own siblings and can't be dragged across parent groups or promoted to top-level.
- **Standalone (debt/improvement) tasks can target a Release**: tasks not linked to a pitch — e.g. `DEBT_IMPROVEMENT` category — can now be assigned a target release directly from Task Detail (`PATCH /tasks/{id}/release/{releaseId}`, `PATCH /tasks/{id}/unlink-release`), mirroring the existing pitch-level release assignment. Pitch-scoped tasks keep inheriting their release from their parent pitch and don't show this picker.

### Fixed
- **`.txt` files were rejected as bug report attachments**: the media-attachment allowlist (images/video only) didn't include plain text, even though general document uploads already supported it. `.txt` is now accepted for bug report attachments too.
- **Product team's pre-betting worklogs incorrectly counted against a pitch's appetite**: work logged on a pitch before it had a team/cycle assigned (e.g. shaping-phase research) was included in appetite/budget consumption calculations. Worklogs now only count toward appetite/budget from the pitch's bet-into cycle start date onward — pre-betting work no longer eats into the budget shown on the Pitch, Betting Table, Hill Chart, or Circuit Breaker views.
- **Deleted tasks still appeared in a Pitch's task list**: `TaskRepository.findByPitchId` was missing the `deletedAt IS NULL` filter that every other task query in the app already has.
- **Creating a subtask (via MCP `create_task` or the Backlog page) could silently drop it into the Backlog**: when only `parentTaskId` was supplied and no explicit `pitchId`, the subtask got no pitch association at all. Subtasks now inherit their parent task's pitch by default, both server-side (`TaskService.createTask`) and in the Backlog "Add subtask" dialog.
- **Task Detail's "Add subtask" button did nothing**: it navigated to `/backlog?addSubtask=<id>`, a query parameter nobody read (dead code from a prior refactor). It now actually opens the subtask-creation dialog, pre-filled with the parent task's pitch/cycle.
- **A Release's "Targeted Pitches" list showed empty even after assigning cycles that had pitches**: the list was only ever populated from a separate, manually-set `pitch.targetRelease` field — assigning a cycle to a release never touched it. Targeted pitches (and release progress) now also include pitches transitively via any cycle linked to the release.
- **Task/subtask delete showed a confusing "access denied"**: the trash icon on backlog rows was rendered for every user regardless of role, but the backend restricts `BACKLOG DELETE` to ADMIN/MANAGER (see `PERMISSION_MATRIX.md`). Non-privileged users could click delete and get a 403. The delete action is now hidden client-side unless the current user's role is ADMIN or MANAGER.
- **Subtasks were indistinguishable from top-level tasks in a Pitch's task list**: `PitchTasksSection` rendered every linked task in one flat list with no indication of parent/child relationships. Subtasks are now grouped directly beneath their parent, indented, marked with a `└─` indicator, and link back to the parent task.
- **New subtasks defaulted to BACKLOG status instead of TODO**: subtasks are meant to be worked on immediately, not triaged from a backlog. Fixed both in the "Add Subtask" flow and the backend default (`TaskService.createTask`) so any caller gets the corrected default.
- **Tasks not linked to a pitch still defaulted to the "Pitch Scope" category**: a task created without picking a pitch (e.g. from the Backlog page's "Pitch Tasks" tab) was tagged `PITCH_SCOPE` even with no `pitchId`, mislabeling opportunistic debt/improvement work as shaped pitch scope. Category now defaults to `DEBT_IMPROVEMENT` whenever no pitch is linked, both in the backend default and the Backlog page's save flow.
- **Backlog assignee picker used a plain dropdown**: the per-row "change assignee" menu on Bug Reports intercepted single-letter app hotkeys via Radix's built-in type-ahead. Replaced with a searchable combobox (matching the existing filter-bar pattern) that also pins the current user to the top of the list as "(Me)".
- **AI test-case generation ignored QA-provided context and dropped Expected Result**: `additionalContext` was already included in the LLM prompt but buried mid-context after a wall of pitch fields with no instruction that it was required — moved to the top with an explicit "mandatory" header. Separately, `QATestGenerationService.extractField` truncated every parsed field at the first newline after its label; when the LLM put a (prompt-requested) detailed "Expected Result" on the line(s) after `EXPECTED:` instead of directly after the colon, the value came out empty and was dropped. Field extraction now bounds a value by the next field marker instead of the next newline, so multi-line values parse correctly.
- **Bug report tags entered on create didn't show up when viewing the bug**: `BugReportService` joined tags with `String.join(",", tags)`, which produces `""` (non-null) for an empty tag list — `toDTO` then split that into a single-element `[""]` tag list, rendering one blank tag badge instead of real tags or no tags at all. Tags are now filtered for blanks and normalized to `null` when empty, on both the save path (create/update) and the read path (`toDTO`).

### Improved
- **Task Detail — inline edit for Status and Assignee**: these fields no longer require opening the full Edit dialog. Status and Assignee are now editable directly via inline dropdowns with optimistic updates (rollback on error), reusing the existing partial-PATCH endpoints.

## [1.9.1] - 2026-07-01

### Fixed
- **v1.9.0 crashed on startup against a live Qdrant** (`APPLICATION FAILED TO START` — `NoSuchMethodError: io.qdrant.client.PointIdFactory.id(java.util.UUID)`). A Renovate bump of `io.qdrant:client` to 1.18.3 was incompatible with `langchain4j-qdrant:0.35.0`, whose `QdrantEmbeddingStore` calls `PointIdFactory.id(UUID)` (removed in newer clients). Unit tests use the in-memory vector store, so neither the compile-shim nor CI caught it — it only surfaced when the `prod` profile connected to real Qdrant. Reverted the client to the compatible **1.7.0** (the v1.8.0 pairing) and restored `CollectionInfo.getVectorsCount()`. Pinned `io.qdrant:client` in `renovate.json` so it can't be bumped again until `langchain4j-qdrant` is upgraded in lock-step.

## [1.9.0] - 2026-07-01

### Fixed
- **Hill Chart banner showed a raw `{count}` token**: the "Showing all scopes from … pitch(es)" info banner on the Cycle Hill Chart leaked the literal `{count}` placeholder because the i18n string used single-brace (`{count}`) instead of i18next's double-brace (`{{count}}`) interpolation syntax. The pitch count now renders correctly in both `en` and `fa`.
- **Breadcrumbs showed numeric IDs instead of names** (e.g. "Cycle #1", "Wiki › #1 › #1"): added a lightweight `BreadcrumbContext` so detail pages publish a human-readable label for their route. Cycle, pitch, and wiki space/page breadcrumbs now resolve to the entity name; the wiki root also gets a proper "Wiki" crumb.
- **Wiki "Space Key" was not auto-derived**: creating a wiki space required manually typing a key or the first save failed with "Space key is required". The key now auto-derives from the space name (uppercase alphanumeric, max 10 chars) until the user edits it manually.
- **Initiatives / Epics / Releases pages showed a literal "Description" subtitle**: the page subtitle was wired to an i18n key whose value was the placeholder word "Description". The subtitles now read as real descriptive sentences (en + fa), and the detail-page "Description" field headings were repointed to the dedicated `*Label` keys.
- **Cycle Health stat cards were hardcoded English and the "Days Left" copy read oddly**: the Healthy / At Risk / Critical / Days Left labels are now translated (en + fa), and the days-left label is contextual — it reads "Ends today" at 0 days and pluralizes correctly otherwise.

### Added — Bug Reports reporter filter
- **Filter bug reports by reporter** on `/qa/bug-reports`: a new multi-select **Reporter** filter sits alongside the existing multi-select Status / Severity / Assignee filters. Selections are reflected in the URL (`?reporter=…`, repeatable), persisted across navigations, included in saved named filters, and applied to both the list and the overview stat cards. Backend: `getBugReportsWithFilters` / `getBugStats` accept a `reporterIds` list threaded into `BugReportSpecification` (predicate on the `reporter` relation); the `/qa/bug-reports/filter` and `/stats` endpoints take a repeatable `reporterIds` query param, mirroring `assigneeIds`.

### Added — Production-Grade Self-Hosting (v1.9.0 S54 — Observability backend)
- **Prometheus metrics endpoint**: Added `micrometer-registry-prometheus`; the actuator surface now exposes `health`, `info`, and `prometheus` (`/actuator/prometheus`). Every series is stamped with the common tag `application="shipflow"` so multiple instances are distinguishable in Prometheus/Grafana. The raw `/actuator/metrics` JSON browser is intentionally left unexposed. Endpoint set is overridable via `MANAGEMENT_ENDPOINTS`.
- **Distributed tracing (OpenTelemetry)**: Added `micrometer-tracing-bridge-otel` + `opentelemetry-exporter-otlp`. Tracing is off by default (`TRACING_ENABLED=false`) and ships spans over OTLP to `OTLP_ENDPOINT` (default `http://localhost:4318/v1/traces`) when enabled, with a configurable sample rate (`TRACING_SAMPLE_RATE`, default `0.1`). With the tracing bridge on the classpath, `traceId`/`spanId` are also added to the plain console log pattern automatically, so local-dev logs stay correlated.
- **Structured JSON logging**: Uses Spring Boot 3.4's native structured logging — set `LOG_FORMAT=logstash` (or `ecs`/`gelf`) in containerized/self-hosted deployments to emit JSON logs (with traceId/spanId) for aggregation. Default stays human-readable; a blank value is treated as "not set".
- Tests: `ObservabilityEndpointsIntegrationTest` verifies the health probe is public and `UP`, the Prometheus endpoint is scrapable (carries the `application="shipflow"` tag and baseline JVM metrics), and the raw metrics browser is not exposed.

### Added — Air-Gapped AI Mode (v1.9.0)
- **`AIR_GAPPED_MODE` toggle**: a hard guarantee of zero external AI/integration egress for regulated, isolated deployments. When enabled, a startup validator refuses to boot if anything would call out: the active `AI_PROVIDER` must be local (`ollama`) — any cloud provider fails fast; any enabled external MCP client (GitHub/Figma/Notion/Confluence/SharePoint) fails fast; the Ollama base URL must be loopback/private/in-cluster (a public `https` URL fails). An Ollama reachability preflight warns (does not fail) if the model server isn't up yet. A runtime guard in `LLMProviderFactory` also blocks switching to a cloud provider while air-gapped.
- **Status surface**: `GET /api/system/air-gapped` returns `{ enabled, activeProvider, activeProviderLocal, ollamaBaseUrl, ollamaReachable, externalMcpEnabled[] }`; an **"Air-gapped"** shield badge appears in the top bar when the mode is active. i18n in `en` + `fa`. Help guide: `23-air-gapped-ai-mode.md`.

### Added — Production-Grade Self-Hosting (v1.9.0 S55 — Helm chart & monitoring stack)
- **Helm chart** (`charts/shipflow`): first-party chart to deploy ShipFlow to Kubernetes — Deployment, Service, Ingress (optional), ConfigMap, Secret (or `existingSecret`), ServiceAccount, uploads PVC, HorizontalPodAutoscaler (optional), and a Prometheus Operator ServiceMonitor (optional). Liveness/readiness probes target Spring Boot health groups; config is split into a non-secret ConfigMap and a Secret, with backing services (PostgreSQL/Redis/Qdrant) referenced as external services via `values.yaml`. `helm lint` and `helm template` are clean.
- **Monitoring stack**: a `docker-compose.monitoring.yml` add-on runs Prometheus (scraping `/actuator/prometheus`) and Grafana, pre-provisioned with the Prometheus datasource and a **ShipFlow — Overview** dashboard (`monitoring/grafana/dashboards/shipflow-overview.json`: app up/down, JVM heap, HTTP request rate, p95 latency, AI Q&A query & cache-hit rates). Run with `docker compose -f docker-compose.yml -f docker-compose.monitoring.yml up -d` (Grafana on :3001, Prometheus on :9090).
- Help guide: `21-self-hosting-observability.md`.

### Added — Production-Grade Self-Hosting (v1.9.0 S56 — Audit trail export)
- **Audit export API**: `GET /api/audit/export` (admin-only) exports the Hibernate Envers change history for `task` / `bug` / `pitch` / `testcase` / `all` as **CSV** or **JSON**, filtered by an inclusive `from`/`to` date range. CSV is RFC-4180 quoted and formula-injection safe (reusing the backlog-export escaping), one row per changed field; deletions emit a single row. Returns 400 for an unknown entity type or an inverted date range. Built on the existing `AuditService` — the full revision chain is always walked so field diffs stay correct even when the date window starts mid-history; usernames are batch-resolved to display names.
- **Audit export UI**: an admin-only **Audit Export** section in Organization Settings (entity-type, date range, CSV/JSON) that downloads through the authenticated client.
- Tests: `AuditExportControllerIntegrationTest` covers CSV/JSON contract, unknown-type and inverted-range 400s, and non-admin 403. Help guide: `22-audit-export.md`.
### Fixed — Wiki internal links & page-body @mentions (v1.8.1)
- **`[[pageId]]` internal links now resolve.** v1.8.0 advertised internal wiki links but never implemented them. `WikiService` now parses `[[pageId]]` tokens from a page body and returns resolved targets on `WikiPageDTO.pageLinks` (`{pageId, title, spaceId, exists, url}`) — distinct ids in first-seen order, with missing/soft-deleted targets flagged `exists=false` so the UI can show a broken-link state. URLs use the canonical `/wiki/{spaceId}/{pageId}` route.
- **@mentions in the wiki page body now notify.** v1.8.0 advertised page @mentions but they only worked in the comments thread. Mentioning a user (`@Name` or `@"Full Name"`) in a page body now sends a dashboard/Slack/Teams/email notification deep-linking to `/wiki/{spaceId}/{pageId}`, reusing the same mention pattern as comments. On edit, only **newly added** mentions notify (diffed against the previous revision), and users without read access to the page's space are skipped.
- New `DashboardNotificationService.notifyWikiPageMention(...)`; `WikiServiceTest` adds coverage for mention extraction/notification (incl. permission skip) and `[[pageId]]` resolution.

## [1.8.0] - 2026-06-27

### Added — Wiki / Docs Space (v1.8.0)

#### Built-in Wiki
- **Hierarchical spaces → pages**: Create named spaces (e.g. "Engineering", "Product") and organize pages in a nested tree of any depth. Drag pages to reorganize.
- **Notion-style block editor**: Slash-command menu for headings, bullet/numbered/checkbox lists, tables, fenced code blocks (with language selector), callout boxes, dividers, and file/image embeds.
- **Per-space ACL**: Space-level permission grants (`WikiPermissionLevel.READ` / `WRITE`) to a USER or ROLE grantee, layered over project RBAC. The global `ADMIN` role always has full access; an explicit per-space grant is authoritative for that space, otherwise access falls back to the `WIKI` RBAC permissions.
- **REST API**: A single `WikiController` at `/api/wiki` — `/spaces` and `/pages` with full CRUD, move, tree listing, permissions, history/restore, attachments, and `/pages/search`.
- **File attachments on pages**: Attach files to any wiki page; storage is routed through the pluggable object storage facade. Image attachments show an **inline thumbnail preview** (click to open full-size). Uploads, downloads, and previews all go through the authenticated axios client — a JWT-secured endpoint can't be reached by a raw `<a href>`/`<img src>` (those omit the bearer token and 401), so downloads fetch the file as a blob and trigger a save, and previews load the blob into an object URL.
- **Page comments & discussion**: Wiki pages now have a comments thread — the same component used on tasks and bug reports — with Markdown, emoji reactions, `@mention` autocomplete, and edit/delete. Comments reuse the polymorphic `CommentEntityType.WIKI_PAGE` on the existing `/api/comments` endpoints (no new table — migration `V2026_06_26_0001` widens the `comments.entity_type` CHECK constraint to allow `WIKI_PAGE`); `@mentions` deep-link the recipient to `/wiki/{spaceId}/{pageId}`. The `add_comment` MCP write tool now accepts `WIKI_PAGE` too.

#### Versioned Docs
- **Revision history**: Page history is reconstructed from Hibernate Envers audit data. `GET /api/wiki/pages/{id}/history` lists all revisions; `POST /api/wiki/pages/{id}/restore/{revision}` overwrites the page from a past snapshot (and itself becomes a new audited revision).
- **Compare before restore**: Choosing a revision in the history panel now opens a **side-by-side diff** (current vs. that revision) with added/removed/changed lines highlighted and a title diff, so you confirm the change before restoring. New `GET /api/wiki/pages/{id}/revisions/{revision}` returns a single revision's full content; the diff is computed client-side per BlockNote block (`wikiDiff.ts`, LCS-based) since the stored `contentText` is space-joined.
- **Breadcrumbs + auto table-of-contents**: Returned by the page API so the frontend can render navigation context without extra round-trips.
- **Title search**: `GET /api/wiki/pages/search?q=…` — searches page titles across spaces the user can read (blank query returns nothing). Org-wide wiki content is also reachable from global search (`/api/search/global`), which uses the PostgreSQL trigram index on title + body. H2 test profile executes the SQL shape but skips ranked search.
- **@mention notifications**: Mentioning `@user` in a page body fires an `ApplicationEvent` that routes through the existing notification pipeline.
- **Internal page links**: Pages support `[[pageId]]` link tokens resolved by the backend to stable `/wiki/pages/{id}` URLs.

#### AI-connected docs
- **Auto Knowledge Center ingestion**: `WikiPageChangedEvent` triggers `KnowledgeSourceService` to upsert a chunk keyed `(WIKI_PAGE, pageId)` on every save. AI Q&A, Wise Architecture, and risk analysis draw on wiki content automatically.
- **Known follow-up**: wiki attachment text-extraction into the Knowledge Center is deferred (pages are ingested today; binary files are not yet parsed).

### Added — Pluggable Object Storage (v1.8.0)
- **`ObjectStorageProvider` SPI**: Spring-bean interface — `store(StorePutContext)` / `retrieve(bucket, key, config)` / `delete(...)` / `presignUrl(...)` / `testConnection(config)` / `validateConfig(config)`. Implementations: `LocalFsStorageProvider`, `S3StorageProvider`, `MinioStorageProvider`; `ObjectStorageRegistry` selects the active backend and `ObjectStorageService` is the façade callers use.
- **Org Settings → Storage tab**: Admin UI for selecting `LOCAL_FS`, `S3`, or `MinIO`; filling credentials; running a connection test; and triggering one-click migration between backends.
- **Credential handling**: Access keys / secrets are stored as plaintext `TEXT`, consistent with existing integration secrets (Figma/GitHub/Notion/SMTP) — no at-rest encryption subsystem exists yet. Compensating controls: secrets are never returned in any DTO (`hasAccessKey`/`hasSecretKey` booleans only) and never logged. Secret columns are isolated so a future AES-GCM `AttributeConverter` can be dropped in with no schema change.
- **Authenticated streaming downloads**: All downloads (LOCAL_FS, S3, MinIO) stream through the authenticated backend endpoint as an `InputStreamResource`. Pre-signed-URL generation is implemented as a provider capability (`ObjectStorageService.presignUrl`, `supportsPresign()` for S3/MinIO) but is not yet wired into the download flow.
- **Online backend migration**: An admin-triggered action (`StorageMigrationService`) re-stores task/wiki attachments and uploaded documents onto the newly selected backend while the application is live — each object is copy-verified before the source is deleted — and returns a summary (migrated / skipped / failed counts). Runs in the request; there is no separate progress-tracking table.
- **Migration**: `V2026_06_18_0005__add_object_storage.sql` (org-level storage backend config + migration tracking).
- **Grouped, category-based object keys**: New uploads are stored under a consistent folder structure so a bucket is browsable by entity type — `attachments/task/{taskId}/…`, `attachments/bug/{bugId}/…`, `attachments/wiki/{pageId}/…`, `documents/{type}/{entityId}/…` (type = pitch/meeting/cycle/note), and `knowledge/{sourceId}/…` for Knowledge Center uploads. The document/bug key prefix lives in one place (`DocumentService.storageKeyHint`) shared by `DocumentService` and `StorageMigrationService` so migrated objects land under the same structure. Existing objects are not relocated (dev-only change); only new uploads use the new prefixes.
- **Knowledge Center uploads now persist the original file**: the File Upload knowledge provider previously parsed text with Tika but discarded the binary — uploaded files never reached the storage bucket. It now stores the original through the object-storage SPI (`storeWithoutValidation`, under `knowledge/{sourceId}/`) and records `storageKey` + `storageProvider` in the source's existing `config` JSON via `sourceMetadata` — **no schema change**.
- **Documents & bug-report attachments now route through the storage SPI**: `DocumentService` (pitch/meeting/cycle/note documents and bug-report image/video media) no longer writes to the local filesystem directly — uploads, downloads, and deletes all go through `ObjectStorageService`, the same façade used by task and wiki attachments. They are included in the **Migrate attachments** action (`StorageMigrationService.migrateDocuments()`), so switching backends moves them too. Existing files uploaded before this change keep working: rows with a legacy `storage_path` and no `storage_key` are served from disk via a read/delete fallback until migrated. A non-validating store path (`ObjectStorageService.storeWithoutValidation`) lets the document layer keep its own broader policy (video + ~50MB bug media) without the façade's stricter image/PDF/10MB allowlist regressing bug attachments. Migration: `V2026_06_26_0002__add_storage_to_uploaded_documents.sql` (adds nullable `storage_provider` + `storage_key` to `uploaded_documents`).

### Fixed
- **Document/pitch/meeting uploads no longer hang for a minute**: `DocumentService.uploadDocument` ran Q&A indexing (embedding generation) **synchronously inside the HTTP request** — `KnowledgeIngestionService.ingestDocument` was `@Transactional(REQUIRES_NEW)` but, unlike the other `ingest*` methods, **not `@Async`**. A ~1.5 MB document took ~45 s to return (a large PDF, minutes); since the file is stored before indexing, the object appeared in the bucket while the UI sat frozen with nothing coming back, so users re-uploaded the same file repeatedly. Indexing is now deferred to a background `@TransactionalEventListener(AFTER_COMMIT)` listener (`DocumentKnowledgeListener`, mirroring `WikiKnowledgeListener`) via a new `DocumentUploadedEvent`. The upload now returns in ~1–2 s and the document appears immediately; the **In Knowledge Base** badge (`indexedForQA`) flips on once background indexing finishes. Text extraction stays inline (fast). No schema change.

### Fixed — Wiki & Object Storage review hardening
- **Cross-space page corruption**: `WikiService.createPage`/`movePage` now validate that the target `parentId`/`newParentId` exists, is not soft-deleted, and belongs to the **same space**. Previously a parent in another space could be set, giving the page a cross-space parent pointer — it then disappeared from every space tree (which filters parents within one space) while still existing in the database. The move cycle-check only scanned the page's own space, so it didn't catch this.
- **Global search wiki ACL bypass**: `/api/search/global` filtered wiki spaces/pages by `project_id` only, so an authenticated user with no read grant on a restricted org-global space could retrieve its page titles. Wiki results are now post-filtered through `WikiPermissionService.canRead` (fail-closed when there's no user context); non-wiki results are unaffected.
- **S3/MinIO download memory blow-up**: `AwsS3BaseStorageProvider.retrieve` buffered the entire object into a `byte[]` before returning, pinning the full file size in heap per concurrent download (bug-report videos allow ~50 MB). It now streams the object straight through; ownership of the response stream + S3 client transfers to the `DownloadResource`, which is now `Closeable` and closes the client's connection pool when the stream closes. Migration paths close the resource via try-with-resources.
- **Comments on deleted wiki pages**: comment validation used `existsById`, which returns true for soft-deleted pages, so a comment could be attached to a deleted page. It now uses `existsByIdAndDeletedAtIsNull`.
- **`movePage` 500 on negative index**: a negative `newIndex` threw `IndexOutOfBoundsException` (HTTP 500); the insert position is now clamped with `Math.max(0, …)`.
- **Wiki search match-all on blank query**: `searchPages` treated a blank `q` as a match-all (`contains("")`), returning every page in every readable space. A blank query now returns no results.

### Known follow-ups
- (a) Wiki attachment text-extraction into the Knowledge Center is deferred — page body content is ingested on every save; binary file content (PDF, DOCX) within wiki attachments is not yet extracted.
- (b) Wiki global-search trigram index requires PostgreSQL (`pg_trgm` extension). The feature is verified manually against Postgres; H2 integration tests cover the SQL shape but not ranked relevance scoring.

### Fixed — Bug assignee dropdowns show the person's name

- The QA/Developer assignee selects in the bug view dialog listed members by their login `username` instead of their display name. They now show `personName` (falling back to `username` when no display name is set), matching how members are labelled elsewhere in the app.
### Fixed — Bug attachment upload duplicates and missing attachments when editing

- **Duplicate pending images**: selecting an image for a new bug could show the same file 3–4 times (notably on macOS Chrome, which can hand back duplicate `File` entries in one pick/drop). The pending-file handlers were memoized with a stale `[bugId]` dependency, so in creation mode they captured an empty pending list and never de-duplicated. The handlers now always read the current pending list and de-duplicate by name/size/last-modified, both within a selection and against already-pending files. Pending previews are also built once per file (and revoked) instead of calling `URL.createObjectURL` inline on every render.
- **Editing a bug ignored existing attachments**: the edit dialog mounted the uploader with only a `bugId` and never loaded the bug's current attachments, so they couldn't be previewed or removed. `MediaAttachmentUpload` now fetches the bug's attachments when given a `bugId`, so editing shows existing attachments and supports adding and removing them. Object URLs are revoked on unmount.

### Fixed — Bug detail URL now uses the bugKey, not the DB id

- Opening a bug's full page showed a URL like `/qa/bug-reports/165` (the database primary key) while the dialog displayed `BUG-150` (the human-friendly `bugKey`) — two independent sequences that drift apart, which read as a mismatch. All in-app bug-detail links (list view, kanban, view-dialog "open in new tab", copy-link, pitch test page) now use the `bugKey`, so the address bar matches the key shown in the UI (Jira/Linear-style). `BugReportDetailPage` resolves by key, still accepts legacy numeric ids (old notification / shared links) via the existing `GET /api/qa/bug-reports/key/{key}` endpoint, and rewrites a numeric URL to its canonical key. Also fixed a dead link on the pitch test page that pointed at the non-existent `/qa/bugs/{id}` route.
### Fixed — Test cases now scoped to the selected project

- Test cases had no direct project link, so the Test Cases page showed **every** project's cases regardless of the selected project. Added a direct `project` association to `TestCase` (migration `V2026_06_25_0002`, backfilled from each case's cycle then pitch); the list endpoint now accepts a `projectId` filter and the page passes the current project (all cases when "All Projects" is selected). New test cases inherit the project from the current selection / linked pitch / cycle.

### Added — QA: test-case filters & bulk execution

- **Test-case filters by source and creator**: the Test Cases page can now filter by source (**Manual** vs **AI-generated**) and by **creator**. Backend `GET /api/qa/test-cases/filter` accepts `aiGenerated` and `createdById` query params; the source filter is applied server-side and the creator filter client-side (stable dropdown derived from loaded cases).
- **Bulk test execution (Zephyr-style)**: multi-select test cases on the Test Cases page and record the same run result (with an optional environment) against all of them at once. New `POST /api/qa/test-runs/bulk` (one run per case, atomic) and `PATCH /api/qa/test-runs/bulk/status` (bulk status update) endpoints.
- **Multiple defects per test run**: a test execution can now link **multiple** bug reports (the ShipFlow-native equivalent of attaching defects to an execution — no external tracker). `TestRun.bugReport` (one) became `bugReports` (many) over the existing `bug_reports.test_run_id` FK (no migration); `TestRunDTO` gains a `linkedBugs` list (the legacy `bugReportId`/`bugReportKey` still return the first). New `PATCH /api/qa/test-runs/{runId}/defects/{bugId}` and `DELETE …/defects/{bugId}` endpoints; the execution panel renders all linked defects.

### Added — Open a project in a new tab

- The top-bar project selector now supports opening a project in a new browser tab — Cmd/Ctrl-click a project, or use the new "open in new tab" button on each row. New tabs deep-link via `?project=<id>`, which `ProjectContext` honors on load.

### Changed — Hill chart dot color

- Hill-chart progress indicators no longer turn **green at 75%** (which read as "done"). Green is now reserved for **100%/complete**; in-progress downhill work is blue and uphill is amber — position already conveys progress.

### Fixed — Kanban worklog overview label

- For Kanban projects the worklog overview summary card no longer says "This Cycle" (Kanban has no cycles) — it now shows "Total". `MyWorkLogs` likewise relabeled (the figure was an all-time total, not a cycle total).

### Added — Bug Report QA Assignee & Sharing

- **QA assignee on bug reports**: a bug can now have a dedicated *QA tester* (who verifies the fix), separate from the *assignee* (who fixes it). Set it inline from the bug detail dialog or in the create/edit form. New `qaAssignee` field (audited via Envers), `qaAssigneeId`/`qaAssigneeName` on the DTO, and a lightweight `PATCH /api/qa/bug-reports/{id}/qa-assignee` endpoint (pass `null` to unassign).
- **Copy bug link**: a "Copy link" action on every bug card (kanban menu) and list-view row copies a direct `/qa/bug-reports/{id}` URL to the clipboard for sharing.
- New Flyway migration `V2026_06_25_0001__add_qa_assignee_to_bug_reports.sql` (adds `qa_assignee_id` to `bug_reports` and `bug_reports_aud`).

### Added — MCP can view bug image attachments

- New **`download_bug_attachment`** MCP read tool returns an image attachment (PNG/JPEG/GIF/WebP) as a native MCP `image` content block, so AI clients (Claude Code, etc.) can actually *see* design mockups/screenshots attached to a bug — previously only metadata and extracted text were exposed. Scoped to bug attachments, image types only, 8 MB cap.
- `get_bug_attachments` now includes an `isImage` flag per attachment to signal which ones can be downloaded for viewing.
- MCP tool results can now carry native content blocks (e.g. images) via the new `McpContentResult` return type, instead of always being JSON-as-text.

### Changed — MCP bug lookup by key

- The `get_bug_report`, `get_bug_attachments`, and `update_bug_status` MCP tools now accept the human-facing **`bugKey`** (e.g. `"BUG-125"`) in addition to the numeric `bugReportId`. A key passed in the `bugReportId` slot is also resolved by key, so an agent asking for "bug 125" no longer fetches the wrong record by numeric ID.

### Added — MCP Usage Report (admin)

- **Per-user MCP/API usage tracking**: every `tools/call` invocation is recorded in `mcp_usage_log` (tool name, success/failure, duration, API key prefix, user, timestamp).
- **Admin dashboard at `/app/integrations/mcp-usage`**: four tabs — 30-day area-chart timeline, per-user table, per-tool bar chart + table, recent-log feed with error messages and duration.
- Six summary cards: total calls, success rate, failures, active users (last 30 days), unique tools used, successful calls.
- `GET /api/admin/mcp/usage/summary|by-user|by-tool|timeline|recent` — all require `ADMIN` role.
- Usage recording is async (fire-and-forget) so it adds zero latency to MCP tool responses.
- "View Usage Report" button added to the MCP Server tab in Integrations → MCP (admin only).
- New Flyway migration `V2026_06_22_0001__create_mcp_usage_log.sql`.
- `McpUsageReportServiceTest` — 8 unit tests covering all service methods.

### Fixed
- Bug Reports kanban view now loads **all** matching bugs into the status columns instead of only the first page — the board fetches the full result set (page size is reserved for the paginated list view), and switching between list/kanban now re-fetches with the correct page size
- Jira CSV import: fixed `null value in column "source_format"` DB error — the `ImportJob` was saved before the format was detected; now parses the file and resolves the format before the first `save()` so the `NOT NULL` constraint is never violated
- Risk history endpoint: fixed `LazyInitializationException` on `GET /api/risk/pitch/{id}/history` — Jackson was serialising `pitch.project` as a Hibernate proxy after the transaction closed; added `"project"` to `@JsonIgnoreProperties` on `PitchRiskHistory.pitch`
- MCP Usage Report: "View Usage Report" button now navigates to `/integrations/mcp-usage` instead of the non-existent `/app/integrations/mcp-usage` path (was silently redirecting to dashboard)
- MCP Usage Report: API calls no longer produce a double `/api/api/` prefix (service paths incorrectly included `/api` while the axios instance already sets `baseURL: '/api'`)
- MCP Usage Report: all endpoints now accept a `?days=N` parameter (1–365) so summary, by-user, by-tool, and timeline data are all scoped to the selected period
- i18n: removed duplicate `publicRoadmap.phase180*` keys in `en.json` and `fa.json` (stale shorter entries from an earlier edit were left alongside the newer detailed entries)
- Bug status / severity name input now accepts underscore characters while typing (`READY_TO_TEST` previously got the trailing `_` stripped on every keystroke)
- Merged "People & Teams" Organization section into a single "People & Access" group under Administration for admin users, reducing sidebar clutter
- Betting table slot capacity now correctly converts pitch appetite from working days to calendar days when assigning a pitch, so the remaining-slot "X days available" label reflects actual working-day capacity instead of the raw calendar-day difference
- AI Insights no longer flags future cycles as "at risk" — cycles that have not yet started are excluded from the AT_RISK_CYCLE check
- Work-log task dropdown no longer loads tasks from all projects when "All Projects" context is active; user must select a cycle first
- MEMBER role users can now delete their own work logs from the Pitch Detail page (frontend now routes to the owner-only endpoint instead of the admin endpoint)

### Added — Custom Fields (v1.8.0 S48 backend)

#### Custom Field Definitions
- New `custom_field_definitions` table: org-wide or project-scoped metadata fields on Tasks, Pitches, and Bug Reports.
- Seven field types: `TEXT`, `NUMBER`, `DATE`, `SELECT`, `MULTISELECT`, `CHECKBOX`, `URL`.
- ADMIN can create org-wide fields (no `projectId`). MANAGER can create project-scoped fields. MEMBER can read and set values.
- `CustomFieldDefinition` entity with Hibernate Envers auditing; `CustomFieldValue` entity (not audited — high-frequency writes).
- On soft-delete of a definition, all its values are cascade-hard-deleted immediately.

#### Custom Field Values
- Single `value TEXT` column with type-appropriate encoding (number as `"42.5"`, date as `"2026-06-20"`, MULTISELECT as JSON array, CHECKBOX as `"true"`/`"false"`).
- Upsert (create-or-update) semantics; bulk upsert endpoint for saving an entire entity's field set in one call.
- Server-side validation: NUMBER parses as double, DATE parses as `LocalDate`, CHECKBOX must be `"true"`/`"false"`, SELECT/MULTISELECT values must be in the definition's allowed options set.

#### REST API
- `GET /api/custom-fields/definitions?entityType=&projectId=` — list applicable definitions.
- `POST /api/custom-fields/definitions` — create definition.
- `PUT /api/custom-fields/definitions/{id}` — update (fieldType and entityType immutable).
- `DELETE /api/custom-fields/definitions/{id}` — soft-delete + cascade value delete.
- `GET /api/custom-fields/values?entityType=&entityId=` — get values for an entity.
- `PUT /api/custom-fields/values` — upsert single value.
- `PUT /api/custom-fields/values/bulk` — bulk upsert.

#### Permissions & Sample Data
- `CUSTOM_FIELD` added to `ResourceType` enum; permission rows seeded for ADMIN/MANAGER/MEMBER/READONLY.
- Help guide added: `14-custom-fields.md` (auto-loaded by `HelpGuideAIService`).
- Sample data: 3 demo definitions (org-wide Sprint Notes, project-scoped Priority Tier, BUG-scoped Target QA Date) with seeded values.

### Added — Advanced RBAC (v1.8.0 S50)

#### Backend
- `ProjectPermissionService` (`bean "projectPermissionService"`) — evaluates project-level role membership; `ADMIN` bypasses all checks, project owner is treated as `MANAGER`.
- `requireProjectAccess`, `requireContributor`, `requireManager` guard methods throw `AccessDeniedException` for unauthorized callers.
- `ProjectController`: member-management endpoints (`POST/DELETE /{projectId}/members/{userId}`) now require `MANAGER` role via SpEL `@PreAuthorize`. New `GET /{projectId}/my-role` endpoint returns the caller's `ProjectRole`.
- `TaskService.getTasksByProjectId`, `PitchService.getIdeasByProjectId`, `BugReportService.getBugReportsWithFilters` all call `projectPermissionService.requireProjectAccess` before querying.
- `ProjectPermissionServiceTest` — 10 tests covering ADMIN bypass, owner-as-MANAGER, contributor/viewer role checks, and guard throwing.

#### Frontend
- `useProjectRole(projectId)` hook — fetches `GET /projects/:id/my-role`; ADMIN short-circuits to `MANAGER` without API call. Returns `{ role, isManager, isContributor, isViewer, loading }`.
- `ProjectMembersTab` — member list with role selector (managers) / static badge (viewers), Add Member dialog (user search + role picker), Remove confirmation.
- `ProjectSettingsPage` at `/projects/:projectId/settings` — two tabs: Members | Custom Fields. Settings link visible to managers.
- Added `projectService.getMyRole(projectId)` and wired project service to new `GET /{projectId}/my-role` endpoint.
- i18n keys: `"projectSettings"` added to `en.json` and `fa.json`.

### Added — Custom Fields UI (v1.8.0 S49 frontend)

#### Organization Settings — Custom Fields Tab
- New **Custom Fields** tab in Organization Settings sidebar (Work Management section) with Tasks / Pitches / Bug Reports entity-type tabs.
- Create, edit, and delete field definitions via a dialog form (React Hook Form + Zod). Field type and entity type are immutable after creation.
- Options tag-chip editor for SELECT and MULTISELECT fields — type a value, press Enter or click + to add, click × to remove.
- ADMIN sees all definitions; MANAGER sees project-scoped and org-wide definitions for their projects.

#### Custom Fields on Task, Pitch, and Bug Detail Pages
- `CustomFieldsSection` component renders applicable fields as type-appropriate inputs: TEXT/NUMBER/URL → `<Input>`, DATE → `<input type="date">`, CHECKBOX → `<Switch>`, SELECT → dropdown, MULTISELECT → multi-chip toggle.
- Collapsible card (chevron toggle) to minimize noise on detail pages.
- Dirty-tracking: "Save" button only enabled when values have changed; bulk-saves all pending changes in one API call.
- Required field validation: asterisk asterisk indicator; inline error message on save if blank.
- URL fields show an external-link icon that opens the URL in a new tab.
- Wired into `TaskDetailPage` (after attachments), `PitchDetail` (after documents), and `BugViewDialog` (before resolution).

### Added — Knowledge Center
- Knowledge Center: upload docs and add URLs that the AI uses for Q&A, test generation, Wise Architecture, and risk analysis. Scoped Org / Team / Project. Pluggable provider SPI; GitHub / Confluence / Notion / Drive integrations queued as follow-ups.
- Migrations: `V2026_06_18_0002__add_knowledge_sources.sql` (knowledge sources table), `V2026_06_18_0003__knowledge_items_deleted_at.sql` (soft-delete column).

### Added — Retro Board Live Collaboration & UX Hardening

#### Live Reactions & Discuss Timer
- **5-second live polling** while a retro is OPEN — board auto-refreshes for all participants without a manual page reload.
- **Vote fill bar** — each retro item shows a proportional background fill based on its vote share within the column, making high-signal items immediately visible at a glance.
- **Dislike / disagree reaction (👎)** — new toggle reaction stored in `retro_item_dislike_votes` table (mirrors the existing vote logic, batch-fetched to avoid N+1). `dislike_count` + `has_disliked` returned in `RetroItemDTO`.
- **Per-item discuss countdown timer** — click the timer icon on any item to start a 3-minute countdown. Turns amber at 1:00, red/pulsing at 0:30, auto-marks as discussed at 0:00. "Stop & mark done" ends timer early.
- **Persistent "discussed" state** — `discussed` (boolean) + `discussed_at` (timestamp) columns added to `retro_items`. State is synced via live polling — all participants see the green badge + strikethrough within the next poll cycle.

#### Item Ownership Enforcement
- Edit and delete buttons are now gated: only the item's author (or ADMIN/MANAGER) can edit/delete their items. Other users' buttons are hidden client-side and enforced server-side via `AccessDeniedException`.
- Fixed a bug where `canManageRetro` compared against `'PROJECT_MANAGER'` — the actual enum value is `'MANAGER'`.

#### AI Summary Crash Fix
- `RETROSPECTIVE_SUMMARY` was missing from the `chk_narrative_type` Postgres check constraint, causing every AI retro summary generation to fail with a constraint violation followed by Hibernate session poisoning (`HHH000099`). Fixed by: (1) migration adding the missing enum value, (2) narrowing the catch clause in `CycleNarrativeService` from `DataIntegrityViolationException` to `DuplicateKeyException` so constraint violations are not silently swallowed.

#### Project Selector in Act-on-Items Dialog
- Users can now redirect converted pitches or tasks to any project they belong to. A "Target Project" `<Select>` appears in `ActOnRetroItemsDialog` when the user has access to more than one project; cycles reload automatically when the project changes.
- Backend `ConvertRetroToPitchRequest` accepts an optional `targetProjectId` field; `RetroConversionService` uses it for cycle resolution and validation instead of always defaulting to the retro's own project.

#### Migrations
- `V2026_06_17_0001__add_retro_item_dislikes.sql` — `dislike_count` column + `retro_item_dislike_votes` table.
- `V2026_06_17_0002__add_retro_item_discussed.sql` — `discussed` + `discussed_at` columns on `retro_items`.
- `V2026_06_17_0003__add_retrospective_summary_narrative_type.sql` — adds `RETROSPECTIVE_SUMMARY` to the `chk_narrative_type` constraint.

## [1.7.0] - 2026-06-16

### Added — v1.7.0 "Workflow Automations" (S45–S47)

#### Trigger/Action Engine (S45)
- **`WorkflowAutomation` entity**: Stores automation rules per project with `triggerType`, `triggerConfig` (JSON), `actionType`, `actionConfig` (JSON), `enabled`, soft-delete, and execution stats (`executionCount`, `lastTriggeredAt`). Backed by Flyway `V2026_06_15_0002__create_workflow_automations.sql`.
- **`WorkflowAutomationTemplate` entity**: 20 built-in templates seeded by the migration across four categories (Tasks, Shape Up, Automation, Notifications).
- **`WorkflowAutomationExecution` entity**: Audit log of every automation execution with `status` (SUCCESS/FAILURE/SKIPPED), `triggerEventData` (JSON snapshot), and `resultMessage`.
- **`WorkflowAutomationEngine`**: Async trigger dispatcher — finds all enabled rules matching a `(triggerType, projectId)` pair, executes each action, and writes an execution record in a new transaction.
- **`WorkflowAutomationActionDispatcher`**: Routes `ActionType` to the appropriate handler (`NOTIFY_ASSIGNEE`, `NOTIFY_PROJECT_MEMBERS`, `SEND_WEBHOOK`, `SEND_EMAIL`, `ADD_COMMENT`, `CHANGE_TASK_STATUS`, `CREATE_TASK`). Supports `{{key}}` placeholder interpolation from event context.
- **`WorkflowAutomationEventListener`**: Bridges existing `TaskStatusChangedEvent`, `PitchStatusChangedEvent`, and `CycleStatusChangedEvent` into the automation engine.

#### Shape Up Triggers (S46)
- 14 trigger types including 4 Shape Up-specific triggers: `BETTING_TABLE_LOCKED`, `HILL_CHART_MOVED`, `APPETITE_EXCEEDED`, `SCOPE_CREEP_DETECTED`.
- 20 built-in templates covering Tasks, Shape Up, Automation, and Notifications categories, all seeded via SQL migration.
- Demo automation rules added to `SampleDataInitializer` (4 rules on the Banking project).

#### Automations UI (S47)
- **`/automations` page**: Lists all automation rules for the current project with enable/disable toggles, execution counts, last triggered timestamps, and per-rule execution log in a side sheet.
- **Template Gallery**: Modal with search and category tabs showing all 20 built-in templates — one click creates the rule from defaults.
- **Rule Form**: Create/edit dialog with trigger + action selectors, JSON config textarea with `{{key}}` hint, and enabled toggle.
- **Execution History tab**: Project-level table showing status badges, trigger type, result message, and timestamp for recent executions.
- **REST API**: `WorkflowAutomationController` at `/api/automations` — full CRUD for rules, template browsing, toggle endpoint, and execution log endpoints.

## [1.6.0] - 2026-06-15

### Added — v1.6.0 "MCP Ecosystem" (S41–S44)

#### Notion / Confluence MCP Clients (S43)
- **Notion MCP provider**: `NotionMcpProvider` implements `McpClientService` — reads design docs and meeting notes from Notion workspaces into AI context. Uses `notion-search` (list/search) and `notion-get-page` (read) MCP tools; token stored per-organisation in `organization_settings.notion_access_token`.
- **Confluence MCP provider**: `ConfluenceMcpProvider` implements `McpClientService` — reads pages from Confluence Cloud spaces. Uses `confluence-get-space-pages`, `confluence-get-page`, and `confluence-search` MCP tools; supports per-org default domain and space key.
- **Flyway `V2026_06_15_0001__add_notion_confluence_mcp_settings.sql`**: Adds `notion_access_token`, `confluence_access_token`, `default_confluence_space_key`, `default_confluence_domain` columns to `organization_settings`.
- **Admin settings UI**: `McpIntegration` page gains Notion and Confluence tabs with server-status cards, secure token inputs (show/hide toggle), domain/space-key fields for Confluence, and save/clear actions.

#### Rich Link Preview (S44)
- **`LinkPreviewController`**: `GET /preview/pitch/{id}`, `/preview/task/{id}`, `/preview/cycle/{id}` return `text/html` responses with Open Graph meta tags (`og:title`, `og:description`, `og:type`, `og:url`). A JavaScript redirect sends browsers to the real SPA route. Publicly accessible — no auth required. HTML values escaped via `HtmlUtils.htmlEscape()` to prevent XSS.
- **Copy shareable link**: Pitch header, Task detail page, and Cycle detail page each gain a "Copy shareable link" button that writes the `/preview/…` URL to the clipboard, so links shared in Slack, iMessage, or Notion unfurl with meaningful titles and descriptions.

#### Bug Fixes (pre-S43/S44)
- **Jira CSV import — Bug issues**: `CsvImportService.importJiraRow()` now routes issues with `Issue Type = Bug` to a `BugReport` entity instead of a Task. Jira Priority maps to `BugSeverity` (Blocker/Critical → CRITICAL, Major → MAJOR, Minor → MINOR, Trivial → TRIVIAL); Jira Status maps to `BugStatus` (In Progress → IN_PROGRESS, Resolved/Done/Closed → RESOLVED, Won't Fix/Won't Do → WONT_FIX). 10 new unit tests in `CsvImportServiceTest`.
- **Bug report creation — image attachment**: Fixed a regression where files added in the "Create Bug" modal were silently dropped. `BugReportsPage.handleCreateOrUpdate` now returns the created `BugReport` so `BugReportModal` can upload pending attachments after the bug ID is known.

### Added — v1.6.0 "MCP Ecosystem" (S41–S42)

#### Plugin SDK (S42)
- **Plugin admin UI**: New **Organization Settings → Plugins** tab lists all registered plugin extensions (risk calculators, report generators, integration providers) with type badges and runtime enable/disable toggles — no redeployment required.
- **`PluginRegistry` enable/disable API**: `isEnabled(pluginId)` / `setEnabled(pluginId, enabled)` on the registry; disabled plugins are tracked in a `ConcurrentHashSet` and survive until next restart.
- **`GET /api/v1/admin/plugins`** and **`PATCH /api/v1/admin/plugins/{pluginId}/enabled`**: ADMIN-only REST endpoints backed by `PluginAdminController`. Return `PluginDTO` (pluginId, displayName, type, enabled).
- **Plugin SDK scaffold** (`plugin-sdk/`): `README.md` quick-start guide + sample Maven project (`sample-plugin/`) demonstrating `RiskCalculatorPlugin` implementation with a `SampleDeadlineRiskPlugin`.

### Added — v1.6.0 "MCP Ecosystem" (S41)

- **`update_task` MCP write tool**: PATCH-semantic full-field update for tasks via MCP. AI editors can now update a task's title, description, priority, and due date in a single call without overwriting other fields. Existing `update_task_status` and `update_task_assignee` remain the preferred tools for status/assignee changes.
- **`update_pitch` MCP write tool**: PATCH-semantic update for all Shape Up pitch fields — title, description, problemStatement, solution, rabbitHoles, risks, noGos, wireframeLinks, appetiteDays. Enables AI editors to enrich a pitch incrementally across multiple calls (e.g. add `wireframeLinks` after a Figma design is created, then add `solution` once it is written). Status changes still require `update_pitch_status`.

### Fixed
- **Bug Reports — Total stat and pagination NaN**: `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)` nests `totalElements`/`totalPages` under a `page` sub-object in JSON; all frontend pagination consumers now read `response.data.page?.totalElements ?? response.data.totalElements ?? 0` (system-wide fix across 15+ files). Added `getPageTotal()` / `getPageCount()` helpers to `types/index.ts`.
- **Bug Reports — component field**: Added `component` column to `bug_reports` table (Flyway `V100__add_component_to_bug_reports.sql`); backend entity/DTO/service updated; frontend form shows component selector; table shows component column.
- **Bug Reports — pitch/story linking**: Added pitch selector to the bug report form; label adapts to project mode ("Linked Pitch" for Shape Up, "Linked Story / Epic" for Scrum).
- **Bug Reports — UI layout**: Compact stats cards (`py-2 px-3`, `text-xl`), tighter filter spacing, 3-column form layout for severity/status/component — data is now the focus rather than the header area.
- **QA role permissions**: `QA` users were blocked from all test-case and test-run write operations — added `QA` to `@PreAuthorize` on create/update/delete test cases, create/update/delete test runs, and AI test case generation (`QATestManagementController`)
- **Hill chart progress bug**: scope positions now use weighted-average of subtask statuses instead of binary DONE/CANCELLED counting — `IN_REVIEW` subtasks now correctly contribute 75% toward scope progress instead of 0% ([`ScopeProgressService`](backend/src/main/java/com/github/farzadsedaghatbin/shipflow/service/ScopeProgressService.java))
- Added `POST /api/hill-chart/pitch/{pitchId}/resync` and `POST /api/hill-chart/cycle/{cycleId}/resync` endpoints to recalculate stale scope positions

### Changed
- **Work Logs page** (`/time/logs`): "Quick Log" and "Log Time for Team Member" inline forms replaced with a `+ Log Time` CTA button that opens a modal dialog; pitch/task titles in the table are now clickable links
- **Backlog**: added search-by-title input and multi-select assignee filter to `BacklogFilters`
- **My Work Logs** (`/time/my-logs`): pitch and task titles in the log table are now clickable links navigating to the respective detail pages

## [1.5.0] - 2026-06-07

### Added — v1.5.0 "AI Copilot v2" (S38–S40)

#### AI Pitch Writer (S38)
- **AI Pitch Writer**: Click "Write with AI" on the Pitch Board to open a modal, type a one-sentence problem description, and receive a fully structured Shape Up pitch draft — title, problem statement, solution, appetite (14 or 28 days), rabbit holes, no-gos, and risks — all generated by the configured LLM in one call. The draft pre-fills the New Pitch form so the team can review and edit before saving. Optional appetite hint (2-week / 4-week / let AI decide) and project context passed to the LLM for better-targeted output.
- **Backend**: `POST /api/ai/pitch-writer/generate` + `GET /api/ai/pitch-writer/status`. `AIPitchWriterService` builds a Shape Up–aware prompt, calls the pluggable `ChatLanguageModel`, strips markdown fences from the response, and parses the structured JSON result. Available when any LLM provider is configured (Ollama, OpenAI, Anthropic, RunPod). 13 unit tests covering happy path, fence-stripping, and error cases.

#### Retrospective Summarizer (S39)
- **AI Retro Summary**: "Summarize with AI" button on the Retro Board generates a structured summary of all board entries — key wins, blockers, top action items, and an overall team health signal (THRIVING / STABLE / NEEDS_ATTENTION). Stored as a `RETROSPECTIVE_SUMMARY` narrative and displayed below the board with Markdown rendering.
- **Template fallback**: When no LLM is configured, generates a well-structured Markdown summary by grouping entries by column type — no AI required to use the feature.
- **Backend**: `generateRetroSummary(cycleId)` in `CycleNarrativeService`; new `NarrativeType.RETROSPECTIVE_SUMMARY` enum value; `POST /api/narratives/cycle/{cycleId}/retrospective/summarize` + `GET /api/narratives/cycle/{cycleId}/retrospective/summary`. 8 unit tests.

#### Proactive Dashboard Insights (S40)
- **AI Insights Panel** on the dashboard Overview tab (Shape Up projects only): detects overdue pitches, at-risk cycles, scope creep (pitches added post-betting), and velocity trends (improving/declining vs. prior cycles). Each alert shows severity coloring, count, detail text, and a deep link. An optional 1–2 sentence AI narrative summarises all alerts at a glance.
- **Backend**: `DashboardInsightsService` computes metrics from existing `Pitch` and `Cycle` tables — no schema changes needed. Results cached in Redis for 60 minutes (`dashboardInsights` cache added to `RedisConfig`). `GET /api/ai/dashboard/{projectId}/insights` + `POST .../refresh`. 15 unit tests covering all four insight categories and edge cases.

## [1.4.0] - 2026-06-07

### Added — v1.4.0 "Enterprise Auth & UX Depth" (S32–S37)

#### SSO / Enterprise Auth (S32 + S33)
- **SSO Backend — SAML2 + OIDC (S32)**: New `identity_providers` table (Flyway `V2026_06_05_0001`) and SSO fields on `users` (Flyway `V2026_06_05_0002`). `SsoService` handles OIDC initiate/callback (Redis PKCE state, 5-min TTL, find-or-create user) and SAML 2.0 initiate/callback (XXE-safe DOM parsing of `<saml:NameID>`). `IdentityProviderController` exposes public `/api/sso/*` for the login page and admin `/api/admin/sso/providers` CRUD. `ProviderType` (SAML2 / OIDC) and `ProvisionedVia` (LOCAL / SAML2 / OIDC / SCIM) enums. SecurityConfig permits `/api/sso/**`.
- **SSO Frontend — Admin UI + Login flow (S33)**: Identity-provider management tab in Organization Settings → SSO (admin-only). Provider-type-conditional form (OIDC: client ID / secret / discovery URL; SAML 2.0: entity ID / SSO URL / certificate). Enable/Disable and Enforce SSO toggles (Enforce SSO shows a destructive warning). Login page shows "Continue with [Provider]" buttons when enabled providers exist. New public `/sso-callback` route processes the `?token=` JWT returned after IdP redirect. 26 i18n keys (`sso.*`, `ssoCallback.*`) in en + fa.

#### SCIM 2.0 User Provisioning (S34)
- **SCIM 2.0 backend**: Full RFC 7643/7644 implementation at `/scim/v2/Users` — list, get, create, replace, patch (deactivate/reactivate), delete. Bearer-token auth with SHA-256 hashed storage; raw token shown once at generation. Every provisioning event written to `scim_audit_log`. Flyway `V2026_06_06_0001` adds SCIM columns to `organization_settings` and creates the audit table.
- **SCIM Settings tab** in Organization Settings: enable/disable toggle, "Generate Token" dialog (copy button + one-time warning), SCIM base URL display for IdP configuration.

#### Roadmap Interactivity (S35)
- **Drag-to-move and drag-to-resize Gantt bars**: Grab a bar body to shift start/end together, or drag either edge handle to resize. Dates snap to day boundaries; out-of-range moves are blocked with a toast. Changes persist on mouse-up.
- **Progress indicators**: Each bar shows a darker fill proportional to completion — from `progress` field if present, otherwise estimated from status (COMPLETED=100%, IN_PROGRESS=50%, PLANNED=20%, DRAFT=0%).

#### UX Polish (S36)
- **Inline pitch title editing**: Click the pitch title (or the hover pencil icon) in Pitch Detail to edit in place. Enter/blur saves via API with a loading spinner; Escape cancels without saving.
- **Retrospective templates**: "Use Template" button in the Retro Board header offers three presets — *Went Well / Improve / Action Items*, *Start / Stop / Continue*, and *4Ls: Liked / Learned / Lacked / Longed For*. Applying to a non-empty board shows a confirmation dialog first.
- **i18n sweep**: 13 hardcoded English strings in `TestCaseFormPage` and `TaskDetailPage` replaced with `t()` calls; keys added to both en + fa.

#### Navigation Hardening (S37)
- **Keyboard shortcut cheat sheet**: Press `?` anywhere to open a slide-in overlay listing shortcuts grouped by Navigation, Actions, and General. The global listener skips `<input>`, `<textarea>`, and `contentEditable` targets.
- **Deep-link routing**: All detail routes (`/pitches/:id`, `/backlog/:taskId`, `/cycles/:cycleId`, etc.) verified to work as fresh-load deep links. `ProjectContext` re-hydrates from the API when localStorage is empty; pages requiring a project show a guard dialog instead of silently redirecting.

## [1.3.0] - 2026-06-05

### Added
- **MCP Server Runtime Toggle**: Enable or disable the built-in MCP server from Integrations → MCP — a DB-backed toggle that overrides the `MCP_SERVER_ENABLED` environment default and takes effect immediately, no restart required.
- **MCP Write-Tools Toggle**: Separately allow connected AI tools to create and update data; write tools are automatically disabled whenever the server is off.
- **API Key Management UI**: Create, list, and revoke API keys from a new "API Keys" tab. Keys support READ / WRITE / ADMIN scopes and an optional expiry date. The raw key (`sf_…`) is shown **once** at creation with a copy button and a clear "copy it now — it won't be shown again" warning.
- **Admin API Key Oversight**: Admins see all API keys across the entire organization — who created each one and when — and can revoke any user's key directly from the MCP Integration → API Keys tab. New backend endpoints `GET /api/api-keys/admin` and `DELETE /api/api-keys/admin/{keyId}` are guarded by `@PreAuthorize("hasRole('ADMIN')")`.

### Fixed
- **QA test cases not showing on `/qa/test-cases`**: Three bugs combined to hide all test cases from the list. (1) Race condition: `loadTestCases` and `loadCyclesAndPitches` fired concurrently on page mount; the project-scoped filter ran with `cycles = []` (stale closure), making `projectPitchIds` an empty Set and filtering out every record. After cycles loaded, the list never re-evaluated because `cycles`/`pitches` were absent from the effect dependency array. Fix: moved the project filter out of the async function and into a reactive `useMemo` so it re-evaluates whenever cycles or pitches finish loading. (2) Test cases created without a pitch association were always hidden when a project was selected (`tc.pitchId && ...` short-circuited); changed condition to `!tc.pitchId || projectPitchIds.has(tc.pitchId)` so unassigned test cases are visible. (3) The `findWithFilters` JPQL query in `TestCaseRepository` was missing `AND tc.deletedAt IS NULL`, causing soft-deleted records to reappear whenever any filter was active.

### Added
- **Admin API key oversight**: Admins can now see all API keys across the entire organization in the MCP Integration → API Keys tab, including who created each key and when. A new "Created by" column is shown for admins, and admins can revoke any user's key directly. New backend endpoints `GET /api/api-keys/admin` and `DELETE /api/api-keys/admin/{keyId}` are guarded by `@PreAuthorize("hasRole('ADMIN')")`.

### Improved
- **AI Risk Advisor now uses full project context**: Risk analysis previously saw only the single pitch in isolation. Two layers of enrichment added:
  - *Layer 1 — Structured DB context*: Each risk analysis now includes the pitch's epic goals and status, initiative/roadmap alignment, sibling pitches in the same epic (with same-team warnings), all other pitches sharing the cycle, and the last 3 risk history snapshots showing trend direction. Same data injected into the Risk Q&A advisor prompts.
  - *Layer 2 — Enriched vector store*: Pitch embeddings now include problem statement, proposed solution, rabbit holes, known risks, no-gos, epic name, and initiative name — making semantic similarity search far more meaningful. Epic embeddings now include per-pitch appetite, cycle assignment, and problem summary. After every AI risk analysis, a `Risk Summary` knowledge item is stored (risk level, score, insights, recommendations) so future analyses can retrieve historical patterns for similar pitches.

### Fixed
- **Chat Q&A no longer hallucinates cycle/pitch data**: The "Ask about your active cycles" AI chat was returning wrong pitches and confusing cycle display names with database IDs (e.g. a cycle named "Cycle 7" with db id 9 caused the AI to say "there is no Cycle 7"). Four root causes fixed in `QAService`:
  - *Structured entity context*: For entity-scoped questions (e.g. contextType=cycle), the actual pitches, dates, and phase are now loaded from the DB and injected as `=== STRUCTURED DATA (primary source) ===` before vector search results. The LLM no longer guesses at relational facts.
  - *ID leak removed*: The system prompt no longer appends `(ID: <n>)` to entity headers. Users and models should never see or reason about internal primary keys.
  - *Anti-hallucination guardrails*: System prompt now includes 5 strict grounding rules — answer only from provided context, never invent entities, never fabricate missing data, treat cycle names as display labels not IDs, and state uncertainty explicitly.
  - *cycleId sync*: When `contextType=cycle` and `contextId` is set but `cycleId` is null, they are now synced so the metadata-based vector filter fires correctly for every cycle-scoped question.

## [1.2.1] - 2026-06-03

### Added
- **`update_task_assignee` MCP write tool**: Reassign an existing task to a person (by `assigneeUsername`, `assigneeId`, or `mine: true`) or clear the assignee with `unassign: true`. Previously the only mutation on an existing task was `update_task_status` — agents who needed to reassign had to delete and recreate. Now an agent can answer "find the unassigned bug-fix task in this cycle and take it" in two MCP calls (`get_tasks` + `update_task_assignee`).
- **MCP tools for the QA domain — test cases and test runs**: New read tools `get_test_cases(taskId | pitchId | cycleId)`, `get_test_case(testCaseId)`, `get_test_runs(testCaseId)` surface acceptance criteria (preconditions, steps, expectedResult) and execution history that were previously invisible to MCP clients despite a full TestCase/TestRun domain existing in the backend. New write tool `record_test_run(testCaseId, status, notes, actualResult, buildVersion, environment)` lets an agent record PASSED/FAILED/BLOCKED/SKIPPED outcomes after verifying. `McpTaskDetailDTO` now carries `testCaseCount`, and `get_task_context` hints prompt the agent to call `get_test_cases` whenever a task has linked criteria.
- **MCP tools for the bug-tracking domain**: New read tools `get_bug_reports(taskId | pitchId | cycleId)` and `get_bug_report(bugReportId)` plus write tool `update_bug_status(bugReportId, status, resolution)`. Closes the asymmetry where `add_comment` already accepted `entityType: BUG_REPORT` but no MCP tool could read bugs. `McpTaskDetailDTO` gains `bugReportCount`; `get_task_context` hints surface linked bugs.
- **`whoami` MCP tool — caller identity**: Returns `userId`, `username`, `email`, `role`, `personId`, and `fullName` of the authenticated MCP user. Unblocks the natural "tasks assigned to me" phrasing — agents can resolve the caller's `personId` once and pass it to filters.
- **Filters on `get_tasks`: `pitchId`, `assigneeId`, `mine`**: `get_tasks` previously only accepted `cycleId` or `projectId`, forcing client-side filtering. New params compose with existing scopes (e.g. `cycleId + mine` returns the caller's tasks within that cycle) and `mine: true` resolves to the authenticated user's `personId` without a separate `whoami` round-trip.
- **`create_task` accepts `parentTaskId` — subtasks via MCP**: The `create_task` write tool now takes an optional `parentTaskId`, so an agent can break a task into subtasks programmatically. The created child appears under the parent in `get_task_context.task.children`.
- **`get_task_context` MCP tool — task-rooted context aggregator for coding agents**: New tool that takes a single `taskId` and returns everything an AI agent needs to implement that task in one call — the task itself (with full dependency graph and subtasks), its parent pitch (Shape Up problem/solution/rabbit-holes/risks/no-gos plus `wireframeLinks`), the parent cycle, sibling tasks under the same pitch (capped at 50, max 200), and a server-generated `hints` array (e.g. "pitch.wireframeLinks is present — fetch the design via a Figma MCP", "task is BLOCKED by 2 task(s)", "pitch.solution is empty"). Closes the gap where `get_work_context` required a `pitchId`/`cycleId` the agent didn't have when starting from a task. `get_work_context` now also accepts `taskId` as a third entry point and resolves to the task's parent pitch (or cycle, for Kanban tasks). `McpTaskDTO` also gains a `pitchId` field so the manual `get_task` → `get_pitch_detail` flow no longer requires parsing `pitchTitle`.

- **MCP server admin UI**: Admins can enable/disable the built-in MCP server at runtime from Integrations → MCP → "MCP Server" tab. This is a DB-backed toggle that overrides the `MCP_SERVER_ENABLED` environment default and **takes effect immediately — no restart required**. A second toggle controls MCP write tools (disabled while the server is off). The tab also shows live status plus the SSE URL and bearer-auth instructions for Claude Code.
- **API key management UI**: Create, list, and revoke API keys from the new "API Keys" tab. Keys support READ / WRITE / ADMIN scopes and an optional expiry date. The raw key (`sf_…`) is shown **once** at creation with a copy button and a clear "copy it now — it won't be shown again" warning. (The API-key REST endpoints at `/api/api-keys` already existed; this adds the management UI and a runtime MCP-enablement service, `McpServerSettingsService`.)

### Fixed
- **Document (and task attachment) downloads failing after server migration**: The `docker-compose.yml` had no volume for the uploads directory, so all uploaded files lived inside the container's ephemeral layer and were lost on every `docker compose up --build` or server migration. Added a `uploads_data` named volume mounted at `/app/uploads` and set `UPLOAD_DIR=/app/uploads` in the app service. **To recover existing files**: copy the `uploads/` directory from the old server into the new Docker volume (`docker cp` or `docker run --rm -v uploads_data:/data ...`).
- **Document drop zone scrolled page to top on click**: Clicking the "Drag and drop documents here" area on pitches (and meetings/cycles) caused the page to jump to the top before sometimes opening the file picker. The `<input type="file">` inside the `<label>` drop zone had `class="sr-only"`, which makes it a 1×1 px `position:absolute` element. When the label forwards its click event to that input, the browser scroll-into-view behavior fired and scrolled the `<main>` scroll container back to `scrollTop:0`. Changing the class to `hidden` (`display:none`) prevents the scroll entirely while still allowing the label-to-input click forwarding to open the file picker.
- **Task attachment download returned 401**: The download button on a task's attachments list was a plain `<a href>` pointing at the API path. Because the JWT lives in localStorage and is only attached by the axios request interceptor, the browser sent no `Authorization` header and the backend rejected the request. The button now fetches the file as a blob through the authenticated axios client and triggers the browser save from an object URL.
- **Betting board crashed on pitches without an appetite**: A `SHAPED` pitch with no appetite (`appetiteDays = null`) made the betting board throw HTTP 500s — drag-and-drop placement NPE'd in `BettingTableService.canPitchFitInSlot`, and recording a decision violated the `betting_decisions.requested_appetite_days` NOT NULL constraint. Root cause was `PitchService.updatePitch` flipping a pitch to `SHAPED`+ without the appetite check that `markAsShaped`/`validatePitchForStatus` enforce. Now: `updatePitch` validates appetite for `SHAPED`+ (prevents appetite-less betting candidates), the drag preview returns a clean "doesn't fit" instead of NPE-ing, and both placement and betting decisions reject appetite-less pitches with a clear 400 (`error.betting.pitch.no.appetite`, en + fa) instead of a 500.
- **Hill chart "failed to save point" on pre-cycle pitches**: Adding a scope to a pitch that isn't bet into a cycle yet (board/shaping) threw `"Pitch must have a cycle to create a linked task"`. The scope now saves standalone and the auto-linked task is only created once the pitch has a cycle.
- **Pitch tasks now always appear on the hill chart (Scope-Task Bridge)**: Creating a task from a pitch was sending `createScopeAutomatically: false`, so no scope was created. Removed the client-side flag entirely — scope auto-creation is now fully backend-owned (`hasPitch && isRootTask && noExistingScope`) and cannot be suppressed by any client.
- **Auto-created scope position reflects task status**: A scope auto-created for a task was pinned at position 0 regardless of the task's status, so a task added as `IN_PROGRESS`/`DONE` showed no progress on the hill. The initial position is now derived from the task's status.
- **Misleading DOR/DOD meeting badges**: Badges showed green even when checklist items were unchecked (an untouched all-optional checklist counted as "ready"). Badges now show a `completed/total` count and only turn green when all required items are done with real engagement; partial completion shows amber, untouched shows outline. Applied on both the pitch detail meetings card and the Meeting List table.
- **Roadmap not showing pitches under orphan epics**: Epics not attached to an initiative rendered an expand control but never listed their pitches. The orphan-epics section now renders pitch rows when expanded, matching the initiative-grouped section.
- **MEMBER users got 403 on all bug and test-case writes (stale role names)**: `QATestManagementController` `@PreAuthorize` annotations referenced roles that no longer exist (`QA`, `DEVELOPER`, `TEAM_LEAD`, `PROJECT_MANAGER`). Spring never matched them, so every `MEMBER` user got silently rejected. Updated to the current four-role model (`MEMBER`, `MANAGER`, `ADMIN`).
- **Notes NPE on pitches without a cycle**: `NoteService.setRelatedIds` called `pitch.getCycle().getId()` unconditionally. Pitches in IDEA, DRAFT, or SHAPED status have no cycle assigned, so creating a note on any such pitch threw `NullPointerException → 500`. Added null guard before accessing cycle/team.
- **Saving wireframe links blocked for PENDING/ACTIVE pitches**: `PitchService.updatePitch` ran the full status validation on every PUT, including in-place Shape Up field edits. If `appetiteDays` was null, saving wireframe links, solution, or any other field on a PENDING/ACTIVE pitch returned 400. Validation is now only applied when the status actually changes.
- **Document upload: silent failure on unsupported file types**: `DocumentDropZone` silently dropped files outside the allowed list (PDF/DOCX/DOC/TXT/MD) with no feedback. Now shows a 4-second error banner listing the rejected filenames and allowed types.
- **Work logs date range filter**: Added server-side `fromDate`/`toDate` filters to the times/logs page. Both ends must be set; setting only one is ignored. Filter works across all pages (not just the current paginated page). Date filter inputs appear in both the My Logs and Team Logs filter bars.
- **Change Role dialog showed `{{username}}` literally**: `UserManagement.tsx` was appending the username as a separate JSX node rather than passing it as an i18n interpolation variable. The Farsi translation was also missing the `{{username}}` placeholder.
- **`update_task_assignee` MCP tool**: New write tool allowing agents to reassign or unassign existing tasks — by `assigneeUsername`, `assigneeId`, `mine: true`, or `unassign: true`.

## [1.2.0] - 2026-05-24

### Added
- **Jira API import — Atlassian OAuth 2.0 + REST API (v1.2.0 S30)**: Connect ShipFlow to Jira Cloud via Atlassian OAuth 2.0 (3-legged) and import issues, sprints, and epics directly. Jira Epics → ShipFlow Epics, Sprints → Cycles, Issues → Tasks with priority and status preserved. Atlassian Document Format descriptions extracted to plain text. Cloud workspace auto-detected via accessible-resources. 19 new i18n keys, Jira tab on the import page alongside CSV and Linear. New endpoints: `GET|POST /api/import/jira/authorize`, `GET /api/import/jira/callback`, `GET /api/import/jira/projects`, `DELETE /api/import/jira/disconnect`, `POST /api/import/jira`.
- **Linear API import — OAuth2 + GraphQL (v1.2.0 S29)**: Connect ShipFlow to Linear via OAuth2 and import issues, cycles, and projects directly — no CSV export needed. Cycles → ShipFlow Cycles, Projects → Epics, Issues → Tasks (priority and state mapped). Target project type is Kanban or Scrum (user's choice). OAuth flow: `POST /api/import/linear/authorize` → redirect to Linear → `GET /api/import/linear/callback`. Team picker, connection status, and one-click disconnect. New endpoints: `GET /api/import/linear/status`, `GET /api/import/linear/teams`, `POST /api/import/linear/team`, `DELETE /api/import/linear/disconnect`, `POST /api/import/linear`.
- **CSV import — full stack (v1.2.0)**: Import tasks and projects from Jira, Linear, Asana, or any generic CSV directly into ShipFlow. Backend auto-detects format from column headers and maps rows to Tasks, Epics, and Cycles inside a new Kanban project. Frontend: new `/import` page with 3-step stepper (Upload → Importing → Done), drag-and-drop file zone, project name input, format selector, stats summary, and per-row error log. "Import Data" nav link added to sidebar. API: `POST /api/import/csv`, `GET /api/import`, `GET /api/import/{id}`.

### Fixed
- **Stop timer directly from task detail page**: The "Running" timer button on `TaskDetailPage` was a dead indicator — clicking it did nothing and users had to scroll to the floating `TimerWidget` to stop the timer. The button now shows a live elapsed clock (`HH:MM:SS`) and opens a "Stop & Log Work" dialog right on the task, with the same note + rounded-hours flow as the global widget.
- **Sprint cards showing "0 stories"**: `CycleDTO.pitchCount` counts pitches (Shape Up concept), which is always 0 for Scrum projects. Added `taskCount` to `CycleDTO` populated from `TaskRepository.countByCycleId()`. `CycleList.tsx` now shows `taskCount` for Scrum projects and `pitchCount` for Shape Up.
- **"Shaping & Building" badge on active Scrum sprints**: Active sprint cards now show "Active Sprint" badge instead of the Shape Up phase label. Completed past sprints show "Completed" instead of "inactive".
- **Breadcrumb shows "Cycles" and CTA says "New Cycle" in Scrum projects**: `Breadcrumbs.tsx` now reads `isScrumProject` from context and swaps `/cycles` labels to "Sprints", "New Sprint", and "Sprint #N" throughout. `CycleList.tsx` CTA button also switches to "New Sprint" for Scrum projects.
- **Scrum terminology in Project Detail page**: `ProjectDetail.tsx` now shows "Scrum" as the project type badge (not "Shape Up"), "Active Sprints" / "Completed Sprints" in stats, "Sprints" as the section header, "+ New Sprint" as the CTA, and hides the pitch count on sprint cards. `RecentActivityFeed` and `CycleViewDialog` also suppress pitch count for Scrum projects.
- **Clicking a project in the Projects list now switches the project selector**: `handleCardClick`, `handleViewDetails`, and `handleViewCycles` in `Projects.tsx` all call `selectProject()` before navigating, so the toolbar project selector updates immediately when the user opens a project.

## [1.1.0] - 2026-05-20

### Added
- **Sprint Planning moved into Sprint Tools nav group**: Sprint Planning link is now the first item inside the collapsible "Sprint Tools" group in the sidebar for Scrum projects, contextually grouped with Health, Retrospectives, and Reports instead of floating under Work Management.
- **Product Backlog seeded with Sprint-4 candidate tasks**: `ScrumDemoInitializer` now seeds 5 backlog tasks (no sprint assigned) — offline mode, biometric login, profile photo upload, PDF export, admin analytics — so the Sprint Planning board shows a populated Product Backlog out of the box. Includes a back-fill path for databases that already have sprint tasks but 0 backlog tasks.
- **Create Task from Pitch**: "Create Task" button added to the Tasks section of PitchDetail. Opens a dialog pre-filled with the pitch's cycle (if assigned), allowing title, description, priority, status, and cycle selection. Created task is linked to the pitch via `pitchId` and categorised as `PITCH_SCOPE`.
- **PM Report widget rows are now clickable**: Table rows in PM Report widgets (Unshaped Pitches, Stale Bugs, High-Priority Tasks, At-Risk Epics, Overdue Tasks) are now clickable and navigate to the relevant detail page — pitches → `/pitches/:id`, tasks → `/backlog/:id`, bugs → `/qa/bug-reports/:id`, epics → `/epics/:id`. First column is highlighted as a link.
- **PM Report widgets respect current project**: All five PM Report widget data sources now filter by the currently selected project. Pitches and epics use project-scoped API endpoints; tasks and bugs filter client-side by `projectId` present in the API response.

### Fixed
- **Backend startup crash on platforms without AVX2/native tokenizer**: `QAConfig.embeddingModel()` now catches `Throwable` when `AllMiniLmL6V2EmbeddingModel` fails to initialize (e.g. unsupported CPU flavor in Docker) and returns a no-op model so the application starts; QA endpoints will throw `UnsupportedOperationException` with a clear message instead of blocking the entire Spring context.
- **Meeting checklist items always showing as checked**: `PitchMeetingsSection` view dialog rendered `<Checkbox checked disabled />` which defaulted to `checked={true}` regardless of the actual item state. Fixed to `checked={item.isCompleted}`; uncompleted items are now visually dimmed to distinguish them from completed ones.
- **Reports page showing cycles from all projects**: `Reports.tsx` was calling `getMyCycles()` regardless of the selected project. Now calls `cycleService.getByProject(projectId)` when a project is active so the cycle dropdown only shows cycles belonging to that project.
- **Reports page pitch rows are now clickable**: Clicking a row in the pitch details table navigates to `/pitches/:id`.
- **Burndown chart lines invisible**: `BurndownChart` used `hsl(var(--primary))` and `hsl(var(--muted-foreground))` as Recharts stroke colors. SVG elements don't inherit CSS custom properties, so both lines rendered transparent. Fixed to explicit hex colors — remaining line is now red (`#ef4444`) and ideal line is slate (`#94a3b8` dashed).
- **Velocity chart colors**: Planned and completed bars were nearly identical dark shades in dark mode. Planned bars are now indigo (`#6366f1`) and completed bars are green (`#22c55e`) for clear visual differentiation.
- **Velocity chart scope label**: Added "All Sprints · Project Overview" subtitle to clarify the chart shows project-wide data, distinguishing it from the adjacent per-sprint Burndown tab.
- **Burndown diagnostics**: `BurndownService` now logs cycle ID, task count, and story-pointed task count on every call, plus a WARN when it returns an empty series — makes startup seeding issues diagnosable from logs without needing a debugger.
- **Sprint terminology — sidebar, CycleList, CycleDetail, CycleForm, HealthOverview, CycleHealthSummary**: All Scrum projects now show sprint-specific labels (Sprints, Sprint Tools, Sprint Progress, Sprint Goal, etc.) instead of Shape Up terminology (Cycles, Cycle Tools, Pitches, Betting Table) throughout the app.
- **Sprint planning crash (`S.reduce is not a function`)**: Added `GET /api/tasks/cycle/{id}/all` endpoint returning a plain `List<TaskDTO>` (not paginated) so the Sprint Planning board can load sprint tasks without hitting the page-only endpoint.
- **PageImpl serialization warning**: Added `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)` to suppress the startup warning and stabilise paginated response format (`$.page.totalElements`, `$.page.number`, etc.).
- **`sprintPlanning.totalPoints` untranslated**: i18next pluralisation requires `count` as the interpolation variable — added `count` alongside `points` in both `t()` calls.
- **`chk_project_type` constraint blocking Scrum project insert**: Added Flyway migration `V104` to drop and recreate the constraint to include `SCRUM` alongside `SHAPE_UP` and `KANBAN`.
- **Burndown empty for seeded sprints**: `ScrumDemoInitializer` now detects when MAS cycles exist with 0 tasks (partial prior commit) and back-fills all 10 sprint tasks with correct `completedAt` values.

### Added (core features, shipped 2026-05-19)
- **Scrum mode**: New `SCRUM` project type alongside Shape Up and Kanban. Adds story points on tasks, sprint goal and actual velocity on cycles, Sprint Planning page with two-column product/sprint backlog drag-drop, Burndown chart (remaining vs ideal), and Velocity chart (planned vs completed per sprint). New API endpoints: `GET /api/cycles/{id}/burndown` and `GET /api/projects/{id}/velocity`. Demo data now seeds a "Mobile App — Scrum Demo" project with three sprints (two completed with velocity 13/16, one active) and Fibonacci-pointed tasks so the burndown and velocity charts render out of the box.
- **Explicit team-to-cycle assignment for betting**: Introduced a `cycle_teams` join table so teams can be assigned to a cycle independently of pitch assignments. This unblocks the "Generate Slots" flow in the Betting Table — previously it failed silently when no pitches had yet been assigned. Teams can now be added/removed directly from the Betting Table page using the new **Teams for this Cycle** panel. REST API: `GET/POST/DELETE /api/cycles/{id}/teams[/{teamId}]`.
- **Inline pitch title editing**: Pitch names can now be edited directly from the PitchDetail header and the SortablePitchList (EpicDetailPage). Click-to-edit with Enter/blur to save, Escape to cancel.
- **Interactive roadmap timeline**: Drag-to-move and drag-to-resize timeline bars on the Roadmap page to adjust epic and initiative dates. Empty-state "Set dates" button creates a default 2-week range. Progress percentages and status-colored dots shown on bars.
- **Backend date validation**: `PATCH /epics/{id}/dates` and `PATCH /initiatives/{id}/dates` now validate that startDate ≤ endDate, returning 400 if invalid. `@DateTimeFormat(iso = DATE)` annotations added for explicit date parsing.
- **Project Manager report template**: New "Project Manager" dashboard template with 5 purpose-built widgets — unshaped pitches, stale bugs (3+ days unresolved), high-priority tasks, at-risk epics, and overdue tasks. Available from the template gallery in the Reports page.
- **New widget data sources**: Five new data source types for custom dashboards — `UNSHAPED_PITCHES`, `STALE_BUGS`, `HIGH_PRIORITY_TASKS`, `AT_RISK_EPICS`, and `OVERDUE_TASKS`. Usable in any custom report board.

### Fixed (core release, 2026-05-19)
- **Release form navigation**: After creating or editing a release, the form now correctly navigates to `/releases-management/:id` instead of the non-existent `/releases/:id`.
- **Report board View button**: Clicking "View" on a custom report board now correctly navigates to the dashboard view instead of redirecting to the main dashboard.
- **Startup crash (`tasks_aud` missing column)**: Added Flyway migration `V102` to add `project_id` to the Hibernate Envers `tasks_aud` audit table, fixing a schema-validation crash on startup when `Task.project` is audited.

### Changed
- **Test suite: 100% pass rule added to `CLAUDE.md`**: Infrastructure changes (serialization mode, renamed fields) can silently break unrelated tests. All 11 affected integration test assertions (`$.pageable` → `$.page`, `$.totalElements` → `$.page.totalElements`) were updated; `./mvnw verify` now exits with 0 failures.

## [1.0.0] - 2026-04-21

### Added
- **MCP `get_work_context` — relationship graph tool**: New read tool that returns the full context for a pitch or cycle in a single call — cycle metadata, pitch details (problem/solution/risks/wireframes), all tasks with per-status counts, blockers, hill-chart scope positions (0–100), and retrospective summaries.
  - Replaces the need to chain `get_cycle` + `get_pitches` + `get_tasks` + `get_blockers` separately.
  - Accepts either `pitchId` (scoped to that pitch and its parent cycle) or `cycleId` (full cycle graph).
  - New `McpWorkContextDTO` with nested `McpHillChartScopeDTO` and `McpRetroSummaryDTO` types.
  - `MCP_CLIENT_SETUP.md` updated with tool reference and usage example.
  - 5 new unit tests in `McpToolDispatcherTest`.
- **Anthropic Claude provider**: `langchain4j-anthropic` integrated as a first-class LLM provider.
  Set `AI_PROVIDER=anthropic` with `ANTHROPIC_API_KEY` to use Claude models.
  Default: `claude-3-5-haiku-20241022` (cost-efficient). Recommended for Wise Architecture: `claude-3-5-sonnet-20241022`.
- **Static Blog system**: Public `/blog` route with markdown posts served from `frontend/public/blog/`.
  Index fetched from `/blog/index.json`; posts parsed from frontmatter. Includes three launch articles.
  Blog link added to Landing page CTA and footer nav.
- **Markdown rendering fixed**: `@tailwindcss/typography` plugin enabled in Tailwind v4 so
  `prose` classes correctly style headings, bold, lists, code blocks in blog posts.
- **Blog nav link**: "Blog" added alongside Competitors / What's New / Roadmap in landing header and footer.

### Fixed
- **JWT secret configurable via env var** (`JWT_SECRET`): app no longer hardcodes the secret in production.
- **CORS production config**: `CORS_ALLOWED_ORIGINS` env var properly threaded through `docker-compose.yml`;
  exact origins and wildcard patterns handled separately to prevent Spring Security `IllegalArgumentException`.
- **SSE `AccessDeniedException`**: Spring Security 6 `AuthorizationFilter` now permits `ASYNC` and `ERROR`
  dispatcher types, fixing `403` errors during SSE notification push.
- **Anthropic model IDs corrected** and async job polling exempted from AI rate limiting.

### Changed
- Default OpenAI model updated from retired `gpt-4o-mini` to `gpt-4.1-mini`.

## [1.0.0-rc1] - 2026-04-14

### Focus
Stabilization — no new features. Bug fixes, documentation, community setup, and final release engineering.

### Added
- **VitePress Documentation Site (S27)**: Full docs site at `farzad-sedaghatbin.github.io/ShipFlow/` built with VitePress.
  - 5 sections: Getting Started, User Guide, Admin Guide, Developer Guide, API Reference
  - 20 content pages covering installation, environment setup, Shape Up workflow, Kanban, hill charts, all integrations (GitHub, Slack, Teams), MCP client setup, Redis, permission matrix, REST API, MCP tools, webhooks, contributing, architecture
  - `npm run docs:build` / `docs:dev` / `docs:preview` scripts at repo root
  - Docs build step added to CI `build-and-test` job
- **GOVERNANCE.md (S29)**: Documents project status (solo maintainer), decision-making process, contributor path, response time expectations, and security vulnerability reporting.
- **GitHub Discussion Templates (S29)**: `.github/DISCUSSION_TEMPLATE/support.yml` and `ideas.yml` for structured community support and feature requests.

### Changed
- `README.md`: pinned docker pull example to `0.9.0`; added docs site link in header
- `CHANGELOG.md`: added `[1.0.0-rc1]` upcoming section

## [0.9.0] - 2026-04-14

### Added
- **Wise Architecture: Pitch Scope & Task Context (v0.9.0)**: The LLM now receives a summary of existing hill-chart scopes and tasks already defined on the pitch before generating implementation steps.
  - `WiseArchitectureService.extractPitchProgressContext()` queries `HillChartPointRepository` and `TaskRepository` for existing work on the pitch
  - Scope names, position phase (`figuring-out` 0–49 / `executing` 50–100), and description included; root-level tasks included with title, status, and estimate hours (~50–120 tokens)
  - LLM explicitly instructed to avoid duplicating captured work and to reference existing scopes as dependency anchors
  - `ContextSourcesDTO` gains `hasPitchProgressContext` flag surfaced in API response and frontend context warnings
  - `TechnicalSolutionGeneratorService.generateStackSolution()` updated to accept a 10th `pitchProgressContext` parameter injected into the prompt under a dedicated "Current Pitch Progress" section

- **Wise Architecture: MCP Tools (v0.9.0)**: Three new MCP server tools let AI coding agents trigger analyses and retrieve Markdown guides without opening the UI.
  - `wise_architecture_list_analyses` (read) — list past analyses for the current user, optionally filtered by `pitchId`; returns `conversationId`, `pitchTitle`, `techStacks`, `createdAt`, `messageCount`
  - `wise_architecture_get_files` (read) — retrieve all generated Markdown files for a conversation by `conversationId`
  - `wise_architecture_analyze` (write, WRITE-scoped key required) — run a full analysis for a pitch + repositories; `selectedStacks` is optional and auto-detected (confidence ≥ 50 %) when omitted; returns all `GeneratedMarkdownFile` objects in a single response
  - `WiseArchitectureHistoryService.getGeneratedFilesByConversationId(String)` added for MCP look-ups by conversation UUID
  - `MCP_CLIENT_SETUP.md` updated with tool reference table and end-to-end agent workflow example
  - `WISE_ARCHITECTURE.md` updated with Pitch Progress Context and MCP Tools sections

### Tests
- **`WiseArchitectureServiceTest`**: Updated all `generateStackSolution` mocks from 9 to 10 arguments; new `PitchProgressContext` nested class with 5 tests covering context flag truthiness, LLM arg content, and scope phase labelling
- **`WiseArchitectureMcpToolsTest`** (new, 26 tests): Full unit-test coverage of all three MCP tools — auth guards, pagination, `pitchId` filtering, size cap, auto-detect fallback, low-confidence fallback, unknown stack type, missing required args, empty results, `cross-stack` null handling, mixed Integer/Long IDs
  - `frontend/e2e/auth.spec.ts` — login, logout, invalid credentials, protected-route redirect, remember-username (S19)
  - `frontend/e2e/projects.spec.ts` — create Shape Up project, create Kanban project, sidebar adapts per project type, project selector (S20)
  - `frontend/e2e/pitch-lifecycle.spec.ts` — pitch board loads, create IDEA pitch, advance to DRAFT, shaped pitch visible in betting candidates (S21)
  - `frontend/e2e/hill-chart.spec.ts` — hill chart renders canvas or empty state, drag scope dot and verify reload persists (S22)
  - `frontend/e2e/tasks.spec.ts` — create task from backlog, open detail, change status, add @mention comment, notification bell, Cmd+K global search (S23)
  - `frontend/e2e/helpers.ts` — shared `login()`, `logout()`, `waitForApp()` utilities
  - `frontend/playwright.config.ts` — Chromium, `localhost:3000`, screenshots + traces on failure
  - `frontend/package.json` — `test:e2e`, `test:e2e:ui`, `test:e2e:report` scripts
  - `.github/workflows/ci.yml` — `e2e-tests` job (runs after `build-and-test`, spins up Postgres + Redis, starts backend + frontend, runs Playwright, uploads HTML report as artifact)

### Refactored
- **PitchDetail Decomposition (S26)**: `PitchDetail.tsx` reduced from 1615 lines to 609 lines. JSX sections extracted into `src/components/pitchDetail/`: `PitchHeader` (title, status, action buttons), `PitchStatsRow` (4 stat cards), `PitchTeamCapacity` (team capacity card), `PitchShapingSection` (Shape Up narrative editor with AI extraction), `PitchDocumentsSection` (document drop zone), `PitchTasksSection` (task list), `PitchWorkLogsSection` (work log list + create dialog), `PitchMeetingsSection` (meeting list + create/view dialogs). All state and handlers remain in `PitchDetail.tsx`.
- **OrganizationSettings Decomposition (S25)**: `OrganizationSettings.tsx` reduced from 1740 lines to 271 lines. Each of the 10 settings tabs is now a focused, self-contained component under `src/components/organizationSettings/`: `GeneralSettingsTab`, `CycleSettingsTab`, `RiskSettingsTab`, `WeightsSettingsTab`, `ColorsSettingsTab`, `BugSettingsTab`, `CategoriesSettingsTab`, `MeetingsSettingsTab`, `FeaturesSettingsTab`, `EmailSettingsTab`. The page component is now a pure coordinator: loads settings, manages save/reset, and assembles the tab router.
- **BacklogPage Decomposition (S24)**: `BacklogPage.tsx` reduced from ~2320 lines to ~170 lines by extracting all state and logic into a dedicated `useBacklogPage` custom hook. Each sub-component (`BacklogHeader`, `BacklogFilters`, `BacklogStatistics`, `BacklogTaskTable`, `BacklogTaskDialog`, `BacklogViewDialog`, `BacklogDeleteDialog`) is now fully self-contained. `BacklogHeader` renders the CSV export button. `BacklogTaskTable` supports optional multi-select with `BulkActionBar`. Loading guard uses `BacklogSkeleton` for both initial load and project-switch transitions.

### Added
- **SMTP Email Notifications (S17)**: Pluggable email notification service wired into task assignment and @mention events.
  - `IEmailNotificationService` interface with two implementations: `EmailNotificationService` (real SMTP/Thymeleaf, active when `SMTP_HOST` is set) and `NoOpEmailNotificationService` (stub, auto-registered otherwise — app starts without mail config)
  - Three Thymeleaf HTML templates: `task-assigned`, `mentioned-in-comment`, `pitch-status-changed` (ShipFlow purple `#7c3aed` branding)
  - `DashboardNotificationService` wires email send on task assignment and @mention events (after existing Slack notification)
  - `V2026_04_05_0003` Flyway migration adds six SMTP columns to `organization_settings` (SMTP password is env-var only — never stored in DB)
  - `POST /api/admin/settings/test-email` endpoint — sends test task-assigned email to logged-in admin
  - Frontend **Email** tab added to Organization Settings page with SMTP host/port/username/from/TLS controls and **Send Test Email** button
  - `spring-boot-starter-mail` and `spring-boot-starter-thymeleaf` added to `pom.xml`
  - i18n keys `emailSettings.*` added to `en.json` and `fa.json`
  - 8 unit tests in `EmailNotificationServiceTest` (no-op stub, SMTP enabled/disabled, each send method, exception safety)

- **MCP Phase 2 Write Tools (S18)**: The ShipFlow MCP server is now fully bidirectional. AI editors (Claude Code, Cursor) can create and mutate data in addition to querying it.
  - `create_task(cycleId, title, description?, assigneeUsername?, priority?)` — creates a task in a cycle; resolves assignee by username automatically
  - `update_task_status(taskId, status)` — already existed in Phase 1, now grouped with Phase 2 write tools
  - `create_pitch(title, problemStatement?, appetiteDays?)` — creates a new pitch in IDEA status
  - `update_pitch_status(pitchId, status)` — advances a pitch through IDEA → DRAFT → SHAPED → PENDING
  - `add_comment(entityType, entityId, content)` — adds a comment to a TASK or BUG_REPORT as the API key's owner
  - All write tools require `MCP_SERVER_WRITE_ENABLED=true` and a WRITE-scoped API key
  - `MCP_CLIENT_SETUP.md` updated with all Phase 2 tool descriptions
  - 5 new unit tests in `McpToolDispatcherTest` (14 tests total)

- **Real-Time Notifications via SSE (S16)**: Replaced 30-second polling with instant Server-Sent Events push for the notification center.
  - `GET /api/notifications/stream` — long-lived `text/event-stream` endpoint; each authenticated user holds one active SSE connection
  - `NotificationSseManager` — thread-safe `ConcurrentHashMap`-backed emitter registry; one stream per user, auto-cleans on completion/timeout/error
  - `DashboardNotificationService.createNotification()` now pushes each new notification to the user's live SSE stream immediately after persisting it
  - `useNotificationStream` React hook — opens the stream via `fetch` (supports `Authorization` header for JWT), parses SSE frames, and invokes a callback on each `notification` event; falls back gracefully if stream fails (single reconnect after 5 s)
  - `NotificationCenter.tsx` updated: SSE hook triggers instant badge refresh; 30 s polling replaced with 60 s fallback interval so the UI continues to work even if the SSE stream is unavailable
  - i18n keys `notificationStream.streamConnected` and `notificationStream.streamReconnecting` added to `en.json` and `fa.json`
  - Unit tests for `NotificationSseManager`: subscribe lifecycle, active-count tracking, duplicate-user replacement, stale-emitter cleanup

- **Saved Filter Views — Backend + Frontend (S14 + S15)**: Users can save, load, and manage named filter presets for the task backlog on a per-user, per-project basis.
  - `POST /api/projects/{projectId}/saved-views` — create a named view with a serialised filter state (status, priority, assignee, sort, search, etc.)
  - `GET /api/projects/{projectId}/saved-views` — list all saved views for the current user within a project
  - `PUT /api/projects/{projectId}/saved-views/{id}` — rename or update filter state
  - `DELETE /api/projects/{projectId}/saved-views/{id}` — remove a view
  - `PATCH /api/projects/{projectId}/saved-views/{id}/default` — mark a view as the default (automatically unsets the previous default)
  - Flyway migration `V2026_04_05_0001__add_saved_views.sql` adds the `saved_views` table with a JSONB `filters` column and a unique constraint on `(user_id, project_id, name)`
  - 4 sample saved views seeded via `SampleDataInitializer` (admin + sara users)
  - **`SavedViewsDropdown`** component added to the BacklogPage filter bar — Bookmark icon button opens a Radix DropdownMenu with the list of saved views, inline name-input to save current filters, star icon to set as default view (automatically replaces the previous default), trash icon to delete
  - **Auto-apply default view** on page load — if the user has a default saved view and no explicit URL filters are active, the filters are applied automatically
  - `savedViewService.ts` typed service wrapping the five REST endpoints; parses the `filters` JSON string in the service layer before returning to components
  - i18n keys `savedViews.*` extended with `saveCurrentFilters`, `clearFilters`, `confirmDelete`, `enterName` in both `en.json` and `fa.json`
  - Unit tests for `savedViewService` cover all five CRUD operations

## [0.8.0] - 2026-04-05 - Core Product + Hardening

### Added
- **AI Q&A / RAG hardening (S13.1)**: Five gaps in the AI-powered Q&A feature fixed before v0.8.0 release.
  - **Entity disambiguation**: `"Cycle 5"` now resolves to the cycle *named* "Cycle 5" first (exact case-insensitive DB name lookup), falling back to numeric ID only when no name match exists. Prevents the common case of landing on the wrong cycle because its DB id happened to match the number in the question.
  - **Partial-match protection**: `"Cycle 5"` no longer incorrectly resolves to `"Cycle 50"` via a partial `LIKE` hit. Exact name wins; partial is only used for multi-result vector-search scoping.
  - **Cache bypass for multi-turn sessions**: Q&A response cache is skipped when a `conversationId` is present so conversation-history-aware answers are never served from or stored in the generic cache.
  - **ConversationId persisted across navigation**: `QAPanel` stores `conversationId` in `sessionStorage` keyed by `(contextType, contextId)`, restoring the same conversation when the user navigates away and returns.
  - **Conversation context evolves across turns**: New `ConversationManager.updateContext()` called after each entity resolution, so `getMostRecentContext()` always reflects the most recently discussed entity rather than only the one from conversation creation.
  - **Clarification turns saved**: The ambiguity-check early-exit path now saves a conversation turn and propagates `conversationId` in the response, maintaining history through clarification exchanges.
  - **Cache-hit responses carry conversationId**: Conversation creation moved before the cache check, so even a cached first answer hands the client a `conversationId` to continue as a multi-turn session.
  - 4 new unit tests in `QAServiceEntityResolutionTest` covering: named cycle preferred over ID, `"Cycle 50"` not matching `"Cycle 5"`, caller-supplied `cycleId` preserved, and `setCycleId` null-guard.

- **Interactive onboarding tour (S13)**: Full 21-step product tour powered by driver.js v1.4.0, wired into the existing `TourContext` architecture.
  - **WelcomeTourDialog** auto-appears 1500 ms after first login and gives users a choice to start the tour or skip it.
  - **21 steps** walk through: sidebar orientation → projects → cycles → pitch board → betting table → health/hill chart → retrospectives → reports → meetings → backlog → work logs → project selector → user menu.
  - Tour navigates automatically between routes (`/projects`, `/cycles`, `/pitches`, `/betting`, `/health`) with a 600 ms render delay before advancing.
  - Skip confirmation dialog prevents accidental tour exit; user must confirm before the tour stops mid-run.
  - Tour completion and welcome-shown state are persisted in `localStorage`. After completion the sidebar button changes to "Restart Tour".
  - Custom dark-theme CSS (`tour.css`) — imported from `TourContext.tsx` — provides animated highlight ring, gradient popover, and responsive mobile layout.
  - Steps 4 and 7 (project card / cycle card) work with the seeded demo data from `SampleDataInitializer`; on blank instances driver.js gracefully falls back to a full-screen popover.
  - `TOUR_GUIDE.md` created — the single source of truth for all 21 steps: selector, source file, route, and a maintenance contract that every future UI PR must follow.
  - `CLAUDE.md` checklists updated to point to `TourContext.tsx` and `TOUR_GUIDE.md` (was pointing to non-existent `src/tours/`).
  - **Bug fixes (post-review)**:
    - `tour.css` was never imported — custom dark-theme popover styling, pulse animation, and responsive layout were silently missing. Fixed by adding `import '../styles/tour.css'` to `TourContext.tsx`.
    - `useEffect` that guarded against manual navigation had a logic error: it destroyed the tour on navigation to ANY valid tour route (not just invalid ones), causing the tour to stop on the first step transition. Fixed to only destroy when navigating to a completely unknown route.
    - Navigation delay increased 400 ms → 600 ms so pages have sufficient time to render before the next step highlights.
    - Welcome dialog delay increased 1 000 ms → 1 500 ms so it never appears over a still-loading dashboard.
    - `pendingDestroyRef` was not cleared on `TourProvider` unmount — fixed to prevent stale ref holding a destroyed driver instance.
- **CSV export for task backlog (S12)**: One-click export of the current task list (with active filters applied) as a UTF-8 CSV file.
  - **Backend**: New `TaskService.exportTasksCsv()` accepts either `projectId` or `cycleId` (not both) plus all filter parameters. Uses `Pageable.unpaged()` to fetch all matching tasks in a single query; the cycle-scoped path also filters out soft-deleted tasks. Columns: `ID, Title, Status, Priority, Assignee, Pitch, Cycle, Estimate(h), Actual(h), Tags, Created, Updated`. Tags are stored as a plain string and included as-is. `csvEscape()` handles RFC-4180 quoting and prefixes formula-injection characters (`=`, `+`, `-`, `@`) with a single quote to prevent spreadsheet apps from executing them. Exposed via `GET /api/tasks/export` secured with `BACKLOG READ` permission; returns 400 if both or neither scope param is provided.
  - **Frontend**: Download icon button added to the BacklogPage header toolbar (between the view-mode toggle and the New Task button). Passes either `cycleId` or `projectId` (matching the API contract) with the current filter state, builds a `Blob`, and triggers a browser download. The button shows a spinner while the download is in progress.
  - 8 unit tests in `TaskCsvExportServiceTest` cover: header row, per-task row format, CSV escaping, assignee/pitch names, tags field, cycle-scoped query routing, empty result, and null-field safety.
  - i18n keys added to `en.json` and `fa.json`.
- **@mention notifications (S11)**: Writing `@Name` in any comment now triggers an in-app notification for the mentioned user.
  - `CommentService.processMentions()` parses `@Name` and `@"Full Name"` patterns after every comment save, looks up matching users via `userRepository.findByPersonNameIn()`, and calls `DashboardNotificationService.notifyCommentMention()` for each match.
  - Self-mentions and mentions of unknown users are silently skipped.
  - The `NotificationCenter` now renders a distinct `MessageSquare` (violet) icon for `COMMENT_MENTION` notifications instead of the generic INFO icon.
  - 7 new unit tests in `DashboardNotificationServiceTest` cover: notification content, username fallback when person profile is absent, self-skip, null-author/null-mentionee guards, long-comment truncation (>100 chars), and BUG_REPORT entity URL generation.
- **Bulk task operations (S09 + S10)**: Multi-select tasks in the backlog list view and apply bulk actions in one click.
  - **Backend**: New `BulkAction` enum (`ASSIGN`, `CHANGE_STATUS`, `CHANGE_PRIORITY`, `ADD_TAG`, `DELETE`), `BulkTaskUpdateRequest` / `BulkUpdateResult` DTOs, `TaskService.bulkUpdate()` (single `@Transactional`, cross-project validation, per-task error collection), and `POST /api/tasks/bulk-update` endpoint secured with `BACKLOG UPDATE` permission. 13 unit tests cover every action plus cross-project rejection and soft-delete filtering.
  - **Frontend**: Checkbox column added to the backlog list table (select-all in header, per-row checkboxes). When ≥ 1 task is selected a sticky `BulkActionBar` appears at the bottom of the viewport with: Assign To (person picker), Change Status, Change Priority, Add Tag (inline input), Delete (with confirm dialog), and Clear. After a successful bulk action the list auto-refreshes and selection is cleared. i18n keys added to `en.json` and `fa.json`.

### Changed
- **Spring Boot upgraded 3.2.1 → 3.4.7**: Pulls in Spring Framework 6.2, Hibernate 6.6, Spring Security 6.4, and Spring Data 3.4. Zero application-code changes required — all 1849 existing tests pass.
- **springdoc-openapi upgraded 2.3.0 → 2.8.6**: Keeps Swagger UI compatible with the new Spring MVC auto-configuration in Spring Boot 3.4.

### Added
- **Rate limiting (Bucket4j)**: Per-IP token-bucket rate limits on sensitive API paths — `/api/auth/**` (10 req/min), `/api/search/**` (30 req/min), `/api/wise-architecture/**` and `/api/risk/**` (5 req/min). Excess requests receive HTTP 429 with JSON `{"error":"Too many requests","retryAfter":60}` and a `Retry-After` header.
- **Security response headers**: Content-Security-Policy, `X-Content-Type-Options: nosniff`, HSTS (`max-age=31536000; includeSubDomains`), `Referrer-Policy: strict-origin-when-cross-origin`, and `Permissions-Policy: camera=(), microphone=(), geolocation=(), payment=(), usb=()` added to all responses via Spring Security's headers DSL.
- **Production secret validation** (`StartupSecretValidator`): On startup in the `prod` profile, ShipFlow now fails fast with a clear error message if `app.jwt.secret` or `spring.data.redis.password` is still set to the default development value. Prevents accidental production deployment with insecure credentials.
- **Docker GHCR CI/CD** (`.github/workflows/docker.yml`): Pushing a `v*.*.*` tag now automatically builds the multi-stage Docker image and publishes `ghcr.io/farzad-sedaghatbin/shipflow:{version}` and `:latest` to GitHub Container Registry using `GITHUB_TOKEN` (no secrets required). Docker Buildx layer caching is enabled for fast builds.
- **Docker build check on PRs**: `ci.yml` now includes a `docker-build-check` job that builds (but does not push) the Docker image on every PR to catch `Dockerfile` regressions early.
- **React.lazy code splitting**: All 50+ page components in `App.tsx` are now loaded with `React.lazy()` + `<Suspense>`.
- **File attachments on tasks (S07 + S08)**: Tasks now support file attachments end-to-end.
  - **Backend**: New `task_attachments` table (Flyway `V2026_03_30_0001`), `TaskAttachment` JPA entity, `TaskAttachmentService` (upload / list / download / delete), and 4 new controller endpoints — `POST /api/tasks/{id}/attachments`, `GET /api/tasks/{id}/attachments`, `GET /api/tasks/{id}/attachments/{aid}/download`, `DELETE /api/tasks/{id}/attachments/{aid}`. Only the uploader or ADMIN may delete. `TaskDTO` now includes the `attachments` list.
  - **Frontend**: New `TaskAttachments.tsx` component with drag-and-drop upload zone, upload progress bar, per-file download and delete buttons, and collapsible section header. Added to `TaskDetailPage`. `taskAttachmentService.ts` handles all API calls. i18n keys added to `en.json` and `fa.json`.

### Added
- **`CODE_OF_CONDUCT.md`**: Community code of conduct adapted from Contributor Covenant v2.1 — defines expected behavior, enforcement guidelines, and contact for reporting violations.
- **`ROADMAP.md`**: Root-level roadmap document pointing to the live `/roadmap` page on shipflow.dev with the full v0.8.0 session table and beyond-v0.8.0 milestones.

### Changed
- **Version bump to 0.8.0**: `backend/pom.xml` version `0.6.2 → 0.8.0`, `frontend/package.json` version `0.6.2 → 0.8.0`.
- **Java version aligned to 21**: `pom.xml` `<java.version>17</java.version>` → `21` (matches CI and runtime).
- **CORS prod config fixed**: `application-prod.properties` default allowed-origin updated from `ship.somedayy.com` to `shipflow.dev`.

### Added
- **Public Roadmap Page** (`/roadmap`): New public page (no auth required) showing upcoming milestones, recently shipped releases, and long-term vision. Accessible from the landing page nav alongside Competitors and Release Notes.
  - "What's Coming" section with v0.8.0 (In Progress), v0.9.0 (Planned), v1.0.0 (Planned) phase cards
  - "Recently Shipped" section sourced from CHANGELOG (v0.7.0, v0.6.2, v0.6.1)
  - "Long-Term Vision" section (Scrum mode, automations, custom fields, mobile/PWA)
  - "Roadmap" nav button added to Landing.tsx
  - i18n keys added to en.json and fa.json

### Changed
- **Demo seed data refreshed** — replaced outdated sample data with realistic 2026 demo content:
  - Two projects: "Mobile Banking App" (Shape Up) and "DevOps Platform" (Kanban)
  - Five demo users: `admin/admin123`, `sara/demo123` (Manager), `ali/demo123` (Member), `mina/demo123` (Member), `viewer/demo123` (Read-only)
  - 7 pitches across the full Shape Up lifecycle (IDEA → DONE), hill chart positions, and work logs
  - 16 tasks for the active MBA cycle and 21 Kanban tasks covering all 7 columns
  - Bug reports (CRITICAL / MAJOR / MINOR), test cases, two retrospectives with votes, team assignments
  - Wise Architecture conversation history, roadmap initiatives, epics, and releases

## [0.7.0] - 2026-03-24 - MCP Server (AI Editor Integration)

### Added
- **ShipFlow as MCP Server (opt-in)**: Expose ShipFlow data directly to AI coding assistants — Claude Code, Cursor, Claude Desktop, GitHub Copilot, or any MCP-compatible client
  - Disabled by default; enable with `MCP_SERVER_ENABLED=true` so self-hosters decide when to activate it
  - Transport: HTTP + Server-Sent Events (SSE) at `GET /mcp/sse` + `POST /mcp/messages` (JSON-RPC 2.0)
  - Public health endpoint `GET /mcp/health` for status checks and readiness probes
- **10 read tools** available to any connected AI client:
  - `list_projects` / `get_project` — browse projects and metadata
  - `get_cycles` / `get_cycle` — cycle details, scope lists, and hill-chart positions
  - `get_tasks` / `get_task` / `get_blockers` — task data with dependency graph
  - `get_pitches` / `get_pitch_detail` — full Shape Up pitch including wireframe (Figma) links
  - `get_betting_candidates` — shaped pitches ready for the betting table
- **1 write tool** (requires `MCP_SERVER_WRITE_ENABLED=true`):
  - `update_task_status` — change task status from the editor without opening the UI
- **Pitch → Figma chain**: `get_pitch_detail` returns `wireframeLinks` (Figma URLs) so AI editors can immediately call Figma MCP for design context — enabling a full code-to-design-to-implementation loop
- **MCP API Key auth** (`McpAuthFilter`): `Authorization: Bearer <api-key>` on all `/mcp/**` endpoints; ties into existing `ApiKeyService` and `ApiKeyScope` (READ / WRITE / ADMIN)
- **Session management** (`McpSessionManager`): UUID-keyed SSE emitter registry — streams JSON-RPC responses async after HTTP 202 Accepted
- All MCP beans use `@ConditionalOnProperty(mcp.server.enabled)` — zero performance or startup impact when the server is disabled
- **`McpServerProperties`** config class (`mcp.server.*`) with environment variable overrides (`MCP_SERVER_ENABLED`, `MCP_SERVER_WRITE_ENABLED`, `MCP_SERVER_NAME`)
- **VS Code guide** (`VSCODE_GUIDE.md`): step-by-step instructions for Claude Code, Cursor, and GitHub Copilot integration
- **MCP client setup guide** (`MCP_CLIENT_SETUP.md`): configuration snippets for Claude Desktop, Claude Code CLI, Cursor, and VS Code MCP extension

### Technical Notes
- 9 unit tests added (`McpToolDispatcherTest`) covering initialize handshake, tools/list, tools/call routing, write-tool gating, Figma URL presence, and tool schema completeness
- No Spring context required for MCP unit tests — all tool logic is plain Java

## [0.6.2] - 2026-02-26 - Multi-Layer Caching & Performance

### Added
- **HTTP ETag / 304 Caching**: `ShallowEtagHeaderFilter` computes response ETags; browsers and API clients receive `304 Not Modified` when resources are unchanged, eliminating redundant payload transfers
- **Cache-Control headers**: All API responses include `no-cache, must-revalidate` to force client revalidation on each request
- **Spring Service-Layer Caching** — `@Cacheable` / `@CacheEvict` annotations on eight domain services with per-domain TTLs:
  - `PermissionService` (10 min), `ProjectService` (5 min), `CycleService` (5 min)
  - `TeamService` (10 min), `TagService` (10 min), `PersonService` (10 min)
  - `UserService` (5 min), `RoadmapService` (2 min)
- **Redis distributed cache** via `spring.cache.type=redis` in production — shared across multiple instances, survives restarts; automatic failover to in-memory if Redis is unavailable
- **In-memory fallback** (`SimpleCacheConfig`) via `spring.cache.type=simple` for development and tests — zero infrastructure overhead
- **Axios ETag interceptor**: stores `ETag` header per endpoint URL; replays `If-None-Match` on subsequent GETs; 304 responses return the in-memory cached body transparently to callers
- **React Query staleTime tuning** — per-domain constants in `queryClient.ts`:
  - Tasks (30 s), Entities — cycles/pitches/teams (5 min), Reference — tags/people/permissions (10 min), User profile (1 min), Analytics / roadmap (10 min)
- **Dashboard widgets migrated to React Query**: `OverdueTasksWidget`, `BlockedTasksWidget`, `MyTasksWidget`, `TeamWorkloadWidget`, `UpcomingDeadlinesWidget`, `CycleProgressWidget`, and `Dashboard.tsx` now use `useQuery` / `useQueries` — eliminates redundant fetch-on-mount loops, shares cached data across widget mounts, and enables automatic background refetch
- **`useCurrentUser` hook**: background-synced current-user query with 1-minute staleTime, replacing direct auth-context reads in components that only need user data

### Fixed
- **CycleService compile error**: Removed malformed `/**` Javadoc fragment inserted before `@CacheEvict` on `closeCycle()`, which caused the compiler to treat the annotation and method signature as Javadoc body, resulting in a `cannot find symbol: method closeCycle(Long)` error in `CycleController`
- **UserService `findByUsername` caching incompatibility**: Removed `@Cacheable` from `findByUsername()` — this auth-critical method is called inside `@SpringBootTest + @Transactional` integration tests where `ConcurrentMapCacheManager` persists across DB rollbacks, causing stale user IDs and 500 errors in `DashboardWidgetControllerIntegrationTest`, `DashboardNotificationControllerIntegrationTest`, and `BettingDecisionControllerIntegrationTest`
- **Hardcoded English strings in dashboard widgets**: `MyTasksWidget`, `TeamWorkloadWidget`, and `CycleProgressWidget` now use `t('widgets.*')` i18n keys instead of literal English strings ("My Tasks", "Loading...", "Completion Rate", "Work Progress", "Time Progress", "Behind schedule", "Teams", "No teams available", "No active cycles")

### Technical Notes
- All 1820 backend tests pass (0 failures, 0 errors, 4 skipped) after fixes
- `@Cacheable` was intentionally NOT added to `findByUsername()` because it serves authentication-path lookups that must always reflect the live DB state



### Added
- **Global Search (Cmd+K)**: Project-scoped instant search across all entities from the top bar
  - PostgreSQL trigram (`pg_trgm`) indexes on task titles, bug report titles/keys, pitch titles, and epic names
  - `GlobalSearchService` — UNION ALL native query with trigram similarity scoring and exact key matching
  - `GlobalSearchController` — `GET /api/search/global?q=&projectId=&limit=` (any authenticated user)
  - `GlobalSearchCommand` — cmdk-powered command palette with Cmd+K / Ctrl+K keyboard shortcut
  - Grouped results by entity type (Task, Subtask, Bug Report, Pitch, Epic) with icons and score-based ranking
  - Debounced 300ms search with loading, empty state, and minimum-chars feedback
  - Disabled when "All Projects" is selected — requires a specific project context
  - Bug report deep-link route (`/qa/bug-reports/:id`) with `BugReportDetailPage`
  - Flyway migration `V2026_02_26_0001` for `pg_trgm` extension and GIN trigram indexes
  - i18n keys added (English and Persian)
- **Inbound Webhook Admin UI**: DB-backed provider configuration through "Integrations → Inbound Webhooks" — no environment variables required
  - Create, edit, enable/disable, and delete webhook provider configs via the admin page
  - HMAC signature validation (HmacSHA256, HmacSHA1, HmacSHA512) configured per provider through the UI
  - Auto-generated, copyable webhook URL displayed for each provider
  - `InboundWebhookConfig` JPA entity + Flyway migration `V98`
  - `InboundWebhookConfigService` — upsert by provider name, secret masking, toggle enabled, webhook URL builder
  - `InboundWebhookConfigController` — REST API at `GET/POST/PATCH/DELETE /api/inbound-webhooks/configurations`; ADMIN/MANAGER gated
  - `GenericInboundWebhookHandler` — DB-driven fallback handler; `InboundWebhookRouter` falls through to it when no code-level handler exists
  - `InboundWebhooksIntegration.tsx` frontend admin page with full CRUD dialog, enable/disable toggle, copy-URL button
  - Navigation entry under Integrations sidebar (`integrations/inbound-webhooks`)
  - i18n keys added (English and Persian)

## [0.6.1] - 2026-02-25 - Markdown Editor, Project Selection Dialog, Expanded Color Palette & Pitch Prioritization

### Added
- **Pitch Prioritization inside Epics**: Drag-and-drop reordering and priority labels for pitches within an epic
  - `PATCH /api/pitches/reorder`, `PATCH /api/epics/reorder`, `PATCH /api/initiatives/reorder` endpoints accept ordered `{id, sortOrder}` lists
  - `BusinessValue` enum (`HIGH`, `MEDIUM`, `LOW`) wired to Pitch, Epic, and Initiative entities
  - Color-coded `PriorityBadge` component: red = HIGH, amber = MEDIUM, green = LOW
  - Inline priority selector on each pitch row in the epic detail list
  - Optimistic UI updates with rollback on API error
  - `SortablePitchList` component built on `@dnd-kit/sortable` v10 with drag handles, keyboard navigation, and `closestCenter` collision detection
  - `PitchRepository.findByEpicIdNotDeleted` now sorts by `sort_order ASC, id ASC`
  - Flyway migration `V2026_02_25_0002`: adds `sort_order` and `priority` columns to `pitches`, `epics`, and `initiatives` tables with covering indexes
- **Release Version Badge on Pitch Cards**: Target release version now visible on PitchBoard and epic pitch lists
  - Shows `v{version}` badge (Tag icon) wherever pitch cards are rendered — both mobile and desktop paths in PitchBoard
  - Reads the existing `targetReleaseVersion` field already present in `PitchDTO`
- **Priority Sort Option in PitchBoard**: Sort pitches by priority (HIGH → MEDIUM → LOW → unset)
  - Added `sortPriority` sort option to the Sort By dropdown
- **i18n**: Added `priority.{high,medium,low,set,label}`, `pitches.reorderError`, `pitches.priorityUpdated`, `pitchBoard.sortPriority` keys to English and Persian locale files
- **Permission Matrix — New Resources**: Added 13 new resource types to the RBAC permission matrix covering all recent features
  - Backend `ResourceType` enum extended with `BACKLOG`, `WORKLOG`, `MEETING`, `METRIC`, `TEST_CASE`, `INTEGRATION`, `WISE_ARCHITECTURE`
  - Frontend `permissionService.ts` updated with 10 new types (`INITIATIVE`, `EPIC`, `RELEASE`, `BACKLOG`, `WORKLOG`, `MEETING`, `METRIC`, `TEST_CASE`, `INTEGRATION`, `WISE_ARCHITECTURE`) including labels
  - Flyway migration `V2026_02_25_0001` inserts default permissions for all new resources
  - `PERMISSION_MATRIX.md` documentation updated
- **Pitch Hill Chart — Scope Summary**: Single-pitch hill chart now displays a scope summary section below the chart
  - Each scope shows name, hill position percentage, description, and linked tasks with status badges
  - Tasks loaded via new `GET /api/tasks/pitch/{pitchId}` endpoint
  - i18n keys added (English and Persian)
- **Pitch Detail — Tasks Section & Compact Work Logs**: Pitch detail page now includes a tasks section and a streamlined work log widget
  - New tasks card shows task title, status badge, assignee, and priority for all tasks in the pitch
  - Work log display reduced from 20 to 5 entries with a "View all work logs" link to the Work Logs page
  - Backend endpoint `GET /api/tasks/pitch/{pitchId}` added (`TaskController` + `TaskService`)
  - i18n keys added (English and Persian)
- **Work Logs Page — Filters**: Added filter dropdowns to the Work Logs page for both My Logs and Team Logs tabs
  - Filter by person (Team Logs tab), pitch, and task with client-side filtering
  - Clear Filters button to reset all active filters
  - Filters reset automatically when the active project changes
  - i18n keys added (English and Persian)
- **Markdown Editor for Descriptions**: All description fields now support Markdown editing with live preview
  - Write/Preview tab toggle with monospace editing and rendered markdown preview
  - New `MarkdownEditor` component wraps the existing `Markdown` renderer (react-markdown + GFM)
  - Form pages updated: EpicForm, InitiativeForm, BugReportModal, PitchBoard (create), TaskDetail (edit)
  - View/detail pages render descriptions as rich Markdown: EpicDetail, InitiativeDetail, BugViewDialog, TaskDetail (task + subtasks), PitchDetail (description, problemStatement, solution, rabbitHoles, risks, noGos)
  - i18n keys added (English and Persian)
- **Project Selection Dialog**: Modal popup when navigating to pages that require a specific project
  - Replaces the previous empty-state card (users often mistook it for a blank page)
  - `ProjectRequiredDialog` component shows a project list with avatar, name, and key
  - Cannot be dismissed — forces users to select a project before continuing
  - Applied to: EpicList, InitiativeList, ReleaseList, Roadmap, RetroList
  - i18n keys added (English and Persian)
- **Expanded Color Palette for Epics & Initiatives**: 42 colors organized by hue groups
  - Expanded from 10 to 42 colors (7 hue groups × 6 each: Reds, Oranges, Greens, Teals, Blues, Purples, Neutrals)
  - Improved UX: flex-wrap layout, smaller circles, hover scale effect, ring indicator on selected

### Changed
- **Sidebar Menu Reorganization**: Reordered sidebar navigation for better workflow alignment
  - Roadmap & Planning moved up (after Work Management) for quicker access
  - Organization (People/Teams) moved down (after Help, before Administration) since it's less frequently used

### Fixed
- **Cycle Cache Invalidation on Date Change**: Changing a cycle's start or end date now properly invalidates risk analysis caches
  - `CycleService.updateCycle()` detects date changes and invalidates both the cycle cache and all associated pitch caches via `RiskAnalysisService`
  - Prevents stale risk advisory data after cycle duration adjustments


## [0.6.0] - 2026-02-22 - Provider Abstractions, Release Traceability & Inbound Webhooks

### Theme
> "Pluggable integrations, full release traceability, and context-aware help."

This release introduces **pluggable VCS and Notification provider interfaces**, **generic inbound webhook infrastructure**, **AI-powered Help Search**, **Public API with scoped API keys**, **separated Dashboards and Reports routes**, and **enhanced Release tracking** with filters and cockpit views across Backlog, Bug Reports, and Release Detail pages.

### Added
- **VCS Provider Abstraction**
  - New `VCSProvider` interface defining a standard contract for version-control integrations
    - `getProviderName()`, `processCommit()`, `processPullRequest()`, `getTaskLinks()`, `getPitchLinks()`
  - `GitHubIntegrationService` refactored to implement `VCSProvider`
  - New `processCommitAndReturn` / `processPullRequestAndReturn` convenience methods that return the persisted entity
  - Provider interface enables future integrations (GitLab, Bitbucket) without changing core logic
- **Notification Provider Abstraction**
  - New `NotificationProvider` interface defining a standard contract for messaging integrations
    - `getProviderName()`, `sendNotification()`, `isActive()`
  - `SlackIntegrationService` refactored to implement `NotificationProvider`
  - Provider interface enables future integrations (Discord, PagerDuty) without changing notification routing
- **Release Filters on Bug Reports Page**
  - Combobox filter to narrow bug reports by target release
  - Client-side filtering with badge count and clear-filter support
- **Release Filter on Backlog Page**
  - Target Release filter in the task filter bar
  - Integrates with existing status, assignee, and search filters
- **Target Release Field on Bug Report Modal**
  - New Combobox field for assigning bugs to a target release
  - Loads available releases from release service
- **Enhanced Release Detail Cockpit**
  - Task breakdown showing count and status distribution per release
  - Bug breakdown showing count and severity distribution per release
  - Slipped bugs warning section highlighting bugs that missed the release
- **New i18n Keys**
  - Added translation keys for release filters, target release field, breakdown labels, and slipped bugs section (en locale)
- **Generic Inbound Webhook Infrastructure**
  - `InboundWebhookHandler` interface — 4-method contract (`getProviderName`, `validateSignature`, `handle`, `isActive`)
  - `InboundWebhookRouter` service — auto-discovers handler beans, O(1) dispatch, signature validation, full lifecycle management
  - `InboundWebhookController` — vendor-agnostic `POST /api/inbound/{provider}` and `GET /api/inbound` (list active providers)
  - Auto-detects event type from common headers (X-Event-Type, X-GitHub-Event, X-Intercom-Event, X-PagerDuty-Event, X-GitLab-Event, X-Linear-Event)
  - Status-to-HTTP mapping: success→200, unknown provider→404, invalid signature→401, inactive→503
  - SecurityConfig updated: `/api/inbound/**` → `permitAll` (handlers validate signatures themselves)
  - Full test suite: interface contract test + router unit tests (14 tests)
  - Implement `InboundWebhookHandler` as a `@Component` to add any new provider — zero changes to existing code
- **AI-Powered Help Search**
  - Ask "how do I…" questions in the Help Guides and get guardrailed AI answers
  - Dedicated `HelpGuideAIService` + `HelpGuideController` (fully separated from business Q&A)
  - Vector store retrieval via `EmbeddingStore`/`EmbeddingModel` — only top-5 relevant chunks included per prompt for token efficiency
  - 10 markdown knowledge base files auto-loaded and embedded at startup from `classpath:knowledgebase/help-guides/`
  - Guardrailed system prompt restricts answers to ShipFlow documentation only
  - Frontend `HelpSearch` component with suggested questions, follow-up chips, and markdown rendering
  - New `helpGuideService.ts` frontend API client (separate from `qaService.ts`)
  - i18n support (English + Persian) for all search UI elements
- **Expanded Help Guides**: Added 4 new technical guides
  - Export Data — Cycle summaries and data portability
  - Webhooks — Incoming/outgoing event integrations
  - Public API — REST API, OpenAPI, Personal Access Tokens
  - MCP Server — Model Context Protocol integrations
- **Expanded Webhooks Guide**: Complete rewrite with inbound webhook documentation, event headers reference, and provider architecture diagram
- **Updated Knowledge Base**: Inbound webhook docs added to `06-technical-features.md` for AI help search; new suggested help questions added
- **Public API & API Key Management**
  - `PublicTaskController` — paginated task listing and status update via `PATCH /api/v1/public/tasks/{id}/status`
  - `ApiKeyController` — create, list, and revoke scoped API keys (JWT-authenticated)
  - `WebhookController` — create, list, toggle, and delete outgoing webhook subscriptions (JWT-authenticated)
  - `ApiKeyAuthenticationFilter` — authenticates `X-API-Key` header on `/api/v1/public/**`; enforces `READ`/`WRITE`/`ADMIN` scopes (mutating methods require WRITE or ADMIN); SecurityContext authorities derived from key scopes, not full user authorities
  - `UpdateTaskStatusRequest` `comment` field now threaded through `TaskService.updateTaskStatus` and logged
  - `SecurityException` → 403 handler added to `ApiKeyController` and `WebhookController`
  - `IllegalArgumentException` → 404 handler added to `WebhookController`

### Security
- Silenced bot-probe multipart flood errors; blocked `/goform/` router exploits
- Excluded `/api/` paths from suspicious-path regex to prevent false-positive 403s
- Hardened against common bot/scanner probe patterns

### Changed
- **Separated Dashboards and Reports Routes**
  - Dashboards now live under `/dashboards` (previously shared `/reports` path)
  - Reports remain at `/reports` (cycle reports, analytics)
  - Updated `Layout.tsx` navigation with dedicated Dashboards menu item
  - Updated `DashboardSwitcher.tsx` links to use `/dashboards/` prefix
  - Fixed `DashboardManager.tsx` static route handling

## [0.5.3] - 2026-02-21 - Wise AI & Strategic Planning

### Theme
> "Context-aware AI meets strategic roadmap planning."

This release introduces **Wise Architecture** with multi-source context integration (team skills, Figma designs, GitHub code, roadmap relationships) and a comprehensive **Roadmap & Release Planning** system for strategic product management.

### Added
- **Wise Architecture Structured Solutions (Phase 1 Overhaul)**
  - **Architecture Detail Breakdown**: Solutions now include structured components, API contracts, data models, and config changes instead of generic text
  - **Enriched Implementation Steps**: Steps include sub-tasks with acceptance criteria, method signatures, step dependencies, and files to create/modify
  - **Enriched Reusable Services**: Services show specific methods to call, import statements, and usage instructions
  - **Enriched Libraries**: Recommendations show version, docs URL, and "in project" badge
  - **Project Convention Pre-pass**: Lightweight LLM call analyzes code context to detect naming conventions and patterns before generating solutions
  - **Cross-Stack Coordination**: API contracts from previous stacks are passed to subsequent ones for interface consistency
  - **Risk Factors Section**: Dedicated UI section with warning icon
  - **Markdown Rendering**: Architecture overviews and step descriptions now rendered as markdown via `<Markdown>` component
  - **History Alignment**: Enriched markdown persisted to advice history with full structured detail (components, API contracts, data model, sub-tasks, method signatures)
  - **Follow-up Context**: Conversation service now passes components, API contracts, data model, and method signatures to the LLM for richer follow-up answers
  - **New i18n Keys**: Added 12 new translation keys for structured solution UI (components, apiContracts, dataModel, configChanges, etc.) in both en and fa locales
  - **New TypeScript Interfaces**: `ArchitectureDetail`, `ArchitectureComponent`, `ApiContract`, `DataModel`, `ConfigChange`, `SubTask`
  - **Updated DTOs**: `StackSolutionDTO` restructured with `ArchitectureDetailDTO` and nested component DTOs; `ImplementationStepDTO` enriched with subTasks, methodSignatures, dependsOnSteps; `ReusableServiceDTO` enriched with methodsToCall, importStatement
- **Wise Architecture Advice History**
  - **Conversation Persistence**: All AI-generated solutions are now saved for review and follow-up
    - `WiseArchitectureAdvice` entity storing full conversation threads
    - Conversation ID grouping for threaded discussions
    - Message type tracking: `INITIAL_SOLUTION` and `FOLLOW_UP`
  - **History API Endpoints**:
    - `GET /api/wise-architecture/history` - Paginated list of user's conversation summaries
    - `GET /api/wise-architecture/history/pitch/{pitchId}` - All conversations for a specific pitch
    - `GET /api/wise-architecture/history/conversation/{id}` - Full conversation thread
    - `GET /api/wise-architecture/history/{adviceId}` - Single advice entry
    - `POST /api/wise-architecture/history/{adviceId}/feedback` - Submit helpful/not helpful feedback
  - **Context Tracking**: Each advice entry records which context sources were used
    - Figma design context, GitHub code context, roadmap context flags
    - Processing time tracking in milliseconds
    - Tech stacks and repository IDs stored for reference
  - **Feedback System**: Users can mark advice as helpful/not helpful with optional text
  - **Database Migration**: New `wise_architecture_advice` table (V94)
- **Improved Figma MCP Integration**
  - **Node ID Extraction**: Properly extracts `node-id` parameter from Figma URLs
    - Parses both `node-id=1434-49411` and `node-id=1434:49411` formats
    - Uses `get_node` MCP tool for specific frame/component context
    - New `FigmaFileReference` record with fileKey and nodeId
- **Wise Architecture Async Processing & Performance**
  - **Async Job Infrastructure**: Long-running operations no longer timeout
    - New `AsyncWiseArchitectureService` with job-based execution pattern
    - `WiseArchitectureExecutor` runs on dedicated `aiTaskExecutor` thread pool
    - Request deduplication prevents duplicate jobs for same parameters
    - Automatic job cleanup after 30-minute TTL
    - New async endpoints: `POST /async/detect-stacks`, `POST /async/analyze`, `GET /jobs/{id}/status`
  - **Granular Progress Tracking**: Real-time progress updates with descriptive messages
    - 0-10% Initialization phase: "Loading repository information..."
    - 10-55% File listing phase: "Listing files for repository 1/3 (kixy-mobile)..."
    - 55-95% Detection/generation phase: "Detected 3 stacks: React Native, Node.js, Kotlin"
    - 95-100% Finalization phase: "Solution complete: 3 stacks, 48 hours, appetite passed"
  - **Performance Optimizations**:
    - File list caching with 10-minute TTL (avoids repeated MCP calls)
    - Pre-indexed file pattern matching by extension for O(1) lookups
    - Quick config file detection for common frameworks (package.json, pom.xml, etc.)
    - Parallel repository processing (up to 4 concurrent scans)
    - Batch file reads using CompletableFuture.allOf() for code context
  - **Frontend Polling**: Automatic progress tracking with visual feedback
    - 2-second polling interval with exponential backoff
    - Real-time progress bar and descriptive status messages
    - Graceful timeout handling after 10 minutes
    - Repository search with 300ms debouncing
    - Memoized computed values (filteredRepositories, stacksByCategory)
- **Wise Architecture Enhancements**
  - **Team Skills Integration**: AI solutions now consider team member skills when generating technical recommendations
    - Extracts unique skills from assigned team members (~25-35 tokens)
    - Suggests technologies matching team expertise for faster implementation
  - **Figma MCP Integration**: Analyze Figma design files linked in pitches for better solution generation
    - Extracts design context from wireframeLinks via Figma MCP server (~100-200 tokens)
    - Per-organization Figma access token storage in Organization Settings
    - Environment-variable driven MCP configuration (MCP_FIGMA_ENABLED, MCP_FIGMA_SERVER_URL)
  - **GitHub MCP Integration**: Repository code analysis via Model Context Protocol servers
    - GitHubMcpProvider with full HTTP implementation for file listing, reading, and searching
    - Batch file read support with fallback to individual reads
    - Automatic service discovery based on tech stack patterns
    - Graceful fallback to default patterns when MCP not configured
  - **MCP Infrastructure**: Complete HTTP client implementation for MCP servers
    - Dedicated `mcpRestTemplate` bean with 10s connect / 30s read timeouts
    - FigmaMcpProvider with page listing, node reading, and design context extraction
    - JSON-RPC style REST endpoints for MCP server communication
  - **Roadmap Context Integration**: AI solutions now consider Epic/Initiative relationships for extensibility
    - Extracts roadmap context from assigned Epic (name, status, description)
    - Includes parent Initiative information when available
    - Lists related pitches in the same Epic for cohesive design recommendations
    - Generates architecture suggestions optimized for future extension across related work
    - New `hasRoadmapContext` indicator in Context Sources DTO
  - **Context Availability Warnings**: Frontend displays alerts when context sources are missing
    - Shows which sources were used (code analysis, team skills, design context, roadmap context)
    - Warns users that recommendations may be less accurate without full context
    - New tip: "Assign pitches to epics to enable roadmap-aware recommendations"

- **Shape Up Workflow Improvements - Pre-Cycle Pitch States**
  - Pitches now support a true pre-cycle workflow per Shape Up methodology
  - **Pre-cycle statuses** (IDEA, DRAFT, SHAPED) no longer require cycle assignment
  - **Betting Candidates**: SHAPED pitches with `cycle=null` appear in betting table for selection
  - **Cycle Assignment**: Betting process assigns shaped pitches to cycles (SHAPED → PENDING transition)
  - New repository method `findBettingCandidates()` fetches SHAPED pitches without cycle
  - New endpoint `PUT /api/pitches/{id}/assign-cycle/{cycleId}` for betting table integration
  - Entity enhancements: `Pitch.isPreCycleStatus()`, `Pitch.isReadyForBetting()`
  - Full null-safety for DTOs when handling pre-cycle pitches
  - Database and service layer support for pitches throughout their complete lifecycle
- **Roadmap & Release Planning Feature**
  - **Initiatives**: Strategic themes spanning multiple quarters for high-level planning
    - Full CRUD operations with soft delete support
    - Status workflow: DRAFT → PLANNED → IN_PROGRESS → COMPLETED (with ON_HOLD, CANCELLED)
    - Color-coded visualization with sortable display order
    - Target date ranges for timeline planning
    - Owner assignment and project association
  - **Epics**: Feature grouping layer between initiatives and pitches
    - Optional parent initiative for strategic alignment
    - Independent lifecycle with same status options as initiatives
    - Link multiple pitches to track epic progress
    - Color customization for visual differentiation
  - **Releases**: Versioned delivery milestones
    - Version string support (e.g., "v2.4.0", "2026.Q2")
    - Status workflow: DRAFT → PLANNED → IN_PROGRESS → STAGING → RELEASED
    - Risk level tracking: LOW, MEDIUM, HIGH, CRITICAL
    - Many-to-many relationship with cycles (releases can span multiple cycles)
    - Release notes for documentation
  - **Roadmap Timeline View**: Stakeholder-friendly visualization
    - Timeline data aggregation across initiatives, epics, and releases
    - Progress calculation from linked pitches
    - Pitch status breakdown per epic/release
  - **Bug & Pitch Release Tracking**
    - `target_release_id` on pitches - "When will this be delivered?"
    - `target_release_id` and `fixed_in_release_id` on bugs - Track expected vs actual fix release
    - `target_release_id` on tasks for release scoping
  - Backend: 4 new enums, 3 new entities, migration V82, 8 DTOs, 3 repositories, 4 services, 4 controllers
  - Frontend: 4 services, 8 pages (Roadmap, Initiatives, Epics, Releases)
  - Navigation: New "Roadmap & Planning" menu group with Map, Target, Layers, PackageCheck icons
  - i18n: Full English and Persian translations for all roadmap features

- **Bug Report Attachments & Media Support**
  - Image and video attachment support for bug reports (JPG, JPEG, PNG, GIF, WEBP, SVG, MP4, WEBM, MOV, AVI)
  - Drag-and-drop upload interface with progress indicators and previews
  - **Attachments can be added during bug creation** - files are staged and uploaded after the bug is created
  - Gallery view with thumbnail previews for all attachments
  - Full-screen preview modal for viewing images and videos
  - Download functionality for all attachments
  - Backend API endpoints: `POST /api/documents/bug/{bugId}/attachment`, `GET /api/documents/bug/{bugId}/attachments`, `DELETE /api/documents/bug/attachment/{attachmentId}`
  - New `MediaAttachmentUpload` component with file validation and preview capabilities
  - Extended `DocumentService` with `uploadMediaAttachment()` method for handling media files (50MB limit, no text extraction)
  - Integrated into `BugReportModal` (upload during creation and editing) and `BugViewDialog` (attachment gallery display)
  - i18n support for attachment-related messages in English and Persian
  - Comprehensive integration tests (9 tests covering upload, retrieval, deletion, validation)
  - Seed data with 14 sample bug attachments across 7 bug reports demonstrating the feature

- **Scope-Task Auto-Bridge Integration**
  - Unified Scope and Task entities with automatic bidirectional synchronization
  - Creating a root task with a pitch automatically creates a linked hill chart scope
  - Creating a scope automatically creates a corresponding task for work assignment
  - Auto-progress feature: scope position automatically updates based on subtask completion (0-100%)
  - Manual override: dragging a scope on the hill chart disables auto-progress (user takes control)
  - Re-enable auto-progress: toggle to restore automatic position synchronization
  - New `ScopeProgressService` calculates positions from task completion percentages
  - New `ScopeProgressListener` listens to task status changes for real-time sync
  - Task status change events (`TaskStatusChangedEvent`) trigger scope progress updates
  - UI indicators show auto-progress status, linked tasks, and suggested positions
  - Hill chart displays ghost position when suggested differs from current
  - API endpoints: `PUT /api/hill-chart/{id}/auto-progress`, `GET /api/hill-chart/{id}/suggested-position`
  - Database migrations V73 and V79: add bidirectional linking columns (`linked_task_id`, `auto_progress_enabled` on hill_chart_points; `auto_created_scope_id` on tasks)
  - Database migration V80: fixes invalid `COMPLETED` status values to `DONE` (TaskStatus enum compatibility)
  - New fields in DTOs: `linkedTaskId`, `autoProgressEnabled`, `suggestedPosition`, `showOnHillChart`
  - Simplified UX: single workflow for creating trackable work items

- **Configurable Team Capacity & Budget Management**
  - Organization-wide default hours per day (default: 8) and working days per week (default: 5)
  - Team-level capacity overrides for working hours and days
  - Person-level capacity overrides for individual team members
  - Team assignment-level overrides for fine-grained control per pitch
  - Capacity inheritance hierarchy: Organization → Team → Person → Assignment (most specific wins)
  - Budget calculations now use team member capacity for accurate per-person budget tracking
  - Risk calculation enhanced to detect over-budget individual team members
  - New UI in Organization Settings for configuring default capacity
  - New UI in Teams page for team and assignment capacity overrides
  - PitchHealthDTO now includes team budget breakdown with member utilization

- **Dashboard Tabbed Layout Redesign**
  - Reorganized dashboard into 3 tabs: Overview, AI Insights, Activity
  - Reduces scrolling and improves content discoverability
  - Tab selection persisted to localStorage for user preference
  - Overview: Quick Links, Active Cycles, Cycle Summary
  - AI Insights: Hill Chart, AI Risk Advisory, Cycle Signals
  - Activity: Recent Pitches, Recent Activity

- **Extended Widget Management**
  - Added 6 new manageable widgets: Cycle Summary, Cycle Signals, AI Risk Advisory, Hill Chart, Active Cycles, Recent Pitches
  - All widgets now appear in show/hide customization panel
  - Widget visibility preferences saved per user

- **Auto-Regeneration for AI Narratives**
  - Automatic narrative regeneration on cycle status changes (SHIPPED, COMPLETED, COOLDOWN)
  - Auto-regeneration on pitch status changes (SHIPPED, DROPPED)
  - 60-minute debounce interval to prevent excessive regenerations
  - Event-driven architecture using Spring Events for decoupled processing
  - New event classes: `CycleStatusChangedEvent`, `PitchStatusChangedEvent`, `TaskCompletedEvent`

### Changed
- **Permission Control for Regenerate Buttons**
  - Regenerate buttons in CycleSummaryPanel now require ADMIN or MANAGER role
  - Uses PermissionGate component with REPORT:CREATE permission check
  - Aligns with existing permission matrix (REPORT write access for Admin/Manager only)

### Fixed
- **Risk Factors Not Rendering**: Fixed field name mismatch (`risks` vs `riskFactors`) in TypeScript types that caused risk factors to be silently dropped in the UI
- **Missing Context Source Flag**: Added `hasRoadmapContext` to frontend `ContextSources` interface to match backend DTO
- **React Native Detection**: Now correctly identifies React Native projects via `react-native` in package.json dependencies
- **Figma MCP 404 Handling**: Gracefully handles missing Figma pages instead of failing entire analysis
- **Frontend Null Safety**: Added null checks for missing `bestPractices` field in stack solutions
- **Meeting creation - project association for non-pitch meetings**
  - Added direct `project_id` column to meetings table (migration V89) to support project-level meetings without pitch association
  - Meetings can now be associated with a project directly, not just through pitch → cycle → project relationship
  - When creating a meeting without selecting a pitch, the current project is automatically assigned
  - Fixes issue where meetings created without a pitch wouldn't appear when filtering by project (e.g., standalone standups in Kanban projects)
  - Backend: Added `projectId` field to `CreateMeetingRequest`, updated `MeetingService` to handle project assignment
  - Frontend: Automatically passes `currentProject.id` when creating meetings without a pitch
  - Migration V89 backfills existing meetings with project data from their pitch associations

- **Retrospectives API graceful handling for disabled features**
  - `/api/retros/project/{projectId}` and `/api/retros/cycle/{cycleId}` now return empty lists instead of 500 errors when retrospectives are disabled for a project (e.g., Kanban projects)
  - Meeting List page was calling retros endpoint during data refresh to populate retrospective dropdown, causing errors in Kanban projects
  - Updated backend service layer (`RetroCrudService`) to gracefully handle disabled features
  - Updated 3 tests to reflect non-blocking behavior for feature availability checks
  - Removed frontend error handling workaround now that backend handles this properly

- **ActOnRetroItemsDialog checkbox double-toggle bug**
  - Fixed issue where clicking checkbox triggered both onCheckedChange and parent div onClick
  - Removed redundant onCheckedChange handler to prevent state toggling twice
  - Checkbox selection now works correctly in retrospective action dialog

- **Backend test failures from dashboard changes**
  - Added missing ApplicationEventPublisher mock to CycleServiceTest
  - Added missing EntityManager mock to DashboardWidgetServiceTest
  - All 1,475 backend tests now passing

### API Contract Alignment & Code Quality (2026-02-09)

- **P0: Cooldown Activity API Contract Alignment**
  - **Status Enum Mismatch**: Unified `CooldownActivityStatus` enum between frontend and backend
    - Removed `CANCELLED` from frontend (was never in backend)
    - Frontend now uses: `PLANNED`, `IN_PROGRESS`, `COMPLETED`, `SKIPPED`, `BLOCKED`
    - Matches backend enum exactly for proper API communication
  - **Summary DTO Field Mismatch**: Updated frontend `CooldownSummaryDTO` interface
    - Added `blockedCount` and `skippedCount` fields (were missing)
    - Removed non-existent `cancelledCount` field
    - Added `cycleName`, `activities`, `countByType`, `countByStatus` fields for full compatibility
  - **Assignee Field Name**: Updated frontend to use `assigneeUsername` (matching backend)
    - Changed `assigneeName` → `assigneeUsername` in `CooldownActivityDTO`
    - Updated `CooldownActivities.tsx` table to display correct field

- **P0: i18n Duplicate Key Detection**
  - **Fixed Duplicate Keys**: Renamed `cooldownActivity.title` to avoid collision
    - `cooldownActivity.pageTitle` for page heading ("Cooldown Activities")
    - `cooldownActivity.title` for form field label ("Title")
    - Updated `CooldownActivities.tsx` to use `pageTitle` for page heading
  - **CI Protection**: Added duplicate key detection to `validate-i18n.js`
    - New `checkDuplicateKeys()` method with text-based JSON parsing
    - Detects same-level duplicate keys that would be silently overwritten
    - Reports exact line numbers of first and second occurrence
    - Duplicate keys now cause CI validation to **fail** (exit code 1)

- **P0: Separate Create/Update DTOs for Cooldown API**
  - Created `UpdateCooldownActivityRequest.java` with partial update support
    - All fields optional (null = no change)
    - Added `clearAssignee` flag for explicit unassignment
    - Added `clearRelatedPitch` flag for explicit pitch unlinking
    - Includes `status` field for status changes
  - Updated `CooldownActivityController.java` PUT endpoint
  - Enhanced `CooldownActivityService.updateActivity()` with:
    - Null-safe partial updates (only modifies provided fields)
    - Automatic timestamp handling for status transitions
    - Explicit clear flag support for nullable relationships

### Changed
- **Cooldown Activity UI Improvements**
  - Updated status badge colors for `SKIPPED` (amber) and `BLOCKED` (red)
  - Added appropriate icons: `SkipForward` for skipped, `Ban` for blocked
  - Status filter dropdown now shows all five status options
  - Status select in edit dialog shows correct localized labels

- **i18n Translations**
  - Added translations for new status values: `skipped`, `blocked`
  - Persian translations: `رد شده` (skipped), `مسدود شده` (blocked)
  - Fixed i18n key structure to prevent duplicate key issues

- **P1: Cooldown UI Refactoring (Container/Presentational Pattern)**
  - Decomposed monolithic `CooldownActivities.tsx` (433 lines) into focused components
  - Created 5 new presentational components:
    - `cooldownActivityUtils.tsx` (58 lines) - Shared utility functions for icons and badge colors
    - `CooldownSummaryCards.tsx` (70 lines) - Metrics dashboard cards
    - `CooldownActivityFilters.tsx` (73 lines) - Type/status filter dropdowns
    - `CooldownActivityTable.tsx` (129 lines) - Data table with edit/delete actions
    - `CooldownActivitiesView.tsx` (144 lines) - Pure presentational component
  - Refactored `CooldownActivities.tsx` (118 lines) - Container with business logic only
  - **Benefits**: 72% code reduction, better separation of concerns, easier testing

- **P1: React Query Migration for Cooldown Activities**
  - Migrated from manual `useState`/`useEffect` to React Query hooks
  - Created custom hooks in `hooks/useCooldownActivities.ts`:
    - `useCooldownActivities()` - Fetch activities with automatic caching
    - `useCooldownSummary()` - Fetch summary statistics
    - `useCreateCooldownActivity()` - Create mutation with optimistic updates
    - `useUpdateCooldownActivity()` - Update mutation with cache invalidation
    - `useDeleteCooldownActivity()` - Delete mutation with automatic refetch
  - Updated `CooldownActivities.tsx` and `CooldownActivityDialog.tsx` to use new hooks
  - **Benefits**: Automatic background refetching, better error handling, reduced loading state management

- **P1: RetroService.java Already Decomposed** ✅
  - Verified facade pattern implementation with specialized services:
    - `RetroCrudService.java` (222 lines) - CRUD operations
    - `RetroItemService.java` (249 lines) - Item management
    - `RetroActionService.java` (139 lines) - Action tracking
    - `RetroConversionService.java` (243 lines) - Pitch conversion
  - `RetroService.java` (163 lines) acts as lightweight coordinator
  - **Benefits**: Single Responsibility Principle, focused testing, easier maintenance

- **P1: API Contract Generation Infrastructure**
  - Installed OpenAPI TypeScript code generation tools:
    - `openapi-typescript` v7.12.0 - Type definition generator
    - `openapi-typescript-codegen` v0.30.0 - API client generator
  - Created `frontend/generate-api-types.sh` script:
    - Downloads OpenAPI spec from running backend (`/v3/api-docs`)
    - Generates TypeScript types to `src/types/api-schema.d.ts`
    - Generates type-safe API client to `src/api/generated/`
  - Added `npm run generate:api` script to package.json
  - Created comprehensive documentation: `API_CONTRACT_GENERATION.md`
  - **Benefits**: Prevents future contract mismatches, compile-time type safety, auto-completion

- **P2: Large File Decomposition Recommendations**
  - Identified top refactoring candidates:
    - **Frontend**: BacklogPage.tsx (2,013 lines), OrganizationSettings.tsx (1,510 lines), PitchDetail.tsx (1,314 lines)
    - **Backend**: QAService.java (1,215 lines), RiskAnalysisService.java (1,064 lines), PitchHealthService.java (981 lines)
  - Created `P2_REFACTORING_RECOMMENDATIONS.md` with detailed decomposition plans
  - Extracted `constants/backlogConstants.ts` from BacklogPage.tsx (first step)
  - **Benefits**: Roadmap for future maintainability improvements, reduced technical debt

### Test Coverage
- **CooldownActivityServiceTest**: Extended with 6 new test cases
  - `shouldNotModifyFieldsNotProvided` - verifies partial update behavior
  - `shouldUpdateStatusWithTimestamp` - validates startedAt/completedAt handling
  - `shouldClearAssigneeWhenFlagSet` - tests explicit unassignment
  - `shouldAssignNewUser` - tests assignee update
  - `shouldClearRelatedPitchWhenFlagSet` - tests explicit pitch unlinking
  - All 23 tests passing (18 existing + 5 new)

- **Layout.test.tsx**: Added 4 new tests
  - Version display from package.json
  - Format validation (v{major}.{minor}.{patch})
  - Children rendering
  - Navigation components presence

### Technical Details
- **Frontend Contract Changes** ([cooldownActivityService.ts](frontend/src/services/cooldownActivityService.ts)):
  - `CooldownActivityStatus`: Added `SKIPPED`, `BLOCKED`; removed `CANCELLED`
  - `CooldownActivityDTO`: Added backend-aligned fields
  - `UpdateCooldownActivityRequest`: Added `clearAssignee`, `clearRelatedPitch`, `priority`, `notes`
  - `CooldownSummaryDTO`: Full alignment with backend fields

- **Backend Contract Changes**:
  - New `UpdateCooldownActivityRequest.java` DTO
  - `CooldownActivityService.updateActivity()` signature changed
  - Partial update pattern: null = keep existing value

- **UI Components**
  - `ActOnRetroItemsDialog.tsx` - Flexible action selection dialog
  - `RadioGroup.tsx` - Radio button group component for UI controls
  - Action type selection with visual descriptions
  - Success confirmations for all action types

- **Seed Data**
  - Added comprehensive examples of acted-on retrospective items demonstrating all three action types
  - Example pitch converted from retro items: "Infrastructure Improvements for Safer & More Thoughtful Development"
  - Example tasks converted from ACTION items: Feature flag setup and performance testing integration
  - Example marked-only items with detailed notes explaining decisions

- **Test Coverage**
  - Frontend: `ActOnRetroItemsDialog.test.tsx` with 8 test cases covering all action workflows
  - Backend: `RetroServiceTest` with 7 new test cases for `markActedOn` and `convertToPitchDraft` methods
  - Coverage for edge cases, validation, and error handling

### Changed
- **Mobile Responsiveness**
  - Updated WorkLogsPage, BugReportsPage, TestCasesPage, BacklogPage, MeetingList, RetroList, and Teams pages to show skeletons during project switching
  - Converted fixed-width components to responsive: WorkLogForm, PitchDetail, BettingTable selects now use `w-full sm:w-[Xpx]` pattern
  - KanbanBoard columns now use responsive widths with scroll snap for mobile navigation
  - DashboardGrid automatically adjusts column count based on screen size

- Replaced `ConvertRetroToPitchDialog` with more flexible `ActOnRetroItemsDialog`
- Updated `RetroBoard` to use new action dialog
- Made retro-to-pitch conversion optional rather than automatic
- Enhanced translation keys in en.json and fa.json for new dialog options

### Fixed
- **UX Improvements**
  - Missing loading indicators when switching projects - now shows page-specific skeletons
  - Data appearing to "flash" during project changes - smooth skeleton transitions prevent layout shift
  - Fixed-width components breaking mobile layouts
  - Horizontal overflow on mobile for select components and drag overlays

- Translation inconsistencies between en.json and fa.json
- Added missing Persian translation placeholders for new features

## [0.5.0] - 2026-02-08 - Insight, Not Metrics

### Theme
> "Help teams think, not measure velocity."

This release introduces **decision support signals** that replace vanity metrics with actionable insights. Instead of tracking velocity or story points, ShipFlow now surfaces patterns that help teams improve their process.

### Added
- **Cycle Signals - Decision Support from Historical Data**
  - **Appetite Accuracy Signal**: Track how well appetite estimates match reality
    - Per-cycle ratio analysis (actual/appetite)
    - Linear regression for trend detection (IMPROVING, DECLINING, STABLE)
    - Contextual interpretation and recommendations
  - **Shaping Quality Signal**: Detect shaping health patterns
    - Aggregated shaping health evaluation based on existing shaping data
    - Highlights cycles that may warrant closer review
    - Quality classification (EXCELLENT, GOOD, NEEDS_ATTENTION, POOR, INSUFFICIENT_DATA)
  - **Risk Prediction Signal**: Measure risk prediction accuracy
    - Compare predicted vs actual risk outcomes
    - Correlation strength indicator (STRONG, MODERATE, WEAK)
    - Calibration guidance for future estimates
  - **Retro Follow-Through Signal**: Track action item completion rates
    - Per-retrospective follow-through analysis
    - Cross-cycle trending for systemic issues
    - Pending action item surfacing

- **Narrative Cycle Summaries**
  - **AI-Powered Narratives**: Generate cycle summaries with LangChain4j
    - What We Bet On: Committed pitches and appetites
    - What Shipped: Completed work with outcomes
    - What We Cut: Descoped items with rationale
    - Surprises: Unexpected discoveries and lessons
  - **Template Fallback**: Structured summaries when AI is unavailable
  - **Markdown Export**: Download cycle summaries for stakeholders
  - **Regeneration**: Re-generate narratives as cycle evolves

- **Enhanced Retrospectives 2.0**
  - **Action Tracking**: "Did we act on this?" checkbox for retro items
    - Boolean `actedOn` status with notes
    - Timestamp and user attribution for actions
    - Visual indicators in retro board
  - **Tag-Based Correlation**: Link retro items to pitches via tags
    - Shared tags between RetroItem and Pitch entities
    - "Link to Future Bet" suggestions
    - Cross-cycle learning patterns
  - **Action Statistics**: Follow-through metrics per retrospective
    - Total action items vs acted-on count
    - Follow-through rate percentage
    - Pending actions dashboard

- **Health Score Dashboard**
  - Combined signal health score (0-100)
  - Holistic view of team process health
  - Trend indicators across all signal types

- **API Endpoints**
  - `GET /api/signals/project/{projectId}` - Project-level signals
  - `GET /api/signals/cycle/{cycleId}` - Cycle-specific signals
  - `GET /api/narratives/cycle/{cycleId}/summary` - Full cycle summary
  - `POST /api/narratives/cycle/{cycleId}/regenerate` - Regenerate narratives
  - `GET /api/narratives/cycle/{cycleId}/export/markdown` - Export as Markdown
  - `GET /api/tags/project/{projectId}` - Tag management
  - `POST /api/retros/items/{itemId}/acted-on` - Mark action items
  - `GET /api/retros/{retroId}/action-stats` - Action statistics

- **Frontend Components**
  - `SignalCards.tsx` - Individual signal visualization cards
  - `CycleSignalsPanel.tsx` - Combined signals overview
  - `CycleSummaryPanel.tsx` - Narrative display with regeneration
  - Signal and narrative services for API integration

### Changed
- **EnhancedCycleReportDTO**: Now includes signals and narrative summary
- **RetroItemDTO**: Extended with action tracking fields
- **ReportService**: Integrates signals and narratives into enhanced reports

### Database
- **V72**: Added insights and narrative tables
  - `tags` - Project-scoped tags for cross-entity correlation
  - `retro_item_tags` - Many-to-many for RetroItem-Tag
  - `pitch_tags` - Many-to-many for Pitch-Tag
  - `cycle_narratives` - AI/template generated narratives
  - `cycle_signal_cache` - Cached signal calculations
  - Added `acted_on`, `acted_on_notes`, `acted_on_at`, `acted_on_by_id` to `retro_items`

### Philosophy
This release embodies Shape Up's principle that **appetite is not an estimate**. Instead of measuring whether teams "hit their targets," signals help teams understand:
- Are we getting better at shaping?
- Do our risk predictions match reality?
- Are we learning from retrospectives?

These signals inform better betting decisions, not performance evaluations.

## [0.4.1] - 2026-02-07 - Bug Fixes & Improvements

### Fixed
- **Meeting List Sorting**: Fixed meeting list to show newest meetings first in pitch detail view
- **Meeting Type Display**: Fixed case-sensitive UUID matching for meeting type display
- **Meeting Type Names**: Display meeting type names instead of UUIDs throughout the application
- **Test Suite Improvements**: Fixed backend and frontend tests for improved reliability

## [0.4.0] - 2026-02-05 - Cycle & Betting Excellence

### Added
- **Betting Decision Tracking**
  - **BettingDecision Entity**: Record commit/reject/defer/needs-shaping decisions for pitches
  - **Decision History**: Full audit trail of betting decisions across cycles
  - **Commitment Levels**: Track confidence (50-100%) for committed pitches
  - **Deferral Tracking**: Link deferred pitches to future cycles with reasons
  - **Decision Statistics**: View committed/rejected/deferred counts per cycle

- **Cooldown Activity Tracking**
  - **CooldownActivity Entity**: Track activities during Shape Up cooldown periods
  - **Activity Types**: Bug fixes, tech debt, research, experiments, training, documentation
  - **Activity Status**: Track pending, in-progress, completed, cancelled activities
  - **Cooldown Summary**: View activity counts and completion rates per cycle

- **Stagnation Detection & Notifications**
  - **Pitch Stagnation Detection**: Automatically detect pitches with no progress
  - **Stagnation Types**: HILL_CHART_STALLED, STUCK_AT_PEAK, NO_RECENT_WORK, COMPOUND_STAGNATION
  - **Severity Calculation**: LOW, MEDIUM, HIGH, CRITICAL based on days and cycle progress
  - **Dashboard Notifications**: Generate notifications for stagnating pitches
  - **Multi-Channel Integration**: Send critical stagnation alerts to configured external channels
    - Supports Slack, Microsoft Teams, or both simultaneously
    - Automatically detects which channels are configured and active
    - Gracefully handles cases where no external channels are configured
    - Sends notifications only to configured and enabled integrations

- **Frontend: Betting Decisions UI**
  - **BettingDecisionDialog**: Record betting decisions with rationale and options
  - **BettingDecisionBadge**: Display decision status with color-coded badges
  - **BettingTable Integration**: Show decisions on pitch cards with quick actions
  - **Cycle Summary**: Display decision counts in betting table header

- **Frontend: Hill Chart Narrative**
  - **ScopeNarrative Component**: Show scope progress with health indicators
  - **Stagnation Warnings**: Visual indicators for stalled and stuck-at-peak scopes
  - **Health Status**: Healthy, warning, critical, stalled status badges
  - **Contextual Narratives**: Phase-appropriate descriptions of scope progress

- **Async AI Advisor Pattern**
  - **Cache-First Optimization**: AI analysis returns instantly if cached, avoiding unnecessary async jobs
  - **Job-Based Async Execution**: Long-running AI operations execute in background with job tracking
  - **Dedicated Thread Pool**: `aiTaskExecutor` with configurable pool size (2-5 threads)
  - **Polling API**: Frontend polls for job completion with exponential backoff (1-5 seconds)
  - **Job Status Tracking**: PENDING → PROCESSING → COMPLETED/FAILED with error messages
  - **API Endpoints**: `/api/risk/async/pitch/{id}/analyze`, `/api/risk/async/cycle/{id}/analyze`
  - **Comprehensive Tests**: Unit tests for cache-first pattern, job lifecycle, and statistics

- **Semantic Search Improvements**
  - **Recency Boost**: Recently updated documents score higher in search results
    - 15% boost for documents updated within 7 days
    - 10% boost for documents updated within 30 days
    - 5% boost for documents updated within 90 days
  - **Keyword Fallback**: Database keyword search when semantic search returns no results

- **Phase Transition Validation**
  - Enforce betting decisions before cycle transition to BUILD phase
  - Validate all shaped pitches have decisions recorded
  - Prevent premature phase transitions

### Changed
- Enhanced PitchHealthService with comprehensive stagnation analysis
- Updated DashboardNotificationService to generate stagnation alerts
- Removed debug console.log statements from frontend code

### Database
- **V69**: Added `betting_decisions` table for decision tracking
- **V70**: Added `cooldown_activities` table for cooldown period tracking

### Added
- **Meeting View Mode with Smart Filtering**
  - **View-Only Dialog**: Click on meeting type badge to open read-only view showing only completed checklist items
  - **Backend Filtering**: New `/api/meetings/{id}/view` endpoint returns only completed DOR/DOD items
  - **Deleted Items Filter**: Organization Settings automatically filters out deleted DOR/DOD items when loading meeting types
  - **Consistent Behavior**: View mode works identically in both Meeting List and Pitch Detail pages
  - **Edit from View**: Seamlessly switch from view mode to edit mode with dedicated button
  - **Test Coverage**: Comprehensive unit and integration tests for all filtering logic
  - **Better UX**: View completed items without clutter, edit when needed with full context

- **Dynamic Meeting Types with DOR/DOD Checklists**
  - **Configurable Meeting Types**: Manage meeting types through Organization Settings instead of hardcoded enum
  - **DOR/DOD Checklists**: Each meeting type can have its own Definition of Ready (DOR) and Definition of Done (DOD) checklist items
  - **Per-Meeting Tracking**: When creating/editing meetings, check off DOR/DOD items as they are completed
  - **Auto-Ready Status**: DOR/DOD Ready status automatically calculated based on required item completion
  - **Default Meeting Types**: Initialized with 7 default types (SHAPING, BETTING, KICKOFF, STANDUP, DEMO, RETROSPECTIVE, HILL_CHART_REVIEW)
  - **Default Checklists**: Each default meeting type comes with sensible DOR/DOD checklist items
  - **Organization Settings UI**: New "Meeting Types" tab for managing types, colors, and checklist items
  - **Visual Checklist UI**: Interactive checkbox-based checklist in meeting creation/edit dialog
  - **Database Migration**: V68 adds `meeting_types_json` to organization_settings and `dor_items_json`/`dod_items_json` to meetings
  - **Backwards Compatible**: Existing meetings continue to work with legacy `dorReady`/`dodReady` boolean fields
  - **Internationalization**: Full i18n support (English/Persian) for new meeting type configuration

- **Jira-Style Activity Timeline**
  - **Embedded Activity View**: View change history directly inline without opening a dialog
  - **Bug View Dialog**: New tabbed interface with Details, Activity, and Comments tabs
  - **Task Detail Page**: Activity Timeline card showing complete change history
  - **Visual Timeline**: Timeline with colored dots (green=created, blue=modified, red=deleted)
  - **Relative Time Display**: Shows "5 minutes ago", "2 hours ago" for recent changes
  - **Field-Level Changes**: See exactly what changed with old → new value comparisons
  - **Reusable Component**: New `ActivityTimeline` component for consistent UX across entities
  - **Pagination Support**: Navigate through history with Previous/Next controls
  - **Internationalization**: Full i18n support (English/Persian) for activity labels

- **@Mention Support in Comments**
  - **User Mentions**: Type `@` to mention users in comments with autocomplete suggestions
  - **Person Name Search**: Search by person's display name (e.g., `@r.jahani`, `@"John Doe"`)
  - **Clickable Mentions**: Click on @mentions to view comprehensive user profile popover
  - **User Profile Popover**: Shows avatar, name, role, email, department, and skills
  - **Real-time Search**: Debounced user search as you type (150ms delay)
  - **Keyboard Navigation**: Arrow Up/Down to navigate, Enter to select, Escape to close
  - **Mention Highlighting**: Mentioned names displayed in primary color with hover underline
  - **Notification System**: Mentioned users receive in-app dashboard notifications
  - **Slack Integration**: Mention notifications sent to Slack channels
  - **Self-mention Prevention**: Users don't receive notifications for mentioning themselves
  - **API Endpoints**: `/api/comments/users/search` for autocomplete, `/api/comments/users/by-name` for profile lookup
  - **Internationalization**: Full i18n support (English/Persian) for mention UI

### Fixed
- **Pitch Count Accuracy in Cycle Display**
  - **Soft Delete Exclusion**: Cycle pitch count now correctly excludes deleted (soft-deleted) pitches
  - **Database Query Optimization**: Added `countByCycleIdNotDeleted()` method for efficient counting
  - **API Consistency**: All cycle endpoints (list, active, by-project) now return accurate pitch counts
  - **Test Coverage**: Comprehensive unit and integration tests for pitch count functionality
  - **Data Integrity**: Ensures UI displays reflect actual active pitch numbers

## [0.3.11] - 2026-02-03

### Added
- **Entity Change History with Hibernate Envers**
  - **Full Audit Trail**: Track all changes to Tasks, Bug Reports, Pitches, and Test Cases
  - **Selective Field Auditing**: Only audit important fields (status, priority, severity, assignee, title, description, etc.)
  - **User Attribution**: Every change records who made it and when
  - **Computed Diffs**: Server-side computation of field changes between revisions
  - **History API**: RESTful endpoints (`GET /api/tasks/{id}/history`, etc.) with pagination
  - **Timeline UI**: Interactive dialog showing change history with expandable revision details
  - **Field Change Display**: Visual old → new value display with color-coded badges
  - **Internationalization**: Full i18n support (English/Persian) for history labels and field names
  - **Database**: Automatic audit table creation via Hibernate Envers (`*_AUD` tables)
  - **Unit Tests**: Comprehensive tests for AuditService with mocked AuditReader

- **Direct Project Association for Bug Reports**
  - **Kanban Support**: Bug reports can now be directly associated with projects
  - **Flexible Workflow**: Support both Shape Up (cycle-based) and Kanban (project-only) methodologies
  - **Database Migration**: Automatic migration to handle nullable cycle field in bug reports
  - **UI Enhancement**: Add Bug button relocated to the right side with view toggle

- **Enhanced Task Management**
  - **Task Assignee Fields**: Added assignee and pair assignee fields to Task entity with full auditing
  - **Improved UI**: Better assignee selector with clean dropdown and avatars for bug reports
  - **Inline Status Changes**: Enhanced bug report inline status/severity changes to match task patterns

- **Kanban Board Improvements**
  - **Column Visibility Control**: Show/hide individual columns to reduce scrolling
  - **Quick Actions**: Show/hide all columns and hide optional columns functionality
  - **Session Storage**: Column visibility state persists per session
  - **Visual Indicators**: Display count of hidden columns
  - **Essential Columns**: Preserve TODO, IN_PROGRESS, DONE columns in hide optional action
  - **Internationalization**: Full i18n support for English and Persian languages

- **Modern Password Reset Modal**
  - **Enhanced UX**: Replaced HTTP basic auth prompt with modern modal interface
  - **Better Security**: Improved password validation for user creation
  - **Bug Kanban Board**: New specialized Kanban board component for bug management

- **Enhanced Comments System**
  - **Bug Reports Integration**: Added Comments section to BugReportsPage for enhanced user feedback
  - **Comprehensive UI**: Full commenting functionality integrated across entity detail pages

### Fixed
- **Permission System Stability**
  - **Infinite Loop Prevention**: Fixed infinite loops in usePermission hook and PermissionGate
  - **React Error #310**: Resolved hook count changes between renders
  - **Stable Dependencies**: Proper useEffect dependency management for permission checks
  - **Request Deduplication**: Prevent race conditions in permission loading
  - **ADMIN Permission**: Fixed SYSTEM:MANAGE permission check issue for admin users

- **Database Query Improvements**
  - **Null Cycle Handling**: Fixed JPQL query for direct project association in bug reports
  - **LEFT JOIN Optimization**: Use LEFT JOIN for nullable relationships in bug report filters
  - **Lazy Loading**: Resolved LazyInitializationException in audit queries
  - **Comprehensive Logging**: Added detailed logging to bug report filter API for debugging

- **Bug Report Enhancement**
  - **Assignee Field Alignment**: Fixed frontend assigneeId to match backend field naming
  - **User to Person Migration**: Changed bug report assignee from User to Person entity
  - **Optimistic Updates**: Restored optimistic updates for better UX after fixing underlying issues

- **Project Type Conversion**
  - **Auto Cycle Creation**: Automatically create default cycle when converting from Shape Up to Kanban
  - **Smooth Migration**: Seamless project methodology transitions with proper data setup

- **Audit System Enhancements**
  - **Serializable Entity**: Updated AuditRevisionEntity to implement Serializable
  - **Custom Fields**: Define custom revision fields for better audit tracking
  - **Team Association**: Added proper auditing for team association in Pitch entity

### Technical Improvements
- **Code Quality**: Improved permission hook architecture with better state management
- **Database Consistency**: Enhanced soft delete behavior across all services
- **Frontend Stability**: Resolved React hooks violations and rendering issues
- **API Robustness**: Better error handling and logging throughout the application

## [0.3.10] - 2026-02-02

### Added
- **Commenting System with Reactions**
  - **Full-Stack Implementation**: Complete backend and frontend commenting system for tasks and bug reports
  - **Emoji Reactions**: Support for 8 emoji reactions (👍, 👎, ❤️, 😄, 😮, 😢, 🚀, 👀)
  - **Toggle Reactions**: Click to add/remove your reaction; see aggregated counts per emoji
  - **CRUD Operations**: Create, read, update, and delete comments with permission checks
  - **Edit Tracking**: Comments show "edited" badge when modified
  - **Author Controls**: Only comment authors can edit; authors and admins can delete
  - **Comment Counts**: Display comment count in task/bug report lists
  - **Database Design**: New `comments` and `comment_reactions` tables with triggers for auto-counting
  - **Comprehensive Tests**: Full unit test coverage for CommentService

- **RTL (Right-to-Left) Text Detection**
  - **Automatic Detection**: Detects Arabic, Farsi, Hebrew, and other RTL scripts
  - **Dynamic Styling**: Bug titles automatically switch to RTL when content is in RTL languages
  - **Unicode Support**: Full support for RTL Unicode ranges

- **Bug Report Project Context Requirement**
  - **Context Enforcement**: Disabled bug creation when "All Projects" is selected
  - **User Guidance**: Tooltip explains users must select a specific project
  - **UX Improvement**: Prevents bugs without proper project context

- **Comprehensive Soft Delete Functionality**
  - **Safe Deletion**: Records are marked as deleted rather than permanently removed
  - **Audit Trail**: Complete tracking with deletion timestamp and user information
  - **Data Recovery**: Deleted items can be restored if needed
  - **Entity Support**: Available for pitches, tasks, and test cases
  - **Role-Based Permissions**: Deletion permissions based on user roles (ADMIN, MANAGER, MEMBER)
  - **Frontend Integration**: User-friendly delete buttons with confirmation dialogs
  - **API Compatibility**: Existing endpoints work unchanged, deleted items automatically excluded
  - **Performance Optimized**: Dedicated database indexes for efficient soft delete queries

- **Discover GitHub App Installations**
  - Added `syncedInstallations` field to `GitHubBulkSyncResultDTO` for tracking synced installations
  - Enables syncing GitHub Apps installed directly on GitHub (outside ShipFlow UI)

### Fixed
- **GitHub App PKCS#1 Private Key Support**
  - Handle PKCS#1 format (`-----BEGIN RSA PRIVATE KEY-----`) for GitHub App private keys
  - Automatic conversion from PKCS#1 to PKCS#8 format for Java compatibility
  - Fixes authentication failures when using GitHub-generated private keys

- **Flyway Out-of-Order Migrations**
  - Enable `spring.flyway.out-of-order=true` for hotfix branch compatibility
  - Allows migration scripts with older version numbers from hotfix branches
  - Prevents `FlywayValidateException` during version merges

- **TypeScript Build Errors**
  - Fixed frontend TypeScript compilation errors
  - Ensures clean builds in CI/CD pipelines

- **Soft Delete Lazy Initialization Issues**
  - Fixed `LazyInitializationException` in PitchRiskHistory queries
  - Eagerly fetch `deletedBy` relationship in all risk history repository queries
  - Added `deletedBy` to `@JsonIgnoreProperties` to prevent serialization issues

- **Soft Delete Service Consistency**
  - Unified soft delete behavior across all services
  - Fixed edge cases where deleted items might appear in results

- **AI Test Generation Enhancement**
  - Include all Shape Up methodology fields in test generation context
  - Problem Statement, Solution, Rabbit Holes, Risks, No-Gos, Wireframe Links
  - More comprehensive test cases based on complete pitch information

- **AI Risk Analysis Enhancement**
  - Include all Shape Up methodology fields in risk analysis context
  - Better risk factor identification based on Problem Statement and Solution
  - Improved "unclear requirements" detection considering all pitch fields
  - More accurate AI insights with complete project context

- **Document Knowledge Ingestion**
  - Simplified document ingestion to use existing `ingestDocument` method
  - Generate synthetic document IDs for pitch documents without database records
  - Deterministic ID generation using pitch ID and content hash

## [0.3.9] - 2026-02-01

### Fixed
- **Power Automate Teams Integration - URL Double-Encoding Issue**
  - Fixed `401 AuthorizationFailed` error when sending notifications via Power Automate
  - Root cause: RestTemplate was double-encoding URL query parameters (`sp=%2F` became `sp=%252F`)
  - Solution: Use `URI.create()` instead of String URL to prevent double-encoding
  - Restored Adaptive Card format required by Power Automate Teams flows
  - Updated unit tests for URI-based API

### Added
- **GitHub App OAuth UI for Organization-Wide Integration**
  - Updated GitHubRepositoryManager to show both OAuth and Manual options
  - Added GitHub App status check and conditional UI rendering
  - Added organization connection, sync, and removal functionality
  - Updated githubService with OAuth methods (getAppStatus, initiateOAuth, etc.)
  - Added English and Persian translations for GitHub App UI
  - GitHub App section only shows when backend is configured

- **GitHub App i18n Messages**
  - Moved GitHub App OAuth messages from SQL to properties files
  - Added messages to `messages.properties` (English)
  - Added messages to `messages_fa.properties` (Persian)

## [0.3.8] - 2026-02-01

### Added
- **GitHub App OAuth Integration (Organization-Wide Access)**
  - **Two Integration Methods**: Users can now choose between GitHub App or Manual registration
    - **GitHub App** (Recommended): Single OAuth consent grants access to all organization repositories
    - **Manual Registration**: Per-repository setup for smaller projects or specific repos
  - **GitHub App Benefits**:
    - Sync 50+ repositories with a single authorization
    - Automatic webhook configuration for ALL repositories (no manual setup per repo)
    - New repositories automatically tracked when "All repositories" is selected
    - Short-lived tokens with automatic refresh for better security
  - **New Endpoints**:
    - `GET /api/github/app/status` - Check GitHub App configuration status
    - `POST /api/github/app/authorize` - Initiate OAuth consent flow
    - `GET /api/github/app/callback` - Handle OAuth callback from GitHub
    - `GET /api/github/app/installations` - List all GitHub App installations
    - `POST /api/github/app/sync-all` - Bulk sync repositories from all installations
    - `DELETE /api/github/app/installations/{id}` - Remove an installation
  - **Database Migration**: V62 adds `github_app_installations` table
  - **Configuration Variables**:
    - `GITHUB_APP_ID` - App ID from GitHub App settings
    - `GITHUB_APP_NAME` - App slug from URL
    - `GITHUB_APP_PRIVATE_KEY` - PEM private key for JWT authentication
    - `GITHUB_APP_CLIENT_ID` - OAuth Client ID
    - `GITHUB_APP_CLIENT_SECRET` - OAuth Client Secret
    - `GITHUB_APP_WEBHOOK_SECRET` - Webhook verification secret
  - **Documentation**: Comprehensive setup guide in `GITHUB_INTEGRATION_GUIDE.md`
    - Step-by-step instructions for creating GitHub App
    - Self-hosted deployment guide (each company creates their own GitHub App)
    - Troubleshooting section for common issues
  - **Testing**: Unit tests for `GitHubAppOAuthService`

- **Microsoft Teams Integration: Flow Type Support**
  - **Multiple Integration Methods**: Support for 3 flow types
    - `WEBHOOK`: Traditional Teams incoming webhooks
    - `POWER_AUTOMATE_POST`: Power Automate flows that post to channel
    - `POWER_AUTOMATE_THREAD`: Power Automate flows that create conversation threads
  - **Smart Flow Detection**: Automatic URL-based flow type detection for optimal payload formatting
  - **Enhanced Database Schema**: Added `flow_type` column to `teams_channel_config` with migration V20241217001
  - **Backend Enhancements**:
    - Created `FlowType` enum for type safety
    - Updated `TeamsIntegrationService` with flow-type-aware payload building
    - Enhanced error handling with flow-type-specific guidance
    - Updated DTOs and request classes to support flow type selection
  - **Frontend Improvements**:
    - Flow type dropdown selector in channel configuration UI
    - Enhanced setup guide with dual-path instructions (webhook vs Power Automate)
    - Updated channel table to display flow type with color-coded badges
    - Complete Farsi translations for all new features
  - **Documentation**:
    - Updated `TEAMS_INTEGRATION_GUIDE.md` with flow type explanations and upgrade guide
    - Added security considerations and FAQ section
    - Database migration notes for existing installations
  - **Testing**: Comprehensive test coverage including flow type validation and payload formatting tests

## [0.3.7] - 2026-02-01

### Fixed
- **Frontend API Configuration**
  - Fixed hardcoded localhost URLs in GitHub, Teams, and Slack service clients
  - Services now properly use environment variables or relative URLs for API base URL
  - Ensures correct API routing in both development and production environments
  - Fixes potential deployment issues where API calls would fail in production

## [0.3.6] - 2026-02-01

### Fixed
- **Critical: Read-Only Transaction Error in Risk History**
  - Fixed `ERROR: cannot execute INSERT in a read-only transaction` when saving pitch risk history
  - Added explicit `readOnly=false` to `@Transactional` annotations in `RiskAnalysisService`
  - Refactored `RiskHistoryService` to use `EntityManager` directly with `REQUIRES_NEW` propagation
  - Re-fetch Pitch entity within new transaction to avoid detached entity issues
  - Added HikariCP `connection-init-sql` to ensure connections default to read-write mode
  - Fixes risk analysis history tracking in production environments

## [0.3.4] - 2026-01-28

### Fixed
- **Production Flyway Validation Fix**
  - Added `spring.flyway.ignore-missing-migrations=true` to production configuration
  - Prevents Flyway validation errors for seed migrations that were moved to `db/seed`
  - Fixes: `FlywayValidateException: Detected applied migration not resolved locally: 10`
  - Required for production deployments that have seed migrations in `flyway_schema_history`

## [0.3.3] - 2026-01-28

### Fixed
- **CRITICAL: Separate Seed Data from Production** (Breaking Change)
  - **Problem**: Seed/demo data was being inserted into production databases via Flyway migrations
  - **Solution**: Moved 11 seed data migrations from `db/migration` to `db/seed` folder
  - **Dev**: Loads both `db/migration` (schema) + `db/seed` (data) via Flyway
  - **Prod**: Loads ONLY `db/migration` (schema) - no seed data
  - **Cleanup**: Added `scripts/cleanup-production-seed-data.sql` to remove existing seed data from production
  - **Breaking**: Production Flyway history will show "missing" migrations (V10, V11, V17, V18, V20, V21, V25, V27, V30, V47, V56)
  
- **Seed Data PostgreSQL Compatibility**
  - Added `OVERRIDING SYSTEM VALUE` clause to all INSERT statements with explicit IDs
  - Fixed V11, V20, V21, V25 seed data migrations for PostgreSQL compatibility
  - Fixes: `ERROR: cannot insert a non-DEFAULT value into column "id"` when inserting seed data

## [0.3.2] - 2026-01-28

### Fixed
- **PostgreSQL Migration Compatibility** (Production Critical)
  - Converted all MySQL-specific `AUTO_INCREMENT` syntax to SQL standard `GENERATED ALWAYS AS IDENTITY`
  - Removed MySQL-specific `ON UPDATE CURRENT_TIMESTAMP` clauses (not supported in PostgreSQL/H2)
  - Replaced `CLOB` data type with `TEXT` for PostgreSQL compatibility
  - Updated 14 migration files: V1, V3, V9, V12, V14, V15, V22, V23, V43, V44, V45, V54, V59, V60
  - **Impact**: Migrations now fully support both H2 (development) and PostgreSQL (production)
  - Fixes: `ERROR: syntax error at or near "AUTO_INCREMENT"` in production deployments

## [0.3.1] - 2026-01-27

### Fixed
- **Critical Database Migration Fixes** (Production Blocking)
  - **V59 Migration** (Pitch Risk History):
    - Fixed H2-incompatible inline INDEX syntax - separated into individual CREATE INDEX statements
    - Fixed TEXT/CLOB type mismatch in `PitchRiskHistory` entity causing schema validation errors
    - Updated entity to use `@Lob` annotation for proper CLOB mapping
  - **V60 Migration** (User Projects):
    - Replaced MySQL-specific `ON DUPLICATE KEY UPDATE` with H2-compatible `MERGE INTO` statement
    - Ensures data migration works correctly across different database environments
  - These fixes ensure application starts successfully with H2 database in all environments

## [0.3.0] - 2026-01-27

### Added
- **Pluggable Vector Store Architecture**: Complete refactoring to pluggable vector database system
  - **Core Architecture**:
    - Created `VectorStoreProvider` interface for all provider implementations
    - Implemented `VectorStoreProviderFactory` with Spring auto-discovery for automatic provider registration
    - Added `VectorStoreProviderType` enum supporting: in-memory, qdrant, chroma, milvus (future), pinecone (future), weaviate (future)
    - Created `VectorStoreProviderConfig` builder pattern for flexible, provider-agnostic configuration
    - Default vector dimension: 384 (matches all-MiniLM-L6-v2 embedding model)
  - **Provider Implementations**:
    - **InMemoryVectorStoreProvider**: Development/testing (non-persistent, no dependencies)
    - **QdrantVectorStoreProvider**: Production recommended - high-performance Rust-based vector DB with API key auth
    - **ChromaVectorStoreProvider**: Alternative option for simpler deployments
  - **Configuration System**:
    - Updated `application.properties` with `app.qa.vectorstore.*` configuration section
    - Dev profile defaults to `in-memory` (no external dependencies)
    - Prod profile defaults to `qdrant` with API key authentication
    - Docker Compose updated with Qdrant service (replaces ChromaDB)
  - **Testing**:
    - Created 6 new test classes covering the vector store plugin system:
      - `VectorStoreProviderTypeTest`: Enum validation and config parsing (10 tests)
      - `VectorStoreProviderConfigTest`: Configuration builder, defaults, and extra params (16 tests)
      - `VectorStoreProviderFactoryTest`: Factory auto-discovery and store creation (13 tests)
      - `InMemoryVectorStoreProviderTest`: In-memory provider tests (9 tests)
      - `QdrantVectorStoreProviderTest`: Qdrant provider validation tests (11 tests)
      - `ChromaVectorStoreProviderTest`: ChromaDB provider tests (8 tests)
    - Total: 67 new unit tests for vector store architecture, 100% pass rate
  - **Documentation**:
    - Updated `RAG_ARCHITECTURE.md` with pluggable vector store section
    - Updated `ENVIRONMENT_SETUP.md` with vector store configuration guide
    - Updated `README.md` to highlight Qdrant as production recommendation

- **LLM Plugin Architecture**: Complete refactoring to pluggable AI provider system
  - **Core Architecture**:
    - Created `LLMProvider` interface for all provider implementations
    - Implemented `LLMProviderFactory` with Spring auto-discovery for automatic provider registration
    - Added `LLMProviderType` enum supporting: ollama, runpod, openai, anthropic (future), google (future), azure-openai (future)
    - Created `LLMProviderConfig` builder pattern for flexible, provider-agnostic configuration
    - Replaced monolithic `RunPodChatModel` class with modular provider implementations
  - **Provider Implementations**:
    - **OllamaLLMProvider**: Local/self-hosted AI (privacy-first, no API costs)
    - **OpenAILLMProvider**: Production-grade ChatGPT integration (gpt-4o, gpt-4o-mini, gpt-4-turbo, gpt-3.5-turbo)
    - **RunPodLLMProvider**: Cloud GPU serverless compute with async job polling
  - **Configuration System**:
    - Updated `application.properties` with provider-specific sections (ollama, openai, runpod)
    - Added `application-dev.properties` configuration for local development (defaults to Ollama)
    - Created `.env.example` with all provider configuration templates
    - Updated Docker Compose files to support all three providers via environment variables
  - **Testing**:
    - Created 4 new test classes covering the LLM plugin system:
      - `LLMProviderConfigTest`: Configuration builder and extra params (8 tests)
      - `LLMProviderFactoryTest`: Factory auto-discovery and model creation (13 tests)
      - `LLMProviderTypeTest`: Enum validation and config parsing (7 tests)
      - `OllamaLLMProviderTest`, `OpenAILLMProviderTest`, `RunPodLLMProviderTest`: Provider-specific tests (22 tests)
    - Total: 53 new unit tests, 100% pass rate, 94% instruction coverage on LLM package
    - All tests passing: 1018 total, 0 failures
  - **Developer Experience**:
    - Enhanced `start-dev.sh` with provider-specific validation (checks Ollama only when AI_PROVIDER=ollama)
    - Added provider display names and descriptive error messages
    - Created comprehensive README in `backend/src/main/java/.../llm/README.md` with:
      - Architecture overview and diagrams
      - Step-by-step guide for adding new providers
      - Configuration examples and usage patterns
  - **Extensibility**:
    - Framework ready for future providers (Anthropic Claude, Google Gemini, Azure OpenAI)
    - Provider plugins auto-discovered via Spring's component scanning
    - No code changes needed to switch providers (environment variable only)

### Fixed
- **Circuit Breaker Monitor**: Fixed URL parameter handling
  - Changed from `/cycles/:id/circuit-breaker` to `/cycles/:cycleId/circuit-breaker`
  - Updated `useParams` hook to correctly parse `cycleId` parameter
  - Resolved 404 errors when navigating to circuit breaker page from cycle detail
- **AI Cache Controller**: Added missing `AIConfig` dependency injection
  - Injected `AIConfig` to access provider information
  - Added `/api/cache/ai-provider` endpoint to display current AI provider and model
  - Shows provider display name (e.g., "OpenAI ChatGPT", "Ollama (Local)", "RunPod (Cloud GPU)")
- **Circuit Breaker Service**: Fixed axios import to use centralized API client
  - Changed from direct `axios` import to `api` from `./api`
  - Ensures all API requests use consistent base URL and interceptors
  - Maintains authentication headers across all circuit breaker requests
- **Translation Interpolation**: Fixed string interpolation in English and Persian translations
  - Changed `{count}` and `{threshold}` to `{{count}}` and `{{threshold}}` (i18next syntax)
  - Fixed circuit breaker and cycle detail pages showing raw placeholder strings
- **Flyway Configuration**: Changed `spring.flyway.clean-disabled` to `true` in `application-dev.properties`
  - Prevents accidental database wipes during development restarts
  - Preserves sample data and work logs across application restarts
  - Developers can still manually clean database when needed

### Changed
- **AI Risk Analysis Logging**: Enhanced logging with provider and timing information
  - Added provider name and model to AI generation logs ("🤖 Generating AI insights using provider: openai (model: gpt-4o-mini)")
  - Added execution time tracking for AI requests ("✅ AI response received in 2345ms")
  - Improved debugging and performance monitoring capabilities
- **Cycle Risk Overview Component**: Enhanced AI insights rendering
  - Changed from plain list items to Markdown rendering for insights and recommendations
  - Supports bold, italic, code blocks, and formatting in AI-generated content
  - Improves readability of structured AI responses
- **Cycle Detail Navigation**: Added Circuit Breaker button to cycle header
  - Placed ⚡ icon button next to Hill Chart and Edit buttons
  - Improves discoverability of circuit breaker feature
  - Consistent with Shape Up methodology's safety valve concept
- **Competitors Comparison Page**: Updated AI features description
  - Highlights pluggable LLM architecture with provider choice (Ollama, OpenAI, RunPod)
  - Emphasizes "Privacy-first or production-ready—your choice"
  - Clarifies deployment flexibility (local, cloud, or GPU-accelerated)
- **Circuit Breaker Guide**: Added "Re-pitching Killed Work" section
  - Documents how to learn from killed pitches and re-pitch smarter
  - Provides step-by-step guide and example scenario
  - Includes Shape Up wisdom: "The best teams kill pitches early and re-pitch smarter, not harder"
  - Updated access instructions to reflect new navigation (button in cycle header vs. separate link)

### Development
- **Database Migration**: Added V56 with circuit breaker test data
  - Populates Cycle 4 pitches with realistic work logs
  - Demonstrates overflow detection (116%, 120%, 85%, 55%, 118% of appetite)
  - Enables testing of circuit breaker functionality with real data
  - Updates pitch statuses to reflect active development (IN_PROGRESS, STARTED)

- **Project Type System**: Support for both Kanban and Shape Up methodologies
  - **Backend Implementation**:
    - New `ProjectType` enum (SHAPE_UP, KANBAN) with database migration V55
    - Automatic "Continuous Flow" cycle creation for Kanban projects
    - `ProjectDTO` and `CreateProjectRequest` include projectType field
    - Backward compatibility: All existing projects default to SHAPE_UP
    - Comprehensive unit tests in `ProjectTypeTest.java` (5 tests, 100% pass rate)
  - **Frontend Implementation**:
    - Project type selection in create/edit project dialogs
    - `useProject` context with `isKanbanProject` computed property
    - Conditional navigation: Cycles menu hidden for Kanban projects
    - Automatic view switching: Kanban projects default to board view
  - **Kanban-Specific Features**:
    - Pitch/scope fields hidden in task/bug/testcase forms
    - Cycle and pitch filters hidden in list views (BacklogPage, WorkLogsPage, TestCasesPage, BugReportsPage)
    - Terminology changes: "Feature Tasks" vs "Pitch Tasks" based on project type
    - Kanban board enhancements: subtask creation, timer start functionality
  - **Project-Based Filtering**:
    - All pages filter data by currently selected project
    - "All Projects" selection shows data from all projects
    - Consistent filtering across BacklogPage, WorkLogsPage, TestCasesPage, BugReportsPage, MeetingList
  - **Documentation**:
    - Comprehensive architecture doc: `PROJECT_TYPE_ARCHITECTURE.md`
    - Updated README.md with project type feature comparison
    - Test coverage documentation and implementation summary
    - New comprehensive guide: `ProjectTypesGuide.tsx` explaining both modes
    - Updated landing page with dual mode feature highlight
    - Updated competitor comparison page with Kanban support
  - **UI Consistency & Internationalization**:
    - Dashboard hides cycle/pitch widgets for Kanban projects
    - Reports page shows appropriate message for Kanban (no cycle-based reports)
    - Documentation guides updated with project type disclaimers
    - Complete Farsi translations for dual mode features
    - Help & Guides page includes Project Types guide

- **Farsi (Persian) Language Support**: Comprehensive RTL internationalization
  - **Complete Translation Coverage**: 3,650+ translation keys in Persian (fa.json)
    - All UI components, forms, navigation, and messages fully translated
    - Dashboard widgets, reports, meetings, and QA sections localized
    - Chart labels, tooltips, and data visualizations in Farsi
  - **RTL Layout Support**: Full right-to-left layout implementation
    - Tailwind CSS logical properties (me-, ms-, start-, end-) throughout application
    - React Grid Layout configured for RTL with proper direction handling
    - Dynamic text direction based on language selection (ltr/rtl)
    - Bidirectional text rendering for mixed content
  - **Responsive Grid Layouts**: Dynamic width calculation for RTL compatibility
    - Container-aware grid sizing using useRef and resize listeners
    - Prevents widget overflow in RTL mode
    - Proper grid positioning calculations for both LTR and RTL
  - **Language Switching**: Seamless language toggle in user interface
    - Persistent language preference in localStorage
    - Automatic direction and font changes
    - No page reload required for language switch

- **Microsoft Teams Integration**: Full integration with Microsoft Teams for real-time notifications
  - **Backend Features**:
    - Database tables for Teams configuration, channel settings, and notification history (V54 migration)
    - `TeamsConfiguration` entity for tenant-level settings with webhook URL
    - `TeamsChannelConfig` entity for channel-specific notification preferences
    - `TeamsNotificationHistory` entity for audit logging
    - `TeamsIntegrationService` for sending notifications using Adaptive Card format
    - `TeamsIntegrationController` with REST endpoints for configuration management
    - Support for 8 notification types: task assigned/completed/blocked, pitch shaped, cycle started/cooldown, betting completed, sprint started
    - Channel-specific notification filtering and test notification functionality
    - Color-coded notification cards based on event type
    - **Test Coverage**: 17 comprehensive unit tests for `TeamsIntegrationService` with Mockito (100% pass rate)
  - **Frontend Features**:
    - Teams Integration settings page at `/integrations/teams`
    - Tenant configuration UI with webhook URL management
    - Channel-specific notification preference management with toggles
    - Test notification sending interface
    - Built-in setup guide with step-by-step instructions
    - Navigation integration in Administration → Integrations section
  - **API Endpoints**:
    - `POST /api/teams/configurations` - Create/update tenant configuration
    - `GET /api/teams/configurations` - List all configurations
    - `GET /api/teams/configurations/active` - Get active configuration
    - `DELETE /api/teams/configurations/{id}` - Delete configuration
    - `POST /api/teams/configurations/{id}/channels` - Configure channel notifications
    - `POST /api/teams/configurations/{id}/test` - Send test notification
    - `GET /api/teams/configurations/{id}/history` - Get notification history

- **Competitors Comparison Page**: New marketing page comparing ShipFlow with alternatives
  - Feature-by-feature comparison matrix with Linear, Asana, Monday.com, Jira, and Basecamp
  - 40+ features compared across 7 categories (Shape Up, Progress, AI, QA, Team, Integrations, Deployment)
  - Key differentiator cards highlighting ShipFlow's unique advantages
  - Individual competitor breakdown cards explaining when to choose each tool
  - Accessible via `/compare` route and linked from Landing page with "Compare to Alternatives" button
  - Professional design with responsive layout
  - Comparison summary also added to README.md for quick reference

- **Server-Side Search for Traceability Dropdowns**: Optimized performance for large datasets
  - Minimum 3-character search with 300ms debouncing to prevent API spam
  - GET `/api/tasks/search?q={query}` endpoint for task search by title/description
  - GET `/api/hill-chart/search?q={query}` endpoint for scope search by scope/description
  - Database-level LIKE queries with case-insensitive partial matching
  - Context-aware loading: pitch/cycle context loads scoped data, otherwise requires search
  - Custom `useDebounce` hook for frontend search optimization
  - Helpful UI messages: "Type to search", "Searching...", "Type at least 3 characters"
  - Max 50 results per search to maintain performance
  - Scales to millions of records via indexed searches
- **Traceability Relationships**: Optional links between tasks, bug reports, test cases, and scopes
  - Tasks can link to pitch and scope (hill chart point)
  - Bug reports can link to scope and related task
  - Test cases can link to scope and related task
  - All relationships optional to support technical debt/improvement work
  - Database migration V53 with nullable foreign keys
  - Comprehensive test coverage (22 unit tests)
  - Frontend dropdowns with search in BugReportModal and TestCaseFormPage
- **Task Dependencies**: Lightweight dependency tracking system for identifying blockers
  - Three dependency types: BLOCKS, DEPENDS_ON, RELATED_TO
  - Automatic circular dependency detection using DFS algorithm
  - Visual blocker indicators in task lists showing blocked task count
  - **Enhanced blocker tooltips**: Hover over blocker badge to see up to 3 blocker task names (with "... and X more" for additional)
  - **Blocking indicators**: Green shield badge showing how many tasks this task is blocking
  - **Subtask indicators**: List badge showing subtask count with tooltip listing subtask titles
  - **Dependency filtering**: Filter backlog by "All Tasks", "Blocked Tasks", or "Blocking Tasks"
  - Dedicated dependency management section in task detail pages with improved UX
  - Quick Guide in dependency dialog explaining which type to select based on task status
  - Result preview showing what will happen when dependency is added
  - REST API endpoints for managing dependencies
  - Same-cycle validation to prevent cross-cycle dependencies
  - Comprehensive test coverage (unit and integration tests)
  - Database migration V52 for task_dependencies table

### Changed
- **Performance Optimization**: Replaced client-side filtering with server-side search
  - Before: Loaded 200+ items then filtered locally (400KB+ per dropdown)
  - After: 0-50 items loaded only when needed (0-100KB)
  - Dramatically improved performance for deployments with 1000+ scopes/tasks
- **Backlog View**: Now displays blocker badges (🔴 blocked) and blocking badges (🛡️ blocking) for all tasks
- **Task View Dialog**: Added dependency management section to the quick view dialog (eye icon) so users can add/remove dependencies without navigating away
- **Task List UX**: Blocker badge tooltip now shows actual task titles instead of just count
- **Backend**: Task DTOs now include children (subtasks) array for displaying subtask count and details

- **Configurable Risk Factor Weights**:
  - Risk calculation now uses configurable weights instead of fixed percentages
  - 4 risk factors with adjustable weights: Budget (default 25%), Bugs (default 30%), Scope (default 25%), Time (default 20%)
  - Weights must sum to 100% with real-time validation and visual feedback
  - 5 preset profiles for quick setup:
    - Balanced (25/30/25/20): Equal priority across all factors
    - Conservative (35/35/15/15): Emphasis on budget and quality
    - Aggressive (15/25/35/25): Focus on speed and scope completion
    - Quality-Focused (15/40/30/15): Maximum weight on bug severity
    - Time-Critical (20/25/20/35): Prioritize deadline pressure
  - New Organization Settings tab "Risk Weights" with slider controls and profile buttons
  - Backend refactoring: Split calculateRuleBasedRiskLevel into 4 separate factor methods
  - Each factor calculates 0-100 score, then weighted sum produces final risk
  - API endpoint: GET /api/admin/settings/risk-profiles returns all preset profiles
  - Database migration V51: Added risk_weights_json column to organization_settings table
  - RiskWeights DTO with validation: isValid() checks sum, normalize() adjusts to 100%
  - Updated PitchHealthService documentation to reflect configurable weights
  - Backend compilation verified with zero errors
  - Frontend TypeScript build successful with proper RiskProfile interface

- **Cycle Date Auto-Calculation with Role-Based Override**:
  - End dates automatically calculated from organization settings (default 6 weeks)
  - Configurable cycle length in Organization Settings (4-12 weeks supported)
  - Role-based override capability: ADMIN and PROJECT_MANAGER can set custom dates
  - Regular users (DEVELOPER, QA, PRODUCT) restricted to auto-calculated dates
  - Frontend toggle for privileged users to choose between auto or manual dates
  - Backend validation with AccessDeniedException for unauthorized overrides
  - Auto-calculation fallback to 6 weeks if configuration is invalid
  - Prevents configuration conflicts ensuring standardized planning horizons
  - Integration tests: 5 new tests covering auto-calculation and role-based access
  - Unit tests: 8 new tests for CycleService date calculation logic
  - Updated CreateCycleRequest DTO to make endDate optional
  - Documentation updates in README.md and inline code comments

- **Circuit Breaker - Shape Up Safety Valve**:
  - Automated overflow detection with configurable thresholds (default 80%, range 50-150%)
  - Real-time budget monitoring: tracks work logs against pitch appetite in hours
  - Color-coded severity indicators: blue (<80%), yellow (80-89%), orange (90-99%), red (≥100%)
  - Trigger circuit breaker mechanism: flag pitches for team discussion with reason documentation
  - Kill pitch capability: permanently cancel pitches with CIRCUIT_BREAKER status
  - Resolve circuit breaker workflow: clear flags and update status when scope is cut
  - Team notifications: dashboard alerts for all pitch stakeholders on trigger/kill events
  - CircuitBreakerDTO with 12 fields: appetite, hours spent, utilization %, overflow %, status
  - 5 REST endpoints: detect overflow, get triggered, trigger, kill, resolve
  - Integration with RiskAnalysisService: +50 risk points for circuit breaker status
  - Comprehensive help guide: `/help/circuit-breaker` with Shape Up principles
  - Frontend monitor page: `/cycles/:id/circuit-breaker` with threshold slider and action dialogs
  - Added V50 database migration for 3 new Pitch fields: isCircuitBreakerTriggered, circuitBreakerReason, circuitBreakerDate
  - Full test coverage: CircuitBreakerControllerIntegrationTest with 15 test cases

- **Anonymous Retrospective Submissions**:
  - Added `isAnonymous` boolean field to RetroItem entity for psychological safety
  - Checkbox option in retro board UI: "Post anonymously"
  - Author attribution hidden when `isAnonymous=true` (author field set to null)
  - Backend validation: CreateRetroItemRequest and RetroItemDTO updated
  - Frontend state management: per-column isAnonymous tracking
  - Database migration V49: `is_anonymous` column with index on RetroItem table
  - Updated RetrospectivesGuide.tsx with anonymous submission documentation
  - Test coverage: RetroControllerIntegrationTest with 3 anonymous-specific test cases

- **Navigation & UX Refinements**:
  - Added comprehensive project detail page with cycles list, teams, and statistics
  - Implemented search functionality across Projects, Teams, Retrospectives, and Pitch Board pages
  - Added sorting options to all list pages (by name, date, status, team, etc.)
  - Made project cards clickable to navigate to detailed project view
  - Standardized UI patterns: using full pages instead of modals for comprehensive data display
  - Enhanced user experience with consistent search and filter patterns across all list views

- **Automated Health Risk Detection**:
  - Enhanced automated health risk detection with weighted 4-factor scoring algorithm
  - Added configurable risk thresholds (30+ parameters) via Organization Settings
  - Implemented intelligent risk calculation: Budget (25%), Bugs (30%), Scope (25%), Time (20%)
  - Visual enhancements for critical items: 8px red borders, CRITICAL badges, pulse animations
  - Enhanced warning banners in Cycle Health Summary with gradient effects
  - Color-coded progress bars with badges for budget tracking
  - Added comprehensive test coverage for configurable thresholds (7 new test cases)
  
- **Configurable Risk Thresholds**:
  - **Budget Thresholds**: Warning at 80%, Overrun at 100%, Critical at 120% (customizable)
  - **Bug Count Thresholds**: Critical bugs (1/3/5), Major bugs (3/5), Open bugs (5/10/15) levels
  - **Scope Progress Thresholds**: Uphill max position, progress rate expectations, lag detection
  - **Time-based Thresholds**: Urgency at 3 days, Warning at 7 days, Concern at 14 days
  - **Schedule Variance**: Moderate gap at 15%, Significant gap at 30%
  - **Cycle Progress**: Midpoint (50%), Late phase (60%), Final quarter (75%)
  - **Stagnation Detection**: Scope stagnation (7 days), Peak stuck (5 days), No progress (7 days)
  - **Work Rate Indicators**: High hours threshold (15hrs/3days), High appetite usage (90%)
  - All thresholds customizable per organization with sensible defaults

- **Shape Up Pitch Enhancements**:
  - Added comprehensive Shape Up methodology fields to pitch creation and editing
  - Implemented 6 new fields: Problem Statement, Solution, Rabbit Holes, Risks, No-Gos, Wireframe Links
  - Created AI-powered pitch document extraction using RunPod/Mistral
  - Added automatic knowledge base indexing for pitch documents
  - Implemented 3-tab pitch creation dialog: Basic Info, Shape Up Details, Documents
  - Added document upload with drag-and-drop support during pitch creation
  - Enhanced pitch detail page with Shape Up Details card and inline editing
  - Added visual feedback for document extraction (green indicator with filename)
  - Implemented auto-tab switching after successful document extraction
  - Added support for multiple wireframe links (one per line)

- **Document Management**:
  - Added document download functionality with proper Content-Type headers
  - Implemented download endpoint: `GET /api/documents/{id}/download`
  - Added Download button in DocumentDropZone component
  - Support for downloading PDF, DOCX, DOC, TXT, and MD files
  - Files download as attachments with original filenames
  - Added document preview capability (view extracted text)
  - Display document metadata: filename, file size, file type, extraction status

### Changed
- **Database Schema**:
  - Added V48 migration for Shape Up fields (problem_statement, solution, rabbit_holes, risks, no_gos, wireframe_links)
  - Fixed H2 database compatibility in partial index syntax
  - Updated Pitch entity, PitchDTO, and CreatePitchRequest with Shape Up fields

- **AI Configuration**:

  - Enhanced PitchShapingExtractorService with structured JSON extraction prompt
  - Improved knowledge base integration for pitch documents

- **UX Improvements**:
  - Fixed Content-Type header for multipart/form-data uploads
  - Improved visual feedback with "Document Extracted" indicator
  - Auto-navigation to Shape Up tab after extraction
  - Enhanced wireframe links input with clear placeholder and helper text
  - Better document visibility with badges for extraction and indexing status

### Fixed

- **H2 SQL Syntax**: Removed WHERE clause from partial index for H2 compatibility
- **Document Visibility**: Added extractedDocumentName state to show uploaded document name
- **Tab Navigation**: Implemented activeTab state for controlled tab switching

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.2.1] - 2026-01-14

### Added
- **Branding & Icon System**:
  - Added high-quality application icon (2048x2048) for consistent branding
  - Generated multi-resolution favicons (16x16, 32x32, 48x48, 180x180, 192x192, 512x512)
  - Created PWA-ready web manifest with proper icon configuration
  - Updated logo across application: sidebar, login page, landing page, and README
  - Replaced text-based logos ("SF", "SU") with actual icon image

### Fixed
- **Build System**:
  - Fixed Lombok annotation processing compatibility with Java 21
  - Added explicit annotation processor path in Maven compiler plugin
  - Updated Lombok to version 1.18.36 for better Java 21 support
  - Resolved compilation errors with entity getter/setter methods
  
- **Database Migration**:
  - Fixed CyclePhase enum mismatch: changed "EXECUTION" to "BUILD" in V47 migration
  - Resolved Flyway checksum validation errors
  - Fixed Java/Maven version compatibility issues (enforced Java 17)

## [0.2.0] - 2026-01-14

### Fixed
  - Fixed H2 compatibility issues in screenshot seed data migration
  - Changed `INTERVAL '42 days'` to H2-compatible `DATEADD('DAY', 42, CURRENT_DATE)`
  - Corrected pitches table INSERT to use `appetite_days` instead of non-existent `appetite` column
  - Fixed PitchStatus enum value from `ACCEPTED` to `IN_PROGRESS`
  - Fixed FlywayRepair class package declaration

- **Authentication Token Storage**:
  - Fixed GitHub and Slack services using incorrect localStorage key
  - Changed from `'token'` to `'shipflow_token'` to match AuthContext
  - Resolved 401 Unauthorized errors on `/api/github/repositories` and `/api/slack/configurations`
  - Services now correctly retrieve JWT tokens for authenticated requests

### Removed
- **Navigation Cleanup**:
  - Removed "Help" menu section from sidebar navigation (keyboard shortcuts moved to future release)
  - Removed "Seed Hill Chart Data" button from User Management page (development-only feature)

### Improved
- **Navigation Organization**:
  - Reorganized Administration section with better grouping
  - Created "User & Access" collapsible group containing User Management and Permissions
  - Separated Organization Settings as standalone item for better visibility
  - Maintained Integrations group (Slack, GitHub) under Administration

### Added

- **Help & Guides System**:
  - **Help Center Hub** (`/help`):
    - Comprehensive help center landing page with 8 guide categories
    - Guide cards with icons, descriptions, and color coding
    - Quick access links with keyboard shortcuts displayed
    - Responsive grid layout for guide navigation
  - **Interactive Guide Pages**:
    - **Getting Started Guide** (`/help/getting-started`): Introduction to ShipFlow, navigation, and core concepts
    - **Hill Charts Guide** (`/help/hill-charts`): Master hill chart visualization for progress tracking
    - **Betting Meeting Guide** (`/help/betting-meeting`): Step-by-step guide for effective betting meetings
    - **AI Risk Advisor Guide** (`/help/ai-risk-advisor`): Leverage AI-powered risk assessments
    - **Cycle Setup Guide** (`/help/cycle-setup`): Complete cycle creation and management walkthrough
    - **QA & Testing Guide** (`/help/qa-testing`): Manage test cases, AI test generation, and bug tracking
    - **Retrospectives Guide** (`/help/retrospectives`): Run effective retrospectives
    - **Reports & Dashboards Guide** (`/help/reports`): Visualize metrics and create custom dashboards
  - **Guide Features**:
    - Rich content with step-by-step instructions
    - Screenshots embedded in guides (15+ screenshots in `/public/guides/`)
    - Cross-linked related guides for easy navigation
    - Back to help center navigation on all guide pages
    - Organized sections with clear headings and best practices
  - **Navigation Integration**:
    - Added "Help & Guides" menu item in sidebar with BookOpen icon
    - Accessible via `/help` route
    - Integrated with application layout and navigation system

- **Keyboard Shortcuts System**:
  - **KeyboardShortcutsHelp Component**:
    - Modal dialog displaying all available keyboard shortcuts
    - Organized shortcut list with descriptions
    - Visual key chips showing keyboard combinations (⌘, Ctrl, Alt, ⇧)
    - Accessible interface with ARIA labels
    - Responsive hover effects for better UX
  - **useKeyboardShortcuts Hook**:
    - Custom React hook for managing keyboard shortcuts
    - Support for meta, ctrl, alt, and shift modifiers
    - Global event listener with cleanup
    - TypeScript interface for shortcut definitions
  - **Available Shortcuts**:
    - Quick navigation to common pages
    - Dashboard and cycle management shortcuts
    - Integration with QuickLinks component

- **Quick Links Component**:
  - Quick access widget for frequent actions
  - 8 pre-configured quick links with icons and colors:
    - New Cycle (⇧N)
    - Log Work (⇧W)
    - View Pitches (P)
    - Tasks
    - Run Reports
    - Current Cycle
    - QA Dashboard
    - Hill Chart
  - Keyboard shortcut hints displayed on each link
  - Smooth animations with Framer Motion
  - Tooltip descriptions for better UX
  - Color-coded cards for visual distinction

- **Slack Integration**:
  - **Backend Features**:
    - Database tables for Slack configuration, channel settings, and notification history
    - `SlackConfiguration` entity for workspace-level settings
    - `SlackChannelConfig` entity for channel-specific notification preferences
    - `SlackNotificationHistory` entity for audit logging
    - `SlackIntegrationService` for sending notifications and managing configuration
    - `SlackIntegrationController` with REST endpoints for configuration management
    - Integration with `DashboardNotificationService` for automatic Slack notifications
    - Support for 8 notification types: task assigned, task completed, task blocked, pitch shaped, cycle started, cycle cooldown, betting completed, sprint started
    - Channel-specific notification filtering
    - Test notification functionality
    - RestTemplate HTTP client configuration
  - **Frontend Features**:
    - Slack Integration settings page at `/slack`
    - Workspace configuration UI with webhook URL management
    - Channel-specific notification preference management
    - Test notification sending interface
    - Notification history viewing
    - Navigation integration with MessageSquare icon
    - TypeScript service with full type definitions
  - **Documentation**:
    - Comprehensive Slack integration guide
    - Setup instructions with screenshots
    - API documentation
    - Troubleshooting section
    - Security considerations
  - **Testing**:
    - Controller integration tests with MockMvc
    - Service unit tests with Mockito
    - 90%+ code coverage for Slack integration components
- **Role-Based Access Control (RBAC) System**:
  - **Backend Features**:
    - New `Permission` entity linking roles to resource actions
    - `ResourceType` enum: CYCLE, PITCH, BUG, REPORT, PROJECT, TEAM, USER, DASHBOARD, AI_FEATURES, SYSTEM
    - `PermissionType` enum: CREATE, READ, UPDATE, DELETE, EXECUTE, MANAGE, APPROVE
    - `PermissionService` for checking and managing permissions
    - `PermissionRepository` with optimized queries for permission lookups
    - `@RequirePermission` annotation for declarative permission checking
    - `PermissionAspect` AOP component for enforcing permissions
    - V44 migration: Creates permissions table and loads default role permissions
    - Default permissions for all roles (ADMIN, PROJECT_MANAGER, PRODUCT, DEVELOPER, QA)
    - Configuration property `app.security.rbac.enabled` to enable/disable RBAC
  - **Frontend Features**:
    - **Permission Management UI** (`/permissions`): Comprehensive interface for viewing and understanding RBAC
    - **Permission Matrix View**: Visual grid showing all roles vs. resources with abbreviated permissions
    - **Role Details View**: Detailed permissions for each role organized by resource type
    - **My Permissions View**: Personal permission dashboard for current user
    - **Search & Filter**: Search resources and filter by resource type
    - **Color-Coded Roles**: Visual distinction between different roles (ADMIN=Red, PM=Blue, etc.)
    - **Permission Service**: TypeScript service for frontend permission operations
    - **Responsive Design**: Mobile-friendly permission management interface
    - **Access Control**: Non-admin users can only view their own permissions
  - **API Endpoints**:
    - `GET /api/permissions/current-user`: Get current user's permissions
    - `GET /api/permissions/role/{role}`: Get permissions for a role (admin only)
    - `GET /api/permissions/resource/{resourceType}`: Get permissions for a resource (admin only)
  - **Documentation**:
    - Comprehensive RBAC_GUIDE.md with architecture, usage, and best practices
    - PERMISSION_MANAGEMENT_UI_GUIDE.md for frontend UI documentation
    - Permission matrix for all roles and resources
    - Migration guide from legacy system
    - Future enhancement roadmap
  - **Testing**:
    - 20+ unit tests for PermissionService (100% coverage)
    - Graceful degradation when permissions table doesn't exist (test mode)
    - Backward compatibility with @PreAuthorize annotations
  - **Security**:
    - Fine-grained permissions per resource type and action
    - Layered security with both Spring Security and RBAC checks
    - Protection for all major controllers (Cycle, Pitch, User, etc.)
    - Extensible design for future custom permissions

### Fixed
- **H2 Database Compatibility for GitHub Integration**:
  - Fixed V43 migration SQL syntax for H2 database compatibility
  - Changed `TEXT` column type to `CLOB` in migration files
  - Changed `UNIQUE KEY` syntax to `CONSTRAINT ... UNIQUE` syntax
  - Removed incompatible `INDEX` creation statements
  - Updated GitHub entity annotations to use `@Lob` instead of `columnDefinition = "TEXT"`
  - Entities updated: `GitHubCommit`, `GitHubPullRequest`, `GitHubWebhookEvent`
  - Migration V43 now successfully executes on H2 in-memory database

### Added
- **Development Environment Improvements**:
  - Added `.env` file configuration support for AI providers
  - Set Ollama as default/recommended AI provider for local development
  - Updated documentation to prioritize Ollama over RunPod for easier setup
  - No API keys required for local development with Ollama

- **Organization Settings - Colors & Bug Configuration**:
  - **Backend Features**:
    - New `colors_json` TEXT column for appetite/actual hour color customization
    - New `bug_statuses_json` TEXT column for bug workflow statuses
    - New `severity_levels_json` TEXT column for bug priority levels
    - V41 migration: Complete organization settings table with new columns
    - V42 migration: Backward compatibility for existing installations
    - JSON serialization/deserialization in `OrganizationSettingsService`
    - Default configurations: 4 colors, 5 bug statuses, 4 severity levels
    - Explicit `@Column(name="snake_case")` annotations for H2 database compatibility
  - **Frontend Features**:
    - New "Colors" tab in Organization Settings with HTML5 color pickers
    - New "Bug Config" tab displaying bug statuses and severity levels
    - `ColorSettings` interface: appetiteHours, actualHours, overBudget, underBudget
    - `BugStatusConfig` interface: name, description, color, isActive, order, isClosed
    - `SeverityLevelConfig` interface: name, description, color, isActive, order, priority
    - Real-time color preview with hex codes
  - **Default Configurations**:
    - **Colors**: `appetiteHours` (Blue #3B82F6), `actualHours` (Green #10B981), `overBudget` (Red #EF4444), `underBudget` (Green #22C55E)
    - **Bug Statuses**: NEW, IN_PROGRESS, FIXED, VERIFIED, WONT_FIX
    - **Severity Levels**: CRITICAL, HIGH, MEDIUM, LOW
  - **Database Compatibility**:
    - Fixed H2 column naming issue with explicit JPA annotations
    - Verified with 34/34 tests passing
    - Successfully applied all 36 migrations (v1 → v42)

- **Custom Dashboards - Smart Context Filter Toggle**:
  - **Backend Features**:
    - New `user_context_filter` boolean column on `custom_dashboards` table (V39 migration)
    - `CustomDashboardService.toggleUserContextFilter()` method for toggling filter state
    - New endpoint: `PUT /api/dashboards/custom/{id}/toggle-context-filter`
    - Intelligent defaults: Developer/QA templates default to personal context, Executive/Manager templates default to organization-wide
    - Stateful toggle persisted per dashboard in database
  - **Frontend Features**:
    - Toggle switch with Filter icon in dashboard header
    - Shows "Personal" vs "Organization-Wide" label based on state
    - Automatic widget data refresh when toggled
    - Success messages indicating current filter mode
  - **Data Filtering**:
    - **Personal Context Mode**: Filters tasks to user's assignments, teams to user's memberships
    - **Organization-Wide Mode**: Shows all data across the organization
    - Client-side filtering using current user from localStorage
    - Supports TASK_LIST, TEAM_STATS, CYCLE_SUMMARY, PITCH_LIST data sources
  - **User Experience**:
    - Developers/QA see their own data by default with option to view organization-wide
    - Executives/Managers see organization-wide data by default with option to view personal context
    - Toggle state persists across sessions per dashboard

- **Dashboard Widget Improvements**:
  - **Table Widget Enhancements**:
    - Fixed sticky header scrolling issue with proper z-index layering
    - Added solid background to prevent data overlap during scroll
    - Improved header visibility with `bg-background` and `z-10` styling
  - **QA Dashboard Template Fixes** (V40 migration):
    - Fixed invalid widget filters (removed non-existent "QA" category and "overdue" field)
    - Updated widget configurations:
      - "Blocked Tasks": Shows tasks with `status = BLOCKED`
      - "High Priority Tasks": Shows tasks with `priority = HIGH`
      - "In Progress Tasks": Shows tasks with `status = IN_PROGRESS`
      - "Recently Completed": Shows tasks with `status = DONE`
    - Increased page size from 5 to 10 for better data visibility
    - All widgets now display data correctly in both personal and organization-wide modes

- **Reports Module - Comprehensive Analytics and Reporting**:
  - **Backend Features**:
    - `EnhancedCycleReportDTO` with comprehensive metrics including risk distribution
    - `RiskDistributionDTO` for risk analysis aggregation (LOW/MEDIUM/HIGH/CRITICAL counts)
    - `ReportService.getEnhancedCycleReport()` method for complete cycle analytics
    - `ReportService.calculateRiskDistribution()` integrating with RiskAnalysisService
    - New endpoint: `GET /api/reports/cycle/{cycleId}/enhanced` for enhanced reports
    - Pitch metrics: total, completed, in-progress, not-started counts
    - Hours analysis: appetite vs actual with variance calculations
    - Efficiency ratios: (actual/appetite) × 100
    - Team member statistics: total, average, max, min hours per member
    - Top performers identification (members with ≥6h/day avg and above-average hours)
    - Over-budget pitches flagging
    - Out-of-scope work (tasks) tracking with estimate vs actual hours
  - **Risk Distribution Analysis**:
    - LOW/MEDIUM/HIGH/CRITICAL risk level counts
    - Average, max, and min risk scores across all pitches
    - Integration with fast rule-based risk analysis for performance
    - Risk score calculations (0-100 scale)
  - **Frontend Features**:
    - Enhanced Reports page with comprehensive UI overhaul
    - Risk Distribution pie chart with color-coded segments
    - Variance Analysis section showing over/under budget metrics
    - Top Performers highlight cards
    - Over-Budget Pitches warning section
    - Appetite vs Actual hours bar chart (side-by-side comparison)
    - Pitch Status Distribution pie chart
    - Hours by Team Member horizontal bar chart
    - Summary statistics cards with 6 key metrics
    - Detailed pitch reports table with variance indicators
    - Member work summary table with role badges
    - Responsive layout optimized for all screen sizes
  - **Export Functionality**:
    - PDF export with all enhanced metrics (backward compatible)
    - CSV export with all enhanced metrics (backward compatible)
    - Automatic filenames: `cycle_report_{cycleId}.pdf/csv`
  - **Performance Optimizations**:
    - Uses fast rule-based risk analysis (not AI) for quick report generation
    - Leverages AICacheService for risk calculation caching
    - Batch processing of pitch and member calculations
    - Optimized database queries with minimal round trips
  - **Test Coverage**:
    - `ReportServiceTest`: 95%+ coverage with comprehensive unit tests
    - `ReportControllerIntegrationTest`: 100% endpoint coverage
    - Tests cover: risk distribution, variance analysis, top performers, empty cycles
    - Integration tests validate JSON responses and export functionality
  - **Documentation**:
    - API examples with sample responses
    - Usage guide for stakeholders and developers
    - Architecture documentation
    - Performance and security considerations

- **Health Overview - Automated Risk Detection**: Comprehensive risk analysis system for pitch health monitoring
  - **Backend Features**:
    - Automated risk level calculation based on multiple factors (bugs, scope completion, budget, timeline)
    - Bug count analysis: Critical/blocker bugs add significant risk scores
    - Scope completion tracking via Hill Chart positions to detect stagnant work
    - Work hours analysis comparing budget usage vs timeline progress
    - Risk trend indicators (IMPROVING, STABLE, WORSENING) based on recent changes
    - Enhanced `PitchHealthService.calculateRuleBasedRiskLevel()` with comprehensive scoring
    - New `PitchHealthService.calculateRiskTrend()` method analyzing last 3-7 days of activity
    - Risk scoring thresholds: CRITICAL (≥70), HIGH (≥50), MEDIUM (≥25), LOW (<25)
  - **Risk Detection Rules**:
    - **Critical Bugs**: 3+ critical/blocker bugs = +35 points, 1+ = +20 points
    - **Open Bugs**: >10 open bugs with <7 days = +15 points
    - **Budget Overruns**: >120% = +40 points, >100% = +25 points, >80% = +10 points
    - **Stagnant Scopes**: Scopes unchanged for 7+ days in uphill phase = +10-30 points
    - **Timeline Pressure**: <3 days remaining without testing/done status = +30 points
    - **Behind Schedule**: Time progress exceeding work progress by 30% = +30 points
  - **Trend Analysis**:
    - Recent critical bugs (last 3 days) trigger WORSENING trend
    - Hill chart updates (last 7 days) trigger IMPROVING trend
    - Accelerating budget burn (>15 hours in 3 days while >90% budget) = WORSENING
    - No progress with <14 days remaining = WORSENING
  - **Frontend Features**:
    - Priority sorting: Pitches automatically sorted by risk level (CRITICAL → HIGH → MEDIUM → LOW)
    - Pulsing animations on CRITICAL and HIGH risk items for immediate attention
    - Dynamic border widths: Critical (6px), High (5px), Medium/Low (4px)
    - Shadow effects with red glow on critical pitches
    - Alert banner showing count of critical pitches requiring attention
    - Risk trend badges with directional icons (↓ green, ↑ red, − gray)
    - URGENT badge on critical pitches with pulsing animation
    - Days-left badges when ≤3 days remaining
    - Enhanced stat cards with hover effects and time-sensitive coloring
    - Improved visual hierarchy emphasizing critical items
  - **UI/UX Improvements**:
    - Critical pitch stat card pulses and shows "Needs attention!" label
    - Days-left counter turns orange when ≤7 days
    - Smooth transitions and animations for better user feedback
    - Tooltips explaining risk trends and status indicators
  - **Test Coverage**:
    - 14 unit tests in `PitchHealthServiceTest` covering all risk scenarios
    - 15 integration tests in `PitchHealthControllerIntegrationTest`
    - Tests verify bug detection, budget analysis, scope tracking, and trend calculation
    - Tests cover healthy, at-risk, and critical pitch scenarios
  - **API Endpoints**: Existing endpoints enhanced with new risk data
    - `GET /api/health/pitch/{pitchId}` - Returns risk level, color, and trend
    - `GET /api/health/cycle/{cycleId}` - Aggregated health with risk breakdown
    - `GET /api/health/active-cycles` - All active cycles with risk metrics

  - **Test Coverage**:
    - `CustomDashboardServiceTest`: Added 5 new tests for user context filter toggle functionality
    - Tests cover: toggle from false to true, toggle from true to false, toggle from null, not found, unauthorized access
    - Total dashboard service test coverage: 13 tests (8 scope tests + 5 context filter tests), 100% pass rate
    - All integration tests passing with comprehensive coverage across modules
  
  - **Documentation**:
    - Documented smart context filter toggle usage and behavior
    - Added filter operators reference and best practices
    - Included API endpoints reference for developers
    - Migration history (V38, V39, V40) documented

## [0.1.0] - 2026-01-10

### Added
- **Meeting Module Enhancements**: Comprehensive improvements to meeting management
  - **Backend Features**:
    - Server-side pagination with configurable page size and sorting
    - Advanced filtering by type, date range, DOR/DOD readiness status, pitch, cycle, and project
    - Dynamic Specification-based queries for flexible filtering
    - New MeetingAction entity for tracking action items with status, assignments, and due dates
    - Retrospective linking for meetings
    - Decisions and attendees text fields
    - Database migration V35 with meeting_actions table and enhanced meeting fields
  - **API Endpoints**:
    - `GET /api/meetings/paginated` - Paginated meetings with DESC sort by default
    - `GET /api/meetings/filter` - Advanced filtering with multiple criteria
  - **Frontend Features**:
    - Collapsible filter panel with type selection, date range pickers, and status toggles
    - Pagination controls with page size selector (10, 20, 50 items per page)
    - Enhanced meeting dialog (max-w-3xl) with retrospective selector
    - Decisions and attendees fields
    - Dynamic action items manager with add/update/remove capabilities
    - Person assignment for action items with status tracking (OPEN, IN_PROGRESS, COMPLETED, CANCELLED)
    - Due date picker for action items
  - **Test Coverage**:
    - 16 unit tests in MeetingServiceTest (up from 8)
    - 15 integration tests in MeetingControllerIntegrationTest (up from 6)
    - Tests cover pagination, filtering, action items, retrospective linking, and error validation

### Fixed
- **Exception Handling**: BadRequestException now correctly returns 400 status instead of 500
  - Added explicit handler in GlobalExceptionHandler for BadRequestException
  - Prevents RuntimeException handler from catching BadRequestException
  - WorkLogTimer validation errors now return proper HTTP 400 responses
  - All 525 backend tests now pass
  - **Test Coverage**:
    - 16 unit tests in MeetingServiceTest (up from 8)
    - 15 integration tests in MeetingControllerIntegrationTest (up from 6)
    - Tests cover pagination, filtering, action items, retrospective linking, and error validation

- **Sub-task Hierarchy**: Tasks can now have parent-child relationships for better organization
  - Database migration V33 adds self-referencing `parent_task_id` column with CASCADE delete
  - Backend support for creating, updating, and querying hierarchical tasks
  - Circular reference prevention (tasks cannot be their own ancestor)
  - New REST endpoints:
    - `GET /api/tasks/{id}/subtasks` - Get direct children of a task
    - `GET /api/tasks/cycle/{cycleId}/roots` - Get root-level tasks (no parent)
    - `GET /api/tasks/cycle/{cycleId}/tree` - Get complete task tree with nested children
  - Comprehensive unit tests (10/10 passing) for hierarchy operations
  - **Frontend UI Features**:
    - Parent task selector in create/edit dialog
    - "Add Sub-task" button on each task row for quick sub-task creation
    - Visual indentation and arrow icon for sub-tasks
    - Display of parent task title below sub-task name
    - Tasks with same parent grouped visually

- **Task-based Time Logging**: Work logs can now be associated with Tasks in addition to Pitches
  - Manual time entry for tasks
  - Toggle between Pitch and Task when logging time
  - Backend API support for task-based work logs
  - Updated work log entities, DTOs, and services
  - Database migration V32 to support optional task references
  - Validation to ensure either pitchId or taskId is provided (but not both)
  - Frontend UI with toggle buttons for selecting Pitch or Task
  - Work log table displays both pitch and task information with badges
  - Edit dialog supports switching between pitch and task
  - Comprehensive unit tests (12/12 passing) for work log operations

- **Timer Integration for Time Tracking**: Added timer-based time tracking alongside manual entry
  - Database migration V34 for work_log_timers table
  - Backend REST API for timer operations:
    - `POST /api/timers/start` - Start timer for pitch or task
    - `POST /api/timers/stop` - Stop timer and create work log entry
    - `GET /api/timers/active` - Get currently running timer
    - `DELETE /api/timers/cancel` - Cancel timer without logging
  - Timer Service with business logic:
    - Automatic time rounding to nearest 0.25 hours (15 minutes)
    - One active timer per user enforcement
    - Elapsed time calculation with real-time updates
    - Quarter-hour rounding on timer stop
  - Frontend Timer Widget (floating card):
    - Real-time elapsed time display (HH:MM:SS format)
    - Shows associated pitch/task and note
    - Stop & Log button with confirmation dialog
    - Cancel button to discard timer
    - Automatically appears when timer is running
  - Timer Integration in My Work Logs page:
    - "Start Timer" button alongside manual entry form
    - Auto-reloads work logs when timer stopped
    - Uses same pitch/task selector as manual entry
  - Comprehensive testing:
    - Backend unit tests: 11/11 passing (WorkLogTimerServiceTest)
    - Backend integration tests: 9/9 passing (WorkLogTimerControllerIntegrationTest)
    - Total timer tests: 20/20 passing

### Testing Summary
- **Backend Tests**: 42 tests passing across all new features
  - Task Hierarchy: 10/10 tests
  - Task-based Work Logs: 12/12 tests
  - Timer Service: 11/11 tests
  - Timer Controller Integration: 9/9 tests
- **Frontend Tests**: 106 tests passing
  - taskService: 19/19 tests (including subtask hierarchy: getSubTasks, getRootTasks, getTaskTree)
  - workLogService: Tests for work log CRUD operations
  - pitchService: Tests for pitch management
  - Other services and components
- **Test Coverage**: Service layer, repository layer, REST endpoints, and error scenarios

### Design Decisions
- **Dual Time Logging**: Both manual entry AND timer integration for maximum flexibility
- **Timer Rounding**: Automatic rounding to 0.25 hours (15-minute increments) for consistency
- **Single Active Timer**: Only one timer per user at a time to prevent accidental double-tracking
- **Seamless Integration**: Timer and manual entry share same UI/UX for pitch/task selection
- **Dashboard Customization**: Users can now customize which widgets appear on their dashboard and in what order
  - Widget visibility toggle
  - Configurable display order with bulk update support
  - Default widgets: Stats Cards, Quick Links, Active Cycles, Recent Pitches, Hill Chart, Recent Activity, Risk Overview
  - Reset to defaults functionality
- **Notification System**: Real-time notifications for important events
  - NotificationCenter component in header with unread badge
  - Notification types: Overdue Tasks, Blocked Tasks, Cycle Deadlines, Stalled Hill Charts
  - Severity levels: INFO, WARNING, ERROR, CRITICAL
  - Click-to-navigate to related entities
  - Mark as read, delete, and mark all as read actions
  - Auto-poll for new notifications every 30 seconds
  - Automated daily generation at 8 AM
  - Automatic cleanup of old notifications (30 days)
- Initial release of ShipFlow - Modern project management application implementing the Shape Up methodology
- **Core Features**:
  - Cycles: 6-week development cycles with betting table
  - Pitches: Shape work with appetite, problem definition, and solution
  - Hill Charts: Visual progress tracking with drag-and-drop dots
  - Tasks: Independent work management during cycles with categorization (Pitch Scope vs. Debt & Improvements)
  - Retrospectives: Team retros with voting and merging capabilities
  - Projects & Teams: Organization-wide project and team management
  - Work Logs & Meetings: Time tracking and meeting documentation
  - Health Dashboard: Project health metrics and risk insights
  
- **AI-Powered Features**:
  - Q&A System: RAG-based knowledge retrieval from project documents with smart relevance filtering, source citation tracking, and conversation memory
  - Test Case Generation: AI-assisted test case generation with type-specific prompts and quality validation
  - Query Decomposition: Handles complex multi-part questions
  - Active Learning: Continuous quality improvement from user feedback
  - LLM Response Caching: 40-60% cost reduction with Redis support
  - Prompt Compression: 10-20% token reduction
  - Content Guardrails: Production safety with toxic content and bias detection
  - Document Processing: Support for PDF, DOCX, DOC, TXT, MD files with automatic text extraction
  
- **User Experience**:
  - WCAG 2.1 AA compliant accessibility (88/100 score)
  - Fully responsive mobile design with touch-friendly 44px minimum touch targets
  - Keyboard shortcuts for navigation and quick actions (press `?` to view all)
  - Page transitions and animated components
  - Breadcrumb navigation
  - Enhanced empty states with illustrations
  - Dark/light theme support
  
- **Backend Architecture**:
  - Spring Boot REST API with comprehensive Swagger documentation
  - PostgreSQL database with Flyway migrations
  - Redis support for distributed caching
  - ChromaDB integration for vector storage
  - Security features: JWT authentication, malicious request filtering, CORS protection
  - Comprehensive test coverage with JUnit and integration tests
  
- **Frontend Architecture**:
  - React with TypeScript and Vite
  - shadcn/ui component library (Radix UI primitives with Tailwind CSS)
  - Framer Motion for animations
  - React Query for data fetching
  - Comprehensive form validation and error handling
  
- **DevOps & Configuration**:
  - Docker and Docker Compose support
  - Ollama integration for local LLM inference
  - Redis configuration for production caching
  - Environment-based configuration (dev/prod profiles)
  - Health checks and monitoring endpoints

### Security
- Malicious request detection and blocking (Log4Shell, XSS, SQL Injection, Path Traversal)
- Header injection attack prevention
- JWT-based authentication
- CORS configuration
- Security document filtering for access control
