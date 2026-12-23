import { act, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider, useAuth } from '../src/context/AuthContext';
import { ToastProvider, useToast } from '../src/context/ToastContext';

const mockGetCurrentUser = vi.fn();
const mockLogin = vi.fn();
const mockRegister = vi.fn();

vi.mock('../src/services/authService', () => ({
  authService: {
    getCurrentUser: (...args) => mockGetCurrentUser(...args),
    login: (...args) => mockLogin(...args),
    register: (...args) => mockRegister(...args),
  },
}));

function AuthProbe() {
  const { user, isAuthenticated, login, logout } = useAuth();
  return (
    <div>
      <span data-testid="auth-status">{isAuthenticated ? user.email : 'anonymous'}</span>
      <button type="button" onClick={() => login({ email: 'alex@novaid.io', password: 'User@1234' })}>
        Trigger Login
      </button>
      <button type="button" onClick={logout}>
        Trigger Logout
      </button>
    </div>
  );
}

function ToastProbe() {
  const { showToast } = useToast();
  return (
    <button
      type="button"
      onClick={() => showToast({ title: 'Saved', message: 'Settings stored.', type: 'success', duration: 0 })}
    >
      Emit Toast
    </button>
  );
}

describe('AuthContext and ToastContext providers', () => {
  afterEach(() => {
    window.localStorage.clear();
    vi.clearAllMocks();
  });

  it('handles login, session persistence, and logout cleanly', async () => {
    mockLogin.mockResolvedValue({
      token: 'jwt-sample-token',
      user: { id: 1, fullName: 'Alex', email: 'alex@novaid.io', role: 'ROLE_USER' },
    });

    render(
      <AuthProvider>
        <AuthProbe />
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByTestId('auth-status')).toHaveTextContent('anonymous'));

    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: 'Trigger Login' }));
    });
    expect(screen.getByTestId('auth-status')).toHaveTextContent('alex@novaid.io');

    fireEvent.click(screen.getByRole('button', { name: 'Trigger Logout' }));
    expect(screen.getByTestId('auth-status')).toHaveTextContent('anonymous');
  });

  it('shows and dismisses toasts via ToastProvider and guards hooks outside providers', () => {
    render(
      <ToastProvider>
        <ToastProbe />
      </ToastProvider>
    );

    fireEvent.click(screen.getByRole('button', { name: 'Emit Toast' }));
    expect(screen.getByText('Saved')).toBeInTheDocument();
    expect(screen.getByText('Settings stored.')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: /Dismiss notification/i }));
    expect(screen.queryByText('Settings stored.')).not.toBeInTheDocument();

    const spy = vi.spyOn(console, 'error').mockImplementation(() => {});
    function BrokenAuth() {
      useAuth();
      return null;
    }
    expect(() => render(<BrokenAuth />)).toThrow(/AuthProvider/);
    spy.mockRestore();
  });
});
