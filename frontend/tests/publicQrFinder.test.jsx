import { fireEvent, render, screen, waitFor } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { QrCodePreview } from '../src/components/common/QrCodePreview';
import { PublicQrFinderPage } from '../src/pages/public/PublicQrFinderPage';

const mockGetPublicQrInfo = vi.fn();
const mockSubmitPublicRequest = vi.fn();

vi.mock('../src/services/recoveryService', () => ({
  recoveryService: {
    getPublicQrInfo: (...args) => mockGetPublicQrInfo(...args),
    submitPublicRequest: (...args) => mockSubmitPublicRequest(...args),
  },
}));

describe('QR Preview and Public QR Finder Workflow', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  it('renders deterministic SVG preview with value-specific aria-label or backend image URL', () => {
    const { rerender } = render(<QrCodePreview value="https://novaid.io/recover/nvq_demo123" size={140} />);
    const svg = screen.getByRole('img', { name: /NOVAID QR Code Preview for https:\/\/novaid\.io\/recover\/nvq_demo123/i });
    expect(svg).toBeInTheDocument();

    rerender(<QrCodePreview qrImageUrl="blob:http://localhost/sample-qr" size={140} />);
    const img = screen.getByRole('img', { name: /NOVAID Recovery QR Code/i });
    expect(img).toHaveAttribute('src', 'blob:http://localhost/sample-qr');
  });

  it('displays Lost Mode banner on live token lookup and submits validated recovery report', async () => {
    mockGetPublicQrInfo.mockResolvedValue({
      publicToken: 'nvq_live_token_1',
      uniqueItemCode: 'NVD-LP-500111',
      itemName: 'ThinkPad X1 Carbon',
      category: 'Laptops',
      brand: 'Lenovo',
      model: 'Gen 11',
      description: 'Black laptop inside protective case.',
      imageUrl: null,
      status: 'LOST',
      lostModeActive: true,
      lostAt: '2026-12-22T09:00:00Z',
      lostMessage: 'Lost near Library floor 2.',
      ownerAlias: 'Verified NOVAID Owner',
    });

    mockSubmitPublicRequest.mockResolvedValue({
      requestId: 77,
      uniqueItemCode: 'NVD-LP-500111',
      itemName: 'ThinkPad X1 Carbon',
      status: 'PENDING',
      submittedAt: '2026-12-23T10:00:00Z',
    });

    render(
      <MemoryRouter initialEntries={['/recover/nvq_live_token_1']}>
        <Routes>
          <Route path="/recover/:publicToken" element={<PublicQrFinderPage />} />
        </Routes>
      </MemoryRouter>
    );

    await waitFor(() => expect(screen.getByText('ThinkPad X1 Carbon')).toBeInTheDocument());
    expect(screen.getByText(/Owner Marked This Item as Lost/i)).toBeInTheDocument();
    expect(screen.getByText(/Lost near Library floor 2/i)).toBeInTheDocument();

    // Validation catches missing required fields
    fireEvent.click(screen.getByRole('button', { name: /Send Recovery Request/i }));
    expect(mockSubmitPublicRequest).not.toHaveBeenCalled();

    fireEvent.change(screen.getByLabelText(/Your Name or Alias/i), { target: { value: 'Jordan R.' } });
    fireEvent.change(screen.getByLabelText(/Contact Email/i), { target: { value: 'jordan@example.com' } });
    fireEvent.change(screen.getByLabelText(/Where Was It Found/i), { target: { value: 'Main Lobby Desk' } });
    fireEvent.change(screen.getByLabelText(/Recovery Message/i), {
      target: { value: 'Kept safely with library security officer.' },
    });

    fireEvent.click(screen.getByRole('button', { name: /Send Recovery Request/i }));

    await waitFor(() => expect(mockSubmitPublicRequest).toHaveBeenCalledTimes(1));
    expect(screen.getByText('#77')).toBeInTheDocument();
  });

  it('supports demo preview mode without querying backend API', () => {
    render(
      <MemoryRouter initialEntries={['/qr-demo']}>
        <Routes>
          <Route path="/qr-demo" element={<PublicQrFinderPage demoMode />} />
        </Routes>
      </MemoryRouter>
    );

    expect(mockGetPublicQrInfo).not.toHaveBeenCalled();
    expect(screen.getByRole('search', { name: /Verify QR Token/i })).toBeInTheDocument();
    expect(screen.getByText(/Interactive Public QR Demo Preview/i)).toBeInTheDocument();
  });
});
