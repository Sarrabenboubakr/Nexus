import React, { useEffect, useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  LayoutDashboard,
  Building2,
  Handshake,
  FolderKanban,
  CheckSquare,
  Wallet,
  Users,
  Bell,
  LogOut,
  Menu,
  X,
  Search,
  ChevronLeft,
  ChevronRight,
  Plus,
  FlaskConical,
} from 'lucide-react';
import { NexucLogo } from '../components/common/NexucLogo';
import { Avatar } from '../components/common/Card';
import { Button } from '../components/common/Button';
import { useAuth } from '../context/AuthContext';
import { notificationService } from '../services/notificationService';
import { USE_MOCKS } from '../services/apiClient';
import { cn } from '../utils/cn';
import type { AppNotification } from '../types/notification';
import { formatRelativeTime } from '../utils/format';

const NAV_GROUPS = [
  {
    label: 'Workspace',
    items: [
      { to: '/app/dashboard', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/app/projects', label: 'Projects', icon: FolderKanban },
      { to: '/app/tasks', label: 'Tasks', icon: CheckSquare },
      { to: '/app/budgets', label: 'Budgets', icon: Wallet },
    ],
  },
  {
    label: 'Network',
    items: [
      { to: '/app/organizations', label: 'Organizations', icon: Building2 },
      { to: '/app/collaborations', label: 'Collaborations', icon: Handshake },
      { to: '/app/users', label: 'Users', icon: Users },
      { to: '/app/notifications', label: 'Notifications', icon: Bell, showBadge: true },
      { to: '/app/lab', label: 'Lab API (9 tests)', icon: FlaskConical },
    ],
  },
];

export function AppLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);
  const [collapsed, setCollapsed] = useState(false);
  const [notifOpen, setNotifOpen] = useState(false);
  const [notifications, setNotifications] = useState<AppNotification[]>([]);

  useEffect(() => {
    notificationService.getAll().then(setNotifications).catch(() => {});
  }, []);

  const unreadCount = notifications.filter((n) => !n.isRead).length;
  const fullName = user ? `${user.firstName} ${user.lastName}` : 'Demo User';

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const SidebarContent = (
    <div className="flex h-full flex-col bg-sidebar text-slate-300">
      <div
        className={cn(
          'flex h-16 items-center border-b border-white/10 px-4',
          collapsed ? 'justify-center' : 'justify-between',
        )}
      >
        <NavLink to="/app/dashboard" onClick={() => setMobileOpen(false)}>
          <NexucLogo size="sm" showText={!collapsed} inverted />
        </NavLink>
        <button
          onClick={() => setMobileOpen(false)}
          className="lg:hidden rounded-lg p-1.5 text-slate-400 hover:text-white"
          aria-label="Close sidebar"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      {!collapsed && (
        <div className="px-3 pt-4 pb-1">
          <div className="rounded-xl bg-white/[0.06] border border-white/10 px-3 py-2.5">
            <div className="text-[10px] font-semibold uppercase tracking-wider text-slate-400">
              Organization
            </div>
            <div className="mt-0.5 text-sm font-semibold text-white truncate">
              {user?.organizationName || 'Atlas Logistics'}
            </div>
          </div>
        </div>
      )}

      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {NAV_GROUPS.map((group) => (
          <div key={group.label}>
            {!collapsed && (
              <div className="px-3 mb-2 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
                {group.label}
              </div>
            )}
            <div className="space-y-1">
              {group.items.map((item) => {
                const Icon = item.icon;
                return (
                  <NavLink
                    key={item.to}
                    to={item.to}
                    onClick={() => setMobileOpen(false)}
                    title={collapsed ? item.label : undefined}
                    className={({ isActive }) =>
                      cn(
                        'flex items-center rounded-lg px-3 py-2 text-sm font-medium transition-all',
                        collapsed ? 'justify-center' : 'justify-between',
                        isActive
                          ? 'bg-accent text-white shadow-sm'
                          : 'text-slate-300 hover:bg-white/[0.07] hover:text-white',
                      )
                    }
                  >
                    <span className="flex items-center gap-3">
                      <Icon className="h-[18px] w-[18px] shrink-0" />
                      {!collapsed && <span>{item.label}</span>}
                    </span>
                    {!collapsed && item.showBadge && unreadCount > 0 && (
                      <span className="inline-flex h-5 min-w-[20px] items-center justify-center rounded-full bg-white/20 px-1.5 text-[11px] font-semibold text-white">
                        {unreadCount}
                      </span>
                    )}
                  </NavLink>
                );
              })}
            </div>
          </div>
        ))}
      </nav>

      <div className="border-t border-white/10 p-3 space-y-2">
        {USE_MOCKS && !collapsed && (
          <div className="rounded-lg bg-amber-500/15 border border-amber-400/30 px-2.5 py-1.5 text-[11px] font-medium text-amber-200">
            Mock data mode
          </div>
        )}
        <button
          onClick={() => setCollapsed((c) => !c)}
          className="hidden lg:flex w-full items-center justify-center gap-2 rounded-lg px-2 py-1.5 text-xs font-medium text-slate-400 hover:bg-white/[0.07] hover:text-white transition-colors"
        >
          {collapsed ? <ChevronRight className="h-4 w-4" /> : <ChevronLeft className="h-4 w-4" />}
          {!collapsed && <span>Collapse</span>}
        </button>
        <button
          onClick={handleLogout}
          className={cn(
            'flex w-full items-center gap-2.5 rounded-lg px-3 py-2 text-sm font-medium text-slate-300 hover:bg-red-500/15 hover:text-red-300 transition-colors',
            collapsed && 'justify-center',
          )}
        >
          <LogOut className="h-4 w-4 shrink-0" />
          {!collapsed && <span>Sign out</span>}
        </button>
      </div>
    </div>
  );

  return (
    <div className="min-h-screen bg-canvas flex">
      {/* Desktop Sidebar */}
      <aside
        className={cn(
          'hidden lg:flex flex-col shrink-0 sticky top-0 h-screen transition-all duration-200',
          collapsed ? 'w-[72px]' : 'w-[248px]',
        )}
      >
        {SidebarContent}
      </aside>

      {/* Mobile Drawer */}
      {mobileOpen && (
        <div className="fixed inset-0 z-50 lg:hidden flex">
          <div
            className="fixed inset-0 bg-ink/50 backdrop-blur-[1px]"
            onClick={() => setMobileOpen(false)}
          />
          <aside className="relative z-10 w-[260px] max-w-[82vw] h-full shadow-elevated">
            {SidebarContent}
          </aside>
        </div>
      )}

      {/* Main area */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between gap-4 border-b border-line bg-surface/95 backdrop-blur-md px-4 sm:px-6">
          <div className="flex items-center gap-3 flex-1 min-w-0">
            <button
              onClick={() => setMobileOpen(true)}
              className="lg:hidden rounded-lg p-2 text-muted hover:bg-canvas hover:text-ink"
              aria-label="Open navigation"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="relative hidden sm:block max-w-md w-full">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
              <input
                type="search"
                placeholder="Search projects, tasks, organizations..."
                className="w-full rounded-lg border border-line bg-canvas pl-9 pr-3 py-2 text-sm text-ink placeholder:text-muted/70 focus:border-accent focus:bg-surface focus:outline-none focus:ring-2 focus:ring-accent/15 transition-colors"
              />
            </div>
          </div>

          <div className="flex items-center gap-2 sm:gap-3">
            <Button
              size="sm"
              className="hidden sm:inline-flex"
              onClick={() => navigate('/app/projects')}
            >
              <Plus className="h-4 w-4" />
              New
            </Button>

            {/* Notifications dropdown */}
            <div className="relative">
              <button
                onClick={() => setNotifOpen((o) => !o)}
                className="relative rounded-lg p-2 text-muted hover:bg-canvas hover:text-ink transition-colors"
                aria-label="Notifications"
              >
                <Bell className="h-5 w-5" />
                {unreadCount > 0 && (
                  <span className="absolute right-1.5 top-1.5 h-2 w-2 rounded-full bg-accent ring-2 ring-surface" />
                )}
              </button>

              {notifOpen && (
                <>
                  <div className="fixed inset-0 z-10" onClick={() => setNotifOpen(false)} />
                  <div className="absolute right-0 mt-2 z-20 w-80 max-w-[90vw] rounded-xl border border-line bg-surface shadow-elevated overflow-hidden animate-fade-in">
                    <div className="flex items-center justify-between border-b border-line px-4 py-3">
                      <span className="text-sm font-semibold text-ink">
                        Notifications ({unreadCount})
                      </span>
                      <button
                        onClick={() => {
                          setNotifOpen(false);
                          navigate('/app/notifications');
                        }}
                        className="text-xs font-semibold text-accent hover:underline"
                      >
                        View all
                      </button>
                    </div>
                    <div className="max-h-72 overflow-y-auto divide-y divide-line">
                      {notifications.slice(0, 4).map((n) => (
                        <div
                          key={n.id}
                          onClick={() => {
                            setNotifOpen(false);
                            navigate('/app/notifications');
                          }}
                          className={cn(
                            'cursor-pointer px-4 py-3 hover:bg-canvas transition-colors',
                            !n.isRead && 'bg-accent-soft/60',
                          )}
                        >
                          <div className="flex items-start justify-between gap-2">
                            <p className="text-xs font-semibold text-ink">{n.title}</p>
                            <span className="text-[11px] text-muted shrink-0">
                              {formatRelativeTime(n.createdAt)}
                            </span>
                          </div>
                          <p className="mt-0.5 text-xs text-muted line-clamp-2">{n.message}</p>
                        </div>
                      ))}
                    </div>
                  </div>
                </>
              )}
            </div>

            <div className="h-6 w-px bg-line hidden sm:block" />

            <button
              onClick={() => navigate('/app/users')}
              className="flex items-center gap-2.5 rounded-lg px-2 py-1 hover:bg-canvas transition-colors"
            >
              <Avatar name={fullName} size="sm" />
              <div className="hidden md:block text-left">
                <div className="text-xs font-semibold text-ink leading-tight">{fullName}</div>
                <div className="text-[11px] text-muted leading-tight">
                  {user?.jobTitle || 'Operations'}
                </div>
              </div>
            </button>
          </div>
        </header>

        <main className="flex-1 px-4 py-6 sm:px-6 lg:px-8 max-w-[1440px] w-full mx-auto">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
