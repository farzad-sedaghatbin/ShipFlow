import { Page, expect } from '@playwright/test';

export const ADMIN = { username: 'admin', password: 'admin123' };
export const BASE_URL = 'http://localhost:3000';

/**
 * Mark every first-visit overlay as already seen. Call on any app page before
 * signing in (localStorage is scoped to the origin).
 *
 * The two post-login nudges (passkey setup, PWA install) matter most: they are
 * shown on the login page and hold navigation until answered, so without these
 * flags a successful sign-in never reaches the dashboard. See
 * src/components/PostLoginPrompts.tsx — any new prompt added there needs its
 * key here too.
 */
export async function suppressFirstVisitPrompts(page: Page) {
  await page.evaluate(() => {
    localStorage.setItem('shipflow_welcome_shown', 'true');
    localStorage.setItem('shipflow_tour_completed', 'true');
    localStorage.setItem('shipflow_passkey_prompt_dismissed', '1');
    localStorage.setItem('shipflow_pwa_install_prompt_dismissed', '1');
  });
}

/**
 * Log in with the given credentials and wait for the dashboard to load.
 * First-visit UI is suppressed so overlays do not block the test.
 */
export async function login(page: Page, username = ADMIN.username, password = ADMIN.password) {
  await page.goto('/login');
  await suppressFirstVisitPrompts(page);
  await page.fill('#username', username);
  await page.fill('#password', password);
  await page.click('button[type="submit"]');
  await expect(page).toHaveURL(/\/dashboard/, { timeout: 15000 });
}

/**
 * Log out via the user menu in the sidebar.
 * Defensively clears blocking overlays before clicking:
 *  - Escape dismisses any open dialog/sheet (e.g. WelcomeTourDialog)
 *  - Wait for Sonner success toasts to disappear (they cover the user-menu)
 */
export async function logout(page: Page) {
  // Dismiss any open modal/dialog overlay
  await page.keyboard.press('Escape');
  // Wait for any Sonner toast to vanish (they sit at top-right and intercept clicks)
  await page.waitForFunction(
    () => !document.querySelector('[data-sonner-toast][data-visible="true"]'),
    { timeout: 8000 }
  ).catch(() => {});
  // Open user menu (bottom of sidebar)
  await page.locator('[data-tour="user-menu"]').click();
  await page.click('text=Logout');
  await expect(page).toHaveURL(/\/login/, { timeout: 10000 });
}

/**
 * Wait for the frontend to be reachable and the login page to render.
 * Note: this checks that the frontend dev server is up and the login route
 * is rendered — not backend API health. Use the backend health check in CI.
 */
export async function waitForApp(page: Page) {
  await page.goto('/login');
  await expect(page.locator('#username')).toBeVisible({ timeout: 30000 });
}

/**
 * Open the backlog on the first Kanban project so that "New Task" is enabled.
 *
 * The button needs a project to be selected. Call GET /api/projects, pick the
 * first KANBAN one, and open `/backlog?project=<id>`, the app's own deep link.
 * ProjectContext gives it priority over the stored selection; writing storage
 * directly is not reliable, because the tab may already have saved
 * "All Projects" in sessionStorage, which wins over localStorage.
 */
export async function selectFirstProject(page: Page) {
  // AuthContext stores the JWT under this key after a successful login
  const token = await page.evaluate(() => localStorage.getItem('shipflow_token'));
  if (!token) return;

  // GET /api/projects → List<ProjectDTO>  (plain array, fields: id, projectType)
  const projectId = await page.evaluate(async (authToken: string) => {
    try {
      const resp = await fetch('/api/projects', {
        headers: { Authorization: `Bearer ${authToken}` },
      });
      if (!resp.ok) return null;
      const projects: Array<{ id: number; projectType: string }> = await resp.json();
      const kanban = projects.find((p) => p.projectType === 'KANBAN');
      return kanban ? String(kanban.id) : null;
    } catch {
      return null;
    }
  }, token);

  if (!projectId) return;

  await page.goto(`/backlog?project=${projectId}`);
  // Wait for the selection to apply rather than for networkidle: the SSE
  // notification stream keeps the network permanently active.
  await expect(page.getByRole('button', { name: /current project/i })).not.toHaveAccessibleName(/all projects/i);
}
