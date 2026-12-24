package com.github.farzadsedaghatbin.shipflow.config;

import com.github.farzadsedaghatbin.shipflow.dto.feedback.RiskFeedbackDTO.FeedbackRating;
import com.github.farzadsedaghatbin.shipflow.entity.*;
import com.github.farzadsedaghatbin.shipflow.entity.enums.*;
import com.github.farzadsedaghatbin.shipflow.repository.*;
import com.github.farzadsedaghatbin.shipflow.service.storage.StorageProviderType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds realistic 2026 demo data showcasing ShipFlow features.
 *
 * <p>Demo credentials: admin / admin123 (created by DefaultAdminInitializer)
 *
 * <p>Projects: - Mobile Banking App (Shape Up) - DevOps Platform (Kanban)
 *
 * <p>Demo users: admin / admin123 — ADMIN sara / demo123 — MANAGER ali / demo123 — MEMBER mina /
 * demo123 — MEMBER viewer / demo123 — READONLY
 */
@Component
@RequiredArgsConstructor
@Slf4j
@Order(2) // Run after DefaultAdminInitializer (Order=1)
@ConditionalOnProperty(name = "app.sample-data.enabled", havingValue = "true")
public class SampleDataInitializer implements CommandLineRunner {

  private final ProjectRepository projectRepository;
  private final CycleRepository cycleRepository;
  private final TeamRepository teamRepository;
  private final TeamAssignmentRepository teamAssignmentRepository;
  private final PitchRepository pitchRepository;
  private final com.github.farzadsedaghatbin.shipflow.repository.PitchTemplateRepository pitchTemplateRepository;
  private final WorkLogRepository workLogRepository;
  private final MeetingRepository meetingRepository;
  private final ProjectAgreementRepository projectAgreementRepository;
  private final EvidenceRepository evidenceRepository;
  private final UserRepository userRepository;
  private final com.github.farzadsedaghatbin.shipflow.repository.UserProjectRepository guestProjectRepository;
  private final PersonRepository personRepository;
  private final PasswordEncoder passwordEncoder;
  private final TaskRepository taskRepository;
  private final HillChartPointRepository hillChartPointRepository;
  private final ManualNoteRepository manualNoteRepository;
  private final CustomDashboardRepository customDashboardRepository;
  private final UserPreferenceRepository userPreferenceRepository;
  private final RiskFeedbackRepository riskFeedbackRepository;
  private final DashboardNotificationRepository dashboardNotificationRepository;
  private final InitiativeRepository initiativeRepository;
  private final EpicRepository epicRepository;
  private final com.github.farzadsedaghatbin.shipflow.repository.EpicDependencyRepository epicDependencyRepository;
  private final ReleaseRepository releaseRepository;
  private final WiseArchitectureAdviceRepository wiseArchitectureAdviceRepository;
  private final BugReportRepository bugReportRepository;
  private final TestCaseRepository testCaseRepository;
  private final RetrospectiveRepository retrospectiveRepository;
  private final RetroItemRepository retroItemRepository;
  private final SavedViewRepository savedViewRepository;
  private final ImportJobRepository importJobRepository;
  private final KnowledgeSourceRepository knowledgeSourceRepository;
  private final OrganizationSettingsRepository organizationSettingsRepository;
  private final IdentityProviderRepository identityProviderRepository;
  private final WorkflowAutomationRepository workflowAutomationRepository;
  private final WorkflowAutomationTemplateRepository workflowAutomationTemplateRepository;
  private final WikiSpaceRepository wikiSpaceRepository;
  private final WikiPageRepository wikiPageRepository;
  private final EntityWikiLinkRepository entityWikiLinkRepository;
  private final StorageConfigRepository storageConfigRepository;
  private final CommentRepository commentRepository;
  private final CustomFieldDefinitionRepository customFieldDefinitionRepository;
  private final CustomFieldValueRepository customFieldValueRepository;
  private final McpUsageLogRepository mcpUsageLogRepository;
  private final BettingSlotRepository bettingSlotRepository;
  private final WorkflowAutomationExecutionRepository workflowAutomationExecutionRepository;

  @Override
  @Transactional
  public void run(String... args) {
    // Always ensure a safe OrganizationSettings row exists (idempotent).
    seedOrganizationSettingsIfAbsent();

    // Always ensure a default LOCAL_FS StorageConfig row exists (idempotent).
    seedStorageConfigIfAbsent();

    // Deliberately NO seedLicenseFileIfAbsent() here, unlike the two singleton config
    // rows above: an absent `license_file` row is already the correct, safe default —
    // LicenseService treats "no row" as Community Edition (MISSING status), not an error
    // state that needs a placeholder. Seeding a fake commercial licence into demo data
    // (including the public shipflow.dev demo, which is not a real paying customer) would
    // misrepresent what a fresh self-hosted install actually looks like. See CLAUDE.md's
    // 2026-09-07 licensing Architectural Decisions Log entry.

    // Decide this BEFORE seeding anything: the Scrum demo creates cycles of its own, so a check
    // made afterwards sees them on a brand-new database and skips everything else. Projects are
    // counted too, so an install with real projects but no cycles yet is left alone.
    if (projectRepository.count() > 0 || cycleRepository.count() > 0) {
      // Back-fill the Scrum demo for installs seeded by a version that did not have it.
      seedScrumDemoProjectIfAbsent();
      log.info("Sample data already exists, skipping initialization");
      return;
    }

    log.info("Initializing 2026 sample data...");

    // ── Persons ──────────────────────────────────────────────────────────────
    Person saraPerson =
        createPerson(
            "Sara Hosseini",
            "sara@shipflow.dev",
            "Java, Spring Boot, Architecture, Leadership",
            null);
    Person aliPerson =
        createPerson(
            "Ali Rezaei", "ali@shipflow.dev", "Java, Spring Boot, PostgreSQL, Redis", null);
    Person minaPerson =
        createPerson(
            "Mina Ahmadi",
            "mina@shipflow.dev",
            "React, TypeScript, Tailwind CSS, Vite",
            null);
    Person viewerPerson =
        createPerson("View Only", "viewer@shipflow.dev", "Product Management", null);

    // ── Users ─────────────────────────────────────────────────────────────────
    createUser("sara", "demo123", UserRole.MANAGER, saraPerson);
    createUser("ali", "demo123", UserRole.MEMBER, aliPerson);
    createUser("mina", "demo123", UserRole.MEMBER, minaPerson);
    createUser("viewer", "demo123", UserRole.READONLY, viewerPerson);

    User adminUser = userRepository.findByUsername("admin").orElse(null);
    User saraUser = userRepository.findByUsername("sara").orElse(null);
    User aliUser = userRepository.findByUsername("ali").orElse(null);
    User minaUser = userRepository.findByUsername("mina").orElse(null);

    // Seeded here, after the demo users exist, so that 'sara' owns it and its tasks are assigned.
    seedScrumDemoProject(saraUser, aliPerson, minaPerson, saraPerson);

    // ── Projects ──────────────────────────────────────────────────────────────
    Project bankingProject =
        Project.builder()
            .name("Mobile Banking App")
            .projectKey("MBA")
            .description(
                "Consumer-facing mobile banking application — payments, biometric auth, "
                    + "spending analytics, and card management.")
            .color("#3B82F6")
            .projectType(ProjectType.SHAPE_UP)
            .owner(saraUser)
            .isActive(true)
            .enableRetrospectives(true)
            .createdAt(LocalDateTime.of(2026, 1, 5, 9, 0))
            .build();
    projectRepository.save(bankingProject);

    Project devopsProject =
        Project.builder()
            .name("DevOps Platform")
            .projectKey("DVP")
            .description(
                "Internal platform engineering — Kubernetes, CI/CD pipelines, observability, "
                    + "and infrastructure automation.")
            .color("#10B981")
            .projectType(ProjectType.KANBAN)
            .owner(aliUser)
            .isActive(true)
            .enableRetrospectives(false)
            .createdAt(LocalDateTime.of(2026, 1, 10, 9, 0))
            .build();
    projectRepository.save(devopsProject);

    // ── Cycles ────────────────────────────────────────────────────────────────
    // Shape Up — MBA cycles
    Cycle mbaActiveCycle =
        Cycle.builder()
            .project(bankingProject)
            .name("v2.0 — Payments Overhaul")
            .startDate(LocalDate.of(2026, 4, 1))
            .endDate(LocalDate.of(2026, 5, 15))
            .phase(CyclePhase.SHAPING_BUILDING)
            .isActive(true)
            .build();
    cycleRepository.save(mbaActiveCycle);

    Cycle mbaCompletedCycle =
        Cycle.builder()
            .project(bankingProject)
            .name("v1.5 — Biometric Authentication")
            .startDate(LocalDate.of(2026, 2, 1))
            .endDate(LocalDate.of(2026, 3, 14))
            .phase(CyclePhase.BETTING_COOLDOWN)
            .isActive(false)
            .build();
    cycleRepository.save(mbaCompletedCycle);

    // Kanban — Continuous Flow cycle (mirrors ProjectService.createDefaultKanbanCycle)
    Cycle kanbanCycle =
        Cycle.builder()
            .project(devopsProject)
            .name("Continuous Flow")
            .startDate(LocalDate.of(2026, 1, 10))
            .endDate(LocalDate.of(2099, 12, 31))
            .phase(CyclePhase.SHAPING_BUILDING)
            .isActive(true)
            .build();
    cycleRepository.save(kanbanCycle);

    // ── Roadmap: Initiatives, Epics, Releases ─────────────────────────────────
    createRoadmapData(bankingProject, devopsProject, saraUser, aliUser);

    // ── Teams ─────────────────────────────────────────────────────────────────
    Team paymentsTeam = Team.builder().name("Payments Team").build();
    teamRepository.save(paymentsTeam);

    Team authTeam = Team.builder().name("Auth Team").build();
    teamRepository.save(authTeam);

    // Active cycle team assignments
    createAssignment(aliPerson, paymentsTeam, TeamMemberRole.BACKEND, mbaActiveCycle.getStartDate(), null);
    createAssignment(minaPerson, paymentsTeam, TeamMemberRole.FRONTEND, mbaActiveCycle.getStartDate(), null);
    createAssignment(saraPerson, paymentsTeam, TeamMemberRole.TECH_LEAD, mbaActiveCycle.getStartDate(), null);

    // Explicit cycle–team assignments (cycle_teams join table — required for slot generation)
    mbaActiveCycle.getTeams().add(paymentsTeam);
    mbaActiveCycle.getTeams().add(authTeam);
    cycleRepository.save(mbaActiveCycle);
    mbaCompletedCycle.getTeams().add(authTeam);
    cycleRepository.save(mbaCompletedCycle);

    // Past cycle team assignments
    createAssignment(aliPerson, authTeam, TeamMemberRole.BACKEND,
        mbaCompletedCycle.getStartDate(), mbaCompletedCycle.getEndDate(), false);
    createAssignment(minaPerson, authTeam, TeamMemberRole.FRONTEND,
        mbaCompletedCycle.getStartDate(), mbaCompletedCycle.getEndDate(), false);
    createAssignment(saraPerson, authTeam, TeamMemberRole.TECH_LEAD,
        mbaCompletedCycle.getStartDate(), mbaCompletedCycle.getEndDate(), false);

    // ── Pitches — MBA (6 pitches across all stages) ───────────────────────────

    // In-cycle DONE pitches (completed cycle)
    Pitch biometricLogin =
        Pitch.builder()
            .title("Biometric Login Flow")
            .description(
                "Replace password-only login with Face ID / fingerprint as the primary auth "
                    + "method. Fallback to PIN. Integrates with iOS LocalAuthentication and "
                    + "Android BiometricPrompt APIs. Server-side: issue short-lived JWT on "
                    + "biometric success, revoke all sessions on device loss.")
            .appetiteDays(6)
            .cycle(mbaCompletedCycle)
            .team(authTeam)
            .status(PitchStatus.DONE)
            .createdAt(LocalDateTime.of(2026, 1, 20, 10, 0))
            .updatedAt(LocalDateTime.of(2026, 3, 10, 16, 0))
            .build();
    pitchRepository.save(biometricLogin);

    Pitch sessionOverhaul =
        Pitch.builder()
            .title("Session Management Overhaul")
            .description(
                "Introduce refresh-token rotation, per-device session listing, and "
                    + "remote logout. Users can see all active sessions (device, last seen, "
                    + "location) and revoke any individually. Prevents session fixation "
                    + "attacks and meets PCI-DSS session requirements.")
            .appetiteDays(4)
            .cycle(mbaCompletedCycle)
            .team(authTeam)
            .status(PitchStatus.DONE)
            .createdAt(LocalDateTime.of(2026, 1, 22, 11, 0))
            .updatedAt(LocalDateTime.of(2026, 3, 12, 14, 0))
            .build();
    pitchRepository.save(sessionOverhaul);

    // In-cycle active pitches (active cycle)
    Pitch instantTransfer =
        Pitch.builder()
            .title("Instant Transfer UI")
            .description(
                "End-to-end flow for instant bank transfers: beneficiary selection, "
                    + "IBAN validation, transfer amount with fee preview, OTP confirmation, "
                    + "and animated success/failure states. Connects to the existing "
                    + "PaymentService. Target: < 5 taps from dashboard to confirmed transfer.")
            .problemStatement(
                "Users currently need 8+ taps and two separate screens to send an instant "
                    + "transfer, and drop-off is highest at the beneficiary-selection step "
                    + "where there's no search or recent-recipients list.")
            .solution(
                "A single-flow transfer screen: beneficiary picker with search and recent "
                    + "recipients, inline IBAN validation, an amount field with live fee "
                    + "preview, OTP confirmation, and an animated success/failure state — all "
                    + "reachable in under 5 taps from the dashboard.")
            .rabbitHoles("- Do not redesign the beneficiary data model\n- Avoid building a new fee-calculation engine")
            .noGos("- No international transfers in this pitch\n- No changes to the OTP delivery provider")
            .risks("- Fee preview depends on PaymentService latency under load")
            .wireframeLinks("https://www.figma.com/file/demo1nstantTransferUI/Instant-Transfer-UI?node-id=12-345")
            .appetiteDays(6)
            .cycle(mbaActiveCycle)
            .team(paymentsTeam)
            .status(PitchStatus.IN_PROGRESS)
            .createdAt(LocalDateTime.of(2026, 3, 20, 9, 0))
            .updatedAt(LocalDateTime.now())
            .build();
    pitchRepository.save(instantTransfer);

    Pitch spendingAnalytics =
        Pitch.builder()
            .title("Spending Analytics Dashboard")
            .description(
                "Monthly and weekly spending breakdown by category (Food, Transport, "
                    + "Bills, Entertainment). Bar chart for last 6 months, donut chart for "
                    + "category split, biggest transactions list. Data derived from existing "
                    + "transaction history. No new backend APIs needed — derive from "
                    + "TransactionService.")
            .appetiteDays(4)
            .cycle(mbaActiveCycle)
            .team(paymentsTeam)
            .status(PitchStatus.STARTED)
            .createdAt(LocalDateTime.of(2026, 3, 22, 10, 0))
            .updatedAt(LocalDateTime.now())
            .build();
    pitchRepository.save(spendingAnalytics);

    // ── Betting Table slots ───────────────────────────────────────────────────
    createBettingSlots(mbaActiveCycle, paymentsTeam, authTeam, instantTransfer, spendingAnalytics);

    // Pre-cycle pitches (no cycle — in betting or shaping queue)
    Pitch cardFreeze =
        Pitch.builder()
            .title("Card Freeze & Unfreeze")
            .description(
                "One-tap card freeze from the card detail screen. Frozen cards reject all "
                    + "transactions at the network level. Unfreeze is equally instant. "
                    + "Append-only freeze_events table for audit. Push notification on "
                    + "freeze/unfreeze. Appetite: 2 days. No new DB tables needed — "
                    + "add frozen_at TIMESTAMPTZ nullable to cards table.")
            .appetiteDays(2)
            .status(PitchStatus.SHAPED)
            // Not yet bet on a cycle — SHAPED pitches sit in the betting pool with no cycle
            // until the Betting Table assigns one. A direct project reference (rather than a
            // cycle or epic) is what keeps it resolvable for task creation in the meantime —
            // see the "cycle → pitch.project → epic.project" fallback chain used by both
            // PitchService#toDTO and TaskService#createTask's pitch-derived task location.
            .project(bankingProject)
            .createdAt(LocalDateTime.of(2026, 3, 15, 9, 0))
            .updatedAt(LocalDateTime.of(2026, 3, 25, 11, 0))
            .build();
    pitchRepository.save(cardFreeze);

    // Demonstrates a pitch-linked (PITCH_SCOPE) task created before its pitch has ever been
    // bet on a cycle — cycle is left null (no forced cycle-at-creation, per the 2026-08 cycle
    // model change) and project is set to what TaskService#createTask's pitch-derivation would
    // resolve for this pitch (cardFreeze.project, since it has no cycle yet). Once cardFreeze is
    // eventually bet, PitchCycleAssignmentService automatically carries this task's cycle along.
    taskRepository.save(
        Task.builder()
            .title("Design freeze/unfreeze confirmation modal")
            .description(
                "Confirmation modal before freezing a card (irreversible-feeling action, "
                    + "even though unfreeze is instant). Copy review with design — avoid "
                    + "alarming language since this is a safe, reversible action.")
            .status(TaskStatus.BACKLOG)
            .priority(TaskPriority.MEDIUM)
            .category(TaskCategory.PITCH_SCOPE)
            .pitch(cardFreeze)
            .project(bankingProject)
            .createdBy(saraPerson)
            .tags("design,ux")
            .build());

    Pitch recurringPayments =
        Pitch.builder()
            .title("Recurring Payment Support")
            .description(
                "Allow users to set up standing orders: pick beneficiary, amount, frequency "
                    + "(weekly/monthly/custom), and end date. Scheduler executes transfers "
                    + "automatically. User receives push before each execution. Cancel/pause "
                    + "at any time.")
            .appetiteDays(5)
            .status(PitchStatus.DRAFT)
            .createdAt(LocalDateTime.of(2026, 3, 28, 14, 0))
            .updatedAt(LocalDateTime.of(2026, 3, 29, 16, 0))
            .build();
    pitchRepository.save(recurringPayments);

    Pitch fraudAlert =
        Pitch.builder()
            .title("AI Fraud Detection Alert")
            .description(
                "Use transaction velocity and geo-anomaly signals to flag suspicious "
                    + "transactions in real time. Surface a dismissable alert in the app "
                    + "within 30 seconds of a suspicious transaction. User can confirm "
                    + "legitimate or freeze card immediately.")
            .appetiteDays(6)
            .status(PitchStatus.IDEA)
            .createdAt(LocalDateTime.of(2026, 3, 29, 9, 0))
            .updatedAt(LocalDateTime.of(2026, 3, 29, 9, 0))
            .build();
    pitchRepository.save(fraudAlert);

    // ── Hill Chart Points ──────────────────────────────────────────────────────
    // Completed pitches — near 100%
    createHillChartPoints(biometricLogin, 95, 92, 100, 88);
    createHillChartPoints(sessionOverhaul, 98, 95, 100, 90);
    // Active pitches — realistic in-progress positions
    createHillChartPoints(instantTransfer, 70, 55, 30, 45);
    createHillChartPoints(spendingAnalytics, 80, 40, 20, 60);

    // ── Tasks — MBA active cycle (15+ tasks) ──────────────────────────────────
    createTask(
        "Payment webhook handler",
        "Implement /api/webhooks/payments endpoint. Validate HMAC-SHA256 signature, "
            + "parse PSP event payload, map to internal PaymentEvent, publish to "
            + "ApplicationEventPublisher.",
        TaskStatus.IN_PROGRESS, TaskPriority.HIGH, new BigDecimal("8.0"), new BigDecimal("5.0"),
        mbaActiveCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 4, 15), "backend,payments,webhooks");

    createTask(
        "IBAN validation service",
        "ISO 13616 IBAN validation: country code, check digits (MOD97), bank code "
            + "lookup via BIC registry. Return validation result with bank name for UX.",
        TaskStatus.TODO, TaskPriority.HIGH, new BigDecimal("5.0"), null,
        mbaActiveCycle, aliPerson, null, saraPerson, LocalDate.of(2026, 4, 12), "backend,payments,validation");

    createTask(
        "Transfer confirmation screen",
        "OTP input screen with 60-second countdown. Auto-submit on last digit. Resend "
            + "OTP after cooldown. Animated success state with confetti. Error state "
            + "with retry CTA.",
        TaskStatus.IN_PROGRESS, TaskPriority.HIGH, new BigDecimal("6.0"), new BigDecimal("4.0"),
        mbaActiveCycle, minaPerson, null, minaPerson, LocalDate.of(2026, 4, 14), "frontend,payments,ui");

    createTask(
        "Balance widget redesign",
        "Redesign home screen balance widget: gradient background, masked balance "
            + "toggle, mini sparkline for last 7 days, quick action buttons.",
        TaskStatus.DONE, TaskPriority.MEDIUM, new BigDecimal("4.0"), new BigDecimal("3.5"),
        mbaActiveCycle, minaPerson, null, minaPerson, LocalDate.of(2026, 4, 5), "frontend,ui,design");

    createTask(
        "Transaction history pagination",
        "Infinite scroll on transaction list. Backend: cursor-based pagination by "
            + "transaction date + ID. Frontend: useInfiniteQuery, skeleton loaders.",
        TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, new BigDecimal("5.0"), new BigDecimal("3.0"),
        mbaActiveCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 4, 18), "backend,frontend,payments");

    createTask(
        "Spending category tagging",
        "Tag each transaction with a spending category using merchant category codes "
            + "(MCC). Seed MCC-to-category mapping table in Flyway migration.",
        TaskStatus.TODO, TaskPriority.MEDIUM, new BigDecimal("6.0"), null,
        mbaActiveCycle, aliPerson, null, saraPerson, LocalDate.of(2026, 4, 20), "backend,analytics,database");

    createTask(
        "Category breakdown chart",
        "Donut chart for spending category split (Recharts). Animated on mount. "
            + "Tap slice to drill into category transaction list.",
        TaskStatus.BACKLOG, TaskPriority.MEDIUM, new BigDecimal("5.0"), null,
        mbaActiveCycle, minaPerson, null, minaPerson, LocalDate.of(2026, 4, 25), "frontend,charts,analytics");

    createTask(
        "Monthly trend bar chart",
        "Bar chart showing last 6 months total spending per month. Highlight current "
            + "month. Tooltip shows amount and % change vs previous month.",
        TaskStatus.BACKLOG, TaskPriority.LOW, new BigDecimal("4.0"), null,
        mbaActiveCycle, minaPerson, null, minaPerson, LocalDate.of(2026, 4, 28), "frontend,charts,analytics");

    createTask(
        "Push notification for large transfers",
        "Trigger FCM push notification when transfer > 50M IRR. Include amount, "
            + "beneficiary, and deep link to transaction detail.",
        TaskStatus.TODO, TaskPriority.MEDIUM, new BigDecimal("3.0"), null,
        mbaActiveCycle, aliPerson, null, saraPerson, LocalDate.of(2026, 4, 22), "backend,notifications");

    createTask(
        "Fix decimal rounding in currency display",
        "Bug: Amounts show 3 decimal places in Persian locale. Fix: use "
            + "NumberFormat with maximumFractionDigits=0 for IRR, 2 for EUR/USD.",
        TaskStatus.DONE, TaskPriority.HIGH, new BigDecimal("2.0"), new BigDecimal("1.5"),
        mbaActiveCycle, minaPerson, null, aliPerson, LocalDate.of(2026, 4, 3), "frontend,bug,i18n");

    createTask(
        "API rate limiting — /api/transfers",
        "Add Bucket4j rate limit: 10 transfers/min per user. Return 429 with "
            + "Retry-After header. Add to RateLimitFilter.",
        TaskStatus.IN_REVIEW, TaskPriority.HIGH, new BigDecimal("4.0"), new BigDecimal("3.0"),
        mbaActiveCycle, aliPerson, null, saraPerson, LocalDate.of(2026, 4, 10), "backend,security,rate-limiting");

    createTask(
        "Accessibility audit — payment flow",
        "WCAG 2.1 AA audit for the entire transfer flow. Fix: missing ARIA labels on "
            + "icon buttons, insufficient contrast on disabled states.",
        TaskStatus.BACKLOG, TaskPriority.MEDIUM, new BigDecimal("6.0"), null,
        mbaActiveCycle, minaPerson, null, saraPerson, LocalDate.of(2026, 5, 5), "frontend,a11y,compliance");

    // Captured (not void, unlike the other createTask calls here) so it can be linked to
    // tc2 below — demonstrates the Task Detail page's "related test cases" card, which had
    // no seeded task-linked test case at all until now (only pitch-linked ones existed).
    Task e2eTransferFlowTask = createTask(
        "E2E tests — transfer flow",
        "Playwright E2E: login → dashboard → initiate transfer → OTP confirmation "
            + "→ success screen → verify transaction in history.",
        TaskStatus.TODO, TaskPriority.MEDIUM, new BigDecimal("8.0"), null,
        mbaActiveCycle, aliPerson, null, saraPerson, LocalDate.of(2026, 5, 8), "testing,e2e,payments");

    createTask(
        "JWT refresh token rotation",
        "Implement refresh token rotation: each /auth/refresh issues new access + "
            + "refresh token and invalidates the previous refresh token (one-time use).",
        TaskStatus.DONE, TaskPriority.HIGH, new BigDecimal("5.0"), new BigDecimal("4.5"),
        mbaActiveCycle, aliPerson, null, saraPerson, LocalDate.of(2026, 4, 2), "backend,security,auth");

    createTask(
        "Error handling for payment timeout",
        "Graceful UI for PSP timeout (>30s): stop spinner, show friendly error, "
            + "offer retry. Log correlation ID for support lookup.",
        TaskStatus.IN_PROGRESS, TaskPriority.HIGH, new BigDecimal("3.0"), new BigDecimal("1.5"),
        mbaActiveCycle, minaPerson, null, aliPerson, LocalDate.of(2026, 4, 16), "frontend,error-handling,payments");

    createTask(
        "Performance test — high load transfer",
        "k6 load test: simulate 500 concurrent users initiating transfers for 5 min. "
            + "Target: p99 < 2s, 0% error rate.",
        TaskStatus.TODO, TaskPriority.LOW, new BigDecimal("6.0"), null,
        mbaActiveCycle, aliPerson, null, saraPerson, LocalDate.of(2026, 5, 10), "testing,performance,backend");

    // ── Tasks — DevOps Platform Kanban (21 tasks across all 7 statuses) ───────
    // DONE
    createTask("Set up Kubernetes cluster on AWS EKS",
        "Provision 3-node EKS cluster with managed node groups. Configure VPC, subnets, "
            + "security groups, and IAM roles. Enable cluster autoscaler.",
        TaskStatus.DONE, TaskPriority.HIGH, new BigDecimal("12.0"), new BigDecimal("14.0"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 2, 15), "infra,kubernetes,aws");

    createTask("Configure Helm chart for ShipFlow backend",
        "Package Spring Boot app as Helm chart: Deployment, Service, Ingress, "
            + "ConfigMap, Secret. Values file for dev/staging/prod environments.",
        TaskStatus.DONE, TaskPriority.HIGH, new BigDecimal("6.0"), new BigDecimal("5.5"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 2, 20), "infra,helm,kubernetes");

    createTask("CI/CD pipeline for frontend (GitHub Actions)",
        "On push to main: npm test → npm build → Docker build → push to GHCR → "
            + "kubectl rollout restart. Cache node_modules between runs.",
        TaskStatus.DONE, TaskPriority.MEDIUM, new BigDecimal("5.0"), new BigDecimal("4.5"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 2, 25), "ci-cd,github-actions,frontend");

    createTask("Network policies for pod isolation",
        "Apply Kubernetes NetworkPolicy: deny all ingress by default, allow only "
            + "explicit pod-to-pod communication paths.",
        TaskStatus.DONE, TaskPriority.HIGH, new BigDecimal("4.0"), new BigDecimal("3.5"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 3, 5), "security,kubernetes,networking");

    createTask("On-call rotation setup (PagerDuty)",
        "Configure PagerDuty escalation policy: L1 → L2 → manager. Alert routing "
            + "from Alertmanager. On-call schedule covering 24/7.",
        TaskStatus.DONE, TaskPriority.MEDIUM, new BigDecimal("3.0"), new BigDecimal("3.0"),
        kanbanCycle, saraPerson, null, saraPerson, LocalDate.of(2026, 3, 10), "ops,alerting,oncall");

    // IN_PROGRESS
    createTask("Prometheus + Alertmanager setup",
        "Deploy kube-prometheus-stack via Helm. Configure alerts: pod restarts > 3, "
            + "CPU > 80%, memory > 90%, disk > 85%. Route to PagerDuty and Slack.",
        TaskStatus.IN_PROGRESS, TaskPriority.HIGH, new BigDecimal("8.0"), new BigDecimal("5.0"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 4, 20), "monitoring,prometheus,alerting");

    createTask("Grafana dashboard templates",
        "Build standard dashboards: JVM metrics (heap, GC, threads), HTTP request "
            + "rates, error rates, PostgreSQL connections, Redis hit rate.",
        TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, new BigDecimal("6.0"), new BigDecimal("3.0"),
        kanbanCycle, minaPerson, null, aliPerson, LocalDate.of(2026, 4, 25), "monitoring,grafana,dashboards");

    createTask("Terraform modules for AWS RDS",
        "Reusable Terraform module for PostgreSQL RDS: multi-AZ, encrypted at rest, "
            + "automated backups to S3, parameter group tuning.",
        TaskStatus.IN_PROGRESS, TaskPriority.HIGH, new BigDecimal("10.0"), new BigDecimal("6.0"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 5, 1), "infra,terraform,aws");

    createTask("SLA monitoring dashboard",
        "Real-time SLA tracking: availability %, P50/P95/P99 latency, error rate. "
            + "30-day rolling window. Send weekly PDF report to stakeholders.",
        TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, new BigDecimal("7.0"), new BigDecimal("4.0"),
        kanbanCycle, minaPerson, null, saraPerson, LocalDate.of(2026, 4, 30), "monitoring,sla,reporting");

    // BLOCKED
    createTask("SSL certificate renewal automation",
        "Automate TLS cert renewal with cert-manager + Let's Encrypt. Requires DNS "
            + "validation. Blocked: awaiting security team approval for DNS API key access.",
        TaskStatus.BLOCKED, TaskPriority.HIGH, new BigDecimal("4.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 4, 18), "security,tls,cert-manager");

    // IN_REVIEW
    createTask("Log aggregation with Grafana Loki",
        "Ship pod logs to Loki via Promtail DaemonSet. Configure log retention 30 days. "
            + "Add LogQL queries for error spikes and slow query detection.",
        TaskStatus.IN_REVIEW, TaskPriority.MEDIUM, new BigDecimal("6.0"), new BigDecimal("5.5"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 4, 22), "logging,loki,observability");

    createTask("Redis cluster setup (6 nodes)",
        "Deploy Redis 7 cluster mode: 3 primaries, 3 replicas. Configure maxmemory-policy "
            + "allkeys-lru. Sentinel for failover. TLS between nodes.",
        TaskStatus.IN_REVIEW, TaskPriority.HIGH, new BigDecimal("8.0"), new BigDecimal("7.0"),
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 4, 19), "infra,redis,caching");

    createTask("Documentation site deployment (VitePress)",
        "Deploy VitePress docs to GitHub Pages via Actions. Publish on every push to "
            + "main. Custom domain docs.shipflow.dev. Include API reference.",
        TaskStatus.IN_REVIEW, TaskPriority.LOW, new BigDecimal("4.0"), new BigDecimal("3.5"),
        kanbanCycle, minaPerson, null, saraPerson, LocalDate.of(2026, 4, 21), "docs,vitepress,ci-cd");

    // TODO
    createTask("ArgoCD GitOps deployment",
        "Install ArgoCD. Create Application CRs pointing to Helm charts in Git. "
            + "Sync policy: automated with self-heal. RBAC: devs can view, ops can sync.",
        TaskStatus.TODO, TaskPriority.HIGH, new BigDecimal("8.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 5, 10), "ci-cd,argocd,gitops");

    createTask("HashiCorp Vault for secrets",
        "Deploy Vault in HA mode. Migrate all K8s secrets to Vault KV v2. "
            + "Enable Vault Agent Injector for pod secret injection. Audit logging.",
        TaskStatus.TODO, TaskPriority.HIGH, new BigDecimal("10.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 5, 15), "security,vault,secrets");

    createTask("PostgreSQL automated backup to S3",
        "pg_dump nightly cron job in K8s. Encrypt with AES-256 before S3 upload. "
            + "Alert if backup fails. Monthly restore drill automation.",
        TaskStatus.TODO, TaskPriority.HIGH, new BigDecimal("5.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 5, 8), "database,backup,aws");

    createTask("Container image security scanning (Trivy)",
        "Add Trivy scan step to CI pipeline. Fail build on CRITICAL CVEs. "
            + "Weekly scan of all images in GHCR registry. Report to Slack.",
        TaskStatus.TODO, TaskPriority.MEDIUM, new BigDecimal("4.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 5, 12), "security,ci-cd,containers");

    createTask("Disaster recovery playbook",
        "Document full DR procedure: RTO target 4h, RPO target 1h. Cover DB restore, "
            + "K8s cluster rebuild, DNS failover. Run quarterly drill.",
        TaskStatus.TODO, TaskPriority.MEDIUM, new BigDecimal("6.0"), null,
        kanbanCycle, saraPerson, null, saraPerson, LocalDate.of(2026, 5, 20), "ops,dr,documentation");

    // BACKLOG
    createTask("ELK stack migration from CloudWatch",
        "Migrate app logs from CloudWatch to self-hosted ELK (Elasticsearch + Logstash "
            + "+ Kibana). Estimate 3× cost reduction.",
        TaskStatus.BACKLOG, TaskPriority.MEDIUM, new BigDecimal("15.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 6, 1), "logging,elk,infra");

    createTask("Service mesh with Istio",
        "Deploy Istio for mTLS between all services, traffic mirroring, canary "
            + "deployments, and circuit breakers via VirtualService rules.",
        TaskStatus.BACKLOG, TaskPriority.LOW, new BigDecimal("20.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 6, 15), "infra,istio,service-mesh");

    createTask("Multi-region failover testing",
        "Simulate full region failure: DNS failover to eu-west-1 backup region. "
            + "Verify RDS read replica promotion. Measure actual RTO.",
        TaskStatus.BACKLOG, TaskPriority.LOW, new BigDecimal("12.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 6, 20), "infra,dr,aws");

    // CANCELLED
    createTask("Migrate to AWS ECS (cancelled)",
        "Evaluation of ECS as Kubernetes alternative. Cancelled: team voted to "
            + "stay on EKS for better ecosystem and tooling compatibility.",
        TaskStatus.CANCELLED, TaskPriority.LOW, new BigDecimal("20.0"), null,
        kanbanCycle, aliPerson, null, aliPerson, LocalDate.of(2026, 3, 1), "infra,ecs,cancelled");

    // Debt/Improvement with a parent/sub-task hierarchy — demonstrates the Backlog
    // and Kanban board's sub-task grouping (v1.11.1). Kanban projects have no Pitch
    // concept, so this hierarchy is the only structural grouping available. Stored
    // via a direct project reference with no cycle, per the 2026-07-27 architectural
    // decision (Debt/Improvement tasks in Kanban may skip the cycle requirement).
    // One child shares the parent's status (demos same-column adjacency grouping on
    // the Kanban board); the other is in a different column (demos the cross-column
    // "N subtasks" badge / "Sub-task of ..." caption).
    Task terraformUpgradeParent =
        taskRepository.save(
            Task.builder()
                .title("Upgrade Terraform providers to v5")
                .description(
                    "AWS provider v5 has breaking changes for S3 bucket ACLs and IAM policy "
                        + "attachments. Split into sub-tasks per module to de-risk the rollout.")
                .status(TaskStatus.IN_PROGRESS)
                .priority(TaskPriority.MEDIUM)
                .category(TaskCategory.DEBT_IMPROVEMENT)
                .project(devopsProject)
                .assignee(aliPerson)
                .createdBy(aliPerson)
                .dueDate(LocalDate.of(2026, 6, 10))
                .tags("terraform,tech-debt,aws")
                .build());

    taskRepository.save(
        Task.builder()
            .title("Upgrade RDS module to Terraform provider v5")
            .description("Migrate aws_db_instance ACL blocks to the new grant-based syntax.")
            .status(TaskStatus.IN_PROGRESS)
            .priority(TaskPriority.MEDIUM)
            .category(TaskCategory.DEBT_IMPROVEMENT)
            .project(devopsProject)
            .parentTask(terraformUpgradeParent)
            .assignee(aliPerson)
            .createdBy(aliPerson)
            .dueDate(LocalDate.of(2026, 6, 5))
            .tags("terraform,tech-debt,aws")
            .build());

    taskRepository.save(
        Task.builder()
            .title("Upgrade S3 module to Terraform provider v5")
            .description(
                "Replace deprecated aws_s3_bucket_acl inline blocks with the standalone resource.")
            .status(TaskStatus.BACKLOG)
            .priority(TaskPriority.LOW)
            .category(TaskCategory.DEBT_IMPROVEMENT)
            .project(devopsProject)
            .parentTask(terraformUpgradeParent)
            .assignee(saraPerson)
            .createdBy(aliPerson)
            .dueDate(LocalDate.of(2026, 6, 12))
            .tags("terraform,tech-debt,aws")
            .build());

    // ── Work Logs ─────────────────────────────────────────────────────────────
    createWorkLog(aliPerson, instantTransfer, LocalDate.of(2026, 4, 1), new BigDecimal("7.5"),
        "Set up payment API integration, drafted webhook endpoint");
    createWorkLog(aliPerson, instantTransfer, LocalDate.of(2026, 4, 2), new BigDecimal("6.0"),
        "Implemented IBAN validation and bank code lookup");
    createWorkLog(aliPerson, instantTransfer, LocalDate.of(2026, 4, 3), new BigDecimal("7.0"),
        "Transfer submission flow + error handling");
    createWorkLog(minaPerson, instantTransfer, LocalDate.of(2026, 4, 2), new BigDecimal("6.5"),
        "Designed beneficiary selection screen with search");
    createWorkLog(minaPerson, instantTransfer, LocalDate.of(2026, 4, 3), new BigDecimal("7.0"),
        "OTP confirmation screen with animated states");
    createWorkLog(saraPerson, instantTransfer, LocalDate.of(2026, 4, 4), new BigDecimal("3.0"),
        "Code review — suggested retry-on-timeout pattern");

    createWorkLog(minaPerson, spendingAnalytics, LocalDate.of(2026, 4, 1), new BigDecimal("5.0"),
        "Dashboard layout prototype, category color system");
    createWorkLog(aliPerson, spendingAnalytics, LocalDate.of(2026, 4, 2), new BigDecimal("4.0"),
        "Transaction aggregation queries by MCC category");

    createWorkLog(aliPerson, biometricLogin, LocalDate.of(2026, 2, 3), new BigDecimal("8.0"),
        "iOS LocalAuthentication integration");
    createWorkLog(aliPerson, biometricLogin, LocalDate.of(2026, 2, 4), new BigDecimal("7.5"),
        "Android BiometricPrompt integration");
    createWorkLog(minaPerson, biometricLogin, LocalDate.of(2026, 2, 5), new BigDecimal("6.0"),
        "UI — enrollment screen, success animation");
    createWorkLog(aliPerson, biometricLogin, LocalDate.of(2026, 2, 6), new BigDecimal("5.5"),
        "JWT issuance on biometric success, device binding");
    createWorkLog(saraPerson, biometricLogin, LocalDate.of(2026, 3, 8), new BigDecimal("3.0"),
        "Final code review + sign off");

    createWorkLog(aliPerson, sessionOverhaul, LocalDate.of(2026, 2, 10), new BigDecimal("7.0"),
        "Refresh token rotation — DB schema + service layer");
    createWorkLog(aliPerson, sessionOverhaul, LocalDate.of(2026, 2, 11), new BigDecimal("6.5"),
        "Per-device session listing and revocation API");
    createWorkLog(minaPerson, sessionOverhaul, LocalDate.of(2026, 2, 12), new BigDecimal("5.5"),
        "Active sessions management UI");

    // ── Meetings ──────────────────────────────────────────────────────────────
    Meeting kickoff = Meeting.builder()
        .pitch(instantTransfer)
        .type("KICKOFF")
        .dateHeld(LocalDate.of(2026, 4, 1))
        .dorReady(true)
        .dodReady(false)
        .notes("Team aligned on scope. IBAN validation covers 42 countries. OTP flow prioritised.")
        .build();
    meetingRepository.save(kickoff);

    Meeting standup = Meeting.builder()
        .pitch(instantTransfer)
        .type("STANDUP")
        .dateHeld(LocalDate.of(2026, 4, 4))
        .dorReady(true)
        .dodReady(false)
        .notes("Backend 60% — webhook handler ready. Frontend 40% — OTP screen in progress. No blockers.")
        .build();
    meetingRepository.save(standup);

    Meeting shapingMeeting = Meeting.builder()
        .pitch(cardFreeze)
        .type("SHAPING")
        .dateHeld(LocalDate.of(2026, 3, 20))
        .dorReady(false)
        .dodReady(false)
        .notes("Appetite confirmed: 2 days. Decided append-only freeze_events vs flag on card. "
            + "Chose flag for simplicity — audit via Envers.")
        .build();
    meetingRepository.save(shapingMeeting);

    Meeting bettingMeeting = Meeting.builder()
        .pitch(cardFreeze)
        .type("BETTING")
        .dateHeld(LocalDate.of(2026, 3, 25))
        .dorReady(true)
        .dodReady(false)
        .notes("Card Freeze bet for v2.1 cooldown. Small but high-value for trust. Sara will handle.")
        .build();
    meetingRepository.save(bettingMeeting);

    Meeting biometricDemo = Meeting.builder()
        .pitch(biometricLogin)
        .type("DEMO")
        .dateHeld(LocalDate.of(2026, 3, 13))
        .dorReady(true)
        .dodReady(true)
        .notes("Live demo to product and security teams. iOS + Android flows shown. "
            + "Security team: approved for production rollout.")
        .build();
    meetingRepository.save(biometricDemo);

    // ── Project Agreements ───────────────────────────────────────────────────
    // Discrete, dated "we agreed X" entries — not everything from a meeting becomes
    // a Task. Most agreements are logged directly; this one is linked back to the
    // kickoff meeting it came out of.
    ProjectAgreement cadenceAgreement = ProjectAgreement.builder()
        .project(bankingProject)
        .title("Sprint review cadence")
        .content("Sprint review cadence agreed: every other Friday at 2pm, "
            + "rotating between backend and frontend demo leads.")
        .meeting(kickoff)
        .agreedDate(LocalDate.of(2026, 4, 1))
        .createdBy(saraUser)
        .build();
    projectAgreementRepository.save(cadenceAgreement);

    ProjectAgreement onCallAgreement = ProjectAgreement.builder()
        .project(bankingProject)
        .title("On-call rotation ownership")
        .content("On-call rotation for payments incidents stays with the Payments team "
            + "(Ali) through the current cycle; DevOps Platform team backs up only for "
            + "infrastructure-level pages.")
        .agreedDate(LocalDate.of(2026, 4, 10))
        .createdBy(aliUser)
        .build();
    projectAgreementRepository.save(onCallAgreement);

    // ── Evidence ──────────────────────────────────────────────────────────────
    Evidence ev1 = Evidence.builder()
        .pitch(instantTransfer)
        .person(aliPerson)
        .date(LocalDate.of(2026, 4, 3))
        .description("Blocker: PSP sandbox returns inconsistent IBAN validation errors. "
            + "Raised support ticket #PT-88234. ETA: 2 working days.")
        .fileUrl(null)
        .build();
    evidenceRepository.save(ev1);

    Evidence ev2 = Evidence.builder()
        .pitch(biometricLogin)
        .person(saraPerson)
        .date(LocalDate.of(2026, 3, 13))
        .description("Security review passed. PCI-DSS session requirements met. "
            + "Signed off for production — see review doc.")
        .fileUrl("https://drive.shipflow.dev/biometric-security-review-v1.5.pdf")
        .build();
    evidenceRepository.save(ev2);

    // ── Bug Reports ───────────────────────────────────────────────────────────
    BugReport criticalBug = BugReport.builder()
        .bugKey("MBA-BUG-001")
        .title("Double submission on network timeout during transfer")
        .description("When the network drops between POST /transfers and the PSP response, "
            + "the user retries and the transfer executes twice. Balance deducted twice.")
        .stepsToReproduce(
            "1. Initiate transfer\n"
            + "2. Kill network after request sent, before 200 received\n"
            + "3. App shows spinner timeout\n"
            + "4. User taps Retry\n"
            + "5. Transfer processed twice")
        .expectedBehavior("Idempotency key prevents duplicate processing.")
        .actualBehavior("PSP processes second request independently. Balance deducted twice.")
        .environment("iOS 17.4 / Production PSP sandbox")
        .component("Backend")
        .severity(BugSeverity.CRITICAL)
        .status(BugStatus.IN_PROGRESS)
        .project(bankingProject)
        .pitch(instantTransfer)
        .cycle(mbaActiveCycle)
        .team(paymentsTeam)
        .reporter(aliUser)
        .assignee(aliPerson)
        .qaAssignee(minaPerson)
        .createdAt(LocalDateTime.of(2026, 4, 4, 11, 30))
        .build();
    bugReportRepository.save(criticalBug);

    BugReport majorBug = BugReport.builder()
        .bugKey("MBA-BUG-002")
        .title("Biometric auth fails on Samsung Galaxy S24 Ultra")
        .description("BiometricPrompt dialog does not appear on Samsung Galaxy S24 Ultra "
            + "running One UI 6.1. App falls through to PIN fallback without showing "
            + "the biometric prompt at all.")
        .stepsToReproduce(
            "1. Open app on Samsung Galaxy S24 Ultra (One UI 6.1)\n"
            + "2. Tap 'Login with Biometrics'\n"
            + "3. Observe: PIN screen appears immediately, no biometric prompt")
        .expectedBehavior("BiometricPrompt should appear.")
        .actualBehavior("Biometric dialog skipped silently, falls to PIN.")
        .environment("Samsung Galaxy S24 Ultra / Android 14 / One UI 6.1")
        .component("Mobile (Android)")
        .severity(BugSeverity.MAJOR)
        .status(BugStatus.OPEN)
        .project(bankingProject)
        .pitch(biometricLogin)
        .cycle(mbaCompletedCycle)
        .reporter(minaUser)
        .createdAt(LocalDateTime.of(2026, 3, 16, 14, 0))
        .build();
    bugReportRepository.save(majorBug);

    BugReport minorBug = BugReport.builder()
        .bugKey("MBA-BUG-003")
        .title("Currency symbol missing in Persian locale transaction list")
        .description("In the Persian (FA) locale, the currency symbol (﷼) does not appear "
            + "next to transaction amounts in the history list. Amount shows as a plain "
            + "number with no unit. English locale is unaffected.")
        .stepsToReproduce(
            "1. Switch app language to Persian\n"
            + "2. Open transaction history\n"
            + "3. Observe: amounts display without ﷼ symbol")
        .expectedBehavior("Amounts formatted as '1,500,000 ﷼' in Persian locale.")
        .actualBehavior("Amounts show as '1500000' with no currency symbol.")
        .environment("iOS 17.4 + Android 14 / Persian locale")
        .component("Frontend")
        .severity(BugSeverity.MINOR)
        .status(BugStatus.OPEN)
        .project(bankingProject)
        .reporter(minaUser)
        .createdAt(LocalDateTime.of(2026, 4, 4, 9, 0))
        .build();
    bugReportRepository.save(minorBug);

    // ── Test Cases ────────────────────────────────────────────────────────────
    TestCase tc1 = TestCase.builder()
        .testCaseKey("MBA-TC-001")
        .title("OTP expiry after 3 failed attempts")
        .description("Verify that OTP is invalidated after 3 consecutive wrong entries "
            + "and the user is prompted to request a new code.")
        .preconditions("User is on the OTP confirmation screen after initiating transfer.")
        .steps(
            "1. Enter wrong OTP three times\n"
            + "2. Observe error message on third attempt\n"
            + "3. Verify OTP field is disabled\n"
            + "4. Verify 'Send new code' CTA appears\n"
            + "5. Request new OTP and verify counter resets")
        .expectedResult("OTP locked after 3 failures. New OTP request re-enables input.")
        .project(bankingProject)
        .pitch(biometricLogin)
        .cycle(mbaCompletedCycle)
        .team(authTeam)
        .status(TestCaseStatus.APPROVED)
        .type(TestCaseType.E2E)
        .priority(TestCasePriority.HIGH)
        .createdBy(aliUser)
        .createdAt(LocalDateTime.of(2026, 2, 8, 10, 0))
        .build();
    testCaseRepository.save(tc1);

    TestCase tc2 = TestCase.builder()
        .testCaseKey("MBA-TC-002")
        .title("Transfer rejected on insufficient balance")
        .description("Verify the payment flow correctly handles insufficient balance: "
            + "shows a clear error before the OTP step to avoid user frustration.")
        .preconditions("User has a balance of 10,000 IRR. Attempting to transfer 1,000,000 IRR.")
        .steps(
            "1. Open transfer screen\n"
            + "2. Enter beneficiary IBAN\n"
            + "3. Enter amount 1,000,000 IRR\n"
            + "4. Tap Continue\n"
            + "5. Observe: inline error before OTP screen appears")
        .expectedResult("Error message 'Insufficient balance' shown inline. OTP screen never shown.")
        .project(bankingProject)
        .pitch(instantTransfer)
        .cycle(mbaActiveCycle)
        .team(paymentsTeam)
        .task(e2eTransferFlowTask)
        .status(TestCaseStatus.READY)
        .type(TestCaseType.FUNCTIONAL)
        .priority(TestCasePriority.CRITICAL)
        .createdBy(aliUser)
        .createdAt(LocalDateTime.of(2026, 4, 2, 11, 0))
        .build();
    testCaseRepository.save(tc2);

    // ── Retrospectives ────────────────────────────────────────────────────────
    Retrospective retro1 = Retrospective.builder()
        .title("v1.5 Biometric Auth — Sprint Retrospective")
        .notes("Strong delivery. Biometric auth shipped on time and passed security review. "
            + "Main pain point was lack of real Samsung devices for testing.")
        .status(RetroStatus.CLOSED)
        .cycle(mbaCompletedCycle)
        .project(bankingProject)
        .createdAt(LocalDateTime.of(2026, 3, 14, 14, 0))
        .updatedAt(LocalDateTime.of(2026, 3, 14, 16, 0))
        .closedAt(LocalDateTime.of(2026, 3, 14, 16, 0))
        .build();
    retrospectiveRepository.save(retro1);

    createRetroItem(retro1, "Biometric flow shipped on time and passed PCI audit", RetroColumnType.WENT_WELL, saraUser, 4);
    createRetroItem(retro1, "Team communication via ShipFlow comments kept everyone aligned", RetroColumnType.WENT_WELL, minaUser, 3);
    createRetroItem(retro1, "No Samsung test devices — discovered Galaxy S24 bug only after release", RetroColumnType.DID_NOT_GO_WELL, aliUser, 5);
    createRetroItem(retro1, "Set up cloud-based device farm for regression testing before shipping", RetroColumnType.TRY_NEXT, aliUser, 4);
    createRetroItem(retro1, "Buy 2 Samsung Galaxy devices for QA lab by end of April", RetroColumnType.ACTIONS, saraUser, 3);

    Retrospective retro2 = Retrospective.builder()
        .title("v2.0 Payments Overhaul — Mid-Cycle Check-in")
        .notes("Mid-cycle pulse. Payments team is on track. Double-submission bug needs "
            + "immediate attention — idempotency key story underestimated.")
        .status(RetroStatus.OPEN)
        .cycle(mbaActiveCycle)
        .project(bankingProject)
        .createdAt(LocalDateTime.of(2026, 4, 4, 15, 0))
        .updatedAt(LocalDateTime.now())
        .build();
    retrospectiveRepository.save(retro2);

    createRetroItem(retro2, "Transfer UI design is the best we've ever shipped", RetroColumnType.WENT_WELL, minaPerson.getId() != null ? minaUser : saraUser, 6);
    createRetroItem(retro2, "PSP sandbox reliability is blocking progress — 3 hours lost this week", RetroColumnType.DID_NOT_GO_WELL, aliUser, 4);
    createRetroItem(retro2, "Add idempotency keys to ALL payment endpoints, not just transfer", RetroColumnType.TRY_NEXT, aliUser, 5);
    createRetroItem(retro2, "Use WireMock PSP stub for local dev to avoid sandbox flakiness", RetroColumnType.TRY_NEXT, aliUser, 3);

    // ── Manual Notes ──────────────────────────────────────────────────────────
    ManualNote note1 = ManualNote.builder()
        .title("Idempotency key design decision")
        .content("Decision: Generate idempotency-key on client (UUID v4), include in X-Idempotency-Key "
            + "header. Server stores in transfer_idempotency table (key, user_id, result_payload, "
            + "expires_at 24h). If duplicate key seen within TTL, return cached response.")
        .contextType("pitch")
        .contextId(instantTransfer.getId())
        .pitchId(instantTransfer.getId())
        .authorId(aliPerson.getId())
        .includeInKnowledge(true)
        .build();
    manualNoteRepository.save(note1);

    ManualNote note2 = ManualNote.builder()
        .title("IBAN validation scope — 42 countries")
        .content("Scope confirmed: validate IBAN structure for all 42 countries in SEPA zone. "
            + "Use iban4j library (v3.2.7) — covers format validation + check digit. "
            + "Bank code lookup not required for MVP (add in v2.1).")
        .contextType("pitch")
        .contextId(instantTransfer.getId())
        .pitchId(instantTransfer.getId())
        .authorId(saraPerson.getId())
        .includeInKnowledge(true)
        .build();
    manualNoteRepository.save(note2);

    ManualNote note3 = ManualNote.builder()
        .title("Biometric auth — server-side session architecture")
        .content("Architecture decision: biometric auth stays client-side only. "
            + "Server only sees a valid JWT request — no biometric data ever leaves the device. "
            + "Satisfied PCI-DSS 8.3.1 cardholder authentication requirement.")
        .contextType("pitch")
        .contextId(biometricLogin.getId())
        .pitchId(biometricLogin.getId())
        .authorId(saraPerson.getId())
        .includeInKnowledge(true)
        .build();
    manualNoteRepository.save(note3);

    // ── Custom Dashboards + User Preferences ─────────────────────────────────
    createCustomDashboards(saraPerson, aliPerson, minaPerson);
    createUserPreferences(saraPerson, aliPerson, minaPerson, viewerPerson);

    // ── Risk Feedback ─────────────────────────────────────────────────────────
    createRiskFeedback(instantTransfer, saraUser, aliUser);
    createRiskFeedback(biometricLogin, aliUser, minaUser);

    // ── Dashboard Notifications ───────────────────────────────────────────────
    createDashboardNotifications(saraUser, aliUser, minaUser);

    // ── WISE Architecture advice history ─────────────────────────────────────
    if (adminUser != null) {
      createWiseArchitectureHistory(adminUser, saraUser, aliUser, minaUser,
          instantTransfer, biometricLogin, sessionOverhaul);
    }

    // ── Saved Views ───────────────────────────────────────────────────────────
    if (adminUser != null && saraUser != null) {
      createSampleSavedViews(adminUser, saraUser, bankingProject.getId(), devopsProject.getId());
    }

    // ── Import Jobs history ───────────────────────────────────────────────────
    if (adminUser != null) {
      createSampleImportJobs(adminUser, saraUser);
    }

    // ── Knowledge Center demo sources ─────────────────────────────────────────
    if (adminUser != null) {
      seedKnowledgeSources(adminUser);
    }

    createWorkflowAutomationSampleData(bankingProject);
    createCustomFieldSampleData(bankingProject);
    createTemplateSampleData(bankingProject, saraUser);
    createGuestSampleData(bankingProject, saraUser);
    if (adminUser != null) {
      createMcpUsageSampleData(adminUser);
    }

    // ── Demo Wiki Space + Pages ───────────────────────────────────────────────
    seedDemoWikiSpaceIfAbsent(bankingProject.getId(), adminUser);

    log.info(
        "Sample data initialized successfully — Mobile Banking App (Shape Up) + DevOps Platform (Kanban) + Mobile App Scrum Demo (Scrum)");
  }

  private void seedKnowledgeSources(User adminUser) {
    if (knowledgeSourceRepository.count() > 0) {
      return;
    }

    knowledgeSourceRepository.save(
        KnowledgeSource.builder()
            .name("Engineering Handbook (demo)")
            .description("Internal coding standards and architecture playbook.")
            .providerType(KnowledgeProviderType.URL)
            .scope(KnowledgeSourceScope.ORG)
            .config("{\"url\":\"https://shipflow.dev/demo/handbook\"}")
            .status(KnowledgeSourceStatus.READY)
            .lastIngestedAt(OffsetDateTime.now())
            .createdBy(adminUser.getId())
            .build());

    knowledgeSourceRepository.save(
        KnowledgeSource.builder()
            .name("Shape Up — playbook")
            .description("Reference material on the Shape Up methodology.")
            .providerType(KnowledgeProviderType.URL)
            .scope(KnowledgeSourceScope.ORG)
            .config("{\"url\":\"https://basecamp.com/shapeup\"}")
            .status(KnowledgeSourceStatus.READY)
            .lastIngestedAt(OffsetDateTime.now())
            .createdBy(adminUser.getId())
            .build());

    log.info("Seeded 2 demo Knowledge Sources");
  }

  /**
   * Ensures that at least one OrganizationSettings row exists with safe MCP defaults. Called
   * unconditionally so that deployments upgraded from older versions (which had no such row) get
   * the row without needing a full re-seed.
   */
  private void seedOrganizationSettingsIfAbsent() {
    if (organizationSettingsRepository.findFirstByOrderByIdAsc().isPresent()) {
      log.info("OrganizationSettings already exists — skipping seed");
      return;
    }
    OrganizationSettings settings =
        OrganizationSettings.builder()
            .organizationName("ShipFlow Demo")
            .mcpServerEnabled(false)
            .mcpServerWriteEnabled(false)
            .updatedBy("system")
            .build();
    organizationSettingsRepository.save(settings);
    log.info("OrganizationSettings seeded with safe MCP defaults (server=off, write=off)");
  }

  /**
   * Wrapper called unconditionally at startup so the Scrum demo project is added to deployments
   * that were already seeded by an older version (before v1.1.0).
   */
  private void seedScrumDemoProjectIfAbsent() {
    if (projectRepository.existsByProjectKeyNotDeleted("MAS")) {
      log.info("Scrum demo back-fill: MAS project already exists — skipping");
      return;
    }
    // Prefer the seed 'sara' manager; fall back to any existing user so custom DBs work too.
    User ownerUser = userRepository.findByUsername("sara")
        .orElseGet(() -> userRepository.findAll().stream().findFirst().orElse(null));
    if (ownerUser == null) {
      log.info("Scrum demo back-fill: no users exist yet — will be seeded by the full initializer");
      return;
    }
    log.info("Scrum demo back-fill: seeding Mobile App — Scrum Demo (MAS) with owner '{}'", ownerUser.getUsername());
    Person aliPerson = personRepository.findByEmail("ali@shipflow.dev").orElse(null);
    Person minaPerson = personRepository.findByEmail("mina@shipflow.dev").orElse(null);
    Person saraPerson = personRepository.findByEmail("sara@shipflow.dev").orElse(null);
    seedScrumDemoProject(ownerUser, aliPerson, minaPerson, saraPerson);
    log.info("Scrum demo back-fill: complete — Mobile App — Scrum Demo seeded successfully");
  }

  /**
   * Seeds a SCRUM-mode project ("Mobile App — Scrum Demo") with three sprints, story-pointed tasks,
   * and completed-sprint velocity data so the Burndown and Velocity charts render with real data.
   */
  private void seedScrumDemoProject(
      User ownerUser, Person aliPerson, Person minaPerson, Person saraPerson) {
    // Guard against duplicate seeding on subsequent application restarts or test reruns
    if (projectRepository.existsByProjectKeyNotDeleted("MAS")) {
      log.info("Scrum demo project (MAS) already exists — skipping seed");
      return;
    }
    Project scrumProject =
        Project.builder()
            .name("Mobile App — Scrum Demo")
            .projectKey("MAS")
            .description(
                "Cross-platform mobile app delivered in two-week sprints — showcases ShipFlow's "
                    + "Scrum mode with story points, burndown, and velocity tracking.")
            .color("#A855F7")
            .projectType(ProjectType.SCRUM)
            .owner(ownerUser)
            .isActive(true)
            .enableRetrospectives(true)
            .createdAt(LocalDateTime.of(2026, 3, 1, 9, 0))
            .build();
    projectRepository.save(scrumProject);

    // Use relative dates so burndown/velocity charts always render correctly regardless of when the
    // demo is run. Dates are anchored to LocalDate.now() so completedAt always falls within the
    // sprint window (Sprint 1/2 are in the past, Sprint 3 is the active sprint).
    LocalDate now = LocalDate.now();

    // Sprint 1 — completed sprint (8 weeks ago → 6 weeks ago)
    LocalDate sprint1Start = now.minusWeeks(8);
    LocalDate sprint1End = now.minusWeeks(6);
    Cycle sprint1 =
        Cycle.builder()
            .project(scrumProject)
            .name("Sprint 1")
            .startDate(sprint1Start)
            .endDate(sprint1End)
            .phase(CyclePhase.SHAPING_BUILDING)
            .isActive(false)
            .sprintGoal("Ship onboarding flow with email + social sign-in")
            .build();
    cycleRepository.save(sprint1);

    // Sprint 2 — completed sprint (5 weeks ago → 3 weeks ago)
    LocalDate sprint2Start = now.minusWeeks(5);
    LocalDate sprint2End = now.minusWeeks(3);
    Cycle sprint2 =
        Cycle.builder()
            .project(scrumProject)
            .name("Sprint 2")
            .startDate(sprint2Start)
            .endDate(sprint2End)
            .phase(CyclePhase.SHAPING_BUILDING)
            .isActive(false)
            .sprintGoal("Add push notifications and in-app messaging")
            .build();
    cycleRepository.save(sprint2);

    // Sprint 3 — active sprint (2 weeks ago → 3 days from now)
    LocalDate sprint3Start = now.minusWeeks(2);
    LocalDate sprint3End = now.plusDays(3);
    Cycle sprint3 =
        Cycle.builder()
            .project(scrumProject)
            .name("Sprint 3")
            .startDate(sprint3Start)
            .endDate(sprint3End)
            .phase(CyclePhase.SHAPING_BUILDING)
            .isActive(true)
            .sprintGoal("Polish UX, fix top customer-reported bugs, ship dark mode")
            .build();
    cycleRepository.save(sprint3);

    // Sprint 1 tasks (all DONE — 5 + 3 + 5 = 13 pts)
    // Spread completedAt across the sprint so the burndown chart shows a descending staircase
    // rather than all points dropping on the same day.
    createScrumTask("Email sign-up endpoint", TaskStatus.DONE, TaskPriority.HIGH, 5, sprint1,
        aliPerson, saraPerson, "backend,auth", sprint1Start.plusDays(3).atTime(11, 0));
    createScrumTask("Google OAuth integration", TaskStatus.DONE, TaskPriority.HIGH, 3, sprint1,
        aliPerson, saraPerson, "backend,oauth", sprint1Start.plusDays(7).atTime(15, 30));
    createScrumTask("Onboarding wizard screens", TaskStatus.DONE, TaskPriority.MEDIUM, 5, sprint1,
        minaPerson, saraPerson, "frontend,ux", sprint1Start.plusDays(12).atTime(9, 45));

    // Sprint 2 tasks (all DONE — 8 + 3 + 5 = 16 pts)
    createScrumTask("APNs + FCM token registration", TaskStatus.DONE, TaskPriority.HIGH, 8, sprint2,
        aliPerson, saraPerson, "backend,notifications", sprint2Start.plusDays(4).atTime(14, 0));
    createScrumTask("Notification preferences UI", TaskStatus.DONE, TaskPriority.MEDIUM, 3, sprint2,
        minaPerson, saraPerson, "frontend", sprint2Start.plusDays(8).atTime(10, 15));
    createScrumTask("In-app message center", TaskStatus.DONE, TaskPriority.MEDIUM, 5, sprint2,
        minaPerson, saraPerson, "frontend,messaging", sprint2Start.plusDays(11).atTime(16, 0));

    // Sprint 3 tasks (mix of statuses for a realistic burndown chart)
    // Spread the two completed tasks across the sprint window (not the same day)
    createScrumTask("Dark-mode theme tokens", TaskStatus.DONE, TaskPriority.MEDIUM, 2, sprint3,
        minaPerson, saraPerson, "frontend,theme", sprint3Start.plusDays(3).atTime(11, 0));
    createScrumTask("Fix top 5 crash reports", TaskStatus.DONE, TaskPriority.HIGH, 5, sprint3,
        aliPerson, saraPerson, "bugfix", sprint3Start.plusDays(8).atTime(17, 0));
    createScrumTask("Accessibility audit pass", TaskStatus.IN_PROGRESS, TaskPriority.MEDIUM, 3,
        sprint3, minaPerson, saraPerson, "a11y,frontend", null);
    createScrumTask("Performance: lazy-load images", TaskStatus.TODO, TaskPriority.LOW, 2, sprint3,
        minaPerson, saraPerson, "performance,frontend", null);
  }

  private void createScrumTask(
      String title,
      TaskStatus status,
      TaskPriority priority,
      int storyPoints,
      Cycle cycle,
      Person assignee,
      Person createdBy,
      String tags,
      LocalDateTime completedAt) {
    Task task =
        Task.builder()
            .title(title)
            .description(title + " — Scrum demo task")
            .status(status)
            .priority(priority)
            .storyPoints(storyPoints)
            .cycle(cycle)
            .project(cycle.getProject())
            .assignee(assignee)
            .createdBy(createdBy)
            .tags(tags)
            .build();
    if (completedAt != null) {
      task.setCompletedAt(completedAt);
    }
    taskRepository.save(task);
  }

  // ── Helper Methods ──────────────────────────────────────────────────────────

  /** An external stakeholder who sees only the banking project through the guest portal. */
  private void createGuestSampleData(Project project, User invitedBy) {
    if (userRepository.existsByUsername("guest")) {
      return;
    }
    createUser("guest", "demo123", UserRole.GUEST, null);
    userRepository.findByUsername("guest")
        .ifPresent(
            guest ->
                guestProjectRepository.save(
                    com.github.farzadsedaghatbin.shipflow.entity.UserProject.builder()
                        .user(guest)
                        .project(project)
                        .projectRole(
                            com.github.farzadsedaghatbin.shipflow.entity.enums.ProjectRole.VIEWER)
                        .grantedBy(invitedBy)
                        .build()));
  }

  /** A template project for "Start from template", and two pitch templates for "Use a template". */
  private void createTemplateSampleData(Project bankingProject, User owner) {
    if (projectRepository.existsByProjectKeyNotDeleted("TPL")) {
      return;
    }
    Project template =
        Project.builder()
            .name("Product Launch Template")
            .projectKey("TPL")
            .description("A reusable plan for launching a product: clone it and adjust.")
            .color("#F59E0B")
            .projectType(ProjectType.SHAPE_UP)
            .owner(owner)
            .isActive(true)
            .isTemplate(true)
            .enableRetrospectives(true)
            .createdAt(LocalDateTime.of(2026, 1, 15, 9, 0))
            .build();
    projectRepository.save(template);

    Pitch launchPage =
        Pitch.builder()
            .title("Launch landing page")
            .problemStatement("Visitors have no single place to learn about the new product.")
            .solution("One page with the value proposition, pricing and a sign-up form.")
            .noGos("No custom CMS.")
            .appetiteDays(10)
            .project(template)
            .status(PitchStatus.SHAPED)
            .build();
    pitchRepository.save(launchPage);
    for (String title : new String[] {"Write page copy", "Build sign-up form", "Set up analytics"}) {
      taskRepository.save(
          Task.builder()
              .title(title)
              .status(TaskStatus.BACKLOG)
              .priority(TaskPriority.MEDIUM)
              .project(template)
              .pitch(launchPage)
              .build());
    }

    pitchTemplateRepository.save(
        com.github.farzadsedaghatbin.shipflow.entity.PitchTemplate.builder()
            .name("Small improvement")
            .problemStatement("Who is affected, and what do they do today instead?")
            .solution("The smallest change that removes the pain.")
            .rabbitHoles("What could quietly double the work?")
            .noGos("What we are deliberately not doing.")
            .appetiteDays(5)
            .build());
    pitchTemplateRepository.save(
        com.github.farzadsedaghatbin.shipflow.entity.PitchTemplate.builder()
            .name("Payments feature")
            .project(bankingProject)
            .problemStatement("Which payment task is slow or error-prone for customers?")
            .solution("Describe the flow, including failure and retry states.")
            .risks("Compliance review, third-party gateway limits.")
            .noGos("No new payment provider.")
            .appetiteDays(10)
            .build());
  }

  private void createUser(String username, String password, UserRole role, Person person) {
    if (!userRepository.existsByUsername(username)) {
      User user =
          User.builder()
              .username(username)
              .password(passwordEncoder.encode(password))
              .role(role)
              .person(person)
              .isActive(true)
              .build();
      userRepository.save(user);
    }
  }

  private Person createPerson(String name, String email, String skills, String avatarUrl) {
    Person person =
        Person.builder()
            .name(name)
            .email(email)
            .skills(skills)
            .avatarUrl(avatarUrl)
            .isActive(true)
            .createdAt(LocalDateTime.now())
            .build();
    return personRepository.save(person);
  }

  private void createAssignment(
      Person person, Team team, TeamMemberRole role, LocalDate startDate, LocalDate endDate) {
    createAssignment(person, team, role, startDate, endDate, true);
  }

  private void createAssignment(
      Person person,
      Team team,
      TeamMemberRole role,
      LocalDate startDate,
      LocalDate endDate,
      boolean isActive) {
    TeamAssignment assignment =
        TeamAssignment.builder()
            .person(person)
            .team(team)
            .role(role)
            .startDate(startDate)
            .endDate(endDate)
            .isActive(isActive)
            .build();
    teamAssignmentRepository.save(assignment);
  }

  private void createWorkLog(
      Person person, Pitch pitch, LocalDate date, BigDecimal hours, String note) {
    WorkLog workLog =
        WorkLog.builder().person(person).pitch(pitch).date(date).hoursSpent(hours).note(note).build();
    workLogRepository.save(workLog);
  }

  private Task createTask(
      String title,
      String description,
      TaskStatus status,
      TaskPriority priority,
      BigDecimal estimateHours,
      BigDecimal actualHours,
      Cycle cycle,
      Person assignee,
      Person pairAssignee,
      Person createdBy,
      LocalDate dueDate,
      String tags) {
    Task task =
        Task.builder()
            .title(title)
            .description(description)
            .status(status)
            .priority(priority)
            .estimateHours(estimateHours)
            .actualHours(actualHours)
            .cycle(cycle)
            // tasks.project_id is NOT NULL; H2 does not enforce it because the schema there comes
            // from the entities, where the relation is nullable.
            .project(cycle.getProject())
            .assignee(assignee)
            .pairAssignee(pairAssignee)
            .createdBy(createdBy)
            .dueDate(dueDate)
            .tags(tags)
            .build();

    if (status == TaskStatus.DONE) {
      task.setCompletedAt(LocalDateTime.now().minusDays(1));
    }

    return taskRepository.save(task);
  }

  private void createHillChartPoints(
      Pitch pitch, int backendPos, int frontendPos, int testingPos, int integrationPos) {
    hillChartPointRepository.save(
        HillChartPoint.builder()
            .pitch(pitch)
            .scope("Backend Services")
            .description("API endpoints, business logic, and data layer for " + pitch.getTitle())
            .position(backendPos)
            .build());

    hillChartPointRepository.save(
        HillChartPoint.builder()
            .pitch(pitch)
            .scope("Frontend UI")
            .description("Screens, components, and interactions for " + pitch.getTitle())
            .position(frontendPos)
            .build());

    hillChartPointRepository.save(
        HillChartPoint.builder()
            .pitch(pitch)
            .scope("Testing & QA")
            .description("Unit tests, integration tests, and manual QA")
            .position(testingPos)
            .build());

    hillChartPointRepository.save(
        HillChartPoint.builder()
            .pitch(pitch)
            .scope("Third-party Integration")
            .description("PSP, notification services, external API connections")
            .position(integrationPos)
            .build());
  }

  private void createRetroItem(
      Retrospective retro, String content, RetroColumnType columnType, User author, int votes) {
    RetroItem item =
        RetroItem.builder()
            .content(content)
            .columnType(columnType)
            .retrospective(retro)
            .author(author)
            .isAnonymous(false)
            .voteCount(votes)
            .actedOn(columnType == RetroColumnType.ACTIONS)
            .createdAt(retro.getCreatedAt().plusMinutes(votes * 3L))
            .updatedAt(retro.getCreatedAt().plusMinutes(votes * 3L))
            .build();
    retroItemRepository.save(item);
  }

  private void createCustomDashboards(Person... persons) {
    for (Person person : persons) {
      User userEntity = userRepository.findByPersonId(person.getId()).orElse(null);
      if (userEntity == null) continue;

      CustomDashboard dashboard =
          CustomDashboard.builder()
              .user(userEntity)
              .name(person.getName() + "'s Dashboard")
              .isDefault(true)
              .build();
      customDashboardRepository.save(dashboard);
    }
  }

  private void createUserPreferences(Person... persons) {
    for (Person person : persons) {
      User userEntity = userRepository.findByPersonId(person.getId()).orElse(null);
      if (userEntity == null) continue;

      UserPreference pref = UserPreference.builder().user(userEntity).build();
      userPreferenceRepository.save(pref);
    }
  }

  private void createDashboardNotifications(User... users) {
    String[] taskTitles = {
      "Payment webhook handler",
      "Biometric auth flow review",
      "IBAN validation service",
      "Prometheus monitoring setup",
      "Transfer confirmation screen"
    };
    String[] pitchTitles = {
      "Instant Transfer UI",
      "Biometric Login Flow",
      "Card Freeze & Unfreeze",
      "Spending Analytics Dashboard",
      "Session Management Overhaul"
    };

    for (int i = 0; i < users.length; i++) {
      User user = users[i];

      dashboardNotificationRepository.save(
          DashboardNotification.builder()
              .user(user)
              .type("TASK_ASSIGNED")
              .title("New Task Assigned")
              .message("You have been assigned: " + taskTitles[i % taskTitles.length])
              .isRead(false)
              .createdAt(LocalDateTime.now().minusHours(i + 1))
              .build());

      dashboardNotificationRepository.save(
          DashboardNotification.builder()
              .user(user)
              .type("PITCH_STATUS_CHANGED")
              .title("Pitch Status Updated")
              .message(
                  "Pitch '"
                      + pitchTitles[i % pitchTitles.length]
                      + "' moved to "
                      + (i % 2 == 0 ? "IN_PROGRESS" : "TESTING"))
              .isRead(true)
              .createdAt(LocalDateTime.now().minusDays(i + 1))
              .build());

      if (i % 2 == 0) {
        dashboardNotificationRepository.save(
            DashboardNotification.builder()
                .user(user)
                .type("MENTION")
                .title("You were mentioned")
                .message("@" + (i == 0 ? "ali" : "sara") + " mentioned you in a comment on 'Instant Transfer UI'")
                .isRead(false)
                .createdAt(LocalDateTime.now().minusMinutes(30 + i * 15))
                .build());
      }
    }
  }

  private void createRiskFeedback(Pitch pitch, User... reviewers) {
    for (int i = 0; i < reviewers.length; i++) {
      RiskFeedback feedback =
          RiskFeedback.builder()
              .pitch(pitch)
              .user(reviewers[i])
              .originalRiskScore(i == 0 ? 72 : 55)
              .rating(FeedbackRating.ACCURATE)
              .suggestedRiskScore(i == 0 ? 75 : null)
              .notes(
                  i == 0
                      ? "PSP dependency is the main risk — sandbox flakiness already cost us time. "
                          + "Add WireMock stub before next cycle."
                      : "Scope is well-defined. Main concern is Samsung device coverage for biometrics.")
              .missedFactors(
                  i == 0
                      ? "Consider adding integration test against real PSP in staging, not just sandbox"
                      : "Device fragmentation risk for biometric APIs on custom Android ROMs")
              .build();
      riskFeedbackRepository.save(feedback);
    }
  }

  private void createRoadmapData(
      Project bankingProject, Project devopsProject, User saraUser, User aliUser) {

    // ── MBA Initiatives ───────────────────────────────────────────────────────
    Initiative securityInitiative =
        Initiative.builder()
            .name("Security & Compliance 2026")
            .description(
                "Achieve PCI-DSS Level 1 compliance. Implement biometric auth, "
                    + "token rotation, fraud detection, and full audit trail.")
            .status(InitiativeStatus.IN_PROGRESS)
            .color("#EF4444")
            .targetStartDate(LocalDate.of(2026, 1, 1))
            .targetEndDate(LocalDate.of(2026, 6, 30))
            .project(bankingProject)
            .owner(saraUser)
            .sortOrder(1)
            .build();
    initiativeRepository.save(securityInitiative);

    Initiative paymentsInitiative =
        Initiative.builder()
            .name("Payments Excellence 2026")
            .description(
                "Make payments instant, reliable, and intelligent. "
                    + "Instant transfers, recurring payments, spending analytics.")
            .status(InitiativeStatus.IN_PROGRESS)
            .color("#3B82F6")
            .targetStartDate(LocalDate.of(2026, 2, 1))
            .targetEndDate(LocalDate.of(2026, 9, 30))
            .project(bankingProject)
            .owner(saraUser)
            .sortOrder(2)
            .build();
    initiativeRepository.save(paymentsInitiative);

    // ── MBA Epics ──────────────────────────────────────────────────────────────
    Epic authEpic =
        Epic.builder()
            .name("Authentication Modernisation")
            .description("Replace password-only auth with biometric + OTP. Session hygiene overhaul.")
            .status(EpicStatus.IN_PROGRESS)
            .initiative(securityInitiative)
            .project(bankingProject)
            .owner(saraUser)
            .targetStartDate(LocalDate.of(2026, 1, 15))
            .targetEndDate(LocalDate.of(2026, 3, 31))
            .sortOrder(1)
            .build();
    epicRepository.save(authEpic);

    Epic paymentsEpic =
        Epic.builder()
            .name("Instant Payment Flow")
            .description("End-to-end instant transfer UI, IBAN validation, idempotency, and analytics.")
            .status(EpicStatus.IN_PROGRESS)
            .initiative(paymentsInitiative)
            .project(bankingProject)
            .owner(saraUser)
            .targetStartDate(LocalDate.of(2026, 3, 15))
            .targetEndDate(LocalDate.of(2026, 5, 31))
            .sortOrder(1)
            .build();
    epicRepository.save(paymentsEpic);

    // ── MBA Releases ───────────────────────────────────────────────────────────
    Release v15Release =
        Release.builder()
            .name("v1.5 — Biometric Authentication")
            .description("Biometric login, session management overhaul. PCI-DSS compliant.")
            .version("1.5.0")
            .status(ReleaseStatus.RELEASED)
            .project(bankingProject)
            .releaseDate(LocalDate.of(2026, 3, 14))
            .build();
    releaseRepository.save(v15Release);

    Release v20Release =
        Release.builder()
            .name("v2.0 — Payments Overhaul")
            .description("Instant transfer UI, IBAN validation, spending analytics, card freeze.")
            .version("2.0.0")
            .status(ReleaseStatus.IN_PROGRESS)
            .project(bankingProject)
            .releaseDate(LocalDate.of(2026, 5, 20))
            .build();
    releaseRepository.save(v20Release);

    // ── DVP Initiative ─────────────────────────────────────────────────────────
    Initiative infraInitiative =
        Initiative.builder()
            .name("Platform Reliability 2026")
            .description(
                "SLA 99.9% uptime. Full observability stack, GitOps deployments, "
                    + "automated DR, and security hardening.")
            .status(InitiativeStatus.IN_PROGRESS)
            .color("#10B981")
            .targetStartDate(LocalDate.of(2026, 1, 10))
            .targetEndDate(LocalDate.of(2026, 12, 31))
            .project(devopsProject)
            .owner(aliUser)
            .sortOrder(1)
            .build();
    initiativeRepository.save(infraInitiative);

    // ── DVP Epics (Kanban: tasks sit under epics on the roadmap, v1.14.5) ─────
    Epic observabilityEpic =
        epicRepository.save(
            Epic.builder()
                .name("Observability Stack")
                .description("Metrics, logs and traces for every service.")
                .status(EpicStatus.IN_PROGRESS)
                .initiative(infraInitiative)
                .project(devopsProject)
                .targetStartDate(LocalDate.of(2026, 1, 20))
                .targetEndDate(LocalDate.of(2026, 4, 30))
                .sortOrder(1)
                .build());
    Epic gitopsEpic =
        epicRepository.save(
            Epic.builder()
                .name("GitOps Deployments")
                .description("Declarative, auditable deployments via Argo CD.")
                .status(EpicStatus.PLANNED)
                .initiative(infraInitiative)
                .project(devopsProject)
                .targetStartDate(LocalDate.of(2026, 4, 1))
                .targetEndDate(LocalDate.of(2026, 7, 31))
                .sortOrder(2)
                .build());

    taskRepository.save(
        Task.builder()
            .title("Roll out Prometheus + Grafana")
            .status(TaskStatus.DONE)
            .priority(TaskPriority.HIGH)
            .category(TaskCategory.DEBT_IMPROVEMENT)
            .project(devopsProject)
            .epic(observabilityEpic)
            .build());
    taskRepository.save(
        Task.builder()
            .title("Centralised log shipping")
            .status(TaskStatus.IN_PROGRESS)
            .priority(TaskPriority.MEDIUM)
            .category(TaskCategory.DEBT_IMPROVEMENT)
            .project(devopsProject)
            .epic(observabilityEpic)
            .build());
    taskRepository.save(
        Task.builder()
            .title("Bootstrap Argo CD")
            .status(TaskStatus.TODO)
            .priority(TaskPriority.MEDIUM)
            .category(TaskCategory.DEBT_IMPROVEMENT)
            .project(devopsProject)
            .epic(gitopsEpic)
            .build());

    // Observability must land before GitOps (source BLOCKS target)
    epicDependencyRepository.save(
        com.github.farzadsedaghatbin.shipflow.entity.EpicDependency.builder()
            .sourceEpic(observabilityEpic)
            .targetEpic(gitopsEpic)
            .dependencyType(com.github.farzadsedaghatbin.shipflow.entity.enums.DependencyType.BLOCKS)
            .build());
  }

  private void createWiseArchitectureHistory(
      User adminUser, User saraUser, User aliUser, User minaUser,
      Pitch instantTransfer, Pitch biometricLogin, Pitch sessionOverhaul) {

    // ── Conversation 1: Sara — Instant Transfer Architecture ──────────────────
    String conv1Id = "conv-wise-" + UUID.randomUUID().toString().substring(0, 8);
    LocalDateTime conv1Start = LocalDateTime.now().minusDays(5);

    wiseArchitectureAdviceRepository.save(
        WiseArchitectureAdvice.builder()
            .conversationId(conv1Id)
            .pitch(instantTransfer)
            .userId(saraUser.getId())
            .messageType("INITIAL_SOLUTION")
            .userMessage("Initial solution request")
            .aiResponse(
                "## Backend Spring — Idempotent Payment API\n\n"
                    + "Design pattern: **Idempotent REST + Outbox Pattern** for reliable payment processing.\n\n"
                    + "### Architecture\n"
                    + "- **X-Idempotency-Key header** (UUID v4 from client) — stored in `transfer_idempotency` table\n"
                    + "- **Outbox table** — `payment_outbox(id, payload, status, created_at, processed_at)` for retry safety\n"
                    + "- **PaymentService** — checks idempotency cache first, processes if new, returns cached result if duplicate\n\n"
                    + "### Implementation Steps\n"
                    + "1. **Idempotency table** (~2h) — Flyway migration, unique constraint on (user_id, idempotency_key)\n"
                    + "2. **PaymentService guard** (~3h) — check cache on entry, return cached on duplicate\n"
                    + "3. **Outbox processor** (~4h) — `@Scheduled` job retries PENDING outbox entries with exponential backoff\n"
                    + "4. **PSP adapter** (~3h) — Stripe/PSP SDK wrapped behind `PaymentGatewayPort` interface\n\n"
                    + "### Recommended Libraries\n"
                    + "- **resilience4j-spring-boot3** — Circuit breaker around PSP calls\n"
                    + "- **spring-retry** — Declarative retry for transient network errors\n"
                    + "- **iban4j** v3.2.7 — IBAN format validation for 42 SEPA countries")
            .techStacks("BACKEND_SPRING")
            .hasFigmaContext(false)
            .hasGitHubContext(true)
            .hasRoadmapContext(true)
            .processingTimeMs(5840L)
            .feedbackHelpful(true)
            .feedbackText("Exactly what we needed. The idempotency design solves the double-submission bug perfectly.")
            .feedbackAt(conv1Start.plusHours(3))
            .createdAt(conv1Start)
            .updatedAt(conv1Start.plusHours(3))
            .build());

    wiseArchitectureAdviceRepository.save(
        WiseArchitectureAdvice.builder()
            .conversationId(conv1Id)
            .pitch(instantTransfer)
            .userId(saraUser.getId())
            .messageType("FOLLOW_UP_QUESTION")
            .userMessage("What TTL should we use for the idempotency cache?")
            .aiResponse(null)
            .techStacks("BACKEND_SPRING")
            .hasFigmaContext(false)
            .hasGitHubContext(false)
            .hasRoadmapContext(false)
            .processingTimeMs(null)
            .createdAt(conv1Start.plusDays(1))
            .updatedAt(conv1Start.plusDays(1))
            .build());

    wiseArchitectureAdviceRepository.save(
        WiseArchitectureAdvice.builder()
            .conversationId(conv1Id)
            .pitch(instantTransfer)
            .userId(saraUser.getId())
            .messageType("FOLLOW_UP_ANSWER")
            .userMessage("What TTL should we use for the idempotency cache?")
            .aiResponse(
                "For payment idempotency, **24 hours** is the industry standard (Stripe, Adyen both use this).\n\n"
                    + "Rationale:\n"
                    + "- Long enough to catch retries from network failures or app crashes\n"
                    + "- Short enough to avoid false-positive rejection of legitimate re-submissions days later\n"
                    + "- Set TTL via scheduled cleanup job rather than relying on DB row TTL for auditability\n\n"
                    + "Implementation: `TIMESTAMPTZ expires_at = created_at + INTERVAL '24 hours'`\n"
                    + "Nightly cleanup job deletes expired records to keep the table lean.")
            .techStacks("BACKEND_SPRING")
            .hasFigmaContext(false)
            .hasGitHubContext(false)
            .hasRoadmapContext(false)
            .processingTimeMs(1820L)
            .createdAt(conv1Start.plusDays(1).plusMinutes(4))
            .updatedAt(conv1Start.plusDays(1).plusMinutes(4))
            .build());

    // ── Conversation 2: Ali — Biometric Auth Backend ──────────────────────────
    String conv2Id = "conv-wise-" + UUID.randomUUID().toString().substring(0, 8);
    LocalDateTime conv2Start = LocalDateTime.now().minusDays(45);

    wiseArchitectureAdviceRepository.save(
        WiseArchitectureAdvice.builder()
            .conversationId(conv2Id)
            .pitch(biometricLogin)
            .userId(aliUser.getId())
            .messageType("INITIAL_SOLUTION")
            .userMessage("Initial solution request")
            .aiResponse(
                "## Backend Spring — Biometric Auth (Zero Server-Side Biometric Data)\n\n"
                    + "**Core principle**: Biometric verification happens entirely on-device. "
                    + "The server only sees a standard JWT request — no biometric data ever transmitted.\n\n"
                    + "### Flow\n"
                    + "1. **Enrollment**: User enables biometric on device → app generates a device-bound key pair\n"
                    + "2. **Public key registration**: `POST /api/auth/devices` stores `(userId, deviceId, publicKey)`\n"
                    + "3. **Login**: Biometric unlocks private key → signs a challenge → server verifies signature\n"
                    + "4. **JWT issuance**: Standard JWT issued on successful signature verification\n\n"
                    + "### Implementation Steps\n"
                    + "1. **Device registration endpoint** (~3h)\n"
                    + "2. **Challenge generation** (~2h) — time-bound HMAC challenge (30s TTL)\n"
                    + "3. **Signature verification** (~3h) — ECDSA P-256 via Java Security\n"
                    + "4. **JWT with device binding claim** (~1h) — include `device_id` in JWT for audit\n\n"
                    + "### PCI-DSS 8.3.1 Compliance\n"
                    + "This architecture satisfies PCI-DSS 8.3.1 (multi-factor authentication) "
                    + "because 'something you are' (biometric) + 'something you have' (device key) = MFA.")
            .techStacks("BACKEND_SPRING")
            .hasFigmaContext(false)
            .hasGitHubContext(true)
            .hasRoadmapContext(false)
            .processingTimeMs(6210L)
            .feedbackHelpful(true)
            .feedbackAt(conv2Start.plusHours(2))
            .createdAt(conv2Start)
            .updatedAt(conv2Start.plusHours(2))
            .build());

    // ── Conversation 3: Admin — Session Management ────────────────────────────
    String conv3Id = "conv-wise-" + UUID.randomUUID().toString().substring(0, 8);
    LocalDateTime conv3Start = LocalDateTime.now().minusDays(40);

    wiseArchitectureAdviceRepository.save(
        WiseArchitectureAdvice.builder()
            .conversationId(conv3Id)
            .pitch(sessionOverhaul)
            .userId(adminUser.getId())
            .messageType("INITIAL_SOLUTION")
            .userMessage("Initial solution request")
            .aiResponse(
                "## Backend Spring — Refresh Token Rotation with Per-Device Sessions\n\n"
                    + "### Architecture\n"
                    + "- **`user_sessions` table**: `(id, user_id, device_id, device_name, "
                    + "refresh_token_hash, last_seen_at, last_ip, created_at, revoked_at)`\n"
                    + "- **Token rotation**: Each `/auth/refresh` call issues a NEW refresh token "
                    + "and immediately revokes the old one\n"
                    + "- **Revocation**: SET `revoked_at = NOW()` — soft delete for audit trail\n\n"
                    + "### Implementation Steps\n"
                    + "1. **Session table** (~2h) — Flyway migration, index on `refresh_token_hash`\n"
                    + "2. **TokenService refactor** (~3h) — store SHA-256 hash of refresh token\n"
                    + "3. **Rotation logic** (~2h) — atomic swap: revoke old, issue new in single transaction\n"
                    + "4. **List sessions endpoint** (~1h) — `GET /api/auth/sessions`\n"
                    + "5. **Revoke session endpoint** (~1h) — `DELETE /api/auth/sessions/{id}`\n\n"
                    + "### Security Notes\n"
                    + "Never store raw refresh token — only SHA-256 hash. "
                    + "This prevents mass token exposure if DB is breached.")
            .techStacks("BACKEND_SPRING")
            .hasFigmaContext(false)
            .hasGitHubContext(false)
            .hasRoadmapContext(true)
            .processingTimeMs(4930L)
            .createdAt(conv3Start)
            .updatedAt(conv3Start)
            .build());

    log.info("WISE Architecture advice history created: 3 conversations, 7 entries");
  }

  // ── Saved Views ──────────────────────────────────────────────────────────────

  private void createSampleSavedViews(User adminUser, User saraUser, Long bankingProjectId,
      Long devopsProjectId) {

    // Admin — "High Priority Bugs" (Mobile Banking App)
    savedViewRepository.save(
        SavedView.builder()
            .userId(adminUser.getId())
            .projectId(bankingProjectId)
            .name("High Priority Bugs")
            .filters("{\"statusFilter\":[\"BACKLOG\",\"TODO\"],"
                + "\"priorityFilter\":[\"URGENT\",\"HIGH\"],"
                + "\"activeCategory\":\"BUG_FIX\","
                + "\"sortBy\":\"priority\","
                + "\"sortOrder\":\"desc\"}")
            .isDefault(false)
            .build());

    // Admin — "My Tasks In Progress" (Mobile Banking App) — marked as default
    savedViewRepository.save(
        SavedView.builder()
            .userId(adminUser.getId())
            .projectId(bankingProjectId)
            .name("My Tasks In Progress")
            .filters("{\"statusFilter\":[\"IN_PROGRESS\"],"
                + "\"assigneeFilter\":[" + adminUser.getId() + "],"
                + "\"sortBy\":\"updatedAt\","
                + "\"sortOrder\":\"desc\"}")
            .isDefault(true)
            .build());

    // Sara — "Blocked Items" (Mobile Banking App)
    savedViewRepository.save(
        SavedView.builder()
            .userId(saraUser.getId())
            .projectId(bankingProjectId)
            .name("Blocked Items")
            .filters("{\"statusFilter\":[\"BLOCKED\"],"
                + "\"dependencyFilter\":\"blocked\","
                + "\"sortBy\":\"createdAt\","
                + "\"sortOrder\":\"asc\"}")
            .isDefault(false)
            .build());

    // Admin — "All Open" (DevOps Platform)
    savedViewRepository.save(
        SavedView.builder()
            .userId(adminUser.getId())
            .projectId(devopsProjectId)
            .name("All Open")
            .filters("{\"statusFilter\":[\"BACKLOG\",\"TODO\",\"IN_PROGRESS\",\"BLOCKED\",\"IN_REVIEW\"],"
                + "\"sortBy\":\"priority\","
                + "\"sortOrder\":\"desc\"}")
            .isDefault(true)
            .build());

    log.info("Saved views sample data created: 4 entries");
  }

  /** Seeds demo import job history so the Import History page shows realistic entries. */
  private void createSampleImportJobs(User adminUser, User saraUser) {
    // Completed Jira import (with a few row-level errors)
    importJobRepository.save(
        ImportJob.builder()
            .fileName("jira-mobile-banking-export.csv")
            .sourceFormat(ImportSourceFormat.JIRA_CSV)
            .status(ImportJobStatus.COMPLETED)
            .totalRows(142)
            .importedRows(139)
            .failedRows(3)
            .errorLog(
                "Row 47: missing 'Summary' field — skipped\n"
                    + "Row 93: unrecognised status 'AWAITING_REVIEW' — mapped to IN_PROGRESS\n"
                    + "Row 118: empty assignee — task created unassigned")
            .createdBy(adminUser)
            .createdAt(LocalDateTime.of(2026, 5, 10, 14, 23))
            .completedAt(LocalDateTime.of(2026, 5, 10, 14, 24))
            .build());

    // Completed Linear import (clean — zero failures)
    importJobRepository.save(
        ImportJob.builder()
            .fileName("linear-devops-issues.csv")
            .sourceFormat(ImportSourceFormat.LINEAR_CSV)
            .status(ImportJobStatus.COMPLETED)
            .totalRows(58)
            .importedRows(58)
            .failedRows(0)
            .errorLog(null)
            .createdBy(saraUser != null ? saraUser : adminUser)
            .createdAt(LocalDateTime.of(2026, 5, 15, 9, 5))
            .completedAt(LocalDateTime.of(2026, 5, 15, 9, 6))
            .build());

    // Completed Jira CSV import (~50 tasks — small project snapshot)
    importJobRepository.save(
        ImportJob.builder()
            .fileName("jira-payments-backlog-small.csv")
            .sourceFormat(ImportSourceFormat.JIRA_CSV)
            .status(ImportJobStatus.COMPLETED)
            .totalRows(52)
            .importedRows(50)
            .failedRows(2)
            .errorLog(
                "Row 21: missing 'Assignee' field — task created unassigned\n"
                    + "Row 38: invalid priority value 'HOTFIX' — defaulted to MEDIUM")
            .createdBy(adminUser)
            .createdAt(LocalDateTime.of(2026, 5, 18, 11, 30))
            .completedAt(LocalDateTime.of(2026, 5, 18, 11, 31))
            .build());

    // Completed Linear API import (~30 tasks via OAuth)
    importJobRepository.save(
        ImportJob.builder()
            .fileName("linear-api-import")
            .sourceFormat(ImportSourceFormat.LINEAR_API)
            .status(ImportJobStatus.COMPLETED)
            .totalRows(30)
            .importedRows(30)
            .failedRows(0)
            .errorLog(null)
            .createdBy(saraUser != null ? saraUser : adminUser)
            .createdAt(LocalDateTime.of(2026, 5, 20, 14, 0))
            .completedAt(LocalDateTime.of(2026, 5, 20, 14, 2))
            .build());

    // Failed Jira API import — OAuth token expired
    importJobRepository.save(
        ImportJob.builder()
            .fileName("jira-api-import")
            .sourceFormat(ImportSourceFormat.JIRA_API)
            .status(ImportJobStatus.FAILED)
            .totalRows(0)
            .importedRows(0)
            .failedRows(0)
            .errorLog("OAuth token expired — please re-authorise the Jira integration and retry")
            .createdBy(adminUser)
            .createdAt(LocalDateTime.of(2026, 5, 21, 10, 15))
            .completedAt(LocalDateTime.of(2026, 5, 21, 10, 15))
            .build());

    log.info("Import jobs sample data created: 5 demo entries (Jira CSV x2, Linear CSV, Linear API, Jira API failed)");
    createSsoSampleData();
  }

  private void createSsoSampleData() {
    if (identityProviderRepository.count() > 0) return;

    identityProviderRepository.save(
        IdentityProvider.builder()
            .name("Demo Okta (OIDC)")
            .providerType(ProviderType.OIDC)
            .clientId("0oa1demo00000000000")
            .clientSecret("demo-secret-not-real")
            .metadataUrl("https://demo.okta.com/.well-known/openid-configuration")
            .isEnabled(false)
            .enforceSso(false)
            .build());

    identityProviderRepository.save(
        IdentityProvider.builder()
            .name("Demo Azure AD (SAML 2.0)")
            .providerType(ProviderType.SAML2)
            .entityId("https://sts.windows.net/demo-tenant-id/")
            .ssoUrl("https://login.microsoftonline.com/demo-tenant-id/saml2")
            .metadataUrl("https://login.microsoftonline.com/demo-tenant-id/federationmetadata/2007-06/federationmetadata.xml")
            .isEnabled(false)
            .enforceSso(false)
            .build());

    log.info("SSO sample data created: 2 demo identity providers (Okta OIDC, Azure AD SAML2) — both disabled by default");
  }

  /**
   * Seeds Betting Table slots for the active cycle so the slot-allocation UI renders with real
   * tracks. Payments Team gets 3 slots (two assigned to in-cycle pitches, one open); Auth Team gets
   * 2 open slots. Idempotent — guarded by row count.
   */
  private void createBettingSlots(
      Cycle activeCycle, Team paymentsTeam, Team authTeam, Pitch firstPitch, Pitch secondPitch) {
    if (bettingSlotRepository.count() > 0) {
      return;
    }

    LocalDate start = activeCycle.getStartDate();
    LocalDate end = activeCycle.getEndDate();

    // Payments Team track — 3 slots, first two filled with the active-cycle pitches
    bettingSlotRepository.save(
        BettingSlot.builder()
            .cycle(activeCycle)
            .team(paymentsTeam)
            .pitch(firstPitch)
            .position(0)
            .startDate(start)
            .endDate(end)
            .notes("Primary bet for the Payments track this cycle.")
            .build());
    bettingSlotRepository.save(
        BettingSlot.builder()
            .cycle(activeCycle)
            .team(paymentsTeam)
            .pitch(secondPitch)
            .position(1)
            .startDate(start)
            .endDate(end)
            .notes("Secondary bet — derives from existing TransactionService, low risk.")
            .build());
    bettingSlotRepository.save(
        BettingSlot.builder()
            .cycle(activeCycle)
            .team(paymentsTeam)
            .position(2)
            .startDate(start)
            .endDate(end)
            .notes("Open slot — reserved for cooldown spillover.")
            .build());

    // Auth Team track — 2 open slots
    bettingSlotRepository.save(
        BettingSlot.builder()
            .cycle(activeCycle)
            .team(authTeam)
            .position(0)
            .startDate(start)
            .endDate(end)
            .notes("Open slot — awaiting a shaped auth pitch.")
            .build());
    bettingSlotRepository.save(
        BettingSlot.builder()
            .cycle(activeCycle)
            .team(authTeam)
            .position(1)
            .startDate(start)
            .endDate(end)
            .build());

    log.info(
        "Betting slot sample data created: 5 slots (3 Payments Team, 2 Auth Team) for cycle '{}'",
        activeCycle.getName());
  }

  private void createWorkflowAutomationSampleData(Project project) {
    if (workflowAutomationRepository.count() > 0) return;

    // Use the first 3 built-in templates as-is so the demo looks realistic
    var templates = workflowAutomationTemplateRepository.findAllByOrderBySortOrderAsc();
    if (templates.isEmpty()) return;

    WorkflowAutomationTemplate notifyCompleted = templates.get(0);
    WorkflowAutomationTemplate notifyPitchChange = templates.size() > 5 ? templates.get(5) : templates.get(0);
    WorkflowAutomationTemplate cycleStart = templates.size() > 7 ? templates.get(7) : templates.get(0);

    WorkflowAutomation taskDoneRule = workflowAutomationRepository.save(WorkflowAutomation.builder()
        .name("Notify team on task completion")
        .description("Fires when any task is marked done and notifies all project members.")
        .project(project)
        .triggerType(TriggerType.TASK_COMPLETED)
        .actionType(ActionType.NOTIFY_PROJECT_MEMBERS)
        .triggerConfig("{}")
        .actionConfig("{\"message\":\"A task was completed: {{taskTitle}}\"}")
        .enabled(true)
        .template(notifyCompleted)
        .executionCount(47L)
        .lastTriggeredAt(LocalDateTime.of(2026, 6, 14, 10, 22))
        .build());

    WorkflowAutomation pitchChangeRule = workflowAutomationRepository.save(WorkflowAutomation.builder()
        .name("Alert on pitch status change")
        .description("Notifies team when a pitch moves to Shaped or Approved.")
        .project(project)
        .triggerType(TriggerType.PITCH_STATUS_CHANGED)
        .actionType(ActionType.NOTIFY_PROJECT_MEMBERS)
        .triggerConfig("{\"toStatus\":[\"SHAPED\",\"APPROVED\"]}")
        .actionConfig("{\"message\":\"Pitch {{pitchTitle}} moved to {{newStatus}}.\"}")
        .enabled(true)
        .template(notifyPitchChange)
        .executionCount(8L)
        .lastTriggeredAt(LocalDateTime.of(2026, 6, 10, 15, 0))
        .build());

    WorkflowAutomation cycleStartRule = workflowAutomationRepository.save(WorkflowAutomation.builder()
        .name("Cycle kick-off notification")
        .description("Sends a kick-off message when a cycle transitions to In Progress.")
        .project(project)
        .triggerType(TriggerType.CYCLE_STARTED)
        .actionType(ActionType.NOTIFY_PROJECT_MEMBERS)
        .triggerConfig("{}")
        .actionConfig("{\"message\":\"Cycle {{cycleName}} has started! Let's ship it.\"}")
        .enabled(true)
        .template(cycleStart)
        .executionCount(3L)
        .lastTriggeredAt(LocalDateTime.of(2026, 5, 28, 9, 0))
        .build());

    workflowAutomationRepository.save(WorkflowAutomation.builder()
        .name("Scope creep webhook alert")
        .description("POSTs to Slack when scope creep is detected in the active cycle.")
        .project(project)
        .triggerType(TriggerType.SCOPE_CREEP_DETECTED)
        .actionType(ActionType.SEND_WEBHOOK)
        .triggerConfig("{}")
        .actionConfig("{\"url\":\"https://hooks.slack.com/services/demo\",\"method\":\"POST\"}")
        .enabled(false)
        .executionCount(0L)
        .build());

    createWorkflowAutomationExecutions(taskDoneRule, pitchChangeRule, cycleStartRule);

    // A ShipFlow Agent loop (S71): a weekday standup digest delivered in-app (the demo has no
    // Slack/Teams). Enabled, so the scheduler gives it a slot and it really runs.
    var agentTemplate = templates.stream()
        .filter(t -> t.getActionType() == ActionType.AGENT_STANDUP_DIGEST).findFirst().orElse(null);
    WorkflowAutomation standupRule = workflowAutomationRepository.save(WorkflowAutomation.builder()
        .name("Daily standup digest")
        .description("Every weekday morning the ShipFlow Agent posts what moved, what is blocked and what is overdue.")
        .project(project)
        .triggerType(TriggerType.SCHEDULE)
        .actionType(ActionType.AGENT_STANDUP_DIGEST)
        .triggerConfig("{\"cron\":\"0 0 9 * * MON-FRI\",\"timezone\":\"UTC\"}")
        .actionConfig("{\"channels\":[\"IN_APP\"],\"lookbackHours\":24,\"useAi\":true}")
        .enabled(true)
        .template(agentTemplate)
        .executionCount(2L)
        .lastTriggeredAt(LocalDateTime.of(2026, 6, 15, 9, 0))
        .build());
    saveExecution(standupRule, "SCHEDULE", "{\"trigger\":\"SCHEDULE\",\"scheduledFor\":\"2026-06-12T09:00:00Z\"}",
        AutomationExecutionStatus.SUCCESS, "Sent to In-app (4 members)", LocalDateTime.of(2026, 6, 12, 9, 0));
    saveExecution(standupRule, "SCHEDULE", "{\"trigger\":\"SCHEDULE\",\"scheduledFor\":\"2026-06-15T09:00:00Z\"}",
        AutomationExecutionStatus.SUCCESS, "Sent to In-app (4 members) (with an AI summary)",
        LocalDateTime.of(2026, 6, 15, 9, 0));

    log.info("Workflow automation sample data created: 5 demo rules for project '{}'", project.getName());
  }

  /**
   * Seeds a realistic sample of execution-history rows for the demo automation rules so the
   * "Execution History" tab renders instead of an empty state. Not every counted execution is
   * materialised (the rules advertise 47/8/3); ~18 representative rows spread across the two weeks
   * leading up to each rule's lastTriggeredAt are enough for the UI. Idempotent via the rules-block
   * count guard in the caller.
   */
  private void createWorkflowAutomationExecutions(
      WorkflowAutomation taskDoneRule,
      WorkflowAutomation pitchChangeRule,
      WorkflowAutomation cycleStartRule) {

    // ── "Notify team on task completion" — mostly SUCCESS, one FAILURE ──────────
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"Wire OTP confirmation screen\",\"taskId\":101}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 2, 9, 14));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"IBAN validation service\",\"taskId\":104}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 4, 11, 30));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"Transfer fee preview component\",\"taskId\":108}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 6, 16, 5));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"Animated success state\",\"taskId\":112}",
        AutomationExecutionStatus.FAILURE,
        "Notification delivery failed: SMTP timeout after 3 retries.",
        LocalDateTime.of(2026, 6, 8, 8, 42));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"Spending category aggregation\",\"taskId\":118}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 9, 13, 20));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"Donut chart for category split\",\"taskId\":121}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 11, 10, 55));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"Biggest transactions list\",\"taskId\":125}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 12, 15, 10));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"Beneficiary selection flow\",\"taskId\":130}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 13, 17, 48));
    saveExecution(taskDoneRule, "TASK_COMPLETED",
        "{\"taskTitle\":\"OTP rate-limit guard\",\"taskId\":134}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 14, 10, 22));

    // ── "Alert on pitch status change" — SUCCESS with one SKIPPED ──────────────
    saveExecution(pitchChangeRule, "PITCH_STATUS_CHANGED",
        "{\"pitchTitle\":\"Card Freeze & Unfreeze\",\"newStatus\":\"SHAPED\"}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 5, 30, 9, 0));
    saveExecution(pitchChangeRule, "PITCH_STATUS_CHANGED",
        "{\"pitchTitle\":\"Instant Transfer UI\",\"newStatus\":\"APPROVED\"}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 3, 14, 30));
    saveExecution(pitchChangeRule, "PITCH_STATUS_CHANGED",
        "{\"pitchTitle\":\"Recurring Payment Support\",\"newStatus\":\"DRAFT\"}",
        AutomationExecutionStatus.SKIPPED,
        "Condition not met: toStatus filter excludes DRAFT.",
        LocalDateTime.of(2026, 6, 7, 11, 15));
    saveExecution(pitchChangeRule, "PITCH_STATUS_CHANGED",
        "{\"pitchTitle\":\"Spending Analytics Dashboard\",\"newStatus\":\"APPROVED\"}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 6, 10, 15, 0));

    // ── "Cycle kick-off notification" — SUCCESS ────────────────────────────────
    saveExecution(cycleStartRule, "CYCLE_STARTED",
        "{\"cycleName\":\"v1.5 — Biometric Authentication\"}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 5, 1, 9, 0));
    saveExecution(cycleStartRule, "CYCLE_STARTED",
        "{\"cycleName\":\"v2.0 — Payments Overhaul\"}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 5, 15, 9, 0));
    saveExecution(cycleStartRule, "CYCLE_STARTED",
        "{\"cycleName\":\"Continuous Flow\"}",
        AutomationExecutionStatus.SUCCESS, "Notified 4 project members.",
        LocalDateTime.of(2026, 5, 28, 9, 0));

    log.info("Workflow automation execution history created: 17 demo execution records");
  }

  private void saveExecution(
      WorkflowAutomation automation,
      String triggerEventType,
      String triggerEventData,
      AutomationExecutionStatus status,
      String resultMessage,
      LocalDateTime executedAt) {
    workflowAutomationExecutionRepository.save(
        WorkflowAutomationExecution.builder()
            .automation(automation)
            .triggerEventType(triggerEventType)
            .triggerEventData(triggerEventData)
            .status(status)
            .resultMessage(resultMessage)
            .executedAt(executedAt)
            .build());
  }

  /**
   * Seeds a default LOCAL_FS StorageConfig row if none exists yet. Idempotent — skipped when the
   * Flyway migration (V2026_06_18_0005) already inserted the row in real DBs.
   */
  private void seedStorageConfigIfAbsent() {
    if (storageConfigRepository.findFirstByDeletedAtIsNullOrderByIdAsc().isPresent()) {
      log.info("StorageConfig already exists — skipping seed");
      return;
    }
    storageConfigRepository.save(
        StorageConfig.builder()
            .activeProvider(StorageProviderType.LOCAL_FS)
            .config("{}")
            .build());
    log.info("StorageConfig seeded with LOCAL_FS defaults");
  }

  /**
   * Seeds a demo wiki space ("DOCS") with a small nested page tree. Idempotent — guarded by
   * spaceKey lookup so repeated startups never duplicate rows.
   */
  private void seedDemoWikiSpaceIfAbsent(Long projectId, User createdByUser) {
    if (wikiSpaceRepository.findBySpaceKeyAndDeletedAtIsNull("DOCS").isPresent()) {
      log.info("Demo wiki space (DOCS) already exists — skipping seed");
      return;
    }

    long createdById = createdByUser != null ? createdByUser.getId() : 1L;

    WikiSpace docsSpace =
        WikiSpace.builder()
            .name("Product Docs")
            .spaceKey("DOCS")
            .description(
                "Central documentation space for the Mobile Banking App — architecture decisions, "
                    + "team handbook, and onboarding guides.")
            .projectId(projectId)
            .createdBy(createdById)
            .build();
    wikiSpaceRepository.save(docsSpace);
    Long spaceId = docsSpace.getId();

    // ── Root page 1: Getting Started (position 0) ─────────────────────────────
    WikiPage gettingStarted =
        WikiPage.builder()
            .spaceId(spaceId)
            .parentId(null)
            .title("Getting Started")
            .slug("getting-started")
            .content(
                "[{\"type\":\"heading\",\"content\":[{\"type\":\"text\","
                    + "\"text\":\"Getting Started\"}]},"
                    + "{\"type\":\"paragraph\",\"content\":[{\"type\":\"text\","
                    + "\"text\":\"Welcome to ShipFlow Product Docs. This space contains everything "
                    + "you need to contribute to the Mobile Banking App.\"}]}]")
            .contentText(
                "Getting Started Welcome to ShipFlow Product Docs. This space contains "
                    + "everything you need to contribute to the Mobile Banking App.")
            .position(0)
            .createdBy(createdById)
            .build();
    wikiPageRepository.save(gettingStarted);

    // Child 1.1: Installation (position 0 under Getting Started)
    wikiPageRepository.save(
        WikiPage.builder()
            .spaceId(spaceId)
            .parentId(gettingStarted.getId())
            .title("Installation")
            .slug("installation")
            .content(
                "[{\"type\":\"heading\",\"content\":[{\"type\":\"text\","
                    + "\"text\":\"Installation\"}]},"
                    + "{\"type\":\"paragraph\",\"content\":[{\"type\":\"text\","
                    + "\"text\":\"Prerequisites: Java 21, Node 18 LTS, Docker. "
                    + "Run docker compose up -d to start PostgreSQL and Redis, "
                    + "then ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev "
                    + "for the backend and npm run dev for the frontend.\"}]}]")
            .contentText(
                "Installation Prerequisites: Java 21, Node 18 LTS, Docker. "
                    + "Run docker compose up -d to start PostgreSQL and Redis, "
                    + "then ./mvnw spring-boot:run -Dspring-boot.run.profiles=dev "
                    + "for the backend and npm run dev for the frontend.")
            .position(0)
            .createdBy(createdById)
            .build());

    // Child 1.2: Architecture Overview (position 1 under Getting Started)
    WikiPage architectureOverview =
        wikiPageRepository.save(
            WikiPage.builder()
                .spaceId(spaceId)
                .parentId(gettingStarted.getId())
                .title("Architecture Overview")
                .slug("architecture-overview")
                .content(
                    "[{\"type\":\"heading\",\"content\":[{\"type\":\"text\","
                        + "\"text\":\"Architecture Overview\"}]},"
                        + "{\"type\":\"paragraph\",\"content\":[{\"type\":\"text\","
                        + "\"text\":\"ShipFlow is a Spring Boot 3 + React 18 monorepo. "
                        + "The backend follows a Controller → Service → Repository layering convention. "
                        + "PostgreSQL is the primary store; Redis is used for caching and session data.\"}]}]")
                .contentText(
                    "Architecture Overview ShipFlow is a Spring Boot 3 + React 18 monorepo. "
                        + "The backend follows a Controller → Service → Repository layering convention. "
                        + "PostgreSQL is the primary store; Redis is used for caching and session data.")
                .position(1)
                .createdBy(createdById)
                .build());

    // Demo: link this page as reference material on a pitch and a task, if any exist yet.
    pitchRepository.findAll().stream().findFirst().ifPresent(
        pitch -> entityWikiLinkRepository.save(
            EntityWikiLink.builder()
                .entityType("PITCH")
                .entityId(pitch.getId())
                .wikiPage(architectureOverview)
                .linkedBy(createdByUser)
                .build()));
    taskRepository.findAll().stream().findFirst().ifPresent(
        task -> entityWikiLinkRepository.save(
            EntityWikiLink.builder()
                .entityType("TASK")
                .entityId(task.getId())
                .wikiPage(architectureOverview)
                .linkedBy(createdByUser)
                .build()));

    // ── Root page 2: Team Handbook (position 1) ───────────────────────────────
    wikiPageRepository.save(
        WikiPage.builder()
            .spaceId(spaceId)
            .parentId(null)
            .title("Team Handbook")
            .slug("team-handbook")
            .content(
                "[{\"type\":\"heading\",\"content\":[{\"type\":\"text\","
                    + "\"text\":\"Team Handbook\"}]},"
                    + "{\"type\":\"paragraph\",\"content\":[{\"type\":\"text\","
                    + "\"text\":\"Our working agreements, code-review checklist, on-call rotation, "
                    + "and communication norms. Keep this document up to date as the team evolves.\"}]}]")
            .contentText(
                "Team Handbook Our working agreements, code-review checklist, on-call rotation, "
                    + "and communication norms. Keep this document up to date as the team evolves.")
            .position(1)
            .createdBy(createdById)
            .build());

    // ── Demo discussion thread on the Getting Started page ────────────────────
    if (createdByUser != null) {
      commentRepository.save(
          Comment.builder()
              .content("Welcome aboard! Ping me if anything here is out of date. 🙌")
              .entityType(CommentEntityType.WIKI_PAGE)
              .entityId(gettingStarted.getId())
              .author(createdByUser)
              .build());
      commentRepository.save(
          Comment.builder()
              .content("Should we add a section on the local Redis setup? It tripped me up.")
              .entityType(CommentEntityType.WIKI_PAGE)
              .entityId(gettingStarted.getId())
              .author(createdByUser)
              .build());
    }

    log.info(
        "Demo wiki space seeded: space DOCS with 4 pages "
            + "(Getting Started → Installation, Architecture Overview; Team Handbook)");
  }

  private void createCustomFieldSampleData(Project project) {
    if (customFieldDefinitionRepository.count() > 0) {
      return;
    }
    // Org-wide TEXT field applicable to all tasks
    CustomFieldDefinition sprintNotes =
        customFieldDefinitionRepository.save(
            CustomFieldDefinition.builder()
                .name("Sprint Notes")
                .description("Free-form notes for the current sprint")
                .fieldType(CustomFieldType.TEXT)
                .entityType(CustomFieldEntityType.TASK)
                .required(false)
                .sortOrder(0)
                .build());

    // Project-scoped SELECT field for tasks
    CustomFieldDefinition priorityTier =
        customFieldDefinitionRepository.save(
            CustomFieldDefinition.builder()
                .name("Priority Tier")
                .description("Business priority tier for planning")
                .fieldType(CustomFieldType.SELECT)
                .entityType(CustomFieldEntityType.TASK)
                .project(project)
                .required(false)
                .sortOrder(1)
                .options("[\"P1 - Critical\",\"P2 - High\",\"P3 - Medium\",\"P4 - Low\"]")
                .build());

    // Org-wide DATE field for bug reports
    CustomFieldDefinition targetQaDate =
        customFieldDefinitionRepository.save(
            CustomFieldDefinition.builder()
                .name("Target QA Date")
                .description("Expected date for QA sign-off")
                .fieldType(CustomFieldType.DATE)
                .entityType(CustomFieldEntityType.BUG)
                .required(false)
                .sortOrder(0)
                .build());

    // Seed a few values against the first available task and bug
    taskRepository.findAll().stream().findFirst().ifPresent(task -> {
      customFieldValueRepository.save(
          CustomFieldValue.builder()
              .definition(sprintNotes)
              .entityType(CustomFieldEntityType.TASK)
              .entityId(task.getId())
              .value("Reviewed in sprint planning, carry-over from last cycle")
              .build());
      customFieldValueRepository.save(
          CustomFieldValue.builder()
              .definition(priorityTier)
              .entityType(CustomFieldEntityType.TASK)
              .entityId(task.getId())
              .value("P2 - High")
              .build());
    });

    bugReportRepository.findAll().stream().findFirst().ifPresent(bug ->
        customFieldValueRepository.save(
            CustomFieldValue.builder()
                .definition(targetQaDate)
                .entityType(CustomFieldEntityType.BUG)
                .entityId(bug.getId())
                .value("2026-07-15")
                .build()));

    log.info("Custom field sample data created: 3 definitions, demo values");
  }

  private void createMcpUsageSampleData(User adminUser) {
    if (mcpUsageLogRepository.count() > 0) {
      return;
    }
    String[] tools = {
      "list_projects", "get_tasks", "get_pitches", "get_work_context",
      "create_task", "update_task_status", "get_cycle", "get_pitch_detail"
    };
    User[] users = userRepository.findByIsActiveTrue().stream()
        .limit(3).toArray(User[]::new);
    if (users.length == 0) {
      users = new User[]{adminUser};
    }
    LocalDateTime base = LocalDateTime.now().minusDays(28);
    for (int day = 0; day < 28; day++) {
      int callsToday = 5 + (day % 7);
      for (int c = 0; c < callsToday; c++) {
        String tool = tools[(day * 3 + c) % tools.length];
        User user = users[c % users.length];
        boolean success = (day + c) % 10 != 0;
        mcpUsageLogRepository.save(McpUsageLog.builder()
            .user(user)
            .toolName(tool)
            .success(success)
            .errorMessage(success ? null : "Simulated error for demo purposes")
            .durationMs((long) (50 + (day * 7 + c * 13) % 200))
            .calledAt(base.plusDays(day).plusHours(c % 8).plusMinutes(c * 7L % 60))
            .build());
      }
    }
    log.info("MCP usage sample data created: 28 days of simulated tool calls");
  }
}
