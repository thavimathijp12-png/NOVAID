import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { PublicLayout } from './components/layout/PublicLayout';
import { AppLayout } from './components/layout/AppLayout';
import { ProtectedRoute } from './components/routing/ProtectedRoute';
import { RoleRoute } from './components/routing/RoleRoute';
import { ROLES } from './constants/domain';

// Public Pages
import { LandingPage } from './pages/public/LandingPage';
import { AboutPage } from './pages/public/AboutPage';
import { FeaturesPage } from './pages/public/FeaturesPage';
import { LoginPage } from './pages/public/LoginPage';
import { RegisterPage } from './pages/public/RegisterPage';
import { PublicQrFinderPage } from './pages/public/PublicQrFinderPage';
import { NotFoundPage } from './pages/public/NotFoundPage';

// Authenticated User Pages
import { DashboardPage } from './pages/app/DashboardPage';
import { ItemsListPage } from './pages/app/ItemsListPage';
import { ItemFormPage } from './pages/app/ItemFormPage';
import { ItemDetailsPage } from './pages/app/ItemDetailsPage';
import { QrCodeDetailsPage } from './pages/app/QrCodeDetailsPage';
import { LostItemsPage } from './pages/app/LostItemsPage';
import { RecoveryRequestsPage } from './pages/app/RecoveryRequestsPage';
import { RecoveryRequestDetailsPage } from './pages/app/RecoveryRequestDetailsPage';
import { NotificationsPage } from './pages/app/NotificationsPage';
import { ProfilePage } from './pages/app/ProfilePage';
import { SettingsPage } from './pages/app/SettingsPage';

// Admin Pages
import { AdminDashboardPage } from './pages/admin/AdminDashboardPage';
import { AdminUsersPage } from './pages/admin/AdminUsersPage';
import { AdminItemsPage } from './pages/admin/AdminItemsPage';
import { AdminRecoveriesPage } from './pages/admin/AdminRecoveriesPage';
import { AdminActivityPage } from './pages/admin/AdminActivityPage';

export default function App() {
  return (
    <BrowserRouter>
      <ToastProvider>
        <AuthProvider>
          <Routes>
            {/* Public Layout & Routes */}
            <Route element={<PublicLayout />}>
              <Route path="/" element={<LandingPage />} />
              <Route path="/about" element={<AboutPage />} />
              <Route path="/features" element={<FeaturesPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register" element={<RegisterPage />} />
              <Route path="/qr-demo" element={<PublicQrFinderPage demoMode />} />
              <Route path="/recover/:publicToken" element={<PublicQrFinderPage />} />
              <Route path="/find/:publicToken" element={<PublicQrFinderPage />} />
            </Route>

            {/* Protected Authenticated Routes */}
            <Route element={<ProtectedRoute />}>
              <Route element={<AppLayout />}>
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route path="/items" element={<ItemsListPage />} />
                <Route path="/items/new" element={<ItemFormPage />} />
                <Route path="/items/:id" element={<ItemDetailsPage />} />
                <Route path="/items/:id/edit" element={<ItemFormPage />} />
                <Route path="/items/:id/qr" element={<QrCodeDetailsPage />} />
                <Route path="/lost-items" element={<LostItemsPage />} />
                <Route path="/recovery-requests" element={<RecoveryRequestsPage />} />
                <Route path="/recovery-requests/:id" element={<RecoveryRequestDetailsPage />} />
                <Route path="/notifications" element={<NotificationsPage />} />
                <Route path="/profile" element={<ProfilePage />} />
                <Route path="/settings" element={<SettingsPage />} />

                {/* Role-Guarded Admin Console Routes */}
                <Route element={<RoleRoute allowedRoles={[ROLES.ADMIN]} />}>
                  <Route path="/admin" element={<AdminDashboardPage />} />
                  <Route path="/admin/users" element={<AdminUsersPage />} />
                  <Route path="/admin/items" element={<AdminItemsPage />} />
                  <Route path="/admin/recoveries" element={<AdminRecoveriesPage />} />
                  <Route path="/admin/activity" element={<AdminActivityPage />} />
                </Route>
              </Route>
            </Route>

            {/* Fallback Routes */}
            <Route path="/app" element={<Navigate to="/dashboard" replace />} />
            <Route element={<PublicLayout />}>
              <Route path="*" element={<NotFoundPage />} />
            </Route>
          </Routes>
        </AuthProvider>
      </ToastProvider>
    </BrowserRouter>
  );
}
