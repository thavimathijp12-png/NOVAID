import { useCallback, useEffect, useState } from 'react';
import { Activity, Download, Search } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Badge } from '../../components/common/Badge';
import { Button } from '../../components/common/Button';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { Pagination } from '../../components/common/Pagination';
import { useToast } from '../../context/ToastContext';
import { adminService } from '../../services/adminService';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function AdminActivityPage() {
  const { showToast } = useToast();
  const [logs, setLogs] = useState([]);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [exporting, setExporting] = useState(false);
  const [error, setError] = useState('');

  const loadLogs = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getActivityLogs({ search, page, size: 20 });
      setLogs(Array.isArray(data) ? data : data?.content || []);
      setTotalPages(data?.totalPages ?? 0);
      setTotalElements(data?.totalElements ?? (Array.isArray(data) ? data.length : 0));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load activity logs.'));
    } finally {
      setLoading(false);
    }
  }, [search, page]);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  const handleExportCsv = async () => {
    setExporting(true);
    try {
      const blob = await adminService.exportActivityLogsCsv({ search });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'novaid-activity-logs.csv';
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
      showToast({
        type: 'success',
        title: 'Audit Exported',
        message: 'Activity logs CSV downloaded.',
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Export Failed',
        message: extractApiError(err, 'Unable to export activity logs.'),
      });
    } finally {
      setExporting(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="System Activity"
        description="Chronological audit trail of authentication, item registrations, Lost Mode changes, and recovery events."
        actions={
          <Button
            variant="secondary"
            size="sm"
            loading={exporting}
            onClick={handleExportCsv}
          >
            <Download className="w-4 h-4 mr-1.5" />
            Export CSV
          </Button>
        }
      />

      <Card className="mb-6 p-4">
        <Input
          icon={Search}
          placeholder="Filter audit logs by action, actor, target, or description..."
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setPage(0);
          }}
        />
      </Card>

      {loading ? (
        <LoadingState message="Loading audit trail..." rows={5} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadLogs} />
      ) : logs.length === 0 ? (
        <EmptyState icon={Activity} title="No matching activity logs" />
      ) : (
        <>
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
                  {logs.map((log) => (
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
