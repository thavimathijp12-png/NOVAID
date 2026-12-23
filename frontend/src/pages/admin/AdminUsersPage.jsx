import { useCallback, useEffect, useState } from 'react';
import { Search, Users } from 'lucide-react';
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
import { formatDate } from '../../utils/formatters';
import { ROLES } from '../../constants/domain';

export function AdminUsersPage() {
  const { showToast } = useToast();
  const [users, setUsers] = useState([]);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState(null);

  const loadUsers = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await adminService.getUsers({ search, page, size: 15 });
      setUsers(Array.isArray(data) ? data : data?.content || []);
      setTotalPages(data?.totalPages ?? 0);
      setTotalElements(data?.totalElements ?? (Array.isArray(data) ? data.length : 0));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load user accounts.'));
    } finally {
      setLoading(false);
    }
  }, [search, page]);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  const handleToggleStatus = async (userRow) => {
    setBusyId(userRow.id);
    try {
      const updated = await adminService.toggleUserStatus(userRow.id);
      setUsers((prev) => prev.map((u) => (u.id === updated.id ? { ...u, status: updated.status } : u)));
      showToast({
        type: 'success',
        title: 'Account Updated',
        message: `${updated.email} is now ${updated.status}.`,
      });
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Action Denied',
        message: extractApiError(err, 'Could not change user status.'),
      });
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div>
      <PageHeader
        title="User Management"
        description="Inspect registered NOVAID accounts, roles, and account statuses."
      />

      <Card className="mb-6 p-4">
        <Input
          icon={Search}
          aria-label="Search user accounts"
          placeholder="Search users by name, email, or role..."
          value={search}
          onChange={(e) => {
            setSearch(e.target.value);
            setPage(0);
          }}
        />
      </Card>

      {loading ? (
        <LoadingState message="Loading users..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadUsers} />
      ) : users.length === 0 ? (
        <EmptyState icon={Users} title="No users match your search" />
      ) : (
        <>
          <Card className="p-0 overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="border-b border-[#C0C0C0]/12 bg-[#0B0B0D] text-[#8B8B93] uppercase tracking-wider">
                    <th className="py-3.5 px-4 font-medium">User</th>
                    <th className="py-3.5 px-4 font-medium">Role</th>
                    <th className="py-3.5 px-4 font-medium">Items</th>
                    <th className="py-3.5 px-4 font-medium">Status</th>
                    <th className="py-3.5 px-4 font-medium">Joined</th>
                    <th className="py-3.5 px-4 font-medium text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#C0C0C0]/10">
                  {users.map((u) => (
                    <tr key={u.id} className="hover:bg-white/[0.02]">
                      <td className="py-3.5 px-4">
                        <p className="font-medium text-white">{u.fullName}</p>
                        <p className="text-[#8B8B93]">{u.email}</p>
                      </td>
                      <td className="py-3.5 px-4">
                        <Badge variant={u.role === ROLES.ADMIN ? 'silver' : 'neutral'}>
                          {u.role === ROLES.ADMIN ? 'ADMIN' : 'USER'}
                        </Badge>
                      </td>
                      <td className="py-3.5 px-4 font-mono text-[#E5E7EB]">{u.itemCount ?? 0}</td>
                      <td className="py-3.5 px-4">
                        <Badge variant={u.status === 'ACTIVE' ? 'success' : 'danger'}>
                          {u.status}
                        </Badge>
                      </td>
                      <td className="py-3.5 px-4 text-[#8B8B93]">{formatDate(u.createdAt)}</td>
                      <td className="py-3.5 px-4 text-right">
                        {u.role !== ROLES.ADMIN ? (
                          <Button
                            variant={u.status === 'ACTIVE' ? 'danger' : 'secondary'}
                            size="sm"
                            loading={busyId === u.id}
                            onClick={() => handleToggleStatus(u)}
                          >
                            {u.status === 'ACTIVE' ? 'Suspend' : 'Activate'}
                          </Button>
                        ) : (
                          <span className="text-[#8B8B93]">Protected</span>
                        )}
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
    </div>
  );
}
