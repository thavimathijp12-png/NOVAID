import { fireEvent, render, screen } from '@testing-library/react';
import { describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { Input } from '../src/components/common/Input';
import { Select } from '../src/components/common/Select';
import { Textarea } from '../src/components/common/Textarea';
import { ErrorBanner } from '../src/components/common/ErrorBanner';
import { LoadingState } from '../src/components/common/LoadingState';
import { Pagination } from '../src/components/common/Pagination';
import { Modal } from '../src/components/common/Modal';
import { ConfirmDialog } from '../src/components/common/ConfirmDialog';
import { Navbar } from '../src/components/layout/Navbar';

vi.mock('../src/context/AuthContext', () => ({
  useAuth: () => ({
    isAuthenticated: false,
    isAdmin: false,
    user: null,
    logout: vi.fn(),
  }),
}));

describe('NOVAID Accessible UI Components', () => {
  it('links Input, Select, and Textarea labels automatically and exposes validation alerts', () => {
    render(
      <div>
        <Input label="Asset Name" required error="Asset name is required." />
        <Select
          label="Category"
          placeholder="Select..."
          options={[{ value: 'LAPTOPS', label: 'Laptops' }]}
          hint="Choose a primary category."
        />
        <Textarea label="Description" error="Too short." />
      </div>
    );

    const input = screen.getByLabelText(/Asset Name/i);
    expect(input).toHaveAttribute('aria-invalid', 'true');
    expect(input).toBeRequired();
    expect(screen.getByText('Asset name is required.')).toHaveAttribute('role', 'alert');
    expect(input.getAttribute('aria-describedby')).toBeTruthy();

    const select = screen.getByLabelText(/Category/i);
    expect(select).not.toHaveAttribute('aria-invalid');
    expect(screen.getByText('Choose a primary category.')).toBeInTheDocument();

    const textarea = screen.getByLabelText(/Description/i);
    expect(textarea).toHaveAttribute('aria-invalid', 'true');
    expect(screen.getByText('Too short.')).toHaveAttribute('role', 'alert');
  });

  it('renders ErrorBanner with alert role and invokes retry handler', () => {
    const onRetry = vi.fn();
    render(<ErrorBanner title="Load Error" message="Network timeout." onRetry={onRetry} />);

    const alert = screen.getByRole('alert');
    expect(alert).toHaveTextContent('Load Error');
    expect(alert).toHaveTextContent('Network timeout.');

    fireEvent.click(screen.getByRole('button', { name: /Try Again/i }));
    expect(onRetry).toHaveBeenCalledTimes(1);
  });

  it('announces LoadingState politely and enforces Pagination bounds', () => {
    const onPageChange = vi.fn();
    render(
      <div>
        <LoadingState message="Loading vault..." rows={2} />
        <Pagination page={0} totalPages={3} totalElements={25} onPageChange={onPageChange} />
      </div>
    );

    expect(screen.getByRole('status')).toHaveTextContent('Loading vault...');
    const nav = screen.getByRole('navigation', { name: /Pagination/i });
    expect(nav).toBeInTheDocument();

    const prevBtn = screen.getByRole('button', { name: /Previous page/i });
    const nextBtn = screen.getByRole('button', { name: /Next page/i });
    expect(prevBtn).toBeDisabled();
    expect(nextBtn).toBeEnabled();

    fireEvent.click(nextBtn);
    expect(onPageChange).toHaveBeenCalledWith(1);
  });

  it('handles Modal aria-labelledby, Escape key dismissal, and ConfirmDialog actions', () => {
    const onClose = vi.fn();
    const onConfirm = vi.fn();
    render(
      <ConfirmDialog
        isOpen
        onClose={onClose}
        onConfirm={onConfirm}
        title="Delete Digital Item"
        message="This removes the item permanently."
        confirmLabel="Delete Forever"
      />
    );

    const dialog = screen.getByRole('dialog');
    expect(dialog).toHaveAttribute('aria-modal', 'true');
    expect(dialog).toHaveAttribute('aria-labelledby');

    fireEvent.keyDown(window, { key: 'Escape' });
    expect(onClose).toHaveBeenCalledTimes(1);

    fireEvent.click(screen.getByRole('button', { name: 'Delete Forever' }));
    expect(onConfirm).toHaveBeenCalledTimes(1);
  });

  it('keeps Modal hidden when closed', () => {
    render(
      <Modal isOpen={false} onClose={vi.fn()} title="Hidden">
        <p>Secret body</p>
      </Modal>
    );
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
  });

  it('wires Navbar mobile menu toggle aria-expanded and aria-controls state', () => {
    render(
      <MemoryRouter>
        <Navbar />
      </MemoryRouter>
    );

    const toggle = screen.getByRole('button', { name: /Toggle navigation menu/i });
    expect(toggle).toHaveAttribute('aria-expanded', 'false');
    expect(toggle).toHaveAttribute('aria-controls', 'mobile-primary-nav');

    fireEvent.click(toggle);
    expect(toggle).toHaveAttribute('aria-expanded', 'true');
    expect(document.getElementById('mobile-primary-nav')).toBeInTheDocument();
  });
});
