import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { ProtectedRoute } from '../src/components/routing/ProtectedRoute';
import { RoleRoute } from '../src/components/routing/RoleRoute';
import { LoginPage } from '../src/pages/public/LoginPage';
import { RegisterPage } from '../src/pages/public/RegisterPage';

const mockUseAuth = vi.fn();
const mockShowToast = vi.fn();

vi.mock('../src/context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

vi.mock('../src/context/ToastContext', () => ({
  useToast: () => ({ showToast: mockShowToast }),
}));

describe('Auth Guards and Public Auth Pages', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('redirects unauthenticated users from ProtectedRoute to LoginPage', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: false,
      initializing: false,
      isAdmin: false,
      user: null,
      login: vi.fn(),
    });

    render(
      <MemoryRouter initialEntries={['/items']}>
        <Routes>
          <Route element={<ProtectedRoute />}>
            <Route path="/items" element={<div>Private Vault</div>} />
          </Route>
          <Route path="/login" element={<LoginPage />} />
        </Routes>
      </MemoryRouter>
    );

    expect(screen.getByRole('heading', { name: /Sign in to NOVAID/i })).toBeInTheDocument();
  });

  it('blocks standard ROLE_USER from admin RoleRoute and allows ROLE_ADMIN', () => {
    mockUseAuth.mockReturnValue({
      isAuthenticated: true,
      initializing: false,
      isAdmin: false,
      user: { role: 'ROLE_USER' },
    });

    const { unmount } = render(
      <MemoryRouter initialEntries={['/admin']}>
        <Routes>
          <Route element={<RoleRoute allowedRoles={['ROLE_ADMIN']} />}>
            <Route path="/admin" element={<div>Admin Console</div>} />
          </Route>
          <Route path="/dashboard" element={<div>Member Dashboard</div>} />
        </Routes>
      </MemoryRouter>
    );
    expect(screen.getByText('Member Dashboard')).toBeInTheDocument();
    unmount();
    cleanup();

    mockUseAuth.mockReturnValue({
      isAuthenticated: true,
      initializing: false,
      isAdmin: true,
      user: { role: 'ROLE_ADMIN' },
    });

    render(
      <MemoryRouter initialEntries={['/admin']}>
        <Routes>
          <Route element={<RoleRoute allowedRoles={['ROLE_ADMIN']} />}>
            <Route path="/admin" element={<div>Admin Console</div>} />
          </Route>
          <Route path="/dashboard" element={<div>Member Dashboard</div>} />
        </Routes>
      </MemoryRouter>
    );
    expect(screen.getByText('Admin Console')).toBeInTheDocument();
  });

  it('validates LoginPage inputs and submits credentials', async () => {
    const loginFn = vi.fn().mockResolvedValue({ fullName: 'Alex', role: 'ROLE_USER' });
    mockUseAuth.mockReturnValue({
      isAuthenticated: false,
      initializing: false,
      isAdmin: false,
      login: loginFn,
    });

    render(
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/dashboard" element={<div>User Dashboard</div>} />
        </Routes>
      </MemoryRouter>
    );

    fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));
    expect(screen.getByText('Enter a valid email address.')).toBeInTheDocument();
    expect(screen.getByText('Password is required.')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText(/Email Address/i), { target: { value: 'alex@novaid.io' } });
    fireEvent.change(screen.getByLabelText(/Password/i), { target: { value: 'User@1234' } });
    fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));

    await waitFor(() => expect(loginFn).toHaveBeenCalledWith({ email: 'alex@novaid.io', password: 'User@1234' }));
    expect(screen.getByText('User Dashboard')).toBeInTheDocument();
  });

  it('validates RegisterPage password mismatch and invokes register', async () => {
    const registerFn = vi.fn().mockResolvedValue({ fullName: 'Nadia', role: 'ROLE_USER' });
    mockUseAuth.mockReturnValue({
      isAuthenticated: false,
      initializing: false,
      user: null,
      register: registerFn,
    });

    render(
      <MemoryRouter initialEntries={['/register']}>
        <Routes>
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/dashboard" element={<div>User Dashboard</div>} />
        </Routes>
      </MemoryRouter>
    );

    fireEvent.change(screen.getByLabelText(/Full Name/i), { target: { value: 'Nadia Patel' } });
    fireEvent.change(screen.getByLabelText(/Email Address/i), { target: { value: 'nadia@novaid.io' } });
    fireEvent.change(screen.getByLabelText(/^Password/i), { target: { value: 'StrongPass@1' } });
    fireEvent.change(screen.getByLabelText(/Confirm Password/i), { target: { value: 'Different@1' } });
    fireEvent.click(screen.getByRole('button', { name: /Create NOVAID Account/i }));

    expect(screen.getByText('Passwords do not match.')).toBeInTheDocument();
    expect(registerFn).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText(/Confirm Password/i), { target: { value: 'StrongPass@1' } });
    fireEvent.click(screen.getByRole('button', { name: /Create NOVAID Account/i }));

    await waitFor(() => expect(registerFn).toHaveBeenCalledTimes(1));
    expect(screen.getByText('User Dashboard')).toBeInTheDocument();
  });
});
