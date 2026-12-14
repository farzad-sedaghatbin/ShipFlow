import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { describe, it, expect, vi } from 'vitest';
import ProtectedRoute from '../components/ProtectedRoute';

vi.mock('../contexts', () => ({
  useAuth: () => ({ isAuthenticated: true, isLoading: false, user: { username: 'visitor', role: 'GUEST' } }),
}));
vi.mock('./GuestPortal', () => ({ default: () => <div>guest portal</div> }));

describe('a guest account', () => {
  it('gets the guest portal instead of any application page', async () => {
    render(
      <MemoryRouter initialEntries={['/users']}>
        <ProtectedRoute requiredRoles={['ADMIN']}>
          <div>user management</div>
        </ProtectedRoute>
      </MemoryRouter>,
    );

    expect(await screen.findByText('guest portal')).toBeInTheDocument();
    expect(screen.queryByText('user management')).not.toBeInTheDocument();
  });
});
