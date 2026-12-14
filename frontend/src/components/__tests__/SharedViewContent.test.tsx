import { render, screen } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import SharedViewContent, { hillY } from '../SharedViewContent';

vi.mock('react-i18next', () => ({
  useTranslation: () => ({ t: (key: string) => key, i18n: { language: 'en' } }),
}));

describe('SharedViewContent', () => {
  it('shows the pitch sections that have text, and its scopes', () => {
    render(
      <SharedViewContent
        view={{
          type: 'PITCH',
          projectName: 'Shop',
          pitch: { id: 1, title: 'Checkout', status: 'SHAPED', problemStatement: 'Too slow' },
          hillChart: [{ name: 'Payments', position: 40 }],
        }}
      />,
    );

    expect(screen.getByRole('heading', { name: 'Checkout' })).toBeInTheDocument();
    expect(screen.getByText('share.section.problemStatement')).toBeInTheDocument();
    expect(screen.queryByText('share.section.solution')).not.toBeInTheDocument();
    expect(screen.getByText('Payments')).toBeInTheDocument();
  });

  it('puts the top of the hill in the middle', () => {
    expect(hillY(50)).toBeLessThan(hillY(10));
    expect(hillY(0)).toBeCloseTo(hillY(100));
  });
});
