import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { AdminDashboardPage } from '../src/pages/admin/AdminDashboardPage';
import { AdminUsersPage } from '../src/pages/admin/AdminUsersPage';

const mockGetOverview = vi.fn();
const mockGetUsers = vi.fn();
const mockToggleUserStatus = vi.fn();
const mockShowToast = vi.fn();

vi.mock('../src/context/ToastContext', () => ({
  useToast: () => ({ showToast: mockShowToast }),
}));

vi.mock('../src/services/adminService', () => ({
  adminService: {
    getOverview: (...args) => mockGetOverview(...args),
    getUsers: (...args) => mockGetUsers(...args),
    toggleUserStatus: (...args) => mockToggleUserStatus(...args),
  },
}));

describe('AdminDashboardPage and AdminUsersPage UI Workflows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders platform KPI totals and module links on AdminDashboardPage', async () => {
    mockGetOverview.mockResolvedValue({
      totalUsers: 12,
      activeUsers: 11,
      totalItems: 24,
      recoveredItems: 4,
      lostItems: 2,
      totalRecoveryRequests: 7,
      pendingRecoveries: 3,
      recentLogs: [],
    });

    render(
      <MemoryRouter>
        <AdminDashboardPage />
      </MemoryRouter>
    );

    await waitFor(() =>
      expect(screen.getByRole('region', { name: /Platform Overview Metrics/i })).toBeInTheDocument()
    );
    expect(screen.getByText('12')).toBeInTheDocument();
    expect(screen.getByText('User Management')).toBeInTheDocument();
    expect(screen.getByText('System Activity')).toBeInTheDocument();
  });

  it('toggles member account active status on AdminUsersPage', async () => {
    mockGetUsers.mockResolvedValue({
      content: [
        {
          id: 22,
          fullName: 'Riya Kapoor',
          email: 'riya@novaid.io',
          role: 'ROLE_USER',
          status: 'ACTIVE',
          itemCount: 3,
          createdAt: '2026-12-20T09:00:00Z',
        },
      ],
      totalPages: 1,
      totalElements: 1,
    });
    mockToggleUserStatus.mockResolvedValue({
      id: 22,
      email: 'riya@novaid.io',
      status: 'SUSPENDED',
    });

    render(
      <MemoryRouter>
        <AdminUsersPage />
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('Riya Kapoor')).toBeInTheDocument());

    fireEvent.click(screen.getByRole('button', { name: /Suspend/i }));
    await waitFor(() => expect(mockToggleUserStatus).toHaveBeenCalledWith(22));
    expect(screen.getByRole('button', { name: /Activate/i })).toBeInTheDocument();
  });
});
