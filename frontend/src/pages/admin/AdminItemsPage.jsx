import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Boxes, Search, ExternalLink } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Select } from '../../components/common/Select';
import { ItemStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { adminService } from '../../services/adminService';
import { ITEM_STATUSES } from '../../constants/domain';
import { extractApiError } from '../../api/axiosClient';
import { formatDate } from '../../utils/formatters';

export function AdminItemsPage() {
  const [items, setItems] = useState([]);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadItems = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getItems();
      setItems(data);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load platform items.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadItems();
  }, [loadItems]);

  const filtered = items.filter((item) => {
    const q = search.toLowerCase();
    const matchesSearch =
      item.name.toLowerCase().includes(q) ||
      item.uniqueItemCode.toLowerCase().includes(q) ||
      item.ownerEmail.toLowerCase().includes(q);
    const matchesStatus = statusFilter === 'ALL' || item.status === statusFilter;
    return matchesSearch && matchesStatus;
  });

  return (
    <div>
      <PageHeader
        title="Item Management"
        description="System-wide inventory of NOVAID registered belongings and QR statuses."
      />

      <Card className="mb-6 p-4">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <div className="md:col-span-8">
            <Input
              icon={Search}
              placeholder="Search by item name, asset ID, or owner email..."
              value={search}
              onChange={(e) => setSearch(e.target.value)}
            />
          </div>
          <div className="md:col-span-4">
            <Select
              value={statusFilter}
              onChange={(e) => setStatusFilter(e.target.value)}
              options={[
                { value: 'ALL', label: 'All Statuses' },
                { value: ITEM_STATUSES.ACTIVE, label: 'Active' },
                { value: ITEM_STATUSES.LOST, label: 'Lost Mode' },
                { value: ITEM_STATUSES.RECOVERED, label: 'Recovered' },
              ]}
            />
          </div>
        </div>
      </Card>

      {loading ? (
        <LoadingState message="Loading platform items..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadItems} />
      ) : filtered.length === 0 ? (
        <EmptyState icon={Boxes} title="No items match your criteria" />
      ) : (
        <Card className="p-0 overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="border-b border-[#C0C0C0]/12 bg-[#0B0B0D] text-[#8B8B93] uppercase tracking-wider">
                  <th className="py-3.5 px-4 font-medium">Asset</th>
                  <th className="py-3.5 px-4 font-medium">Category</th>
                  <th className="py-3.5 px-4 font-medium">Owner</th>
                  <th className="py-3.5 px-4 font-medium">Status</th>
                  <th className="py-3.5 px-4 font-medium">Registered</th>
                  <th className="py-3.5 px-4 font-medium text-right">Public QR</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#C0C0C0]/10">
                {filtered.map((item) => (
                  <tr key={item.id} className="hover:bg-white/[0.02]">
                    <td className="py-3.5 px-4">
                      <p className="font-medium text-white">{item.name}</p>
                      <p className="font-mono text-[#8B8B93]">{item.uniqueItemCode}</p>
                    </td>
                    <td className="py-3.5 px-4 text-[#E5E7EB]">{item.category}</td>
                    <td className="py-3.5 px-4">
                      <p className="text-white">{item.ownerName}</p>
                      <p className="text-[#8B8B93]">{item.ownerEmail}</p>
                    </td>
                    <td className="py-3.5 px-4">
                      <ItemStatusBadge status={item.status} />
                    </td>
                    <td className="py-3.5 px-4 text-[#8B8B93]">{formatDate(item.createdAt)}</td>
                    <td className="py-3.5 px-4 text-right">
                      <Link
                        to={`/recover/${item.publicToken}`}
                        className="inline-flex items-center gap-1 text-[#E5E7EB] hover:text-white"
                      >
                        Inspect
                        <ExternalLink className="h-3.5 w-3.5" />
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
