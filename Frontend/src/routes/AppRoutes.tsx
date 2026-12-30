import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppLayout } from '../layouts/AppLayout';
import { ProtectedRoute } from './ProtectedRoute';
import { LandingPage } from '../pages/LandingPage';
import { LoginPage } from '../pages/auth/LoginPage';
import { RegisterPage } from '../pages/auth/RegisterPage';
import { ForgotPasswordPage } from '../pages/auth/ForgotPasswordPage';
import { DashboardPage } from '../pages/DashboardPage';
import { OrganizationsListPage } from '../pages/organizations/OrganizationsListPage';
import { OrganizationDetailsPage } from '../pages/organizations/OrganizationDetailsPage';
import { CollaborationsPage } from '../pages/collaborations/CollaborationsPage';
import { ProjectsListPage } from '../pages/projects/ProjectsListPage';
import { ProjectDetailsPage } from '../pages/projects/ProjectDetailsPage';
import { TasksPage } from '../pages/tasks/TasksPage';
import { BudgetsPage } from '../pages/budgets/BudgetsPage';
import { UsersPage } from '../pages/users/UsersPage';
import { NotificationsPage } from '../pages/notifications/NotificationsPage';
import { ApiTestLabPage } from '../pages/lab/ApiTestLabPage';

export function AppRoutes() {
  return (
    <BrowserRouter>
      <Routes>
        {/* Public routes */}
        <Route path="/" element={<LandingPage />} />
        <Route path="/lab" element={<ApiTestLabPage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
        <Route path="/forgot-password" element={<ForgotPasswordPage />} />

        {/* Protected workspace routes */}
        <Route element={<ProtectedRoute />}>
          <Route path="/app" element={<AppLayout />}>
            <Route index element={<Navigate to="/app/dashboard" replace />} />
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="organizations" element={<OrganizationsListPage />} />
            <Route path="organizations/:id" element={<OrganizationDetailsPage />} />
            <Route path="collaborations" element={<CollaborationsPage />} />
            <Route path="projects" element={<ProjectsListPage />} />
            <Route path="projects/:id" element={<ProjectDetailsPage />} />
            <Route path="tasks" element={<TasksPage />} />
            <Route path="budgets" element={<BudgetsPage />} />
            <Route path="users" element={<UsersPage />} />
            <Route path="notifications" element={<NotificationsPage />} />
            <Route path="lab" element={<ApiTestLabPage />} />
          </Route>
        </Route>

        {/* Fallback */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}
