import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import TaskDependencies from './TaskDependencies';

vi.mock('react-i18next', () => ({
  useTranslation: () => ({ t: (k: string) => k }),
}));
vi.mock('sonner', () => ({ toast: { error: vi.fn(), success: vi.fn() } }));

const getDependencies = vi.fn();
const getByCycleId = vi.fn();
const addDependency = vi.fn();
vi.mock('../services/taskService', () => ({
  taskService: {
    getDependencies: (...a: unknown[]) => getDependencies(...a),
    getByCycleId: (...a: unknown[]) => getByCycleId(...a),
    addDependency: (...a: unknown[]) => addDependency(...a),
    removeDependency: vi.fn(),
  },
}));

const tasks = [
  { id: 1, title: 'Current task', projectKey: 'KB' },
  { id: 12, title: 'Design the header', projectKey: 'KB' },
  { id: 345, title: 'Write the docs', projectKey: 'KB' },
];

describe('TaskDependencies add dialog', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    getDependencies.mockResolvedValue({ data: { blocking: [], blockedBy: [], related: [] } });
    getByCycleId.mockResolvedValue({ data: tasks });
    addDependency.mockResolvedValue({});
  });

  const open = async () => {
    render(
      <MemoryRouter>
        <TaskDependencies taskId={1} cycleId={9} />
      </MemoryRouter>
    );
    fireEvent.click(await screen.findByText('taskDependencies.add'));
    await screen.findByText('KB-12');
  };

  it('lists tasks with their number and filters by number', async () => {
    await open();
    expect(screen.getByText('KB-345')).toBeInTheDocument();

    fireEvent.change(screen.getByPlaceholderText('taskDependencies.dialog.searchPlaceholder'), {
      target: { value: '345' },
    });
    expect(screen.queryByText('KB-12')).not.toBeInTheDocument();
    expect(screen.getByText('KB-345')).toBeInTheDocument();
  });

  it('still filters by title and shows an empty state', async () => {
    await open();
    const input = screen.getByPlaceholderText('taskDependencies.dialog.searchPlaceholder');
    fireEvent.change(input, { target: { value: 'header' } });
    expect(screen.getByText('KB-12')).toBeInTheDocument();
    expect(screen.queryByText('KB-345')).not.toBeInTheDocument();

    fireEvent.change(input, { target: { value: 'nothing-matches' } });
    expect(screen.getByText('taskDependencies.dialog.noMatches')).toBeInTheDocument();
  });

  it('adds the picked task as a dependency', async () => {
    await open();
    fireEvent.click(screen.getByText('KB-345'));
    fireEvent.click(screen.getByText('taskDependencies.dialog.submit'));
    await waitFor(() =>
      expect(addDependency).toHaveBeenCalledWith(1, { targetTaskId: 345, dependencyType: 'BLOCKS' })
    );
  });
});
