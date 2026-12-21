import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Inbox, MapPin, ArrowRight } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Select } from '../../components/common/Select';
import { RecoveryStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { Pagination } from '../../components/common/Pagination';
import { useAuth } from '../../context/AuthContext';
import { recoveryService } from '../../services/recoveryService';
import { RECOVERY_STATUSES } from '../../constants/domain';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function RecoveryRequestsPage() {
  const { user } = useAuth();
  const [requests, setRequests] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadRequests = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const data = await recoveryService.getRecoveryRequests(user.id, {
        status: statusFilter,
        page,
        size: 10,
      });
      setRequests(Array.isArray(data) ? data : data?.content || []);
      setTotalPages(data?.totalPages ?? 0);
      setTotalElements(data?.totalElements ?? (Array.isArray(data) ? data.length : 0));
    } catch (err) {
      setError(extractApiError(err, 'Unable to load recovery requests.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id, statusFilter, page]);

  useEffect(() => {
    loadRequests();
  }, [loadRequests]);

  return (
    <div>
      <PageHeader
        title="Recovery Requests"
        description="Review finder submissions from your QR codes and manage safe item handoffs."
        actions={
          <div className="w-48">
            <Select
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value);
                setPage(0);
              }}
              options={[
                { value: 'ALL', label: 'All Statuses' },
                { value: RECOVERY_STATUSES.PENDING, label: 'Pending Review' },
                { value: RECOVERY_STATUSES.ACCEPTED, label: 'Accepted' },
                { value: RECOVERY_STATUSES.IN_PROGRESS, label: 'In Progress' },
                { value: RECOVERY_STATUSES.RECOVERED, label: 'Recovered' },
                { value: RECOVERY_STATUSES.REJECTED, label: 'Rejected' },
              ]}
            />
          </div>
        }
      />

      {loading ? (
        <LoadingState message="Loading recovery requests..." rows={3} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadRequests} />
      ) : requests.length === 0 ? (
        <EmptyState
          icon={Inbox}
          title="No recovery requests"
          description={
            statusFilter === 'ALL'
              ? 'When someone scans a registered NOVAID QR code and submits a report, it will appear here.'
              : 'No recovery requests match the selected status filter.'
          }
        />
      ) : (
        <>
          <div className="space-y-3">
            {requests.map((req) => (
              <Card key={req.id} className="p-5 hover:border-[#C0C0C0]/25 transition-colors">
                <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
                  <div className="space-y-1.5 min-w-0">
                    <div className="flex flex-wrap items-center gap-2.5">
                      <span className="text-xs font-mono text-[#C0C0C0]">REQ #{req.id}</span>
                      <RecoveryStatusBadge status={req.status} />
                      <span className="text-xs font-mono text-[#8B8B93]">{req.uniqueItemCode}</span>
                    </div>

                    <h3 className="text-base font-semibold text-white">{req.itemName}</h3>

                    <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-[#8B8B93]">
                      <span>
                        Finder: <strong className="text-[#E5E7EB]">{req.finderName}</strong>
                      </span>
                      {req.foundLocation && (
                        <span className="inline-flex items-center gap-1">
                          <MapPin className="h-3.5 w-3.5" />
                          {req.foundLocation}
                        </span>
                      )}
                      <span>Submitted {formatDateTime(req.createdAt)}</span>
                    </div>

                    <p className="text-xs text-[#E5E7EB]/85 line-clamp-2 pt-1">{req.message}</p>
                  </div>

                  <Link
                    to={`/recovery-requests/${req.id}`}
                    className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-medium bg-[#E5E7EB] text-[#0B0B0D] hover:bg-white shrink-0 self-start md:self-center"
                  >
                    Review Request
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Link>
                </div>
              </Card>
            ))}
          </div>
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={totalElements}
            onPageChange={setPage}
          />
        </>
      )}
    </div>
  );
}
