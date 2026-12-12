import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { SuggestedProjectTasksPanel } from './SuggestedProjectTasksPanel';

vi.mock('react-i18next', () => ({
  useTranslation: () => ({ t: (k: string, o?: unknown) => (typeof o === 'string' ? o : k) }),
}));
vi.mock('sonner', () => ({ toast: { error: vi.fn(), success: vi.fn() } }));

const getStatus = vi.fn();
const generate = vi.fn();
vi.mock('../../services/projectTaskSuggestionService', () => ({
  projectTaskSuggestionService: {
    getStatus: () => getStatus(),
    generate: (...a: unknown[]) => generate(...a),
  },
}));
const bulkCreate = vi.fn();
vi.mock('../../services/taskService', () => ({
  taskService: { bulkCreate: (...a: unknown[]) => bulkCreate(...a) },
}));

const renderPanel = (onTasksCreated = vi.fn()) => {
  const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={qc}>
      <SuggestedProjectTasksPanel projectId={5} onTasksCreated={onTasksCreated} />
    </QueryClientProvider>
  );
  return onTasksCreated;
};

describe('SuggestedProjectTasksPanel (Kanban AI task generation)', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    getStatus.mockResolvedValue({ available: true });
    generate.mockResolvedValue({
      figmaContextUsed: false,
      suggestions: [
        { title: 'Add swimlanes', description: 'Group by assignee', sourceContext: 'PROJECT', disciplines: ['BACKEND'] },
      ],
    });
    bulkCreate.mockResolvedValue({
      data: { createdTasks: [{ id: 1 }], successCount: 1, failureCount: 0, errors: [] },
    });
  });

  it('renders nothing when AI is unavailable', async () => {
    getStatus.mockResolvedValue({ available: false });
    renderPanel();
    await waitFor(() => expect(getStatus).toHaveBeenCalled());
    expect(screen.queryByText('suggestedTasksPanel.triggerButton')).not.toBeInTheDocument();
  });

  it('generates with the focus text and creates the tasks on the project (no cycle)', async () => {
    const onCreated = renderPanel();
    fireEvent.click(await screen.findByText('suggestedTasksPanel.triggerButton'));
    fireEvent.change(screen.getByLabelText('suggestedProjectTasksPanel.focusLabel'), {
      target: { value: 'swimlanes' },
    });
    fireEvent.click(screen.getByText('suggestedTasksPanel.generateButton'));

    await screen.findByText('Add swimlanes');
    expect(generate).toHaveBeenCalledWith(5, 'swimlanes');

    fireEvent.click(screen.getByText('suggestedTasksPanel.createSelected'));
    await waitFor(() => expect(bulkCreate).toHaveBeenCalled());
    const req = bulkCreate.mock.calls[0][0];
    expect(req.projectId).toBe(5);
    expect(req.cycleId).toBeUndefined();
    await waitFor(() => expect(onCreated).toHaveBeenCalledWith([{ id: 1 }]));
  });
});
