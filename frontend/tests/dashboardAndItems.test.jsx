import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import { DashboardPage } from '../src/pages/app/DashboardPage';
import { ItemsListPage } from '../src/pages/app/ItemsListPage';

const mockGetSummary = vi.fn();
const mockGetItems = vi.fn();
const mockDeleteItem = vi.fn();
const mockShowToast = vi.fn();

vi.mock('../src/context/AuthContext', () => ({
  useAuth: () => ({
    user: { id: 1, fullName: 'Alex Mercer', email: 'alex@novaid.io', role: 'ROLE_USER' },
    isAuthenticated: true,
    isAdmin: false,
  }),
}));

vi.mock('../src/context/ToastContext', () => ({
  useToast: () => ({ showToast: mockShowToast }),
}));

vi.mock('../src/services/dashboardService', () => ({
  dashboardService: {
    getSummary: (...args) => mockGetSummary(...args),
  },
}));

vi.mock('../src/services/itemService', () => ({
  itemService: {
    getItems: (...args) => mockGetItems(...args),
    deleteItem: (...args) => mockDeleteItem(...args),
  },
}));

describe('DashboardPage and ItemsListPage UI Flows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders DashboardPage KPI metrics and retries cleanly on error', async () => {
    mockGetSummary
      .mockRejectedValueOnce(new Error('Backend unreachable'))
      .mockResolvedValueOnce({
        totalItems: 5,
        activeItems: 3,
        lostItems: 1,
        recoveredItems: 1,
        pendingRecoveryRequests: 2,
        unreadNotifications: 1,
        recentItems: [],
        recentActivity: [],
        recoveryBreakdown: {
          pending: 2,
          accepted: 0,
          inProgress: 0,
          recovered: 1,
          rejected: 0,
        },
      });

    render(
      <MemoryRouter>
        <DashboardPage />
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByRole('alert')).toBeInTheDocument());
    fireEvent.click(screen.getByRole('button', { name: /Try Again/i }));

    await waitFor(() =>
      expect(screen.getByRole('region', { name: /Vault KPI Metrics/i })).toBeInTheDocument()
    );
    expect(screen.getByText('Total Registered')).toBeInTheDocument();
    expect(screen.getByText('Lost Items')).toBeInTheDocument();
    expect(mockGetSummary).toHaveBeenCalledTimes(2);
  });

  it('filters ItemsListPage by search term and confirms deletion', async () => {
    mockGetItems.mockResolvedValue({
      content: [
        {
          id: 11,
          name: 'Studio Display',
          brand: 'Apple',
          model: '5K',
          category: 'OTHER_PERSONAL_BELONGINGS',
          status: 'ACTIVE',
          uniqueItemCode: 'NVD-OP-111222',
          updatedAt: '2026-12-22T10:00:00Z',
          imageUrl: null,
        },
      ],
      totalPages: 1,
      totalElements: 1,
    });
    mockDeleteItem.mockResolvedValue({ success: true });

    render(
      <MemoryRouter>
        <ItemsListPage />
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('Studio Display')).toBeInTheDocument());

    fireEvent.change(screen.getByLabelText(/Search digital items/i), {
      target: { value: 'Studio' },
    });
    await waitFor(() =>
      expect(mockGetItems).toHaveBeenLastCalledWith(
        1,
        expect.objectContaining({ search: 'Studio', page: 0 })
      )
    );

    fireEvent.click(screen.getByRole('button', { name: /Delete/i }));
    const dialog = screen.getByRole('dialog');
    expect(dialog).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Delete Item/i }));

    await waitFor(() => expect(mockDeleteItem).toHaveBeenCalledWith(1, 11));
  });
});
