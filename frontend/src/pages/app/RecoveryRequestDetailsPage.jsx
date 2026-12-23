import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, MapPin, MessageSquare, User, XCircle, Clock } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card, CardHeader } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Textarea } from '../../components/common/Textarea';
import { RecoveryStatusBadge, ItemStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { recoveryService } from '../../services/recoveryService';
import { RECOVERY_STATUSES } from '../../constants/domain';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function RecoveryRequestDetailsPage() {
  const { id } = useParams();
  const { user, isAdmin } = useAuth();
  const { showToast } = useToast();

  const [request, setRequest] = useState(null);
  const [ownerNotes, setOwnerNotes] = useState('');
  const [loading, setLoading] = useState(true);
  const [updating, setUpdating] = useState(false);
  const [error, setError] = useState('');

  const loadRequest = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const data = await recoveryService.getRecoveryRequestById(user.id, id, isAdmin);
      setRequest(data);
      setOwnerNotes(data.ownerNotes || '');
    } catch (err) {
      setError(extractApiError(err, 'Unable to load recovery request details.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id, id, isAdmin]);

  useEffect(() => {
    loadRequest();
  }, [loadRequest]);

  const handleStatusChange = async (nextStatus) => {
    setUpdating(true);
    try {
      const updated = await recoveryService.updateRecoveryStatus(
        user.id,
        request.id,
        { status: nextStatus, ownerNotes },
        isAdmin
      );
      setRequest((prev) => ({
        ...prev,
        ...updated,
        item:
          nextStatus === RECOVERY_STATUSES.RECOVERED && prev.item
            ? { ...prev.item, status: 'RECOVERED', lostModeActive: false }
            : prev.item,
      }));
      window.dispatchEvent(new CustomEvent('novaid:notifications-updated'));
      showToast({
        type: 'success',
        title: 'Recovery Status Updated',
        message: `Request #${request.id} moved to ${nextStatus.replace('_', ' ')}.`,
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Update Failed',
        message: extractApiError(err, 'Could not update recovery status.'),
      });
    } finally {
      setUpdating(false);
    }
  };

  if (loading) return <LoadingState message="Loading recovery request..." rows={4} />;
  if (error) return <ErrorBanner message={error} onRetry={loadRequest} />;

  return (
    <div>
      <PageHeader
        breadcrumb={
          <Link
            to={isAdmin ? '/admin/recoveries' : '/recovery-requests'}
            className="inline-flex items-center gap-1 hover:text-white"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            {isAdmin ? 'Back to Recovery Management' : 'Back to Recovery Requests'}
          </Link>
        }
        title={`Recovery Request #${request.id}`}
        description={`Submitted for ${request.itemName} (${request.uniqueItemCode})`}
        actions={<RecoveryStatusBadge status={request.status} />}
      />

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        <Card className="lg:col-span-7 space-y-5">
          <CardHeader title="Finder Submission Details" subtitle="Verified report via public QR scan" />

          <dl className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-sm">
            <div>
              <dt className="text-xs text-[#8B8B93] flex items-center gap-1.5">
                <User className="h-3.5 w-3.5" />
                Finder Name
              </dt>
              <dd className="text-white font-medium mt-1">{request.finderName}</dd>
            </div>
            <div>
              <dt className="text-xs text-[#8B8B93] flex items-center gap-1.5">
                <MessageSquare className="h-3.5 w-3.5" />
                Finder Contact
              </dt>
              <dd className="text-white font-medium mt-1 break-all">
                {request.finderEmail || request.finderContact}
              </dd>
              {request.finderPhone && (
                <dd className="text-xs text-[#C0C0C0] mt-0.5">{request.finderPhone}</dd>
              )}
            </div>
            <div>
              <dt className="text-xs text-[#8B8B93] flex items-center gap-1.5">
                <MapPin className="h-3.5 w-3.5" />
                Found Location
              </dt>
              <dd className="text-[#E5E7EB] mt-1">{request.foundLocation || 'Not specified'}</dd>
            </div>
            <div>
              <dt className="text-xs text-[#8B8B93] flex items-center gap-1.5">
                <Clock className="h-3.5 w-3.5" />
                Submitted At
              </dt>
              <dd className="text-[#E5E7EB] mt-1">{formatDateTime(request.createdAt)}</dd>
            </div>
          </dl>

          <div
            role="region"
            aria-label="Finder message"
            className="p-4 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/12"
          >
            <p className="text-xs text-[#8B8B93] mb-1.5">Finder Message</p>
            <p className="text-sm text-[#E5E7EB] leading-relaxed">{request.message}</p>
          </div>

          {(request.item || request.itemId) && (
            <div className="pt-4 border-t border-[#C0C0C0]/10 flex items-center justify-between gap-4">
              <div>
                <p className="text-xs text-[#8B8B93]">Linked Registered Item</p>
                <Link
                  to={`/items/${request.item?.id ?? request.itemId}`}
                  className="text-sm font-medium text-white hover:underline"
                >
                  {request.item?.name ?? request.itemName} (
                  {request.item?.uniqueItemCode ?? request.uniqueItemCode})
                </Link>
              </div>
              <ItemStatusBadge status={request.item?.status ?? request.itemStatus} />
            </div>
          )}
        </Card>

        <Card className="lg:col-span-5 space-y-5">
          <CardHeader
            title="Manage Recovery Workflow"
            subtitle="Accept, coordinate pickup, or mark the item as recovered"
          />

          <Textarea
            label="Private Owner Notes"
            rows={4}
            placeholder="Record handoff verification, concierge ticket number, or pickup schedule..."
            value={ownerNotes}
            onChange={(e) => setOwnerNotes(e.target.value)}
            disabled={
              request.status === RECOVERY_STATUSES.RECOVERED ||
              request.status === RECOVERY_STATUSES.REJECTED
            }
          />

          {request.status === RECOVERY_STATUSES.RECOVERED ||
          request.status === RECOVERY_STATUSES.REJECTED ? (
            <p className="text-xs text-[#8B8B93] p-3 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/12">
              This recovery request is finalized as{' '}
              <strong className="text-white">{request.status}</strong> and can no longer change
              status.
            </p>
          ) : (
            <div className="space-y-2.5">
              <div className="grid grid-cols-2 gap-2.5">
                <Button
                  variant="secondary"
                  loading={updating}
                  disabled={request.status !== RECOVERY_STATUSES.PENDING}
                  onClick={() => handleStatusChange(RECOVERY_STATUSES.ACCEPTED)}
                  icon={CheckCircle2}
                >
                  Accept
                </Button>
                <Button
                  variant="secondary"
                  loading={updating}
                  disabled={request.status === RECOVERY_STATUSES.IN_PROGRESS}
                  onClick={() => handleStatusChange(RECOVERY_STATUSES.IN_PROGRESS)}
                >
                  In Progress
                </Button>
              </div>

              <Button
                variant="primary"
                loading={updating}
                onClick={() => handleStatusChange(RECOVERY_STATUSES.RECOVERED)}
                icon={CheckCircle2}
                className="w-full"
              >
                Mark Item as Recovered
              </Button>

              <Button
                variant="danger"
                loading={updating}
                onClick={() => handleStatusChange(RECOVERY_STATUSES.REJECTED)}
                icon={XCircle}
                className="w-full"
              >
                Reject Request
              </Button>
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
