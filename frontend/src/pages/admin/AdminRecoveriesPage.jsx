import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ClipboardList, ArrowRight } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Select } from '../../components/common/Select';
import { RecoveryStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { adminService } from '../../services/adminService';
import { RECOVERY_STATUSES } from '../../constants/domain';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function AdminRecoveriesPage() {
  const [requests, setRequests] = useState([]);
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadRecoveries = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getRecoveries();
      setRequests(data);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load recovery requests.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadRecoveries();
  }, [loadRecoveries]);

  const filtered =
    statusFilter === 'ALL' ? requests : requests.filter((r) => r.status === statusFilter);

  return (
    <div>
      <PageHeader
        title="Recovery Management"
        description="Monitor recovery workflows across all registered owners and public finder submissions."
        actions={
          <div className="w-48">
            <Select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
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
        <LoadingState message="Loading recovery workflows..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadRecoveries} />
      ) : filtered.length === 0 ? (
        <EmptyState icon={ClipboardList} title="No recovery requests found" />
      ) : (
        <Card className="p-0 overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="border-b border-[#C0C0C0]/12 bg-[#0B0B0D] text-[#8B8B93] uppercase tracking-wider">
                  <th className="py-3.5 px-4 font-medium">Request</th>
                  <th className="py-3.5 px-4 font-medium">Item</th>
                  <th className="py-3.5 px-4 font-medium">Owner</th>
                  <th className="py-3.5 px-4 font-medium">Finder &amp; Location</th>
                  <th className="py-3.5 px-4 font-medium">Status</th>
                  <th className="py-3.5 px-4 font-medium">Submitted</th>
                  <th className="py-3.5 px-4 font-medium text-right">Details</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#C0C0C0]/10">
                {filtered.map((req) => (
                  <tr key={req.id} className="hover:bg-white/[0.02]">
                    <td className="py-3.5 px-4 font-mono text-[#C0C0C0]">#{req.id}</td>
                    <td className="py-3.5 px-4">
                      <p className="font-medium text-white">{req.itemName}</p>
                      <p className="font-mono text-[#8B8B93]">{req.uniqueItemCode}</p>
                    </td>
                    <td className="py-3.5 px-4 text-[#E5E7EB]">{req.ownerName}</td>
                    <td className="py-3.5 px-4">
                      <p className="text-white">{req.finderName}</p>
                      <p className="text-[#8B8B93]">{req.foundLocation}</p>
                    </td>
                    <td className="py-3.5 px-4">
                      <RecoveryStatusBadge status={req.status} />
                    </td>
                    <td className="py-3.5 px-4 text-[#8B8B93]">{formatDateTime(req.createdAt)}</td>
                    <td className="py-3.5 px-4 text-right">
                      <Link
                        to={`/recovery-requests/${req.id}`}
                        className="inline-flex items-center gap-1 text-[#E5E7EB] hover:text-white"
                      >
                        Manage
                        <ArrowRight className="h-3.5 w-3.5" />
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}
    </div>
  );
}
