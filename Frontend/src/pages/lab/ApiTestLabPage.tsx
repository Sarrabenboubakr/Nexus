import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  ArrowLeft,
  CheckCircle2,
  Database,
  GitBranch,
  Layers,
  Loader2,
  Play,
  RefreshCw,
  Send,
  Trash2,
  XCircle,
} from 'lucide-react';
import {
  callLabApi,
  type LabAlert,
  type LabAuditEvent,
  type LabBudget,
  type LabCallResult,
  type LabDiscussion,
  type LabDocument,
  type LabExpense,
  type LabMember,
  type LabMessage,
  type LabNotification,
  type LabOrg,
  type LabPartnership,
  type LabProject,
  type LabProjectMember,
  type LabTask,
  type LabUser,
} from '../../services/labApi';

type TabKey = 'crud' | 'sync1' | 'syncMulti' | 'async';

function Badge({ children, tone = 'slate' }: { children: string; tone?: 'blue' | 'emerald' | 'amber' | 'rose' | 'violet' | 'slate' }) {
  const styles: Record<string, string> = {
    blue: 'bg-blue-50 text-blue-700 border-blue-200',
    emerald: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    amber: 'bg-amber-50 text-amber-700 border-amber-200',
    rose: 'bg-rose-50 text-rose-700 border-rose-200',
    violet: 'bg-violet-50 text-violet-700 border-violet-200',
    slate: 'bg-slate-100 text-slate-700 border-slate-200',
  };
  return (
    <span className={`inline-flex items-center rounded-md border px-2 py-0.5 text-[11px] font-semibold ${styles[tone]}`}>
      {children}
    </span>
  );
}

function InputField({
  label,
  value,
  onChange,
  placeholder,
  type = 'text',
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  placeholder?: string;
  type?: string;
}) {
  return (
    <label className="block space-y-1">
      <span className="text-[11px] font-semibold uppercase tracking-wide text-muted">{label}</span>
      <input
        type={type}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="w-full rounded-lg border border-line bg-surface px-3 py-1.5 text-sm text-ink focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/15"
      />
    </label>
  );
}

function SelectField({
  label,
  value,
  onChange,
  options,
  emptyLabel = '-- Aucun --',
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  options: Array<{ value: string; label: string }>;
  emptyLabel?: string;
}) {
  return (
    <label className="block space-y-1">
      <span className="text-[11px] font-semibold uppercase tracking-wide text-muted">{label}</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="w-full rounded-lg border border-line bg-surface px-3 py-1.5 text-sm text-ink focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/15"
      >
        <option value="">{emptyLabel}</option>
        {options.map((opt) => (
          <option key={opt.value} value={opt.value}>
            {opt.label}
          </option>
        ))}
      </select>
    </label>
  );
}

function ActionBtn({
  children,
  onClick,
  busy,
  variant = 'primary',
}: {
  children: ReactNode;
  onClick: () => void;
  busy?: boolean;
  variant?: 'primary' | 'secondary' | 'danger' | 'emerald';
}) {
  const cls: Record<string, string> = {
    primary: 'bg-accent text-white hover:bg-accent-hover',
    secondary: 'bg-white text-ink border border-line hover:bg-tint',
    danger: 'bg-rose-600 text-white hover:bg-rose-700',
    emerald: 'bg-emerald-600 text-white hover:bg-emerald-700',
  };
  return (
    <button
      type="button"
      disabled={busy}
      onClick={onClick}
      className={`inline-flex items-center gap-1.5 rounded-lg px-3.5 py-2 text-xs font-semibold transition-colors disabled:opacity-60 ${cls[variant]}`}
    >
      {busy ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : null}
      {children}
    </button>
  );
}

export function ApiTestLabPage() {
  const [tab, setTab] = useState<TabKey>('sync1');
  const [busyKey, setBusyKey] = useState<string | null>(null);
  const [history, setHistory] = useState<LabCallResult[]>([]);
  const [selectedLog, setSelectedLog] = useState<LabCallResult | null>(null);

  // Live backend entities
  const [users, setUsers] = useState<LabUser[]>([]);
  const [orgs, setOrgs] = useState<LabOrg[]>([]);
  const [members, setMembers] = useState<LabMember[]>([]);
  const [partnerships, setPartnerships] = useState<LabPartnership[]>([]);
  const [projects, setProjects] = useState<LabProject[]>([]);
  const [projectMembers, setProjectMembers] = useState<LabProjectMember[]>([]);
  const [tasks, setTasks] = useState<LabTask[]>([]);
  const [documents, setDocuments] = useState<LabDocument[]>([]);
  const [discussions, setDiscussions] = useState<LabDiscussion[]>([]);
  const [messages, setMessages] = useState<LabMessage[]>([]);
  const [budgets, setBudgets] = useState<LabBudget[]>([]);
  const [expenses, setExpenses] = useState<LabExpense[]>([]);
  const [alerts, setAlerts] = useState<LabAlert[]>([]);
  const [auditEvents, setAuditEvents] = useState<LabAuditEvent[]>([]);
  const [notifications, setNotifications] = useState<LabNotification[]>([]);

  // Shared active IDs (auto-populated!)
  const [userId, setUserId] = useState('');
  const [orgId, setOrgId] = useState('');
  const [partnerOrgId, setPartnerOrgId] = useState('');
  const [memberId, setMemberId] = useState('');
  const [partnershipId, setPartnershipId] = useState('');
  const [projectId, setProjectId] = useState('');
  const [taskId, setTaskId] = useState('');
  const [documentId, setDocumentId] = useState('');
  const [discussionId, setDiscussionId] = useState('');
  const [messageId, setMessageId] = useState('');
  const [budgetId, setBudgetId] = useState('');
  const [expenseId, setExpenseId] = useState('');

  // Quick CRUD form inputs
  const [uFirst, setUFirst] = useState('Sana');
  const [uLast, setULast] = useState('Ben Ali');
  const [uEmail, setUEmail] = useState(`sana.${Date.now().toString().slice(-4)}@atlas.tn`);
  const [orgName, setOrgName] = useState('Atlas Logistics');
  const [orgEditName, setOrgEditName] = useState('');
  const [memberJobTitle, setMemberJobTitle] = useState('Chef de Projet');
  const [projName, setProjName] = useState('Projet Nexus Demo');
  const [projEndDate, setProjEndDate] = useState('2027-06-30');
  const [projMemberRole, setProjMemberRole] = useState('CHEF_PROJET');
  const [taskTitle, setTaskTitle] = useState('Valider architecture');
  const [taskHours, setTaskHours] = useState('4');
  const [docName, setDocName] = useState('Contrat-cadre.pdf');
  const [docHash, setDocHash] = useState('a'.repeat(64));
  const [discTitle, setDiscTitle] = useState('Revue technique');
  const [msgContent, setMsgContent] = useState('Bonjour équipe, validation OK !');
  const [budgetTotal, setBudgetTotal] = useState('1000');
  const [expenseAmount, setExpenseAmount] = useState('850');
  const [expenseCategory, setExpenseCategory] = useState('Infrastructure');

  const [serviceStatus, setServiceStatus] = useState<Record<string, boolean | null>>({});

  const pushLog = useCallback((result: LabCallResult) => {
    setSelectedLog(result);
    setHistory((prev) => [result, ...prev].slice(0, 20));
  }, []);

  const run = useCallback(
    async <T,>(
      key: string,
      options: {
        label: string;
        method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
        url: string;
        data?: unknown;
        params?: Record<string, string | number | boolean | undefined>;
      },
      onSuccess?: (data: T) => void,
    ) => {
      setBusyKey(key);
      const res = await callLabApi<T>(options);
      pushLog(res);
      if (res.ok && onSuccess) {
        onSuccess(res.data as T);
      }
      setBusyKey(null);
      return res;
    },
    [pushLog],
  );

  const refreshAll = useCallback(async () => {
    setBusyKey('refreshAll');
    const checks = await Promise.all([
      callLabApi<LabUser[]>({ label: 'Load users', method: 'GET', url: '/api/users' }),
      callLabApi<LabOrg[]>({ label: 'Load organizations', method: 'GET', url: '/api/organizations' }),
      callLabApi<LabPartnership[]>({ label: 'Load partnerships', method: 'GET', url: '/api/partnerships' }),
      callLabApi<LabProject[]>({ label: 'Load projects', method: 'GET', url: '/api/projects' }),
      callLabApi<LabTask[]>({ label: 'Load tasks', method: 'GET', url: '/api/tasks' }),
      callLabApi<LabDocument[]>({ label: 'Load documents', method: 'GET', url: '/api/documents' }),
      callLabApi<LabDiscussion[]>({ label: 'Load discussions', method: 'GET', url: '/api/discussions' }),
      callLabApi<LabBudget[]>({ label: 'Load budgets', method: 'GET', url: '/budgets/' }),
      callLabApi<LabExpense[]>({ label: 'Load expenses', method: 'GET', url: '/expenses/' }),
      callLabApi<LabAlert[]>({ label: 'Load alerts', method: 'GET', url: '/alerts/' }),
      callLabApi<LabAuditEvent[]>({ label: 'Load audit events', method: 'GET', url: '/api/audit/events' }),
      callLabApi<LabNotification[]>({ label: 'Load notifications', method: 'GET', url: '/api/notifications' }),
    ]);

    const [u, o, ps, pr, t, d, di, b, ex, al, au, n] = checks;
    setServiceStatus({
      'user-service': u.ok,
      'organization-service': o.ok,
      'project-service': pr.ok,
      'task-service': t.ok,
      'document-service': d.ok,
      'collaboration-service': di.ok,
      'budget-service': b.ok,
      'audit-service': au.ok,
      'notification-service': n.ok,
    });

    if (u.ok && Array.isArray(u.data)) {
      setUsers(u.data);
      if (!userId && u.data[0]?.id) setUserId(u.data[0].id);
    }
    if (o.ok && Array.isArray(o.data)) {
      setOrgs(o.data);
      if (!orgId && o.data[0]?.id) setOrgId(o.data[0].id);
      if (!partnerOrgId && o.data[1]?.id) setPartnerOrgId(o.data[1].id);
    }
    if (ps.ok && Array.isArray(ps.data)) {
      setPartnerships(ps.data);
      if (!partnershipId && ps.data[0]?.id) setPartnershipId(ps.data[0].id);
    }
    if (pr.ok && Array.isArray(pr.data)) {
      setProjects(pr.data);
      if (!projectId && pr.data[0]?.id) setProjectId(pr.data[0].id);
    }
    if (t.ok && Array.isArray(t.data)) {
      setTasks(t.data);
      if (!taskId && t.data[0]?.id) setTaskId(t.data[0].id);
    }
    if (d.ok && Array.isArray(d.data)) {
      setDocuments(d.data);
      if (!documentId && d.data[0]?.id) setDocumentId(d.data[0].id);
    }
    if (di.ok && Array.isArray(di.data)) {
      setDiscussions(di.data);
      if (!discussionId && di.data[0]?.id) setDiscussionId(di.data[0].id);
    }
    if (b.ok && Array.isArray(b.data)) {
      setBudgets(b.data);
      if (!budgetId && b.data[0]?.id !== undefined) setBudgetId(String(b.data[0].id));
    }
    if (ex.ok && Array.isArray(ex.data)) {
      setExpenses(ex.data);
      if (!expenseId && ex.data[0]?.id !== undefined) setExpenseId(String(ex.data[0].id));
    }
    if (al.ok && Array.isArray(al.data)) setAlerts(al.data);
    if (au.ok && Array.isArray(au.data)) setAuditEvents(au.data);
    if (n.ok && Array.isArray(n.data)) setNotifications(n.data);

    setBusyKey(null);
  }, [
    budgetId,
    discussionId,
    documentId,
    expenseId,
    orgId,
    partnerOrgId,
    partnershipId,
    projectId,
    taskId,
    userId,
  ]);

  // Load org members whenever orgId changes
  useEffect(() => {
    if (!orgId) {
      setMembers([]);
      return;
    }
    callLabApi<LabMember[]>({
      label: 'Load org members',
      method: 'GET',
      url: `/api/organizations/${orgId}/members`,
    }).then((res) => {
      if (res.ok && Array.isArray(res.data)) {
        setMembers(res.data);
        if (res.data[0]?.id) setMemberId(res.data[0].id);
      }
    });
  }, [orgId]);

  // Load project members whenever projectId changes
  useEffect(() => {
    if (!projectId) {
      setProjectMembers([]);
      return;
    }
    callLabApi<LabProjectMember[]>({
      label: 'Load project members',
      method: 'GET',
      url: `/api/projects/${projectId}/members`,
    }).then((res) => {
      if (res.ok && Array.isArray(res.data)) setProjectMembers(res.data);
    });
  }, [projectId]);

  // Load messages whenever discussionId changes
  useEffect(() => {
    if (!discussionId) {
      setMessages([]);
      return;
    }
    callLabApi<LabMessage[]>({
      label: 'Load discussion messages',
      method: 'GET',
      url: `/api/discussions/${discussionId}/messages`,
    }).then((res) => {
      if (res.ok && Array.isArray(res.data)) {
        setMessages(res.data);
        if (res.data[0]?.id) setMessageId(res.data[0].id);
      }
    });
  }, [discussionId]);

  // Initial load
  useEffect(() => {
    refreshAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const userOptions = users.map((u) => ({ value: u.id, label: `${u.firstName} ${u.lastName} (${u.id.slice(0, 8)}…)` }));
  const orgOptions = orgs.map((o) => ({ value: o.id, label: `${o.name} [${o.status ?? 'ACTIVE'}] (${o.id.slice(0, 8)}…)` }));
  const memberOptions = members.map((m) => ({ value: m.id, label: `${m.jobTitle ?? 'Membre'} · user ${m.userId.slice(0, 8)}…` }));
  const partnershipOptions = partnerships.map((p) => ({
    value: p.id,
    label: `[${p.status}] ${p.id.slice(0, 8)}…`,
  }));
  const projectOptions = projects.map((p) => ({
    value: p.id,
    label: `${p.name} [${p.status ?? 'OPEN'}] (${p.id.slice(0, 8)}…)`,
  }));
  const docOptions = documents.map((d) => ({ value: d.id, label: `${d.name} (${d.id.slice(0, 8)}…)` }));
  const discOptions = discussions.map((d) => ({ value: d.id, label: `${d.titre} (${d.id.slice(0, 8)}…)` }));
  const msgOptions = messages.map((m) => ({ value: m.id, label: `${m.content.slice(0, 32)} (${m.id.slice(0, 8)}…)` }));
  const budgetOptions = budgets.map((b) => ({
    value: String(b.id),
    label: `#${b.id} · ${b.total_amount} ${b.currency ?? 'TND'} [${b.status ?? 'ACTIVE'}]`,
  }));
  const expenseOptions = expenses.map((e) => ({
    value: String(e.id),
    label: `#${e.id} · ${e.amount} (${e.category}) [${e.status ?? 'PENDING'}]`,
  }));

  const selectedProject = projects.find((p) => p.id === projectId);
  const selectedPartnership = partnerships.find((p) => p.id === partnershipId);

  return (
    <div className="min-h-screen bg-canvas text-ink">
      {/* Top Bar */}
      <header className="sticky top-0 z-20 border-b border-line bg-surface/95 backdrop-blur">
        <div className="mx-auto flex max-w-[1440px] flex-wrap items-center justify-between gap-3 px-5 py-3">
          <div className="flex items-center gap-3">
            <Link
              to="/"
              className="inline-flex items-center gap-1.5 rounded-lg border border-line bg-surface px-2.5 py-1.5 text-xs font-semibold text-muted hover:text-ink"
            >
              <ArrowLeft className="h-3.5 w-3.5" />
              Accueil
            </Link>
            <div>
              <h1 className="text-base font-bold tracking-tight text-ink">
                NEXUS — Lab de test dynamique (CRUD + 9 API)
              </h1>
              <p className="text-[11px] text-muted">
                Appels réels via Gateway <code>:8090</code> (+ <code>/api/business</code> → <code>:8086</code>) · Aucune donnée mockée
              </p>
            </div>
          </div>
          <ActionBtn onClick={refreshAll} busy={busyKey === 'refreshAll'} variant="secondary">
            <RefreshCw className="h-3.5 w-3.5" />
            Rafraîchir tous les MS
          </ActionBtn>
        </div>

        {/* Service health strip */}
        <div className="border-t border-line bg-tint/50 px-5 py-1.5">
          <div className="mx-auto flex max-w-[1440px] flex-wrap items-center gap-2 text-[11px]">
            <span className="font-semibold text-muted">État MS :</span>
            {Object.entries(serviceStatus).map(([name, ok]) => (
              <span
                key={name}
                className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 font-medium ${
                  ok
                    ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                    : 'border-rose-200 bg-rose-50 text-rose-700'
                }`}
              >
                <span className={`h-1.5 w-1.5 rounded-full ${ok ? 'bg-emerald-500' : 'bg-rose-500'}`} />
                {name}
              </span>
            ))}
          </div>
        </div>
      </header>

      <div className="mx-auto grid max-w-[1440px] grid-cols-1 gap-5 px-5 py-5 xl:grid-cols-12">
        {/* Left column: tabs + forms */}
        <div className="space-y-4 xl:col-span-7">
          {/* Tabs */}
          <div className="flex flex-wrap gap-2">
            {(
              [
                { key: 'crud', label: 'CRUD (Préparer les IDs)', icon: Database },
                { key: 'sync1', label: '3 Sync Feign (1 MS)', icon: GitBranch },
                { key: 'syncMulti', label: '3 Sync Feign (Multi-MS)', icon: Layers },
                { key: 'async', label: '3 Async RabbitMQ', icon: Send },
              ] as const
            ).map((t) => {
              const Icon = t.icon;
              const active = tab === t.key;
              return (
                <button
                  key={t.key}
                  type="button"
                  onClick={() => setTab(t.key)}
                  className={`inline-flex items-center gap-2 rounded-xl border px-3.5 py-2 text-xs font-semibold transition-all ${
                    active
                      ? 'border-accent bg-accent text-white shadow-sm'
                      : 'border-line bg-surface text-muted hover:text-ink'
                  }`}
                >
                  <Icon className="h-3.5 w-3.5" />
                  {t.label}
                </button>
              );
            })}
          </div>

          {/* Active IDs bar */}
          <section className="rounded-2xl border border-line bg-surface p-4 shadow-card">
            <div className="mb-2 flex items-center justify-between">
              <h2 className="text-xs font-bold uppercase tracking-wider text-muted">
                Contexte actif (IDs réutilisés dans les 9 tests)
              </h2>
              <span className="text-[11px] text-muted">
                {users.length} users · {orgs.length} orgs · {projects.length} projets · {documents.length} docs · {budgets.length} budgets
              </span>
            </div>
            <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
              <SelectField label="User" value={userId} onChange={setUserId} options={userOptions} />
              <SelectField label="Organization" value={orgId} onChange={setOrgId} options={orgOptions} />
              <SelectField label="Member (org)" value={memberId} onChange={setMemberId} options={memberOptions} />
              <SelectField label="Project" value={projectId} onChange={setProjectId} options={projectOptions} />
              <SelectField label="Document" value={documentId} onChange={setDocumentId} options={docOptions} />
              <SelectField label="Budget" value={budgetId} onChange={setBudgetId} options={budgetOptions} />
            </div>
          </section>

          {/* ================= TAB 1: CRUD ================= */}
          {tab === 'crud' && (
            <div className="space-y-4">
              {/* Users CRUD */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold">1. user-service · /api/users</h3>
                  <Badge tone="blue">PostgreSQL :8081</Badge>
                </div>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="firstName" value={uFirst} onChange={setUFirst} />
                  <InputField label="lastName" value={uLast} onChange={setULast} />
                  <InputField label="email" value={uEmail} onChange={setUEmail} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'uCreate'}
                    onClick={() =>
                      run<LabUser>(
                        'uCreate',
                        {
                          label: 'POST /api/users',
                          method: 'POST',
                          url: '/api/users',
                          data: { firstName: uFirst, lastName: uLast, email: uEmail, status: 'ACTIVE' },
                        },
                        (created) => {
                          setUsers((p) => [created, ...p]);
                          setUserId(created.id);
                          setUEmail(`user.${Date.now().toString().slice(-4)}@atlas.tn`);
                        },
                      )
                    }
                  >
                    Créer User
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'uList'}
                    onClick={() =>
                      run<LabUser[]>('uList', { label: 'GET /api/users', method: 'GET', url: '/api/users' }, setUsers)
                    }
                  >
                    Lister ({users.length})
                  </ActionBtn>
                  <ActionBtn
                    variant="danger"
                    busy={busyKey === 'uDel'}
                    onClick={() => {
                      if (!userId) return;
                      run('uDel', { label: `DELETE /api/users/${userId}`, method: 'DELETE', url: `/api/users/${userId}` }, () => {
                        setUsers((p) => p.filter((x) => x.id !== userId));
                        setUserId('');
                      });
                    }}
                  >
                    <Trash2 className="h-3.5 w-3.5" /> Supprimer sélectionné
                  </ActionBtn>
                </div>
              </div>

              {/* Organizations + Partnerships CRUD */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold">2. organization-service · /api/organizations & /api/partnerships</h3>
                  <Badge tone="blue">PostgreSQL :8083</Badge>
                </div>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="Nouvelle org (name)" value={orgName} onChange={setOrgName} />
                  <InputField label="Modifier nom (PUT)" value={orgEditName} onChange={setOrgEditName} placeholder="Nouveau nom..." />
                  <SelectField label="Org partenaire" value={partnerOrgId} onChange={setPartnerOrgId} options={orgOptions} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'oCreate'}
                    onClick={() =>
                      run<LabOrg>(
                        'oCreate',
                        {
                          label: 'POST /api/organizations',
                          method: 'POST',
                          url: '/api/organizations',
                          data: { name: orgName, status: 'ACTIVE', email: `contact@${orgName.toLowerCase().replace(/\s+/g, '')}.tn` },
                        },
                        (created) => {
                          setOrgs((p) => [created, ...p]);
                          if (!orgId) setOrgId(created.id);
                          else setPartnerOrgId(created.id);
                        },
                      )
                    }
                  >
                    Créer Org
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'oUpd'}
                    onClick={() => {
                      if (!orgId || !orgEditName) return;
                      run<LabOrg>(
                        'oUpd',
                        {
                          label: `PUT /api/organizations/${orgId}`,
                          method: 'PUT',
                          url: `/api/organizations/${orgId}`,
                          data: { name: orgEditName, status: 'ACTIVE' },
                        },
                        (upd) => setOrgs((p) => p.map((x) => (x.id === upd.id ? upd : x))),
                      );
                    }}
                  >
                    Modifier Org
                  </ActionBtn>
                  <ActionBtn
                    variant="emerald"
                    busy={busyKey === 'pInvite'}
                    onClick={() => {
                      if (!orgId || !partnerOrgId || orgId === partnerOrgId) return;
                      run<LabPartnership>(
                        'pInvite',
                        {
                          label: 'POST /api/partnerships',
                          method: 'POST',
                          url: '/api/partnerships',
                          data: { organizationId: orgId, partnerOrganizationId: partnerOrgId, invitedBy: userId || undefined },
                        },
                        (ps) => {
                          setPartnerships((p) => [ps, ...p]);
                          setPartnershipId(ps.id);
                        },
                      );
                    }}
                  >
                    Créer Partenariat (PENDING)
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'pAccept'}
                    onClick={() => {
                      if (!partnershipId) return;
                      run<LabPartnership>(
                        'pAccept',
                        {
                          label: `PATCH /api/partnerships/${partnershipId}/status`,
                          method: 'PATCH',
                          url: `/api/partnerships/${partnershipId}/status`,
                          data: { status: 'ACCEPTED' },
                        },
                        (ps) => setPartnerships((p) => p.map((x) => (x.id === ps.id ? ps : x))),
                      );
                    }}
                  >
                    Accepter Partenariat
                  </ActionBtn>
                  <ActionBtn
                    variant="danger"
                    busy={busyKey === 'oDel'}
                    onClick={() => {
                      if (!orgId) return;
                      run('oDel', { label: `DELETE /api/organizations/${orgId}`, method: 'DELETE', url: `/api/organizations/${orgId}` }, () => {
                        setOrgs((p) => p.filter((x) => x.id !== orgId));
                        setOrgId('');
                      });
                    }}
                  >
                    <Trash2 className="h-3.5 w-3.5" /> Supprimer Org
                  </ActionBtn>
                </div>
              </div>

              {/* Projects + Project Members + Tasks */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold">3. project-service (:8084) & task-service (:8082)</h3>
                  <Badge tone="blue">MySQL</Badge>
                </div>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="Nom Projet" value={projName} onChange={setProjName} />
                  <InputField label="endDate" type="date" value={projEndDate} onChange={setProjEndDate} />
                  <InputField label="Rôle Membre Projet" value={projMemberRole} onChange={setProjMemberRole} placeholder="CHEF_PROJET" />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'prCreate'}
                    onClick={() => {
                      if (!orgId) return;
                      run<LabProject>(
                        'prCreate',
                        {
                          label: 'POST /api/projects',
                          method: 'POST',
                          url: '/api/projects',
                          data: {
                            name: projName,
                            organizationId: orgId,
                            status: 'IN_PROGRESS',
                            priority: 'HIGH',
                            startDate: '2026-12-01',
                            endDate: projEndDate,
                            createdBy: userId || undefined,
                          },
                        },
                        (created) => {
                          setProjects((p) => [created, ...p]);
                          setProjectId(created.id);
                        },
                      );
                    }}
                  >
                    Créer Projet
                  </ActionBtn>
                  <ActionBtn
                    variant="emerald"
                    busy={busyKey === 'pmCreate'}
                    onClick={() => {
                      if (!projectId || !userId) return;
                      run<LabProjectMember>(
                        'pmCreate',
                        {
                          label: `POST /api/projects/${projectId}/members`,
                          method: 'POST',
                          url: `/api/projects/${projectId}/members`,
                          data: { userId, memberId: memberId || undefined, role: projMemberRole, status: 'ACTIVE' },
                        },
                        (pm) => setProjectMembers((p) => [...p, pm]),
                      );
                    }}
                  >
                    Ajouter User au Projet ({projectMembers.length})
                  </ActionBtn>
                  <ActionBtn
                    variant="danger"
                    busy={busyKey === 'prDel'}
                    onClick={() => {
                      if (!projectId) return;
                      run('prDel', { label: `DELETE /api/projects/${projectId}`, method: 'DELETE', url: `/api/projects/${projectId}` }, () => {
                        setProjects((p) => p.filter((x) => x.id !== projectId));
                        setProjectId('');
                      });
                    }}
                  >
                    <Trash2 className="h-3.5 w-3.5" /> Supprimer Projet
                  </ActionBtn>
                </div>

                <div className="border-t border-line pt-3 grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="Titre Tâche" value={taskTitle} onChange={setTaskTitle} />
                  <InputField label="estimatedHours" type="number" value={taskHours} onChange={setTaskHours} />
                  <SelectField
                    label="Tâche"
                    value={taskId}
                    onChange={setTaskId}
                    options={tasks.map((t) => ({ value: t.id, label: `${t.title} [${t.status}]` }))}
                  />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'tCreate'}
                    onClick={() => {
                      if (!projectId) return;
                      run<LabTask>(
                        'tCreate',
                        {
                          label: 'POST /api/tasks',
                          method: 'POST',
                          url: '/api/tasks',
                          data: { projectId, title: taskTitle, priority: 'HIGH', estimatedHours: Number(taskHours) || 4 },
                        },
                        (t) => {
                          setTasks((p) => [t, ...p]);
                          setTaskId(t.id);
                        },
                      );
                    }}
                  >
                    Créer Tâche
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'tDone'}
                    onClick={() => {
                      if (!taskId) return;
                      const existing = tasks.find((t) => t.id === taskId);
                      run<LabTask>(
                        'tDone',
                        {
                          label: `PUT /api/tasks/${taskId} (DONE)`,
                          method: 'PUT',
                          url: `/api/tasks/${taskId}`,
                          data: {
                            projectId: existing?.projectId || projectId,
                            title: existing?.title || taskTitle,
                            status: 'DONE',
                            priority: existing?.priority || 'HIGH',
                            estimatedHours: existing?.estimatedHours || Number(taskHours) || 4,
                          },
                        },
                        (t) => setTasks((p) => p.map((x) => (x.id === t.id ? t : x))),
                      );
                    }}
                  >
                    Passer Tâche à DONE
                  </ActionBtn>
                </div>
              </div>

              {/* Documents + Discussions + Budgets */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold">4. document-service (:8085) · collaboration-service (:8086) · budget-service (:8089)</h3>
                  <Badge tone="blue">CRUD rapide</Badge>
                </div>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <InputField label="Document name" value={docName} onChange={setDocName} />
                  <InputField label="SHA-256 (64 chars)" value={docHash} onChange={setDocHash} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'dCreate'}
                    onClick={() =>
                      run<LabDocument>(
                        'dCreate',
                        {
                          label: 'POST /api/documents',
                          method: 'POST',
                          url: '/api/documents',
                          data: { name: docName, projectId: projectId || undefined, uploadedBy: userId || undefined, fileType: 'PDF', status: 'ACTIVE' },
                        },
                        (doc) => {
                          setDocuments((p) => [doc, ...p]);
                          setDocumentId(doc.id);
                        },
                      )
                    }
                  >
                    Créer Document
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'dvCreate'}
                    onClick={() => {
                      if (!documentId) return;
                      run('dvCreate', {
                        label: 'POST /api/document-versions',
                        method: 'POST',
                        url: '/api/document-versions',
                        data: { documentId, versionNumber: 1, sha256Hash: docHash.padEnd(64, '0').slice(0, 64), uploadedBy: userId || undefined },
                      });
                    }}
                  >
                    Ajouter Version v1
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'dpCreate'}
                    onClick={() => {
                      if (!documentId || !userId) return;
                      run('dpCreate', {
                        label: 'POST /api/document-permissions',
                        method: 'POST',
                        url: '/api/document-permissions',
                        data: { documentId, userId, permissionType: 'WRITE', grantedBy: userId },
                      });
                    }}
                  >
                    Donner Permission WRITE
                  </ActionBtn>
                </div>

                <div className="border-t border-line pt-3 grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <InputField label="Discussion (titre FR)" value={discTitle} onChange={setDiscTitle} />
                  <InputField label="Message content" value={msgContent} onChange={setMsgContent} />
                  <SelectField label="Discussion" value={discussionId} onChange={setDiscussionId} options={discOptions} />
                  <SelectField label="Message" value={messageId} onChange={setMessageId} options={msgOptions} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'discCreate'}
                    onClick={() => {
                      if (!projectId || !userId) return;
                      run<LabDiscussion>(
                        'discCreate',
                        {
                          label: 'POST /api/discussions',
                          method: 'POST',
                          url: '/api/discussions',
                          data: { titre: discTitle, projectId, createdBy: userId },
                        },
                        (d) => {
                          setDiscussions((p) => [d, ...p]);
                          setDiscussionId(d.id);
                        },
                      );
                    }}
                  >
                    Créer Discussion
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'msgCreate'}
                    onClick={() => {
                      if (!discussionId || !userId) return;
                      run<LabMessage>(
                        'msgCreate',
                        {
                          label: `POST /api/discussions/${discussionId}/messages`,
                          method: 'POST',
                          url: `/api/discussions/${discussionId}/messages`,
                          data: { authorId: userId, content: msgContent },
                        },
                        (m) => {
                          setMessages((p) => [...p, m]);
                          setMessageId(m.id);
                        },
                      );
                    }}
                  >
                    Créer Message
                  </ActionBtn>
                </div>

                <div className="border-t border-line pt-3 grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="Budget total_amount" type="number" value={budgetTotal} onChange={setBudgetTotal} />
                  <InputField label="Dépense amount (≥80%)" type="number" value={expenseAmount} onChange={setExpenseAmount} />
                  <InputField label="Catégorie" value={expenseCategory} onChange={setExpenseCategory} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'bCreate'}
                    onClick={() => {
                      if (!projectId || !orgId) return;
                      run<LabBudget>(
                        'bCreate',
                        {
                          label: 'POST /budgets/',
                          method: 'POST',
                          url: '/budgets/',
                          data: {
                            project_id: projectId,
                            organization_id: orgId,
                            total_amount: Number(budgetTotal) || 1000,
                            currency: 'TND',
                            status: 'ACTIVE',
                          },
                        },
                        (b) => {
                          setBudgets((p) => [b, ...p]);
                          setBudgetId(String(b.id));
                        },
                      );
                    }}
                  >
                    Créer Budget
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'eCreate'}
                    onClick={() => {
                      if (!budgetId || !userId) return;
                      run<LabExpense>(
                        'eCreate',
                        {
                          label: 'POST /expenses/',
                          method: 'POST',
                          url: '/expenses/',
                          data: {
                            budget_id: Number(budgetId),
                            category: expenseCategory,
                            amount: Number(expenseAmount) || 850,
                            expense_date: new Date().toISOString().slice(0, 10),
                            user_id: userId,
                            description: 'Test alerte seuil 80%',
                          },
                        },
                        (ex) => {
                          setExpenses((p) => [ex, ...p]);
                          setExpenseId(String(ex.id));
                        },
                      );
                    }}
                  >
                    Créer Dépense (PENDING)
                  </ActionBtn>
                </div>
              </div>
            </div>
          )}

          {/* ================= TAB 2: 3 SYNC FEIGN (1 MS) ================= */}
          {tab === 'sync1' && (
            <div className="space-y-4">
              {/* S1 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="blue">S1 · OpenFeign 1 MS</Badge>
                    <h3 className="text-sm font-bold">organization-service → user-service</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">POST /api/organizations/&#123;orgId&#125;/members</code>
                </div>
                <p className="text-xs text-muted">
                  Vérifie via <code>@FeignClient("user-service")</code> que le <code>userId</code> existe et que l&apos;organisation est <code>ACTIVE</code> avant d&apos;ajouter le membre.
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <SelectField label="orgId" value={orgId} onChange={setOrgId} options={orgOptions} />
                  <SelectField label="userId" value={userId} onChange={setUserId} options={userOptions} />
                  <InputField label="jobTitle" value={memberJobTitle} onChange={setMemberJobTitle} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'S1'}
                    onClick={() => {
                      if (!orgId || !userId) return;
                      run<LabMember>(
                        'S1',
                        {
                          label: 'S1: POST /api/organizations/{orgId}/members',
                          method: 'POST',
                          url: `/api/organizations/${orgId}/members`,
                          data: { userId, jobTitle: memberJobTitle, status: 'ACTIVE' },
                        },
                        (m) => {
                          setMembers((p) => [...p, m]);
                          setMemberId(m.id);
                        },
                      );
                    }}
                  >
                    <Play className="h-3.5 w-3.5" /> Exécuter S1
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'S1err'}
                    onClick={() => {
                      if (!orgId) return;
                      run('S1err', {
                        label: 'S1 (Test erreur User inexistant)',
                        method: 'POST',
                        url: `/api/organizations/${orgId}/members`,
                        data: { userId: '00000000-0000-0000-0000-000000000000', jobTitle: 'Test', status: 'ACTIVE' },
                      });
                    }}
                  >
                    Tester avec userId invalide (attendu: 404)
                  </ActionBtn>
                </div>
              </div>

              {/* S2 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="blue">S2 · OpenFeign 1 MS</Badge>
                    <h3 className="text-sm font-bold">audit-service → document-service</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">GET /api/audit/integrity/document/&#123;documentId&#125;</code>
                </div>
                <p className="text-xs text-muted">
                  Appelle <code>@FeignClient("document-service")</code> (<code>/api/documents/&#123;id&#125;</code> + <code>/api/document-versions</code>) pour vérifier l&apos;intégrité SHA-256 face à <code>audit_events</code>.
                </p>
                <SelectField label="documentId" value={documentId} onChange={setDocumentId} options={docOptions} />
                <ActionBtn
                  busy={busyKey === 'S2'}
                  onClick={() => {
                    if (!documentId) return;
                    run('S2', {
                      label: 'S2: GET /api/audit/integrity/document/{documentId}',
                      method: 'GET',
                      url: `/api/audit/integrity/document/${documentId}`,
                    });
                  }}
                >
                  <Play className="h-3.5 w-3.5" /> Exécuter S2
                </ActionBtn>
              </div>

              {/* S3 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="blue">S3 · OpenFeign 1 MS</Badge>
                    <h3 className="text-sm font-bold">collaboration-service → user-service</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">GET /api/business/messages/&#123;messageId&#125;/author-name</code>
                </div>
                <p className="text-xs text-muted">
                  Appelle <code>@FeignClient("user-service")</code> pour résoudre le nom complet de l&apos;auteur du message (routé via Vite proxy vers <code>:8086</code> car <code>/api/business</code> n&apos;est pas dans la Gateway).
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <SelectField label="discussionId" value={discussionId} onChange={setDiscussionId} options={discOptions} />
                  <SelectField label="messageId" value={messageId} onChange={setMessageId} options={msgOptions} />
                </div>
                <ActionBtn
                  busy={busyKey === 'S3'}
                  onClick={() => {
                    if (!messageId) return;
                    run('S3', {
                      label: 'S3: GET /api/business/messages/{messageId}/author-name',
                      method: 'GET',
                      url: `/api/business/messages/${messageId}/author-name`,
                    });
                  }}
                >
                  <Play className="h-3.5 w-3.5" /> Exécuter S3
                </ActionBtn>
              </div>
            </div>
          )}

          {/* ================= TAB 3: 3 SYNC FEIGN (MULTI-MS) ================= */}
          {tab === 'syncMulti' && (
            <div className="space-y-4">
              {/* M1 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="violet">M1 · OpenFeign 3 MS</Badge>
                    <h3 className="text-sm font-bold">audit → organization + document + user</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">GET /api/audit/access-review/organization/&#123;orgId&#125;</code>
                </div>
                <p className="text-xs text-muted">
                  3 appels <code>@FeignClient</code> en fan-out : récupère l&apos;org et ses membres, les permissions documents et les comptes utilisateurs, puis génère des alertes <code>ACCESS_REVIEW_*</code> si anomalie.
                </p>
                <SelectField label="organizationId" value={orgId} onChange={setOrgId} options={orgOptions} />
                <ActionBtn
                  busy={busyKey === 'M1'}
                  onClick={() => {
                    if (!orgId) return;
                    run('M1', {
                      label: 'M1: GET /api/audit/access-review/organization/{orgId}',
                      method: 'GET',
                      url: `/api/audit/access-review/organization/${orgId}`,
                    });
                  }}
                >
                  <Play className="h-3.5 w-3.5" /> Exécuter M1
                </ActionBtn>
              </div>

              {/* M2 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="violet">M2 · OpenFeign 2 MS</Badge>
                    <h3 className="text-sm font-bold">audit → project + task</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">GET /api/audit/governance/project/&#123;projectId&#125;</code>
                </div>
                <p className="text-xs text-muted">
                  2 appels <code>@FeignClient</code> : croise le projet et ses jalons (<code>project-service</code>) avec les tâches et affectations (<code>task-service</code>) pour produire un rapport de gouvernance.
                </p>
                <SelectField label="projectId" value={projectId} onChange={setProjectId} options={projectOptions} />
                <ActionBtn
                  busy={busyKey === 'M2'}
                  onClick={() => {
                    if (!projectId) return;
                    run('M2', {
                      label: 'M2: GET /api/audit/governance/project/{projectId}',
                      method: 'GET',
                      url: `/api/audit/governance/project/${projectId}`,
                    });
                  }}
                >
                  <Play className="h-3.5 w-3.5" /> Exécuter M2
                </ActionBtn>
              </div>

              {/* M3 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="violet">M3 · OpenFeign 2 MS</Badge>
                    <h3 className="text-sm font-bold">organization → document + user</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">GET /api/organizations/&#123;orgId&#125;/members/&#123;memberId&#125;/document-access</code>
                </div>
                <p className="text-xs text-muted">
                  2 appels <code>@FeignClient</code> : résout l&apos;identité du membre (<code>user-service</code>), puis liste ses documents et permissions (<code>document-service</code>) et calcule <code>safeToRemove</code>.
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <SelectField label="orgId" value={orgId} onChange={setOrgId} options={orgOptions} />
                  <SelectField label="memberId" value={memberId} onChange={setMemberId} options={memberOptions} />
                </div>
                <ActionBtn
                  busy={busyKey === 'M3'}
                  onClick={() => {
                    if (!orgId || !memberId) return;
                    run('M3', {
                      label: 'M3: GET /api/organizations/{orgId}/members/{memberId}/document-access',
                      method: 'GET',
                      url: `/api/organizations/${orgId}/members/${memberId}/document-access`,
                    });
                  }}
                >
                  <Play className="h-3.5 w-3.5" /> Exécuter M3
                </ActionBtn>
              </div>
            </div>
          )}

          {/* ================= TAB 4: 3 ASYNC RABBITMQ ================= */}
          {tab === 'async' && (
            <div className="space-y-4">
              {/* A1 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="amber">A1 · RabbitMQ project.closed</Badge>
                    <h3 className="text-sm font-bold">project → notification-service</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">PUT /api/projects/&#123;id&#125; (status: DONE)</code>
                </div>
                <p className="text-xs text-muted">
                  Vérifie d&apos;abord que toutes les tâches du projet sont <code>DONE</code> (<code>task-service</code>), clôture le projet, puis publie <code>project.closed</code> sur <code>nexus.exchange</code> → consommé par <code>notification-service</code>.
                </p>
                <SelectField label="projectId (à clôturer)" value={projectId} onChange={setProjectId} options={projectOptions} />
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'A1'}
                    onClick={() => {
                      if (!selectedProject) return;
                      run<LabProject>(
                        'A1',
                        {
                          label: 'A1: PUT /api/projects/{id} -> DONE',
                          method: 'PUT',
                          url: `/api/projects/${selectedProject.id}`,
                          data: {
                            name: selectedProject.name,
                            organizationId: selectedProject.organizationId,
                            description: selectedProject.description,
                            startDate: selectedProject.startDate,
                            endDate: selectedProject.endDate,
                            priority: selectedProject.priority || 'HIGH',
                            status: 'DONE',
                          },
                        },
                        (upd) => setProjects((p) => p.map((x) => (x.id === upd.id ? upd : x))),
                      );
                    }}
                  >
                    <Send className="h-3.5 w-3.5" /> Clôturer projet (publie project.closed)
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'A1chk'}
                    onClick={() =>
                      run<LabNotification[]>(
                        'A1chk',
                        { label: 'Vérifier notifications (MongoDB)', method: 'GET', url: '/api/notifications' },
                        setNotifications,
                      )
                    }
                  >
                    Vérifier notifications ({notifications.length})
                  </ActionBtn>
                </div>
              </div>

              {/* A2 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="amber">A2 · RabbitMQ partnership.suspended</Badge>
                    <h3 className="text-sm font-bold">organization → audit-service</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">PATCH /api/partnerships/&#123;id&#125;/status</code>
                </div>
                <p className="text-xs text-muted">
                  Passe un partenariat <code>ACCEPTED</code> à <code>SUSPENDED</code> → publie <code>partnership.suspended</code> → consommé par <code>audit-service</code> (<code>audit.organization.queue</code>) qui insère un <code>AuditEvent</code>.
                </p>
                <SelectField label="partnershipId (doit être ACCEPTED)" value={partnershipId} onChange={setPartnershipId} options={partnershipOptions} />
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'A2'}
                    onClick={() => {
                      if (!partnershipId) return;
                      run<LabPartnership>(
                        'A2',
                        {
                          label: 'A2: PATCH /api/partnerships/{id}/status -> SUSPENDED',
                          method: 'PATCH',
                          url: `/api/partnerships/${partnershipId}/status`,
                          data: { status: 'SUSPENDED' },
                        },
                        (upd) => setPartnerships((p) => p.map((x) => (x.id === upd.id ? upd : x))),
                      );
                    }}
                  >
                    <Send className="h-3.5 w-3.5" /> Suspendre (attendu: {selectedPartnership?.status === 'ACCEPTED' ? 'OK' : 'passer ACCEPTED d\'abord'})
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'A2react'}
                    onClick={() => {
                      if (!partnershipId) return;
                      run<LabPartnership>(
                        'A2react',
                        {
                          label: 'Réactiver -> ACCEPTED',
                          method: 'PATCH',
                          url: `/api/partnerships/${partnershipId}/status`,
                          data: { status: 'ACCEPTED' },
                        },
                        (upd) => setPartnerships((p) => p.map((x) => (x.id === upd.id ? upd : x))),
                      );
                    }}
                  >
                    Réactiver / Accepter
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'A2chk'}
                    onClick={() =>
                      run<LabAuditEvent[]>(
                        'A2chk',
                        { label: 'Vérifier audit events (MySQL)', method: 'GET', url: '/api/audit/events' },
                        setAuditEvents,
                      )
                    }
                  >
                    Vérifier audit ({auditEvents.length})
                  </ActionBtn>
                </div>
              </div>

              {/* A3 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="amber">A3 · RabbitMQ alert.detected</Badge>
                    <h3 className="text-sm font-bold">budget → notification-service</h3>
                  </div>
                  <code className="rounded bg-tint px-2 py-0.5 text-xs">PUT /expenses/&#123;id&#125;/approve?approver_id=...</code>
                </div>
                <p className="text-xs text-muted">
                  Vérifie via <code>project-service</code> que l&apos;approbateur est <code>CHEF_PROJET</code>/<code>PROJECT_MANAGER</code>. Si le total consommé atteint ≥ 80% ou 100%, crée une alerte et publie <code>alert.detected</code> → consommé par <code>notification-service</code>.
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <SelectField label="Budget" value={budgetId} onChange={setBudgetId} options={budgetOptions} />
                  <SelectField label="Dépense (PENDING)" value={expenseId} onChange={setExpenseId} options={expenseOptions} />
                  <SelectField label="Approbateur (CHEF_PROJET)" value={userId} onChange={setUserId} options={userOptions} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    busy={busyKey === 'A3'}
                    onClick={() => {
                      if (!expenseId || !userId) return;
                      run<LabExpense>(
                        'A3',
                        {
                          label: 'A3: PUT /expenses/{id}/approve',
                          method: 'PUT',
                          url: `/expenses/${expenseId}/approve`,
                          params: { approver_id: userId },
                        },
                        (upd) => setExpenses((p) => p.map((x) => (x.id === upd.id ? upd : x))),
                      );
                    }}
                  >
                    <Send className="h-3.5 w-3.5" /> Approuver dépense (déclenche alert.detected)
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'A3al'}
                    onClick={() =>
                      run<LabAlert[]>('A3al', { label: 'GET /alerts/', method: 'GET', url: '/alerts/' }, setAlerts)
                    }
                  >
                    Alertes budget ({alerts.length})
                  </ActionBtn>
                  <ActionBtn
                    variant="secondary"
                    busy={busyKey === 'A3notif'}
                    onClick={() =>
                      run<LabNotification[]>(
                        'A3notif',
                        { label: 'GET /api/notifications', method: 'GET', url: '/api/notifications' },
                        setNotifications,
                      )
                    }
                  >
                    Notifications ({notifications.length})
                  </ActionBtn>
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Right column: live HTTP inspector + history */}
        <div className="space-y-4 xl:col-span-5">
          <div className="sticky top-28 space-y-4">
            <section className="rounded-2xl border border-line bg-sidebar p-4 text-slate-100 shadow-elevated">
              <div className="mb-3 flex items-center justify-between border-b border-white/10 pb-2.5">
                <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-slate-300">
                  <Activity className="h-4 w-4 text-blue-400" />
                  Inspecteur HTTP en direct
                </div>
                {selectedLog && (
                  <div className="flex items-center gap-2 text-xs">
                    {selectedLog.ok ? (
                      <span className="inline-flex items-center gap-1 font-semibold text-emerald-400">
                        <CheckCircle2 className="h-3.5 w-3.5" /> {selectedLog.status}
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 font-semibold text-rose-400">
                        <XCircle className="h-3.5 w-3.5" /> {selectedLog.status || 'ERR'}
                      </span>
                    )}
                    <span className="text-slate-400">{selectedLog.durationMs} ms</span>
                  </div>
                )}
              </div>

              {selectedLog ? (
                <div className="space-y-3 text-xs">
                  <div>
                    <div className="font-semibold text-white">{selectedLog.label}</div>
                    <div className="mt-1 break-all rounded bg-white/5 px-2.5 py-1.5 font-mono text-[11px] text-blue-300">
                      {selectedLog.method} {selectedLog.url}
                    </div>
                  </div>
                  {selectedLog.requestBody !== undefined && (
                    <div>
                      <div className="mb-1 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
                        Request Body
                      </div>
                      <pre className="max-h-36 overflow-auto rounded bg-black/30 p-2.5 font-mono text-[11px] text-amber-200">
                        {JSON.stringify(selectedLog.requestBody, null, 2)}
                      </pre>
                    </div>
                  )}
                  {selectedLog.error && (
                    <div className="rounded border border-rose-500/40 bg-rose-500/15 p-2.5 text-[11px] text-rose-200">
                      {selectedLog.error}
                    </div>
                  )}
                  <div>
                    <div className="mb-1 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
                      Response Body
                    </div>
                    <pre className="max-h-80 overflow-auto rounded bg-black/30 p-2.5 font-mono text-[11px] text-emerald-200">
                      {selectedLog.data === null || selectedLog.data === ''
                        ? '(vide / 204 No Content)'
                        : typeof selectedLog.data === 'string'
                          ? selectedLog.data
                          : JSON.stringify(selectedLog.data, null, 2)}
                    </pre>
                  </div>
                </div>
              ) : (
                <p className="py-10 text-center text-xs text-slate-400">
                  Lance une requête CRUD ou l&apos;une des 9 API pour voir la réponse réelle ici.
                </p>
              )}
            </section>

            {/* History */}
            <section className="rounded-2xl border border-line bg-surface p-4 shadow-card">
              <div className="mb-2 flex items-center justify-between">
                <h3 className="text-xs font-bold uppercase tracking-wider text-muted">
                  Historique ({history.length})
                </h3>
                {history.length > 0 && (
                  <button
                    type="button"
                    onClick={() => {
                      setHistory([]);
                      setSelectedLog(null);
                    }}
                    className="text-[11px] font-semibold text-muted hover:text-ink"
                  >
                    Vider
                  </button>
                )}
              </div>
              <div className="max-h-56 space-y-1.5 overflow-auto">
                {history.length === 0 ? (
                  <p className="text-xs text-muted">Aucun appel effectué.</p>
                ) : (
                  history.map((item, idx) => (
                    <button
                      key={`${item.timestamp}-${idx}`}
                      type="button"
                      onClick={() => setSelectedLog(item)}
                      className={`flex w-full items-center justify-between gap-2 rounded-lg border px-2.5 py-1.5 text-left text-[11px] transition-colors ${
                        selectedLog === item
                          ? 'border-accent bg-accent-soft'
                          : 'border-line bg-canvas/50 hover:bg-tint'
                      }`}
                    >
                      <span className="truncate font-medium text-ink">
                        <span className="mr-1.5 font-mono font-bold text-accent">{item.method}</span>
                        {item.label}
                      </span>
                      <span
                        className={`shrink-0 font-mono font-semibold ${
                          item.ok ? 'text-emerald-600' : 'text-rose-600'
                        }`}
                      >
                        {item.status || 'ERR'}
                      </span>
                    </button>
                  ))
                )}
              </div>
            </section>
          </div>
        </div>
      </div>
    </div>
  );
}
