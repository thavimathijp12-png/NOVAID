import { useCallback, useEffect, useState } from 'react';
import { Activity, Search } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Badge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { adminService } from '../../services/adminService';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function AdminActivityPage() {
  const [logs, setLogs] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadLogs = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getActivityLogs();
      setLogs(data);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load activity logs.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  const filtered = logs.filter((log) => {
    const q = search.toLowerCase();
    return (
      log.action.toLowerCase().includes(q) ||
      log.actorEmail.toLowerCase().includes(q) ||
      log.target.toLowerCase().includes(q) ||
      log.detail.toLowerCase().includes(q)
    );
  });

  return (
    <div>
      <PageHeader
        title="System Activity"
        description="Chronological audit trail of authentication, item registrations, Lost Mode changes, and recovery events."
      />

      <Card className="mb-6 p-4">
        <Input
          icon={Search}
          placeholder="Filter audit logs by action, actor, target, or description..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </Card>

      {loading ? (
        <LoadingState message="Loading audit trail..." rows={5} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadLogs} />
      ) : filtered.length === 0 ? (
        <EmptyState icon={Activity} title="No matching activity logs" />
      ) : (
        <Card className="p-0 overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-left border-collapse text-xs">
              <thead>
                <tr className="border-b border-[#C0C0C0]/12 bg-[#0B0B0D] text-[#8B8B93] uppercase tracking-wider">
                  <th className="py-3.5 px-4 font-medium">Timestamp</th>
                  <th className="py-3.5 px-4 font-medium">Action</th>
                  <th className="py-3.5 px-4 font-medium">Actor</th>
                  <th className="py-3.5 px-4 font-medium">Target</th>
                  <th className="py-3.5 px-4 font-medium">Detail</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#C0C0C0]/10">
                {filtered.map((log) => (
                  <tr key={log.id} className="hover:bg-white/[0.02]">
                    <td className="py-3.5 px-4 text-[#8B8B93] whitespace-nowrap">
                      {formatDateTime(log.timestamp)}
                    </td>
                    <td className="py-3.5 px-4">
                      <Badge variant="silver" className="font-mono text-[10px]">
                        {log.action}
                      </Badge>
                    </td>
                    <td className="py-3.5 px-4 text-white">{log.actorEmail}</td>
                    <td className="py-3.5 px-4 font-mono text-[#C0C0C0]">{log.target}</td>
                    <td className="py-3.5 px-4 text-[#E5E7EB]/90">{log.detail}</td>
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
