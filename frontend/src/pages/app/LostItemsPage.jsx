import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { AlertTriangle, ExternalLink, QrCode, ShieldCheck } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ItemStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { itemService } from '../../services/itemService';
import { ITEM_STATUSES } from '../../constants/domain';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function LostItemsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  const loadLostItems = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const data = await itemService.getItems(user.id, { status: ITEM_STATUSES.LOST, size: 100 });
      setItems(Array.isArray(data) ? data : data?.content || []);
    } catch (err) {
      setError(extractApiError(err, 'Unable to load lost items.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    loadLostItems();
  }, [loadLostItems]);

  const handleDeactivateLostMode = async (item) => {
    setBusyId(item.id);
    try {
      await itemService.toggleLostMode(user.id, item.id, {
        lostModeActive: false,
        lostMessage: item.lostMessage,
      });
      window.dispatchEvent(new CustomEvent('novaid:notifications-updated'));
      showToast({
        type: 'success',
        title: 'Lost Mode Turned Off',
        message: `"${item.name}" is back to Active status.`,
      });
      loadLostItems();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Action Failed',
        message: extractApiError(err, 'Could not deactivate Lost Mode.'),
      });
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <PageHeader
        title="Lost Items"
        description="Belongings currently in Lost Mode. Public QR scans display your safe recovery instructions."
        actions={
          <Button variant="secondary" onClick={() => navigate('/recovery-requests')}>
            View Recovery Requests
          </Button>
        }
      />

      {loading ? (
        <LoadingState message="Loading Lost Mode items..." rows={3} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadLostItems} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={ShieldCheck}
          title="No items in Lost Mode"
          description="All of your registered belongings are currently safe. You can activate Lost Mode from any item's detail page."
          action={
            <Button variant="secondary" onClick={() => navigate('/items')}>
              Browse My Items
            </Button>
          }
        />
      ) : (
        <div className="space-y-4">
          {items.map((item) => (
            <Card key={item.id} className="p-5 border-rose-500/25">
              <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                <div className="space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2.5">
                    <AlertTriangle className="h-4 w-4 text-rose-400" />
                    <Link
                      to={`/items/${item.id}`}
                      className="text-base font-semibold text-white hover:underline"
                    >
                      {item.name}
                    </Link>
                    <ItemStatusBadge status={item.status} />
                    <span className="text-xs font-mono text-[#8B8B93]">{item.uniqueItemCode}</span>
                  </div>
                  <p className="text-xs text-[#8B8B93]">
                    {item.category} &middot; {item.brand} {item.model} &middot; Updated{' '}
                    {formatDateTime(item.updatedAt)}
                  </p>
                  {item.lostMessage && (
                    <p className="text-xs text-rose-200/90 bg-rose-500/10 border border-rose-500/20 rounded-lg px-3 py-2 mt-2">
                      Public message: &ldquo;{item.lostMessage}&rdquo;
                    </p>
                  )}
                </div>

                <div className="flex flex-wrap items-center gap-2 shrink-0">
                  <Link
                    to={`/recover/${item.publicToken}`}
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-md text-xs font-medium bg-[#0B0B0D] text-[#E5E7EB] border border-[#C0C0C0]/20 hover:border-[#C0C0C0]/40"
                  >
                    <ExternalLink className="h-3.5 w-3.5" />
                    Public View
                  </Link>
                  <Button
                    variant="secondary"
                    size="sm"
                    icon={QrCode}
                    onClick={() => navigate(`/items/${item.id}/qr`)}
                  >
                    QR Card
                  </Button>
                  <Button
                    variant="primary"
                    size="sm"
                    loading={busyId === item.id}
                    onClick={() => handleDeactivateLostMode(item)}
                  >
                    Deactivate Lost Mode
                  </Button>
                </div>
              </div>
            </Card>
          ))}
        </div>
      )}
    </div>
  );
}
