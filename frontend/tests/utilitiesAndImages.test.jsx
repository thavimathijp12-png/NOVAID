import { render, screen, waitFor } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { AuthenticatedImage } from '../src/components/common/AuthenticatedImage';
import {
  formatDate,
  formatDateTime,
  formatRelativeTime,
  getPublicRecoveryUrl,
} from '../src/utils/formatters';

const mockGet = vi.fn();

vi.mock('../src/api/axiosClient', () => ({
  default: {
    get: (...args) => mockGet(...args),
  },
}));

describe('Formatters and AuthenticatedImage Utilities', () => {
  afterEach(() => {
    vi.clearAllMocks();
  });

  it('formats dates, relative timestamps, and public recovery URLs safely', () => {
    expect(formatDate(null)).toBe('—');
    expect(formatDate('not-a-date')).toBe('—');
    expect(formatDateTime('2026-12-22T10:15:00Z')).not.toBe('—');

    const twoMinsAgo = new Date(Date.now() - 2 * 60_000).toISOString();
    expect(formatRelativeTime(twoMinsAgo)).toBe('2m ago');
    expect(formatRelativeTime(new Date().toISOString())).toBe('Just now');

    expect(getPublicRecoveryUrl('')).toBe('');
    expect(getPublicRecoveryUrl('  nvq_abc  ')).toContain('/recover/nvq_abc');
  });

  it('fetches protected /api/ images via axiosClient and revokes object URLs on unmount', async () => {
    const origCreate = URL.createObjectURL;
    const origRevoke = URL.revokeObjectURL;
    const createMock = vi.fn().mockReturnValue('blob:mock-item-image');
    const revokeMock = vi.fn();
    URL.createObjectURL = createMock;
    URL.revokeObjectURL = revokeMock;
    mockGet.mockResolvedValue({ data: new Blob(['png'], { type: 'image/png' }) });

    try {
      const { unmount } = render(
        <AuthenticatedImage src="/api/items/12/image" alt="Laptop sleeve photo" className="rounded" />
      );

      await waitFor(() =>
        expect(screen.getByRole('img', { name: 'Laptop sleeve photo' })).toHaveAttribute(
          'src',
          'blob:mock-item-image'
        )
      );
      expect(mockGet).toHaveBeenCalledWith('/items/12/image', { responseType: 'blob' });

      unmount();
      expect(revokeMock).toHaveBeenCalledWith('blob:mock-item-image');
    } finally {
      URL.createObjectURL = origCreate;
      URL.revokeObjectURL = origRevoke;
    }
  });

  it('renders public URLs directly without calling axiosClient', () => {
    render(<AuthenticatedImage src="https://example.org/watch.png" alt="Public watch preview" />);
    expect(screen.getByRole('img', { name: 'Public watch preview' })).toHaveAttribute(
      'src',
      'https://example.org/watch.png'
    );
    expect(mockGet).not.toHaveBeenCalled();
  });
});
