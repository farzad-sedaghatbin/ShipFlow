import { describe, it, expect, vi, beforeEach } from 'vitest';
import { renderHook, waitFor, act } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import type { ReactNode } from 'react';
import { useBacklogPage } from '../useBacklogPage';
import { cycleService } from '@/services/cycleService';

// A Kanban task takes its cycle from the project's cycle list, so "New Task" has to wait for it.

const project = vi.hoisted(() => ({ current: null as { id: number } | null }));

vi.mock('react-i18next', () => ({ useTranslation: () => ({ t: (key: string) => key }) }));
vi.mock('@/contexts', () => ({
  useAuth: () => ({ user: null }),
  useProject: () => ({
    currentProject: project.current,
    isKanbanProject: project.current !== null,
    isSwitchingProject: false,
    notifyProjectSwitchComplete: vi.fn(),
    loading: false,
  }),
}));

const list = () => Promise.resolve({ data: [] });
const page = () => Promise.resolve({ data: { content: [], totalElements: 0 } });
vi.mock('@/services/cycleService', () => ({
  cycleService: { getActiveByProject: vi.fn(), getMyActiveCycles: vi.fn() },
}));
vi.mock('@/services/personService', () => ({ personService: { getAll: () => Promise.resolve([]) } }));
vi.mock('@/services/teamService', () => ({ teamService: { getAll: () => list() } }));
vi.mock('@/services/epicService', () => ({ epicService: { getByProject: () => list() } }));
vi.mock('@/services/releaseService', () => ({ releaseService: { getByProject: () => list() } }));
vi.mock('@/services/pitchService', () => ({
  pitchService: { getAll: () => list(), getByCycle: () => list() },
}));
vi.mock('@/services/timerService', () => ({
  default: { getActiveTimer: () => Promise.resolve(null) },
}));
vi.mock('@/services/taskService', () => ({
  taskService: {
    getByProjectIdPaged: () => page(),
    getByProjectIdWithFilters: () => page(),
    getProjectStatistics: () => list(),
    getStatisticsByProjectId: () => list(),
    getAll: () => page(),
  },
}));

const wrapper = ({ children }: { children: ReactNode }) => <MemoryRouter>{children}</MemoryRouter>;
const cycles = { data: [{ id: 42, projectId: 3 }] };

/** A cycle request that resolves only when the test says so. */
function deferred() {
  let resolve!: (value: never) => void;
  const promise = new Promise<never>((r) => { resolve = r; });
  return { promise, resolve: (value: unknown) => resolve(value as never) };
}

describe('useBacklogPage — New Task readiness', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    project.current = null;
    vi.mocked(cycleService.getMyActiveCycles).mockResolvedValue({ data: [] } as never);
  });

  it('is not ready until the Kanban project cycle has loaded', async () => {
    const request = deferred();
    vi.mocked(cycleService.getActiveByProject).mockReturnValue(request.promise);
    const { result, rerender } = renderHook(() => useBacklogPage(), { wrapper });
    await waitFor(() => expect(result.current.loading).toBe(false));

    project.current = { id: 3 };
    rerender();
    expect(result.current.newTaskReady).toBe(false);
    act(() => result.current.handleOpenDialog());
    expect(result.current.dialogOpen).toBe(false);

    await act(async () => request.resolve(cycles));
    await waitFor(() => expect(result.current.newTaskReady).toBe(true));
    act(() => result.current.handleOpenDialog());
    expect(result.current.dialogOpen).toBe(true);
    expect(result.current.formData.cycleId).toBe(42);
  });

  it('keeps the project cycles when the earlier all-projects load finishes late', async () => {
    const late = deferred();
    vi.mocked(cycleService.getMyActiveCycles).mockReturnValue(late.promise);
    vi.mocked(cycleService.getActiveByProject).mockResolvedValue(cycles as never);
    const { result, rerender } = renderHook(() => useBacklogPage(), { wrapper });

    project.current = { id: 3 };
    rerender();
    await waitFor(() => expect(result.current.newTaskReady).toBe(true));

    await act(async () => late.resolve({ data: [] }));
    expect(result.current.cycles).toHaveLength(1);
    expect(result.current.newTaskReady).toBe(true);
  });
});
