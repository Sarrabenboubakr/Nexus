import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  FolderKanban,
  Handshake,
  Clock,
  CheckCircle2,
  ArrowUpRight,
  Bell,
  CalendarDays,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
} from 'recharts';
import { Card, Badge, ProgressBar, Avatar } from '../components/common/Card';
import { PageHeader, LoadingSkeleton } from '../components/common/Modal';
import { Button } from '../components/common/Button';
import { projectService } from '../services/projectService';
import { taskService } from '../services/taskService';
import { budgetService } from '../services/budgetService';
import { collaborationService } from '../services/collaborationService';
import { notificationService } from '../services/notificationService';
import { mockActivities } from '../mocks/mockNotifications';
import { formatCurrency, formatRelativeTime, formatShortDate, isOverdue } from '../utils/format';
import { TASK_PRIORITY_META, PROJECT_STATUS_META } from '../utils/labels';
import type { Project } from '../types/project';
import type { Task } from '../types/task';
import type { BudgetSummary } from '../types/budget';
import type { Partnership } from '../types/collaboration';
import type { AppNotification } from '../types/notification';

export function DashboardPage() {
  const [loading, setLoading] = useState(true);
  const [projects, setProjects] = useState<Project[]>([]);
  const [tasks, setTasks] = useState<Task[]>([]);
  const [budgets, setBudgets] = useState<BudgetSummary[]>([]);
  const [partnerships, setPartnerships] = useState<Partnership[]>([]);
  const [notifications, setNotifications] = useState<AppNotification[]>([]);

  useEffect(() => {
    Promise.all([
      projectService.getAll(),
      taskService.getAll(),
      budgetService.getAll(),
      collaborationService.getPartnerships(),
      notificationService.getAll(),
    ])
      .then(([p, t, b, part, n]) => {
        setProjects(p);
        setTasks(t);
        setBudgets(b);
        setPartnerships(part);
        setNotifications(n);
      })
      .finally(() => setLoading(false));
  }, []);

  if (loading) {
    return (
      <div className="space-y-6">
        <PageHeader title="Dashboard" description="Loading your multi-company workspace..." />
        <LoadingSkeleton rows={4} />
      </div>
    );
  }

  const activeCollabs = partnerships.filter((p) => p.status === 'ACTIVE' || p.status === 'ACCEPTED').length;
  const pendingTasks = tasks.filter((t) => t.status !== 'DONE').length;
  const completedTasks = tasks.filter((t) => t.status === 'DONE').length;
  const totalBudget = budgets.reduce((s, b) => s + b.total_amount, 0);
  const consumedBudget = budgets.reduce((s, b) => s + b.consumed_amount, 0);

  const chartData = budgets.map((b) => ({
    name: (b.project_name || `Project ${b.project_id}`).split(' ').slice(0, 2).join(' '),
    Allocated: b.total_amount,
    Consumed: b.consumed_amount,
  }));

  const upcomingDeadlines = [...tasks]
    .filter((t) => t.status !== 'DONE' && t.dueDate)
    .sort((a, b) => (a.dueDate! > b.dueDate! ? 1 : -1))
    .slice(0, 4);

  const stats = [
    {
      label: 'Total Projects',
      value: projects.length,
      sub: `${projects.filter((p) => p.status === 'ACTIVE').length} active now`,
      icon: FolderKanban,
      tone: 'bg-indigo-50 text-accent',
      to: '/app/projects',
    },
    {
      label: 'Active Collaborations',
      value: activeCollabs,
      sub: `${partnerships.filter((p) => p.status === 'PENDING').length} pending invites`,
      icon: Handshake,
      tone: 'bg-emerald-50 text-seal',
      to: '/app/collaborations',
    },
    {
      label: 'Pending Tasks',
      value: pendingTasks,
      sub: `${tasks.filter((t) => t.status === 'BLOCKED').length} blocked`,
      icon: Clock,
      tone: 'bg-amber-50 text-amber-700',
      to: '/app/tasks',
    },
    {
      label: 'Completed Tasks',
      value: completedTasks,
      sub: `${Math.round((completedTasks / Math.max(tasks.length, 1)) * 100)}% completion rate`,
      icon: CheckCircle2,
      tone: 'bg-emerald-50 text-seal',
      to: '/app/tasks',
    },
  ];

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Overview"
        description="Real-time snapshot of shared projects, partner collaborations, tasks, and budgets."
        actions={
          <>
            <Link to="/app/tasks">
              <Button variant="secondary">Open Kanban</Button>
            </Link>
            <Link to="/app/projects">
              <Button>View projects</Button>
            </Link>
          </>
        }
      />

      {/* KPI Row */}
      <div className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4">
        {stats.map((s) => {
          const Icon = s.icon;
          return (
            <Link key={s.label} to={s.to}>
              <Card className="p-5 hover:border-accent/40 hover:shadow-elevated transition-all h-full">
                <div className="flex items-start justify-between">
                  <div className={`flex h-10 w-10 items-center justify-center rounded-xl ${s.tone}`}>
                    <Icon className="h-5 w-5" />
                  </div>
                  <ArrowUpRight className="h-4 w-4 text-muted" />
                </div>
                <div className="mt-4 text-3xl font-bold font-display text-ink">{s.value}</div>
                <div className="mt-0.5 text-sm font-medium text-ink">{s.label}</div>
                <div className="mt-1 text-xs text-muted">{s.sub}</div>
              </Card>
            </Link>
          );
        })}
      </div>

      {/* Budget Overview Chart + Project Progress */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <Card className="lg:col-span-7 p-6">
          <div className="flex flex-wrap items-start justify-between gap-3 mb-5">
            <div>
              <h2 className="text-lg font-semibold text-ink">Budget Overview</h2>
              <p className="text-sm text-muted">
                {formatCurrency(consumedBudget)} consumed of {formatCurrency(totalBudget)} allocated
              </p>
            </div>
            <Link to="/app/budgets" className="text-sm font-medium text-accent hover:underline">
              Manage budgets
            </Link>
          </div>
          <div className="h-64 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData} barGap={6}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
                <XAxis dataKey="name" tick={{ fill: '#64748B', fontSize: 12 }} axisLine={false} tickLine={false} />
                <YAxis
                  tick={{ fill: '#64748B', fontSize: 12 }}
                  axisLine={false}
                  tickLine={false}
                  tickFormatter={(v) => `${Math.round(v / 1000)}k`}
                />
                <Tooltip
                  cursor={{ fill: '#F6F8FB' }}
                  contentStyle={{
                    borderRadius: 12,
                    border: '1px solid #E2E8F0',
                    fontSize: 12,
                  }}
                  formatter={(value: number) => formatCurrency(value)}
                />
                <Bar dataKey="Allocated" fill="#CBD5E1" radius={[6, 6, 0, 0]} />
                <Bar dataKey="Consumed" fill="#2563EB" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card className="lg:col-span-5 p-6 flex flex-col">
          <div className="flex items-center justify-between mb-5">
            <h2 className="text-lg font-semibold text-ink">Project Progress</h2>
            <Link to="/app/projects" className="text-sm font-medium text-accent hover:underline">
              All projects
            </Link>
          </div>
          <div className="space-y-5 flex-1">
            {projects.map((p) => {
              const meta = PROJECT_STATUS_META[p.status];
              return (
                <Link key={p.id} to={`/app/projects/${p.id}`} className="block group">
                  <div className="flex items-center justify-between gap-2 mb-1.5">
                    <span className="text-sm font-semibold text-ink group-hover:text-accent transition-colors truncate">
                      {p.name}
                    </span>
                    <Badge className={meta.badge}>{meta.label}</Badge>
                  </div>
                  <div className="flex items-center gap-3">
                    <ProgressBar
                      value={p.progress ?? 0}
                      tone={p.progress === 100 ? 'seal' : 'accent'}
                      className="flex-1"
                    />
                    <span className="font-mono text-xs font-semibold text-muted w-9 text-right">
                      {p.progress ?? 0}%
                    </span>
                  </div>
                </Link>
              );
            })}
          </div>
        </Card>
      </div>

      {/* Bottom Row: Activities + Deadlines + Notifications */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <Card className="p-6">
          <h2 className="text-lg font-semibold text-ink mb-4">Recent Activities</h2>
          <div className="space-y-4">
            {mockActivities.slice(0, 4).map((a) => (
              <div key={a.id} className="flex gap-3">
                <Avatar name={a.actorName} size="sm" />
                <div className="min-w-0 flex-1">
                  <p className="text-sm text-ink leading-snug">
                    <span className="font-semibold">{a.actorName}</span>{' '}
                    <span className="text-muted">{a.action}</span>{' '}
                    <span className="font-medium">{a.target}</span>
                  </p>
                  <p className="mt-0.5 text-xs text-muted">
                    {a.organizationName} · {a.timestamp}
                  </p>
                </div>
              </div>
            ))}
          </div>
        </Card>

        <Card className="p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-lg font-semibold text-ink">Upcoming Deadlines</h2>
            <CalendarDays className="h-4 w-4 text-muted" />
          </div>
          <div className="space-y-3">
            {upcomingDeadlines.map((t) => {
              const overdue = isOverdue(t.dueDate, t.status);
              return (
                <Link
                  key={t.id}
                  to="/app/tasks"
                  className="block rounded-xl border border-line p-3 hover:border-accent/40 hover:bg-canvas/60 transition-all"
                >
                  <div className="flex items-start justify-between gap-2">
                    <span className="text-sm font-medium text-ink leading-snug">{t.title}</span>
                    <Badge className={TASK_PRIORITY_META[t.priority].badge}>
                      {TASK_PRIORITY_META[t.priority].label}
                    </Badge>
                  </div>
                  <div className="mt-1.5 flex items-center justify-between text-xs">
                    <span className="text-muted truncate">{t.projectName}</span>
                    <span className={overdue ? 'font-semibold text-red-600' : 'text-muted'}>
                      {overdue ? 'Overdue · ' : ''}
                      {formatShortDate(t.dueDate)}
                    </span>
                  </div>
                </Link>
              );
            })}
          </div>
        </Card>

        <Card className="p-6">
          <div className="flex items-center justify-between mb-4">
            <h2 className="text-lg font-semibold text-ink">Notifications</h2>
            <Link to="/app/notifications" className="text-xs font-medium text-accent hover:underline">
              Open center
            </Link>
          </div>
          <div className="space-y-3">
            {notifications.slice(0, 4).map((n) => (
              <div
                key={n.id}
                className={`rounded-xl border p-3 ${
                  n.isRead ? 'border-line bg-surface' : 'border-indigo-200 bg-accent-soft/45'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <span className="flex items-center gap-1.5 text-sm font-semibold text-ink">
                    <Bell className="h-3.5 w-3.5 text-accent shrink-0" />
                    {n.title}
                  </span>
                </div>
                <p className="mt-1 text-xs text-muted line-clamp-2">{n.message}</p>
                <p className="mt-1 text-[11px] text-muted">{formatRelativeTime(n.createdAt)}</p>
              </div>
            ))}
          </div>
        </Card>
      </div>
    </div>
  );
}
