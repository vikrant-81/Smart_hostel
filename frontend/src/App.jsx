import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import AppLayout from './layout/AppLayout';
import HostelSelectionPage from './pages/HostelSelectionPage';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import ResidentHubPage from './pages/ResidentHubPage';
import HostelMapPage from './pages/HostelMapPage';
import ResidentsPage from './pages/ResidentsPage';
import AttendancePage from './pages/AttendancePage';
import LeavesPage from './pages/LeavesPage';
import OutpassesPage from './pages/OutpassesPage';
import MessMatePage from './pages/MessMatePage';
import DispensaryPage from './pages/DispensaryPage';
import SportsPage from './pages/SportsPage';
import GymFitnessPage from './pages/GymFitnessPage';
import EventsPage from './pages/EventsPage';
import ComplaintsPage from './pages/ComplaintsPage';
import MaintenancePage from './pages/MaintenancePage';
import AssetsPage from './pages/AssetsPage';
import UtilitiesPage from './pages/UtilitiesPage';
import FinancePage from './pages/FinancePage';
import NoticesPage from './pages/NoticesPage';
import AdminGovernancePage from './pages/AdminGovernancePage';
import AuditTrailPage from './pages/AuditTrailPage';
import { LoadingSkeleton } from './components/ui';

function ProtectedRoute({ perms, children }) {
  const { user, loading, hasAnyPermission } = useAuth();
  if (loading) return <div className="p-8 bg-white min-h-screen"><LoadingSkeleton rows={6} /></div>;
  if (!user) return <Navigate to="/select-hostel" replace />;
  if (perms && perms.length > 0 && !hasAnyPermission(perms)) {
    const fallback = user.roles?.includes('RESIDENT') ? '/resident-hub' : '/notifications';
    return <Navigate to={fallback} replace />;
  }
  return children;
}

function DefaultRedirect() {
  const { user, loading } = useAuth();
  if (loading) return null;
  if (!user) return <Navigate to="/select-hostel" replace />;
  const role = user.roles?.[0];
  if (role === 'RESIDENT') return <Navigate to="/resident-hub" replace />;
  if (role === 'MESS_MANAGER') return <Navigate to="/mess" replace />;
  if (role === 'MEDICAL_STAFF') return <Navigate to="/medical" replace />;
  if (role === 'SECURITY_STAFF') return <Navigate to="/outpasses" replace />;
  if (role === 'MAINTENANCE_STAFF') return <Navigate to="/maintenance" replace />;
  if (role === 'SPORTS_GYM_STAFF') return <Navigate to="/gym" replace />;
  if (role === 'INVENTORY_MANAGER') return <Navigate to="/assets" replace />;
  if (role === 'FINANCE_STAFF') return <Navigate to="/finance" replace />;
  return <Navigate to="/dashboard" replace />;
}

export default function App() {
  return (
    <ToastProvider>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/select-hostel" element={<HostelSelectionPage />} />
            <Route path="/login" element={<LoginPage />} />
            <Route
              path="/"
              element={
                <ProtectedRoute>
                  <AppLayout />
                </ProtectedRoute>
              }
            >
              <Route index element={<DefaultRedirect />} />
              <Route path="dashboard" element={<ProtectedRoute perms={['REPORT:ADMIN', 'REPORT:DEPT']}><DashboardPage /></ProtectedRoute>} />
              <Route path="resident-hub" element={<ProtectedRoute perms={['RESIDENT:SELF']}><ResidentHubPage /></ProtectedRoute>} />
              <Route path="hostels" element={<ProtectedRoute perms={['HOSTEL:VIEW', 'HOSTEL:MANAGE', 'ALLOCATION:MANAGE']}><HostelMapPage /></ProtectedRoute>} />
              <Route path="residents" element={<ProtectedRoute perms={['RESIDENT:VIEW', 'RESIDENT:MANAGE']}><ResidentsPage /></ProtectedRoute>} />
              <Route path="attendance" element={<ProtectedRoute perms={['ATTENDANCE:MANAGE', 'ATTENDANCE:VIEW']}><AttendancePage /></ProtectedRoute>} />
              <Route path="leaves" element={<ProtectedRoute perms={['LEAVE:APPLY', 'LEAVE:APPROVE', 'LEAVE:VIEW']}><LeavesPage /></ProtectedRoute>} />
              <Route path="outpasses" element={<ProtectedRoute perms={['OUTPASS:APPLY', 'OUTPASS:APPROVE', 'OUTPASS:VERIFY_GATE']}><OutpassesPage /></ProtectedRoute>} />
              <Route path="mess" element={<ProtectedRoute perms={['MESS:VIEW', 'MESS:SELECT', 'MESS:MANAGE']}><MessMatePage /></ProtectedRoute>} />
              <Route path="medical" element={<ProtectedRoute perms={['MEDICAL:MANAGE', 'MEDICAL:VIEW_SUMMARY']}><DispensaryPage /></ProtectedRoute>} />
              <Route path="sports" element={<ProtectedRoute perms={['SPORTS:MANAGE', 'SPORTS:PARTICIPATE']}><SportsPage /></ProtectedRoute>} />
              <Route path="gym" element={<ProtectedRoute perms={['GYM:CHECK', 'GYM:MANAGE_RULES', 'WORKOUT:TRACK']}><GymFitnessPage /></ProtectedRoute>} />
              <Route path="events" element={<ProtectedRoute perms={['EVENT:MANAGE', 'EVENT:REGISTER']}><EventsPage /></ProtectedRoute>} />
              <Route path="complaints" element={<ProtectedRoute perms={['COMPLAINT:CREATE', 'COMPLAINT:MANAGE']}><ComplaintsPage /></ProtectedRoute>} />
              <Route path="maintenance" element={<ProtectedRoute perms={['WORK_ORDER:MANAGE', 'WORK_ORDER:EXECUTE']}><MaintenancePage /></ProtectedRoute>} />
              <Route path="assets" element={<ProtectedRoute perms={['ASSET:MANAGE', 'ASSET:VIEW']}><AssetsPage /></ProtectedRoute>} />
              <Route path="utilities" element={<ProtectedRoute perms={['UTILITY:MANAGE', 'UTILITY:VIEW']}><UtilitiesPage /></ProtectedRoute>} />
              <Route path="finance" element={<ProtectedRoute perms={['FINANCE:MANAGE', 'FINANCE:VIEW_SUMMARY', 'FINANCE:VIEW_OWN']}><FinancePage /></ProtectedRoute>} />
              <Route path="notifications" element={<ProtectedRoute perms={['NOTIFICATION:READ', 'NOTICE:PUBLISH']}><NoticesPage /></ProtectedRoute>} />
              <Route path="admin" element={<ProtectedRoute perms={['USER:MANAGE', 'ROLE:MANAGE', 'SETTINGS:MANAGE']}><AdminGovernancePage /></ProtectedRoute>} />
              <Route path="audit" element={<ProtectedRoute perms={['AUDIT:VIEW']}><AuditTrailPage /></ProtectedRoute>} />
            </Route>
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
  );
}
