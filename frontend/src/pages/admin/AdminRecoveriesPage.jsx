import { useCallback, useEffect, useState } from 'react';
import { ClipboardList, Eye, Search } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Select } from '../../components/common/Select';
import { Button } from '../../components/common/Button';
import { Modal } from '../../components/common/Modal';
import { RecoveryStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { Pagination } from '../../components/common/Pagination';
import { adminService } from '../../services/adminService';
import { RECOVERY_STATUSES } from '../../constants/domain';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function AdminRecoveriesPage() {
  const [requests, setRequests] = useState([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [selected, setSelected] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadRecoveries = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getRecoveries({
        status: statusFilter,
        search,
        page,
        size: 15,
      });
      setRequests(Array.isArray(data) ? data : data?.content || []);
      setTotalPages(data?.totalPages ?? 0);
      setTotalElements(data?.totalElements ?? (Array.isArray(data) ? data.length : 0));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load recovery requests.'));
    } finally {
      setLoading(false);
    }
  }, [statusFilter, search, page]);

  useEffect(() => {
    loadRecoveries();
  }, [loadRecoveries]);

  return (
    <div>
      <PageHeader
        title="Recovery Management"
        description="Monitor recovery workflows across all registered owners and public finder submissions."
      />

      <Card className="mb-6 p-4">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <div className="md:col-span-8">
            <Input
              icon={Search}
              placeholder="Search by item, asset ID, finder, or owner email..."
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>
          <div className="md:col-span-4">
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
        </div>
      </Card>

      {loading ? (
        <LoadingState message="Loading recovery workflows..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadRecoveries} />
      ) : requests.length === 0 ? (
        <EmptyState icon={ClipboardList} title="No recovery requests found" />
      ) : (
        <>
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
                  {requests.map((req) => (
                    <tr key={req.id} className="hover:bg-white/[0.02]">
                      <td className="py-3.5 px-4 font-mono text-[#C0C0C0]">#{req.id}</td>
                      <td className="py-3.5 px-4">
                        <p className="font-medium text-white">{req.itemName}</p>
                        <p className="font-mono text-[#8B8B93]">{req.uniqueItemCode}</p>
                      </td>
                      <td className="py-3.5 px-4">
                        <p className="text-[#E5E7EB]">{req.ownerName}</p>
                        {req.ownerEmail && <p className="text-[#8B8B93]">{req.ownerEmail}</p>}
                      </td>
                      <td className="py-3.5 px-4">
                        <p className="text-white">{req.finderName}</p>
                        <p className="text-[#8B8B93]">
                          {req.foundLocation || req.finderEmail || '—'}
                        </p>
                      </td>
                      <td className="py-3.5 px-4">
                        <RecoveryStatusBadge status={req.status} />
                      </td>
                      <td className="py-3.5 px-4 text-[#8B8B93]">{formatDateTime(req.createdAt)}</td>
                      <td className="py-3.5 px-4 text-right">
                        <Button
                          variant="ghost"
                          size="sm"
                          icon={Eye}
                          onClick={() => setSelected(req)}
                        >
                          Inspect
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </Card>
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={totalElements}
            onPageChange={setPage}
          />
        </>
      )}

      <Modal
        isOpen={Boolean(selected)}
        onClose={() => setSelected(null)}
        title={selected ? `Recovery Request #${selected.id}` : ''}
        subtitle={selected ? `${selected.itemName} (${selected.uniqueItemCode})` : ''}
      >
        {selected && (
          <dl className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
            <div>
              <dt className="text-[#8B8B93]">Status</dt>
              <dd className="mt-1">
                <RecoveryStatusBadge status={selected.status} />
              </dd>
            </div>
            <div>
              <dt className="text-[#8B8B93]">Submitted At</dt>
              <dd className="text-white mt-1">{formatDateTime(selected.createdAt)}</dd>
            </div>
            <div>
              <dt className="text-[#8B8B93]">Item Owner</dt>
              <dd className="text-white mt-1">{selected.ownerName}</dd>
              {selected.ownerEmail && <dd className="text-[#8B8B93]">{selected.ownerEmail}</dd>}
            </div>
            <div>
              <dt className="text-[#8B8B93]">Finder</dt>
              <dd className="text-white mt-1">{selected.finderName}</dd>
              {(selected.finderEmail || selected.finderContact) && (
                <dd className="text-[#8B8B93]">{selected.finderEmail || selected.finderContact}</dd>
              )}
            </div>
            <div className="sm:col-span-2">
              <dt className="text-[#8B8B93]">Found Location</dt>
              <dd className="text-white mt-1">{selected.foundLocation || 'Not specified'}</dd>
            </div>
          </dl>
        )}
      </Modal>
    </div>
  );
}
