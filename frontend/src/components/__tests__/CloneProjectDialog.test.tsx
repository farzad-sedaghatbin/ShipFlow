import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import CloneProjectDialog from '../CloneProjectDialog';
import projectService from '../../services/projectService';
import { Project } from '../../types';

vi.mock('../../services/projectService', () => ({ default: { clone: vi.fn() } }));
const showToast = vi.fn();
vi.mock('../../contexts', () => ({ useToast: () => ({ showToast }) }));

const source = {
  id: 7,
  name: 'Banking',
  projectKey: 'MBA',
  description: 'The plan',
  isActive: true,
  projectType: 'SHAPE_UP',
  createdAt: '2026-01-01',
} as Project;

describe('CloneProjectDialog', () => {
  beforeEach(() => vi.clearAllMocks());

  it('clones with a suggested key and the chosen parts', async () => {
    const created = { ...source, id: 8 };
    vi.mocked(projectService.clone).mockResolvedValue(created);
    const onCloned = vi.fn();
    const user = userEvent.setup();
    render(<CloneProjectDialog source={source} onClose={vi.fn()} onCloned={onCloned} />);

    await user.type(screen.getByLabelText(/projects\.projectName/), 'Retail Bank');
    await user.click(screen.getByLabelText('projects.clone.includeTasks'));
    await user.click(screen.getByRole('button', { name: 'projects.clone.submit' }));

    await waitFor(() => expect(onCloned).toHaveBeenCalledWith(created));
    expect(projectService.clone).toHaveBeenCalledWith(7, {
      name: 'Retail Bank',
      projectKey: 'RB',
      description: 'The plan',
      includeEpics: true,
      includePitches: true,
      includeTasks: false,
      includeCustomFields: true,
    });
  });

  it('does not call the server without a name', async () => {
    const user = userEvent.setup();
    render(<CloneProjectDialog source={source} onClose={vi.fn()} onCloned={vi.fn()} />);

    await user.click(screen.getByRole('button', { name: 'projects.clone.submit' }));

    expect(await screen.findByText('projects.clone.nameTooShort')).toBeInTheDocument();
    expect(projectService.clone).not.toHaveBeenCalled();
  });
});
