import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { NotificationsPage } from '../src/pages/app/NotificationsPage';
import { RecoveryRequestDetailsPage } from '../src/pages/app/RecoveryRequestDetailsPage';

const mockGetNotifications = vi.fn();
const mockGetUnreadCount = vi.fn();
const mockMarkAsRead = vi.fn();
const mockMarkAllAsRead = vi.fn();
const mockGetRecoveryRequestById = vi.fn();
const mockUpdateRecoveryStatus = vi.fn();
const mockShowToast = vi.fn();

vi.mock('../src/context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 1, fullName: 'Alex Mercer', email: 'alex@novaid.io', role: 'ROLE_USER' },
    isAdmin: false,
  }),
}));

vi.mock('../src/context/ToastContext', () => ({
  useToast: () => ({ showToast: mockShowToast }),
}));

vi.mock('../src/services/notificationService', () => ({
  notificationService: {
    getNotifications: (...args) => mockGetNotifications(...args),
    getUnreadCount: (...args) => mockGetUnreadCount(...args),
    markAsRead: (...args) => mockMarkAsRead(...args),
    markAllAsRead: (...args) => mockMarkAllAsRead(...args),
  },
}));

vi.mock('../src/services/recoveryService', () => ({
  recoveryService: {
    getRecoveryRequestById: (...args) => mockGetRecoveryRequestById(...args),
    updateRecoveryStatus: (...args) => mockUpdateRecoveryStatus(...args),
  },
}));

describe('NotificationsPage and RecoveryRequestDetailsPage Workflows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('loads notifications, marks single notification read, and marks all read', async () => {
    mockGetNotifications.mockResolvedValue({
      content: [
        {
          id: 90,
          type: 'RECOVERY_REQUEST',
          title: 'New Recovery Request',
          message: 'Finder reported your MacBook Pro.',
          read: false,
          createdAt: '2026-12-22T12:00:00Z',
        },
      ],
      totalPages: 1,
      totalElements: 1,
    });
    mockGetUnreadCount.mockResolvedValue({ unreadCount: 1 });
    mockMarkAsRead.mockResolvedValue({ id: 90, read: true });
    mockMarkAllAsRead.mockResolvedValue({ updatedCount: 1 });

    render(
      <MemoryRouter>
        <NotificationsPage />
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('New Recovery Request')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /Mark Read/i }));
    await waitFor(() => expect(mockMarkAsRead).toHaveBeenCalledWith(1, 90));

    mockGetUnreadCount.mockResolvedValue({ unreadCount: 2 });
    fireEvent.click(screen.getByRole('button', { name: /Unread Only/i }));
    await waitFor(() =>
      expect(mockGetNotifications).toHaveBeenLastCalledWith(
        1,
        expect.objectContaining({ unreadOnly: true })
      )
    );
  });

  it('allows owner to accept and finalize recovery request status on RecoveryRequestDetailsPage', async () => {
    mockGetRecoveryRequestById.mockResolvedValue({
      id: 41,
      itemId: 12,
      itemName: 'MacBook Pro 14',
      uniqueItemCode: 'NVD-LP-112233',
      itemStatus: 'LOST',
      finderName: 'Jordan R.',
      finderEmail: 'jordan@example.com',
      foundLocation: 'Terminal 2 Desk',
      message: 'Turned in to airport concierge.',
      status: 'PENDING',
      ownerNotes: '',
      createdAt: '2026-12-22T14:00:00Z',
    });
    mockUpdateRecoveryStatus.mockResolvedValue({
      id: 41,
      status: 'ACCEPTED',
      ownerNotes: 'Verified serial number',
    });

    render(
      <MemoryRouter initialEntries={['/recovery-requests/41']}>
        <Routes>
          <Route path="/recovery-requests/:id" element={<RecoveryRequestDetailsPage />} />
        </Routes>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText(/Recovery Request #41/i)).toBeInTheDocument());
    expect(screen.getByRole('region', { name: /Finder message/i })).toHaveTextContent(
      'Turned in to airport concierge.'
    );

    fireEvent.change(screen.getByLabelText(/Private Owner Notes/i), {
      target: { value: 'Verified serial number' },
    });
    fireEvent.click(screen.getByRole('button', { name: /^Accept$/i }));

    await waitFor(() =>
      expect(mockUpdateRecoveryStatus).toHaveBeenCalledWith(
        1,
        41,
        { status: 'ACCEPTED', ownerNotes: 'Verified serial number' },
        false
      )
    );
  });
});
