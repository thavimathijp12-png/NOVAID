import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Plus, Search, QrCode, Eye, Pencil, Trash2, Package } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Select } from '../../components/common/Select';
import { Button } from '../../components/common/Button';
import { ItemStatusBadge } from '../../components/common/Badge';
import { LoadingState } from '../../components/common/LoadingState';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { EmptyState } from '../../components/common/EmptyState';
import { ConfirmDialog } from '../../components/common/ConfirmDialog';
import { Pagination } from '../../components/common/Pagination';
import { AuthenticatedImage } from '../../components/common/AuthenticatedImage';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { itemService } from '../../services/itemService';
import { ITEM_CATEGORIES, ITEM_STATUSES } from '../../constants/domain';
import { extractApiError } from '../../api/axiosClient';
import { formatDate } from '../../utils/formatters';

export function ItemsListPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [items, setItems] = useState([]);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('ALL');
  const [status, setStatus] = useState('ALL');
  const [sortBy, setSortBy] = useState('updatedAt');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [deleteTarget, setDeleteTarget] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadItems = useCallback(async () => {
    if (!user?.id) return;
    setLoading(true);
    setError('');
    try {
      const data = await itemService.getItems(user.id, {
        search,
        category,
        status,
        page,
        size: 9,
        sortBy,
        sortDir: sortBy === 'name' ? 'asc' : 'desc',
      });
      setItems(Array.isArray(data) ? data : data?.content || []);
      setTotalPages(data?.totalPages ?? 0);
      setTotalElements(data?.totalElements ?? (Array.isArray(data) ? data.length : 0));
    } catch (err) {
      setError(extractApiError(err, 'Failed to load digital items.'));
    } finally {
      setLoading(false);
    }
  }, [user?.id, search, category, status, page, sortBy]);

  useEffect(() => {
    loadItems();
  }, [loadItems]);

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    try {
      await itemService.deleteItem(user.id, deleteTarget.id);
      showToast({
        type: 'success',
        title: 'Item Deleted',
        message: `"${deleteTarget.name}" and its QR token were removed.`,
      });
      setDeleteTarget(null);
      loadItems();
    } catch (err) {
      showToast({
        type: 'error',
        title: 'Delete Failed',
        message: extractApiError(err, 'Could not delete item.'),
      });
    } finally {
      setDeleting(false);
    }
  };

  return (
    <div>
      <PageHeader
        title="My Digital Items"
        description="Manage your registered belongings, unique QR tags, and protection status."
        actions={
          <Button icon={Plus} onClick={() => navigate('/items/new')}>
            Add New Item
          </Button>
        }
      />

      {/* Search & Filter Controls */}
      <Card className="mb-6 p-4">
        <div className="grid grid-cols-1 md:grid-cols-12 gap-3">
          <div className="md:col-span-5">
            <Input
              icon={Search}
              aria-label="Search digital items"
              placeholder="Search by name, brand, model, or asset ID..."
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
            />
          </div>
          <div className="md:col-span-3">
            <Select
              value={category}
              onChange={(e) => {
                setCategory(e.target.value);
                setPage(0);
              }}
              options={[
                { value: 'ALL', label: 'All Categories' },
                ...ITEM_CATEGORIES.map((c) => ({ value: c, label: c })),
              ]}
            />
          </div>
          <div className="md:col-span-2">
            <Select
              value={status}
              onChange={(e) => {
                setStatus(e.target.value);
                setPage(0);
              }}
              options={[
                { value: 'ALL', label: 'All Statuses' },
                { value: ITEM_STATUSES.ACTIVE, label: 'Active' },
                { value: ITEM_STATUSES.LOST, label: 'Lost Mode' },
                { value: ITEM_STATUSES.RECOVERED, label: 'Recovered' },
                { value: ITEM_STATUSES.ARCHIVED, label: 'Archived' },
              ]}
            />
          </div>
          <div className="md:col-span-2">
            <Select
              value={sortBy}
              onChange={(e) => {
                setSortBy(e.target.value);
                setPage(0);
              }}
              options={[
                { value: 'updatedAt', label: 'Recently Updated' },
                { value: 'createdAt', label: 'Newest First' },
                { value: 'name', label: 'Name (A-Z)' },
              ]}
            />
          </div>
        </div>
      </Card>

      {loading ? (
        <LoadingState message="Loading registered items..." rows={4} />
      ) : error ? (
        <ErrorBanner message={error} onRetry={loadItems} />
      ) : items.length === 0 ? (
        <EmptyState
          icon={Package}
          title="No matching items found"
          description={
            search || category !== 'ALL' || status !== 'ALL'
              ? 'Try clearing or adjusting your search and category filters.'
              : 'Register your first device, wallet, or document to generate a NOVAID QR code.'
          }
          action={
            search || category !== 'ALL' || status !== 'ALL' ? (
              <Button
                variant="secondary"
                onClick={() => {
                  setSearch('');
                  setCategory('ALL');
                  setStatus('ALL');
                  setPage(0);
                }}
              >
                Reset Filters
              </Button>
            ) : (
              <Button icon={Plus} onClick={() => navigate('/items/new')}>
                Register Item
              </Button>
            )
          }
        />
      ) : (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
            {items.map((item) => (
              <Card key={item.id} className="p-0 overflow-hidden flex flex-col">
                <div className="h-36 bg-[#0B0B0D] border-b border-[#C0C0C0]/10 relative overflow-hidden">
                  {item.imageUrl ? (
                    <AuthenticatedImage
                      src={item.imageUrl}
                      alt={item.name}
                      className="w-full h-full object-cover"
                    />
                  ) : (
                    <div className="h-full flex items-center justify-center text-[#8B8B93] text-xs">
                      No Image Attached
                    </div>
                  )}
                <div className="absolute top-3 right-3">
                  <ItemStatusBadge status={item.status} />
                </div>
              </div>

              <div className="p-5 flex-1 flex flex-col justify-between gap-4">
                <div>
                  <div className="flex items-center justify-between gap-2 text-[11px] text-[#8B8B93]">
                    <span>{item.category}</span>
                    <span className="font-mono text-[#C0C0C0]">{item.uniqueItemCode}</span>
                  </div>
                  <Link
                    to={`/items/${item.id}`}
                    className="block text-base font-semibold text-white hover:underline mt-1"
                  >
                    {item.name}
                  </Link>
                  <p className="text-xs text-[#8B8B93] mt-0.5">
                    {item.brand} &middot; {item.model}
                  </p>
                  <p className="text-xs text-[#E5E7EB]/80 mt-2.5 line-clamp-2 leading-relaxed">
                    {item.description}
                  </p>
                </div>

                <div className="pt-3 border-t border-[#C0C0C0]/10 flex items-center justify-between gap-2">
                  <span className="text-[11px] text-[#8B8B93]">
                    Added {formatDate(item.createdAt)}
                  </span>
                  <div className="flex items-center gap-1">
                    <Link
                      to={`/items/${item.id}/qr`}
                      className="p-1.5 rounded-lg text-[#C0C0C0] hover:text-white hover:bg-white/5"
                      title="QR Code"
                      aria-label={`View QR code for ${item.name}`}
                    >
                      <QrCode className="h-4 w-4" />
                    </Link>
                    <Link
                      to={`/items/${item.id}`}
                      className="p-1.5 rounded-lg text-[#C0C0C0] hover:text-white hover:bg-white/5"
                      title="View Details"
                      aria-label={`View details for ${item.name}`}
                    >
                      <Eye className="h-4 w-4" />
                    </Link>
                    <Link
                      to={`/items/${item.id}/edit`}
                      className="p-1.5 rounded-lg text-[#C0C0C0] hover:text-white hover:bg-white/5"
                      title="Edit Item"
                      aria-label={`Edit ${item.name}`}
                    >
                      <Pencil className="h-4 w-4" />
                    </Link>
                    <button
                      type="button"
                      onClick={() => setDeleteTarget(item)}
                      className="p-1.5 rounded-lg text-rose-300/80 hover:text-rose-200 hover:bg-rose-500/10 cursor-pointer"
                      title="Delete Item"
                      aria-label={`Delete ${item.name}`}
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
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

      <ConfirmDialog
        isOpen={Boolean(deleteTarget)}
        onClose={() => setDeleteTarget(null)}
        onConfirm={handleDelete}
        title="Delete Registered Item"
        message={`Deleting "${deleteTarget?.name}" will permanently revoke its QR identity (${deleteTarget?.uniqueItemCode}) and associated recovery history.`}
        confirmLabel="Delete Item"
        loading={deleting}
      />
    </div>
  );
}
