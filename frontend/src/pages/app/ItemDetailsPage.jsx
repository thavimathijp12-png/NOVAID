import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  QrCode,
  Pencil,
  Trash2,
  AlertTriangle,
  ShieldCheck,
  ExternalLink,
} from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card, CardHeader } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ItemStatusBadge } from '../../components/common/Badge';
import { Textarea } from '../../components/common/Textarea';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { QrCodePreview } from '../../components/common/QrCodePreview';
import { AuthenticatedImage } from '../../components/common/AuthenticatedImage';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { itemService } from '../../services/itemService';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime, getPublicRecoveryUrl } from '../../utils/formatters';

export function ItemDetailsPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [item, setItem] = useState(null);
  const [qrDetails, setQrDetails] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [lostMessage, setLostMessage] = useState('');
  const [togglingLost, setTogglingLost] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [deleting, setDeleting] = useState(false);

  const loadItem = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const [data, qr] = await Promise.all([
        itemService.getItemById(user.id, id),
        itemService.getQrDetails(user.id, id).catch(() => null),
      ]);
      setItem(data);
      setQrDetails(qr);
      setLostMessage(data.lostMessage || '');
    } catch (err) {
      setError(extractApiError(err, 'Failed to load item details.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id, id]);

  useEffect(() => {
    loadItem();
  }, [loadItem]);

  const handleToggleLostMode = async (enable) => {
    setTogglingLost(true);
    try {
      const updated = await itemService.toggleLostMode(user.id, item.id, {
        lostModeActive: enable,
        lostMessage,
      });
      setItem(updated);
      window.dispatchEvent(new CustomEvent('novaid:notifications-updated'));
      showToast({
        type: enable ? 'info' : 'success',
        title: enable ? 'Lost Mode Activated' : 'Lost Mode Deactivated',
        message: enable
          ? 'Public QR scans now highlight your lost item instructions.'
          : 'Item returned to normal active protection.',
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update Failed',
        message: extractApiError(err, 'Could not update Lost Mode.'),
      });
    } finally {
      setTogglingLost(false);
    }
  };

  const handleDelete = async () => {
    setDeleting(true);
    try {
      await itemService.deleteItem(user.id, item.id);
      showToast({
        type: 'success',
        title: 'Item Deleted',
        message: `"${item.name}" has been deleted.`,
      });
      navigate('/items', { replace: true });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        message: extractApiError(err, 'Could not delete item.'),
      });
    } finally {
      setDeleting(false);
    }
  };

  if (loading) return <LoadingState message="Loading item details..." rows={4} />;
  if (error) return <ErrorBanner message={error} onRetry={loadItem} />;

  const recoveryUrl = getPublicRecoveryUrl(item.publicToken);

  return (
    <div>
      <PageHeader
        breadcrumb={
          <Link to="/items" className="inline-flex items-center gap-1 hover:text-white">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to My Digital Items
          </Link>
        }
        title={item.name}
        description={`${item.category} · ${item.brand} ${item.model}`}
        actions={
          <>
            <Button variant="secondary" icon={QrCode} onClick={() => navigate(`/items/${item.id}/qr`)}>
              QR Details
            </Button>
            <Button variant="secondary" icon={Pencil} onClick={() => navigate(`/items/${item.id}/edit`)}>
              Edit
            </Button>
            <Button variant="danger" icon={Trash2} onClick={() => setConfirmDelete(true)}>
              Delete
            </Button>
          </>
        }
      />

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Item Metadata */}
        <Card className="lg:col-span-7 space-y-5">
          <div className="flex items-center justify-between gap-4">
            <span className="text-xs font-mono text-[#C0C0C0]">{item.uniqueItemCode}</span>
            <ItemStatusBadge status={item.status} />
          </div>

          {item.imageUrl && (
            <div className="rounded-lg overflow-hidden border border-[#C0C0C0]/12 bg-[#0B0B0D]">
              <AuthenticatedImage src={item.imageUrl} alt={item.name} className="w-full h-56 object-cover" />
            </div>
          )}

          <dl className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm pt-2 border-t border-[#C0C0C0]/10">
            <div>
              <dt className="text-xs text-[#8B8B93]">Category</dt>
              <dd className="text-white font-medium mt-0.5">{item.category}</dd>
            </div>
            <div>
              <dt className="text-xs text-[#8B8B93]">Brand / Model</dt>
              <dd className="text-white font-medium mt-0.5">
                {item.brand} &middot; {item.model}
              </dd>
            </div>
            <div>
              <dt className="text-xs text-[#8B8B93]">Registration Date</dt>
              <dd className="text-[#E5E7EB] mt-0.5">{formatDateTime(item.createdAt)}</dd>
            </div>
            <div>
              <dt className="text-xs text-[#8B8B93]">Last Updated</dt>
              <dd className="text-[#E5E7EB] mt-0.5">{formatDateTime(item.updatedAt)}</dd>
            </div>
          </dl>

          <div className="pt-3 border-t border-[#C0C0C0]/10">
            <p className="text-xs text-[#8B8B93] mb-1">Description</p>
            <p className="text-sm text-[#E5E7EB] leading-relaxed">{item.description}</p>
          </div>
        </Card>

        {/* Lost Mode + Quick QR */}
        <div className="lg:col-span-5 space-y-6">
          <Card>
            <CardHeader
              title="Lost Mode Control"
              subtitle="Control how the public recovery page responds when scanned"
            />
            <div className="space-y-4">
              <div
                className={`p-3.5 rounded-lg border text-xs flex items-start gap-2.5 ${
                  item.lostModeActive
                    ? 'bg-rose-500/10 border-rose-500/30 text-rose-200'
                    : 'bg-emerald-500/10 border-emerald-500/25 text-emerald-200'
                }`}
              >
                {item.lostModeActive ? (
                  <AlertTriangle className="h-4 w-4 shrink-0 mt-0.5" />
                ) : (
                  <ShieldCheck className="h-4 w-4 shrink-0 mt-0.5" />
                )}
                <div>
                  <p className="font-semibold">
                    {item.lostModeActive ? 'Lost Mode is Currently ACTIVE' : 'Standard Protection Active'}
                  </p>
                  <p className="opacity-85 mt-0.5">
                    {item.lostModeActive
                      ? 'Finders scanning this QR see a Lost Alert and your safe recovery note.'
                      : 'Enable Lost Mode immediately if this belonging goes missing.'}
                  </p>
                </div>
              </div>

              <Textarea
                label="Public Lost Mode Instructions (Optional)"
                rows={3}
                placeholder="e.g., Lost near Terminal 2. Please leave with airport concierge or submit this form."
                value={lostMessage}
                onChange={(e) => setLostMessage(e.target.value)}
              />

              <div className="flex flex-wrap gap-2.5">
                {item.lostModeActive ? (
                  <>
                    <Button
                      variant="secondary"
                      loading={togglingLost}
                      onClick={() => handleToggleLostMode(true)}
                    >
                      Save Message
                    </Button>
                    <Button
                      variant="primary"
                      loading={togglingLost}
                      onClick={() => handleToggleLostMode(false)}
                    >
                      Deactivate Lost Mode
                    </Button>
                  </>
                ) : (
                  <Button
                    variant="danger"
                    icon={AlertTriangle}
                    loading={togglingLost}
                    onClick={() => handleToggleLostMode(true)}
                    className="w-full"
                  >
                    Activate Lost Mode
                  </Button>
                )}
              </div>
            </div>
          </Card>

          <Card>
            <CardHeader
              title="Public QR Identity"
              subtitle="Non-guessable recovery token"
              action={
                <Link
                  to={`/items/${item.id}/qr`}
                  className="text-xs text-[#C0C0C0] hover:text-white"
                >
                  Full QR Card
                </Link>
              }
            />
            <div className="flex items-center gap-4">
              <QrCodePreview
                value={qrDetails?.recoveryUrl || recoveryUrl}
                qrImageUrl={qrDetails?.qrImageUrl}
                size={110}
              />
              <div className="min-w-0 space-y-2 text-xs">
                <p className="text-[#8B8B93]">Token:</p>
                <p className="font-mono text-[#E5E7EB] truncate">{item.publicToken}</p>
                <Link
                  to={`/recover/${item.publicToken}`}
                  className="inline-flex items-center gap-1.5 text-[#E5E7EB] hover:text-white font-medium"
                >
                  Preview Public Finder Page
                  <ExternalLink className="h-3.5 w-3.5" />
                </Link>
              </div>
            </div>
          </Card>
        </div>
      </div>

      <ConfirmDialog
        isOpen={confirmDelete}
        onClose={() => setConfirmDelete(false)}
        onConfirm={handleDelete}
        title="Delete Digital Item"
        message={`Are you sure you want to permanently delete "${item.name}"? Its QR code will stop working immediately.`}
        confirmLabel="Delete Item"
        loading={deleting}
      />
    </div>
  );
}
