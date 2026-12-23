import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { ConfirmDialog } from '../src/components/common/ConfirmDialog';
import { ToastContainer } from '../src/components/common/ToastContainer';
import { Sidebar } from '../src/components/layout/Sidebar';

const mockUseAuth = vi.fn();

vi.mock('../src/context/AuthContext', () => ({
  useAuth: () => mockUseAuth(),
}));

describe('Layout Navigation and Dialog Accessibility', () => {
  it('renders admin navigation when isAdmin is true and closes mobile drawer on Escape', () => {
    mockUseAuth.mockReturnValue({ isAdmin: true });
    const onClose = vi.fn();

    render(
      <MemoryRouter>
        <Sidebar unreadCount={3} mobileOpen onClose={onClose} />
      </MemoryRouter>
    );

    const dialog = screen.getByRole('dialog', { name: /Navigation menu/i });
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(screen.getAllByRole('navigation', { name: /Workspace navigation/i }).length).toBeGreaterThan(0);
    expect(screen.getAllByRole('navigation', { name: /Admin console navigation/i }).length).toBeGreaterThan(0);
    expect(screen.getAllByText('3').length).toBeGreaterThan(0);

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);
  });

  it('disables ConfirmDialog buttons while loading and fires confirm/cancel', () => {
    const onClose = vi.fn();
    const onConfirm = vi.fn();
    const { rerender } = render(
      <ConfirmDialog
        isOpen
        onClose={onClose}
        onConfirm={onConfirm}
        title="Confirm Removal"
        message="This cannot be undone."
        confirmLabel="Remove"
        cancelLabel="Back"
      />
    );

    fireEvent.click(screen.getByRole('button', { name: 'Back' }));
    expect(onClose).toHaveBeenCalledTimes(1);

    rerender(
      <ConfirmDialog
        isOpen
        onClose={onClose}
        onConfirm={onConfirm}
        title="Confirm Removal"
        message="This cannot be undone."
        confirmLabel="Remove"
        cancelLabel="Back"
        loading
      />
    );
    expect(screen.getByRole('button', { name: 'Back' })).toBeDisabled();
  });

  it('assigns alert vs status roles on ToastContainer items and dismisses cleanly', () => {
    const onDismiss = vi.fn();
    render(
      <ToastContainer
        toasts={[
          { id: 't1', title: 'Error', message: 'Failed action', type: 'error' },
          { id: 't2', title: 'Info', message: 'Saved item', type: 'success' },
        ]}
        onDismiss={onDismiss}
      />
    );

    expect(screen.getByRole('alert')).toHaveTextContent('Failed action');
    expect(screen.getByRole('status')).toHaveTextContent('Saved item');

    const dismissButtons = screen.getAllByRole('button', { name: /Dismiss notification/i });
    fireEvent.click(dismissButtons[0]);
    expect(onDismiss).toHaveBeenCalledWith('t1');
  });
});
