import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Upload, X, Save, ShieldCheck } from 'lucide-react';
import { PageHeader } from '../../components/common/PageHeader';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { Select } from '../../components/common/Select';
import { Textarea } from '../../components/common/Textarea';
import { Button } from '../../components/common/Button';
import { ErrorBanner } from '../../components/common/ErrorBanner';
import { LoadingState } from '../../components/common/LoadingState';
import { AuthenticatedImage } from '../../components/common/AuthenticatedImage';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { itemService } from '../../services/itemService';
import { ITEM_CATEGORIES } from '../../constants/domain';
import { validateImageFile, validateItemForm } from '../../utils/validators';
import { extractApiError } from '../../api/axiosClient';
import { isMockMode } from '../../config/env';

export function ItemFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const { user } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const initialFormState = {
    name: '',
    category: ITEM_CATEGORIES[0],
    brand: '',
    model: '',
    description: '',
    imageUrl: '',
    showPublicDescription: true,
    lostMessage: '',
  };

  const [form, setForm] = useState(initialFormState);
  const [selectedFile, setSelectedFile] = useState(null);
  const [errors, setErrors] = useState({});
  const [imageError, setImageError] = useState('');
  const [loadingInitial, setLoadingInitial] = useState(isEdit);
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');

  useEffect(() => {
    if (!isEdit) {
      setForm({
        name: '',
        category: ITEM_CATEGORIES[0],
        brand: '',
        model: '',
        description: '',
        imageUrl: '',
        showPublicDescription: true,
        lostMessage: '',
      });
      setSelectedFile(null);
      setErrors({});
      setImageError('');
      setSubmitError('');
      setLoadingInitial(false);
      return;
    }
    if (!user?.id) return;
    let active = true;
    setLoadingInitial(true);
    setSubmitError('');
    (async () => {
      try {
        const item = await itemService.getItemById(user.id, id);
        if (!active) return;
        setForm({
          name: item.name || '',
          category: item.category || ITEM_CATEGORIES[0],
          brand: item.brand || '',
          model: item.model || '',
          description: item.description || '',
          imageUrl: item.imageUrl || '',
          showPublicDescription: item.showPublicDescription !== false,
          lostMessage: item.lostMessage || '',
        });
        setSelectedFile(null);
      } catch (err) {
        if (active) setSubmitError(extractApiError(err, 'Failed to load item for editing.'));
      } finally {
        if (active) setLoadingInitial(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [id, isEdit, user?.id]);

  const updateField = (field, value) => {
    setForm((prev) => ({ ...prev, [field]: value }));
    if (errors[field]) setErrors((prev) => ({ ...prev, [field]: undefined }));
  };

  const handleImageChange = (e) => {
    const file = e.target.files?.[0];
    setImageError('');
    if (!file) return;
    const validationError = validateImageFile(file);
    if (validationError) {
      setImageError(validationError);
      return;
    }
    setSelectedFile(file);
    const reader = new FileReader();
    reader.onload = () => {
      updateField('imageUrl', String(reader.result || ''));
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitError('');
    const validation = validateItemForm(form);
    setErrors(validation);
    if (Object.keys(validation).length > 0 || imageError) return;

    setSubmitting(true);
    try {
      const apiPayload = {
        ...form,
        imageUrl: !isMockMode() && selectedFile ? null : form.imageUrl,
      };
      if (isEdit) {
        let updated = await itemService.updateItem(user.id, id, apiPayload);
        if (!isMockMode() && selectedFile) {
          updated = await itemService.uploadItemImage(updated.id, selectedFile);
        }
        showToast({
          type: 'success',
          title: 'Item Updated',
          message: `"${updated.name}" details were saved.`,
        });
        navigate(`/items/${updated.id}`);
      } else {
        let created = await itemService.createItem(user.id, apiPayload);
        if (!isMockMode() && selectedFile) {
          created = await itemService.uploadItemImage(created.id, selectedFile);
        }
        showToast({
          type: 'success',
          title: 'Item Registered',
          message: `Unique ID ${created.uniqueItemCode} and QR identity generated.`,
        });
        navigate(`/items/${created.id}/qr`);
      }
    } catch (err) {
      setSubmitError(extractApiError(err, 'Could not save digital item.'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loadingInitial) {
    return <LoadingState message="Loading item details..." rows={4} />;
  }

  return (
    <div className="max-w-3xl">
      <PageHeader
        breadcrumb={
          <Link to="/items" className="inline-flex items-center gap-1 hover:text-white">
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to My Digital Items
          </Link>
        }
        title={isEdit ? 'Edit Digital Item' : 'Register New Digital Item'}
        description={
          isEdit
            ? 'Update belonging metadata and public QR display preferences.'
            : 'Register a belonging to generate a unique NOVAID identifier and scannable recovery QR code.'
        }
      />

      <Card className="p-6 space-y-6">
        <ErrorBanner title="Save Error" message={submitError} />

        <form onSubmit={handleSubmit} className="space-y-5" noValidate>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Item Name"
              name="name"
              placeholder='e.g., MacBook Pro 14" M3'
              value={form.name}
              onChange={(e) => updateField('name', e.target.value)}
              error={errors.name}
              required
            />

            <Select
              label="Category"
              name="category"
              value={form.category}
              onChange={(e) => updateField('category', e.target.value)}
              options={ITEM_CATEGORIES}
              error={errors.category}
              required
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Brand / Issuer"
              name="brand"
              placeholder="e.g., Apple, Bellroy, Government"
              value={form.brand}
              onChange={(e) => updateField('brand', e.target.value)}
              error={errors.brand}
              required
            />

            <Input
              label="Model / Document Type"
              name="model"
              placeholder="e.g., Space Black 2024 or Passport"
              value={form.model}
              onChange={(e) => updateField('model', e.target.value)}
              error={errors.model}
              required
            />
          </div>

          <Textarea
            label="Item Description"
            name="description"
            rows={4}
            placeholder="Describe distinguishing visual marks, sleeve color, or safe recovery details. Do NOT include phone numbers, addresses, or sensitive ID numbers."
            value={form.description}
            onChange={(e) => updateField('description', e.target.value)}
            error={errors.description}
            required
          />

          {/* Image Upload with Validation */}
          <div className="space-y-2">
            <label className="block text-xs font-medium text-[#E5E7EB]">
              Item Image (Optional — JPG, PNG, WEBP up to 2 MB)
            </label>
            <div className="flex flex-col sm:flex-row items-start sm:items-center gap-4">
              <label className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/20 hover:border-[#C0C0C0]/40 text-xs font-medium text-[#E5E7EB] cursor-pointer transition-colors">
                <Upload className="h-4 w-4" />
                <span>Choose Image File</span>
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  onChange={handleImageChange}
                  className="hidden"
                />
              </label>

              {form.imageUrl && (
                <div className="relative inline-flex items-center gap-3 p-2 rounded-lg bg-[#0B0B0D] border border-[#C0C0C0]/15">
                  <AuthenticatedImage
                    src={form.imageUrl}
                    alt="Item preview"
                    className="h-12 w-16 object-cover rounded"
                  />
                  <button
                    type="button"
                    onClick={() => {
                      setSelectedFile(null);
                      updateField('imageUrl', '');
                    }}
                    className="p-1 text-[#8B8B93] hover:text-white cursor-pointer"
                    aria-label="Remove image"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </div>
              )}
            </div>
            {imageError && <p className="text-xs text-rose-400">{imageError}</p>}
          </div>

          {/* Privacy Option */}
          <label className="flex items-start gap-3 p-4 rounded-xl bg-[#0B0B0D] border border-[#C0C0C0]/15 cursor-pointer">
            <input
              type="checkbox"
              checked={form.showPublicDescription}
              onChange={(e) => updateField('showPublicDescription', e.target.checked)}
              className="mt-0.5 accent-[#E5E7EB]"
            />
            <div className="text-xs">
              <span className="font-medium text-white inline-flex items-center gap-1.5">
                <ShieldCheck className="h-3.5 w-3.5 text-emerald-400" />
                Show item description on Public QR Finder page
              </span>
              <p className="text-[#8B8B93] mt-0.5">
                Uncheck if you prefer finders to see only the item name, brand, and category.
              </p>
            </div>
          </label>

          <div className="pt-2 flex flex-wrap items-center justify-end gap-3">
            <Button variant="secondary" onClick={() => navigate(-1)}>
              Cancel
            </Button>
            <Button type="submit" loading={submitting} icon={Save}>
              {isEdit ? 'Save Changes' : 'Register & Generate QR'}
            </Button>
          </div>
        </form>
      </Card>
    </div>
  );
}
