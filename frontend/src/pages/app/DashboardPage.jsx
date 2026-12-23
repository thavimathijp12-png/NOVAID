import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Package,
  ShieldCheck,
  AlertTriangle,
  CheckCircle2,
  Inbox,
  Plus,
  QrCode,
  ArrowRight,
  Bell,
} from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { StatCard } from '../../components/common/StatCard';
import { Card, CardHeader } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ItemStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { useAuth } from '../../context/AuthContext';
import { dashboardService } from '../../services/dashboardService';
import { extractApiError } from '../../api/axiosClient';
import { formatDate, formatRelativeTime } from '../../utils/formatters';
import { isMockMode } from '../../config/env';

export function DashboardPage() {
  const { user } = useAuth();
  const navigate = useNavigate();

  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadSummary = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const data = await dashboardService.getSummary(user.id);
      setSummary(data);
    } catch (err) {
      setError(extractApiError(err, 'Failed to load dashboard metrics.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id]);

  useEffect(() => {
    loadSummary();
  }, [loadSummary]);

  return (
    <div>
      <PageHeader
        title={`Welcome back, ${user?.fullName?.split(' ')[0] || 'Member'}`}
        description="Monitor your protected belongings, Lost Mode alerts, and recovery requests."
        actions={
          <>
            <Button variant="secondary" icon={Inbox} onClick={() => navigate('/recovery-requests')}>
              Recovery Requests
            </Button>
            <Button icon={Plus} onClick={() => navigate('/items/new')}>
              Add New Item
            </Button>
          </>
        }
      />

      {isMockMode() && (
        <div className="mb-6 px-4 py-2.5 rounded-lg bg-[#10131B] border border-[#C0C0C0]/15 text-xs text-[#8B8B93] flex flex-wrap items-center justify-between gap-2">
          <span>
            Displaying seeded <strong className="text-[#E5E7EB]">development sample data</strong>{' '}
            via the local mock store. Changes persist in your browser until backend integration.
          </span>
          <span className="font-mono text-[11px] text-[#C0C0C0]">DATA_MODE=mock</span>
        </div>
      )}

      {loading ? (
        <LoadingState message="Loading dashboard summary..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadSummary} />
      ) : (
        <div className="space-y-6">
          {/* KPI Row */}
          <div
            role="region"
            aria-label="Vault KPI Metrics"
            className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-5 gap-4"
          >
            <StatCard
              label="Total Registered"
              value={summary.totalItems}
              icon={Package}
              hint="All protected items"
            />
            <StatCard
              label="Active Items"
              value={summary.activeItems}
              icon={ShieldCheck}
              tone="success"
              hint="Normal protection state"
            />
            <StatCard
              label="Lost Items"
              value={summary.lostItems}
              icon={AlertTriangle}
              tone="danger"
              hint="Lost Mode active"
            />
            <StatCard
              label="Recovered Items"
              value={summary.recoveredItems}
              icon={CheckCircle2}
              tone="info"
              hint="Successfully returned"
            />
            <StatCard
              label="Pending Requests"
              value={summary.pendingRecoveryRequests}
              icon={Inbox}
              tone="warning"
              hint="Awaiting your review"
            />
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            {/* Recent Registered Items */}
            <Card className="lg:col-span-7">
              <CardHeader
                title="Recent Registered Items"
                subtitle="Latest digital belongings protected by NOVAID QR tags"
                action={
                  <Link
                    to="/items"
                    className="text-xs font-medium text-[#C0C0C0] hover:text-white inline-flex items-center gap-1"
                  >
                    View all
                    <ArrowRight className="h-3.5 w-3.5" />
                  </Link>
                }
              />

              {summary.recentItems.length === 0 ? (
                <EmptyState
                  icon={Package}
                  title="No items registered yet"
                  description="Register your phone, laptop, wallet, or passport to generate a privacy-safe recovery QR."
                  action={
                    <Button size="sm" icon={Plus} onClick={() => navigate('/items/new')}>
                      Register First Item
                    </Button>
                  }
                />
              ) : (
                <div className="divide-y divide-[#C0C0C0]/10">
                  {summary.recentItems.map((item) => (
                    <div
                      key={item.id}
                      className="py-3 first:pt-0 last:pb-0 flex items-center justify-between gap-4"
                    >
                      <div className="min-w-0">
                        <Link
                          to={`/items/${item.id}`}
                          className="text-sm font-medium text-white hover:underline truncate block"
                        >
                          {item.name}
                        </Link>
                        <p className="text-xs text-[#8B8B93] mt-0.5">
                          {item.category} &middot;{' '}
                          <span className="font-mono">{item.uniqueItemCode}</span> &middot;{' '}
                          {formatDate(item.createdAt)}
                        </p>
                      </div>
                      <div className="flex items-center gap-2.5 shrink-0">
                        <ItemStatusBadge status={item.status} />
                        <Link
                          to={`/items/${item.id}/qr`}
                          className="p-1.5 rounded-lg text-[#C0C0C0] hover:text-white hover:bg-white/5"
                          title="View QR Code"
                        >
                          <QrCode className="h-4 w-4" />
                        </Link>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </Card>

            {/* Right Column: Quick Actions + Recovery Overview + Recent Activity */}
            <div className="lg:col-span-5 space-y-6">
              <Card>
                <CardHeader title="Quick Actions" subtitle="Common security & recovery tasks" />
                <div className="grid grid-cols-2 gap-2.5">
                  <Button
                    variant="secondary"
                    size="sm"
                    icon={Plus}
                    onClick={() => navigate('/items/new')}
                    className="justify-start"
                  >
                    Register Item
                  </Button>
                  <Button
                    variant="secondary"
                    size="sm"
                    icon={AlertTriangle}
                    onClick={() => navigate('/lost-items')}
                    className="justify-start"
                  >
                    Lost Mode Items
                  </Button>
                  <Button
                    variant="secondary"
                    size="sm"
                    icon={Inbox}
                    onClick={() => navigate('/recovery-requests')}
                    className="justify-start"
                  >
                    Review Requests
                  </Button>
                  <Button
                    variant="secondary"
                    size="sm"
                    icon={Bell}
                    onClick={() => navigate('/notifications')}
                    className="justify-start"
                  >
                    Notifications ({summary.unreadNotifications})
                  </Button>
                </div>
              </Card>

              <Card>
                <CardHeader
                  title="Recovery Status Overview"
                  subtitle="Breakdown of all finder submissions"
                />
                <div className="grid grid-cols-2 gap-3 text-xs">
                  {[
                    { label: 'Pending', count: summary.recoveryBreakdown.pending, color: 'text-amber-300' },
                    { label: 'Accepted', count: summary.recoveryBreakdown.accepted, color: 'text-sky-300' },
                    { label: 'In Progress', count: summary.recoveryBreakdown.inProgress, color: 'text-indigo-300' },
                    { label: 'Recovered', count: summary.recoveryBreakdown.recovered, color: 'text-emerald-300' },
                  ].map((row) => (
                    <div
                      key={row.label}
                      className="p-3 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/10 flex items-center justify-between"
                    >
                      <span className="text-[#8B8B93]">{row.label}</span>
                      <span className={`font-semibold tabular-nums ${row.color}`}>{row.count}</span>
                    </div>
                  ))}
                </div>
              </Card>

              <Card>
                <CardHeader
                  title="Recent Activity"
                  action={
                    <Link
                      to="/notifications"
                      className="text-xs text-[#C0C0C0] hover:text-white"
                    >
                      All alerts
                    </Link>
                  }
                />
                {summary.recentActivity.length === 0 ? (
                  <p className="text-xs text-[#8B8B93]">No recent activity recorded.</p>
                ) : (
                  <ul className="space-y-3">
                    {summary.recentActivity.map((act) => (
                      <li
                        key={act.id}
                        className="text-xs border-l-2 border-[#C0C0C0]/25 pl-3 py-0.5"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-medium text-white">{act.title}</span>
                          <span className="text-[11px] text-[#8B8B93] shrink-0">
                            {formatRelativeTime(act.createdAt)}
                          </span>
                        </div>
                        <p className="text-[#8B8B93] mt-0.5 line-clamp-2">{act.message}</p>
                      </li>
                    ))}
                  </ul>
                )}
              </Card>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
