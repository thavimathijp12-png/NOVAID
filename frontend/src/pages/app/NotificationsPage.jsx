import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Bell, CheckCheck, CircleDot } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { Pagination } from '../../components/common/Pagination';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { notificationService } from '../../services/notificationService';
import { extractApiError } from '../../api/axiosClient';
import { formatDateTime } from '../../utils/formatters';

export function NotificationsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [notifications, setNotifications] = useState([]);
  const [unreadCount, setUnreadCount] = useState(0);
  const [unreadOnly, setUnreadOnly] = useState(false);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadNotifications = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const [pageData, unreadData] = await Promise.all([
        notificationService.getNotifications(user.id, { page, size: 12, unreadOnly }),
        notificationService.getUnreadCount(user.id),
      ]);
      const list = Array.isArray(pageData) ? pageData : pageData?.content || [];
      setNotifications(list);
      setTotalPages(pageData?.totalPages ?? 0);
      setTotalElements(pageData?.totalElements ?? list.length);
      setUnreadCount(Number(unreadData?.unreadCount ?? list.filter((n) => !n.read).length));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load notifications.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id, page, unreadOnly]);

  useEffect(() => {
    loadNotifications();
  }, [loadNotifications]);

  const handleMarkRead = async (id) => {
    try {
      await notificationService.markAsRead(user.id, id);
      setNotifications((prev) => prev.map((n) => (n.id === id ? { ...n, read: true } : n)));
      setUnreadCount((c) => Math.max(0, c - 1));
      window.dispatchEvent(new CustomEvent('novaid:notifications-updated'));
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Error',
        message: extractApiError(err, 'Could not mark notification as read.'),
      });
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await notificationService.markAllAsRead(user.id);
      setNotifications((prev) => prev.map((n) => ({ ...n, read: true })));
      setUnreadCount(0);
      window.dispatchEvent(new CustomEvent('novaid:notifications-updated'));
      showToast({
        type: 'success',
        title: 'All Caught Up',
        message: 'All notifications marked as read.',
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Error',
        message: extractApiError(err, 'Could not update notifications.'),
      });
    }
  };

  return (
    <div>
      <PageHeader
        title="Notifications"
        description="Alerts for recovery submissions, Lost Mode updates, and item status changes."
        actions={
          <div className="flex flex-wrap items-center gap-2">
            <Button
              variant={unreadOnly ? 'primary' : 'secondary'}
              size="sm"
              onClick={() => {
                setUnreadOnly((v) => !v);
                setPage(0);
              }}
            >
              {unreadOnly ? 'Showing Unread' : 'Unread Only'}
            </Button>
            {unreadCount > 0 && (
              <Button variant="secondary" size="sm" icon={CheckCheck} onClick={handleMarkAllRead}>
                Mark All Read ({unreadCount})
              </Button>
            )}
          </div>
        }
      />

      {loading ? (
        <LoadingState message="Loading notifications..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadNotifications} />
      ) : notifications.length === 0 ? (
        <EmptyState
          icon={Bell}
          title="No notifications yet"
          description="You will receive alerts here whenever a finder scans and submits a recovery request."
        />
      ) : (
        <div className="space-y-3">
          {notifications.map((n) => (
            <Card
              key={n.id}
              className={`p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${
                n.read ? 'opacity-80' : 'border-[#C0C0C0]/30'
              }`}
            >
              <div className="flex items-start gap-3">
                <CircleDot
                  className={`h-4 w-4 shrink-0 mt-1 ${
                    n.read ? 'text-[#8B8B93]' : 'text-emerald-400'
                  }`}
                />
                <div className="space-y-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <h3 className="text-sm font-semibold text-white">{n.title}</h3>
                    {!n.read && (
                      <span className="px-2 py-0.5 text-[10px] font-medium rounded-full bg-emerald-500/15 text-emerald-300 border border-emerald-500/25">
                        Unread
                      </span>
                    )}
                  </div>
                  <p className="text-xs text-[#E5E7EB]/90 leading-relaxed">{n.message}</p>
                  <p className="text-[11px] text-[#8B8B93]">{formatDateTime(n.createdAt)}</p>
                </div>
              </div>

              <div className="flex items-center gap-2 shrink-0 self-end sm:self-center">
                {n.relatedRequestId && (
                  <Link
                    to={`/recovery-requests/${n.relatedRequestId}`}
                    className="px-3 py-1.5 rounded-md text-xs font-medium bg-[#0B0B0D] text-[#E5E7EB] border border-[#C0C0C0]/20 hover:border-[#C0C0C0]/40"
                  >
                    View Request
                  </Link>
                )}
                {!n.relatedRequestId && n.relatedItemId && (
                  <Link
                    to={`/items/${n.relatedItemId}`}
                    className="px-3 py-1.5 rounded-md text-xs font-medium bg-[#0B0B0D] text-[#E5E7EB] border border-[#C0C0C0]/20 hover:border-[#C0C0C0]/40"
                  >
                    View Item
                  </Link>
                )}
                {!n.read && (
                  <Button variant="ghost" size="sm" onClick={() => handleMarkRead(n.id)}>
                    Mark Read
                  </Button>
                )}
              </div>
            </Card>
          ))}
          <Pagination
            page={page}
            totalPages={totalPages}
            totalElements={totalElements}
            onPageChange={setPage}
          />
        </div>
      )}
    </div>
  );
}
