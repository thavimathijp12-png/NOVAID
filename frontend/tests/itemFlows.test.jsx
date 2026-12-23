import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QrCodeDetailsPage } from '../src/pages/app/QrCodeDetailsPage';
import { LostItemsPage } from '../src/pages/app/LostItemsPage';

const mockGetQrDetails = vi.fn();
const mockRegenerateQrToken = vi.fn();
const mockGetItems = vi.fn();
const mockToggleLostMode = vi.fn();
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

vi.mock('../src/services/itemService', () => ({
  itemService: {
    getQrDetails: (...args) => mockGetQrDetails(...args),
    regenerateQrToken: (...args) => mockRegenerateQrToken(...args),
    getItems: (...args) => mockGetItems(...args),
    toggleLostMode: (...args) => mockToggleLostMode(...args),
    downloadQrImage: vi.fn(),
  },
}));

describe('QrCodeDetailsPage and LostItemsPage User Flows', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('loads QR identity and rotates public token after confirmation dialog', async () => {
    mockGetQrDetails.mockResolvedValue({
      itemId: 5,
      itemName: 'MacBook Pro 14',
      uniqueItemCode: 'NVD-LP-123456',
      publicToken: 'nvq_old_token_1',
      recoveryUrl: 'http://localhost:5173/recover/nvq_old_token_1',
      status: 'ACTIVE',
      qrImageUrl: null,
    });
    mockRegenerateQrToken.mockResolvedValue({
      itemId: 5,
      publicToken: 'nvq_rotated_token_2',
      recoveryUrl: 'http://localhost:5173/recover/nvq_rotated_token_2',
    });

    render(
      <MemoryRouter initialEntries={['/items/5/qr']}>
        <Routes>
          <Route path="/items/:id/qr" element={<QrCodeDetailsPage />} />
        </Routes>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('MacBook Pro 14')).toBeInTheDocument());
    expect(screen.getByLabelText(/Public recovery URL/i)).toHaveTextContent(
      'http://localhost:5173/recover/nvq_old_token_1'
    );

    fireEvent.click(screen.getByRole('button', { name: /Regenerate QR Token/i }));
    expect(screen.getByRole('dialog')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Rotate Token/i }));

    await waitFor(() => expect(mockRegenerateQrToken).toHaveBeenCalledWith(1, 5));
    expect(screen.getByLabelText(/Public recovery URL/i)).toHaveTextContent(
      'http://localhost:5173/recover/nvq_rotated_token_2'
    );
  });

  it('lists Lost Mode items and turns off Lost Mode cleanly', async () => {
    mockGetItems
      .mockResolvedValueOnce({
        content: [
          {
            id: 9,
            name: 'Sony Headphones',
            uniqueItemCode: 'NVD-OP-444555',
            status: 'LOST',
            lostModeActive: true,
            lostMessage: 'Left at cafe',
            lostAt: '2026-12-22T15:00:00Z',
          },
        ],
      })
      .mockResolvedValueOnce({ content: [] });
    mockToggleLostMode.mockResolvedValue({ id: 9, lostModeActive: false });

    render(
      <MemoryRouter>
        <LostItemsPage />
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('Sony Headphones')).toBeInTheDocument());
    fireEvent.click(screen.getByRole('button', { name: /Deactivate Lost Mode/i }));

    await waitFor(() =>
      expect(mockToggleLostMode).toHaveBeenCalledWith(1, 9, {
        lostModeActive: false,
        lostMessage: 'Left at cafe',
      })
    );
  });
});
