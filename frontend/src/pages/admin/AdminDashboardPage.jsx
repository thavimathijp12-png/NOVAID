import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Users, Boxes, AlertTriangle, ClipboardList, Activity, ArrowRight } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';
import { Card, CardHeader } from '../../components/common/Card';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { adminService } from '../../services/adminService';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function AdminDashboardPage() {
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadOverview = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getOverview();
      setOverview(data);
    } catch (err) {
      setError(extractApiError(err, 'Unable to load administrator overview.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadOverview();
  }, [loadOverview]);

  return (
    <div>
      <PageHeader
        title="Admin Dashboard"
        description="Platform-wide governance across registered users, digital items, recovery workflows, and security audit logs."
      />

      {loading ? (
        <LoadingState message="Loading platform metrics..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadOverview} />
      ) : (
        <div className="space-y-6">
          <div
            role="region"
            aria-label="Platform Overview Metrics"
            className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4"
          >
            <StatCard
              label="Total Users"
              value={overview.totalUsers}
              icon={Users}
              hint={`${overview.activeUsers} active accounts`}
            />
            <StatCard
              label="Registered Items"
              value={overview.totalItems}
              icon={Boxes}
              hint={`${overview.recoveredItems} recovered`}
            />
            <StatCard
              label="Active Lost Mode"
              value={overview.lostItems}
              icon={AlertTriangle}
              tone="danger"
              hint="Items flagged as lost"
            />
            <StatCard
              label="Recovery Requests"
              value={overview.totalRecoveryRequests}
              icon={ClipboardList}
              tone="warning"
              hint={`${overview.pendingRecoveries} pending review`}
            />
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <Card className="lg:col-span-5">
              <CardHeader title="Administration Modules" subtitle="Role-restricted management views" />
              <div className="space-y-2.5">
                {[
                  {
                    to: '/admin/users',
                    title: 'User Management',
                    desc: 'Inspect member accounts and toggle account status.',
                    icon: Users,
                  },
                  {
                    to: '/admin/items',
                    title: 'Item Management',
                    desc: 'Audit all registered items and QR protection states.',
                    icon: Boxes,
                  },
                  {
                    to: '/admin/recoveries',
                    title: 'Recovery Management',
                    desc: 'Monitor and review all recovery request workflows.',
                    icon: ClipboardList,
                  },
                  {
                    to: '/admin/activity',
                    title: 'System Activity',
                    desc: 'Inspect authentication, Lost Mode, and recovery audit logs.',
                    icon: Activity,
                  },
                ].map((mod) => {
                  const Icon = mod.icon;
                  return (
                    <Link
                      key={mod.to}
                      to={mod.to}
                      className="flex items-center justify-between gap-3 p-3.5 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/12 hover:border-[#C0C0C0]/30 transition-colors"
                    >
                      <div className="flex items-start gap-3">
                        <Icon className="h-4 w-4 text-[#C0C0C0] mt-0.5 shrink-0" />
                        <div>
                          <p className="text-sm font-medium text-white">{mod.title}</p>
                          <p className="text-xs text-[#8B8B93] mt-0.5">{mod.desc}</p>
                        </div>
                      </div>
                      <ArrowRight className="h-4 w-4 text-[#8B8B93] shrink-0" />
                    </Link>
                  );
                })}
              </div>
            </Card>

            <Card className="lg:col-span-7">
              <CardHeader
                title="Latest System Activity"
                subtitle="Most recent audited events across NOVAID"
                action={
                  <Link to="/admin/activity" className="text-xs text-[#C0C0C0] hover:text-white">
                    Full audit log
                  </Link>
                }
              />
              <div className="divide-y divide-[#C0C0C0]/10">
                {overview.recentLogs.map((log) => (
                  <div key={log.id} className="py-3 first:pt-0 last:pb-0 text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-mono text-[#E5E7EB]">{log.action}</span>
                      <span className="text-[#8B8B93]">{formatDateTime(log.timestamp)}</span>
                    </div>
                    <p className="text-[#8B8B93] mt-1">
                      <span className="text-[#C0C0C0]">{log.actorEmail}</span> &rarr; {log.detail}
                    </p>
                  </div>
                ))}
              </div>
            </Card>
          </div>
        </div>
      )}
    </div>
  );
}
