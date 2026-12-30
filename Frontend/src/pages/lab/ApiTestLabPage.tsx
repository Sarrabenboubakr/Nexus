import { useCallback, useEffect, useState, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import {
  Activity,
  ArrowLeft,
  ArrowRight,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronRight,
  Copy,
  Database,
  GitBranch,
  History,
  KeyRound,
  Layers,
  Loader2,
  Lock,
  LogOut,
  Play,
  RefreshCw,
  Send,
  ShieldAlert,
  ShieldCheck,
  Terminal,
  Trash2,
  XCircle,
} from 'lucide-react';
import {
  buildCurlCommand,
  buildSessionFromToken,
  callLabApi,
  getStoredToken,
  loginKeycloak,
  setStoredToken,
  type KeycloakSession,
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

type TabKey = 'auth' | 'crud' | 'sync1' | 'syncMulti' | 'async';
type InspectorTab = 'response' | 'request' | 'history';

const METHOD_STYLES: Record<string, string> = {
  GET: 'bg-sky-50 text-sky-700 border-sky-200',
  POST: 'bg-emerald-50 text-emerald-700 border-emerald-200',
  PUT: 'bg-amber-50 text-amber-700 border-amber-200',
  PATCH: 'bg-orange-50 text-orange-700 border-orange-200',
  DELETE: 'bg-rose-50 text-rose-700 border-rose-200',
};

function MethodPill({ method }: { method: string }) {
  const m = method.toUpperCase();
  return (
    <span
      className={`inline-flex shrink-0 items-center rounded-md border px-1.5 py-0.5 font-mono text-[10px] font-bold tracking-wide ${METHOD_STYLES[m] ?? 'bg-slate-100 text-slate-700 border-slate-200'}`}
    >
      {m}
    </span>
  );
}

function Badge({
  children,
  tone = 'slate',
}: {
  children: ReactNode;
  tone?: 'blue' | 'emerald' | 'amber' | 'rose' | 'violet' | 'slate';
}) {
  const styles: Record<string, string> = {
    blue: 'bg-blue-50 text-blue-700 border-blue-200',
    emerald: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    amber: 'bg-amber-50 text-amber-700 border-amber-200',
    rose: 'bg-rose-50 text-rose-700 border-rose-200',
    violet: 'bg-violet-50 text-violet-700 border-violet-200',
    slate: 'bg-slate-100 text-slate-700 border-slate-200',
  };
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-md border px-2 py-0.5 text-[11px] font-semibold ${styles[tone]}`}
    >
      {children}
    </span>
  );
}

function FlowPill({
  from,
  via,
  to,
  tone = 'blue',
}: {
  from: string;
  via: string;
  to: string[];
  tone?: 'blue' | 'violet' | 'amber';
}) {
  const viaCls = {
    blue: 'bg-blue-50 text-blue-700 border-blue-200',
    violet: 'bg-violet-50 text-violet-700 border-violet-200',
    amber: 'bg-amber-50 text-amber-700 border-amber-200',
  }[tone];
  return (
    <div className="flex flex-wrap items-center gap-1.5 rounded-lg bg-canvas px-2.5 py-1.5 text-[11px]">
      <span className="font-mono font-semibold text-ink">{from}</span>
      <ArrowRight className="h-3 w-3 text-muted" />
      <span className={`rounded border px-1.5 py-0.5 font-mono text-[10px] font-semibold ${viaCls}`}>
        {via}
      </span>
      <ArrowRight className="h-3 w-3 text-muted" />
      <div className="flex flex-wrap items-center gap-1">
        {to.map((target) => (
          <span
            key={target}
            className="rounded border border-line bg-surface px-1.5 py-0.5 font-mono font-semibold text-ink"
          >
            {target}
          </span>
        ))}
      </div>
    </div>
  );
}

function StatusChip({ result }: { result?: LabCallResult }) {
  if (!result) return null;
  return (
    <span
      className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 font-mono text-[10px] font-bold ${
        result.ok
          ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
          : 'border-rose-200 bg-rose-50 text-rose-700'
      }`}
    >
      {result.ok ? <CheckCircle2 className="h-3 w-3" /> : <XCircle className="h-3 w-3" />}
      {result.status || 'ERR'} · {result.durationMs}ms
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
      <span className="text-[11px] font-semibold text-muted">{label}</span>
      <input
        type={type}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="w-full rounded-lg border border-line bg-surface px-3 py-1.5 text-sm text-ink transition-colors focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/15"
      />
    </label>
  );
}

function SelectField({
  label,
  value,
  onChange,
  options,
  emptyLabel = '-- Sélectionner --',
}: {
  label: string;
  value: string;
  onChange: (v: string) => void;
  options: Array<{ value: string; label: string }>;
  emptyLabel?: string;
}) {
  return (
    <label className="block space-y-1">
      <span className="text-[11px] font-semibold text-muted">{label}</span>
      <select
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="w-full rounded-lg border border-line bg-surface px-2.5 py-1.5 text-sm text-ink transition-colors focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/15"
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
  size = 'md',
}: {
  children: ReactNode;
  onClick: () => void;
  busy?: boolean;
  variant?: 'primary' | 'secondary' | 'danger' | 'emerald' | 'dark';
  size?: 'sm' | 'md';
}) {
  const cls: Record<string, string> = {
    primary: 'bg-accent text-white hover:bg-accent-hover shadow-sm',
    secondary: 'bg-surface text-ink border border-line hover:bg-tint',
    danger: 'bg-rose-600 text-white hover:bg-rose-700',
    emerald: 'bg-emerald-600 text-white hover:bg-emerald-700',
    dark: 'bg-ink text-white hover:bg-slate-800',
  };
  const sz = size === 'sm' ? 'px-2.5 py-1.5 text-[11px]' : 'px-3.5 py-2 text-xs';
  return (
    <button
      type="button"
      disabled={busy}
      onClick={onClick}
      className={`inline-flex items-center justify-center gap-1.5 rounded-lg font-semibold transition-all disabled:opacity-55 ${sz} ${cls[variant]}`}
    >
      {busy ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : null}
      {children}
    </button>
  );
}

function AccordionCard({
  title,
  subtitle,
  badge,
  count,
  open,
  onToggle,
  children,
}: {
  title: string;
  subtitle: string;
  badge: string;
  count?: number;
  open: boolean;
  onToggle: () => void;
  children: ReactNode;
}) {
  return (
    <div className="overflow-hidden rounded-2xl border border-line bg-surface shadow-card transition-shadow hover:shadow-md">
      <button
        type="button"
        onClick={onToggle}
        className="flex w-full items-center justify-between gap-3 px-4 py-3.5 text-left transition-colors hover:bg-canvas/70"
      >
        <div className="min-w-0">
          <div className="flex flex-wrap items-center gap-2">
            <h3 className="text-sm font-bold text-ink">{title}</h3>
            <Badge tone="blue">{badge}</Badge>
            {count !== undefined && (
              <span className="rounded-full bg-tint px-2 py-0.5 text-[10px] font-bold text-muted">
                {count}
              </span>
            )}
          </div>
          <p className="mt-0.5 truncate text-[11px] text-muted">{subtitle}</p>
        </div>
        {open ? (
          <ChevronDown className="h-4 w-4 shrink-0 text-muted" />
        ) : (
          <ChevronRight className="h-4 w-4 shrink-0 text-muted" />
        )}
      </button>
      {open && <div className="space-y-3 border-t border-line bg-canvas/30 p-4">{children}</div>}
    </div>
  );
}

export function ApiTestLabPage() {
  const [tab, setTab] = useState<TabKey>('auth');
  const [inspectorTab, setInspectorTab] = useState<InspectorTab>('response');
  const [busyKey, setBusyKey] = useState<string | null>(null);
  const [history, setHistory] = useState<LabCallResult[]>([]);
  const [cardResults, setCardResults] = useState<Record<string, LabCallResult>>({});
  const [selectedLog, setSelectedLog] = useState<LabCallResult | null>(null);
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const [showContext, setShowContext] = useState(true);
  const [openCrud, setOpenCrud] = useState<Record<string, boolean>>({
    user: true,
    org: false,
    project: false,
    doc: false,
    collab: false,
    budget: false,
  });

  // Keycloak session state
  const [session, setSession] = useState<KeycloakSession | null>(() => {
    const saved = getStoredToken();
    return saved ? buildSessionFromToken(saved) : null;
  });
  const [authError, setAuthError] = useState<string | null>(null);
  const [customUser, setCustomUser] = useState('sami');
  const [customPass, setCustomPass] = useState('password');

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

  // Active IDs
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

  // Quick CRUD inputs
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

  const copyText = useCallback((id: string, text: string) => {
    navigator.clipboard?.writeText(text).then(() => {
      setCopiedId(id);
      setTimeout(() => setCopiedId((prev) => (prev === id ? null : prev)), 1500);
    });
  }, []);

  const pushLog = useCallback((result: LabCallResult) => {
    setSelectedLog(result);
    setInspectorTab('response');
    setHistory((prev) => [result, ...prev].slice(0, 30));
    if (result.cardKey) {
      setCardResults((prev) => ({ ...prev, [result.cardKey!]: result }));
    }
  }, []);

  const run = useCallback(
    async <T,>(
      key: string,
      options: {
        cardKey?: string;
        label: string;
        method: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
        url: string;
        data?: unknown;
        params?: Record<string, string | number | boolean | undefined>;
        token?: string | null;
        authMode?: string;
      },
      onSuccess?: (data: T) => void,
    ) => {
      setBusyKey(key);
      const res = await callLabApi<T>({ ...options, cardKey: options.cardKey ?? key });
      pushLog(res);
      if (res.ok && onSuccess) {
        onSuccess(res.data as T);
      }
      setBusyKey(null);
      return res;
    },
    [pushLog],
  );

  const handleLogin = useCallback(
    async (username: string, password: string, busyId: string) => {
      setBusyKey(busyId);
      setAuthError(null);
      const res = await loginKeycloak(username, password);
      if (res.ok && res.session) {
        setStoredToken(res.session.token);
        setSession(res.session);
      } else {
        setAuthError(res.error ?? 'Échec de connexion Keycloak.');
      }
      setBusyKey(null);
    },
    [],
  );

  const handleLogout = useCallback(() => {
    setStoredToken(null);
    setSession(null);
    setAuthError(null);
  }, []);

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
      user: u.ok,
      organization: o.ok,
      project: pr.ok,
      task: t.ok,
      document: d.ok,
      collaboration: di.ok,
      budget: b.ok,
      audit: au.ok,
      notification: n.ok,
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
  }, [orgId, session?.token]);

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
  }, [projectId, session?.token]);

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
  }, [discussionId, session?.token]);

  useEffect(() => {
    refreshAll();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const onlineCount = Object.values(serviceStatus).filter(Boolean).length;
  const totalServices = Object.keys(serviceStatus).length || 9;
  const isAdmin = session?.roles.includes('ADMIN') ?? false;

  const userOptions = users.map((u) => ({
    value: u.id,
    label: `${u.firstName} ${u.lastName} (${u.id.slice(0, 8)}…)`,
  }));
  const orgOptions = orgs.map((o) => ({
    value: o.id,
    label: `${o.name} [${o.status ?? 'ACTIVE'}]`,
  }));
  const memberOptions = members.map((m) => ({
    value: m.id,
    label: `${m.jobTitle ?? 'Membre'} · ${m.userId.slice(0, 8)}…`,
  }));
  const partnershipOptions = partnerships.map((p) => ({
    value: p.id,
    label: `[${p.status}] ${p.id.slice(0, 8)}…`,
  }));
  const projectOptions = projects.map((p) => ({
    value: p.id,
    label: `${p.name} [${p.status ?? 'OPEN'}]`,
  }));
  const docOptions = documents.map((d) => ({
    value: d.id,
    label: `${d.name} (${d.id.slice(0, 8)}…)`,
  }));
  const discOptions = discussions.map((d) => ({
    value: d.id,
    label: `${d.titre} (${d.id.slice(0, 8)}…)`,
  }));
  const msgOptions = messages.map((m) => ({
    value: m.id,
    label: `${m.content.slice(0, 32)} (${m.id.slice(0, 8)}…)`,
  }));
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

  const navItems: Array<{
    key: TabKey;
    label: string;
    desc: string;
    icon: typeof KeyRound;
    count: string;
  }> = [
    { key: 'auth', label: 'Auth & Keycloak', desc: 'Jetons & RBAC', icon: KeyRound, count: session ? (isAdmin ? 'ADMIN' : 'USER') : 'OFF' },
    { key: 'crud', label: 'Données & CRUD', desc: 'Préparer les IDs', icon: Database, count: `${users.length + orgs.length + projects.length}` },
    { key: 'sync1', label: 'Sync Feign (1 MS)', desc: 'S1 · S2 · S3', icon: GitBranch, count: '3' },
    { key: 'syncMulti', label: 'Sync Multi-MS', desc: 'M1 · M2 · M3', icon: Layers, count: '3' },
    { key: 'async', label: 'Async RabbitMQ', desc: 'A1 · A2 · A3', icon: Send, count: '3' },
  ];

  const toggleCrud = (k: string) => setOpenCrud((p) => ({ ...p, [k]: !p[k] }));

  return (
    <div className="min-h-screen bg-canvas text-ink">
      {/* ==================== TOP HEADER ==================== */}
      <header className="sticky top-0 z-30 border-b border-line bg-surface/95 backdrop-blur-md">
        <div className="mx-auto flex max-w-[1600px] flex-wrap items-center justify-between gap-3 px-4 py-2.5 lg:px-6">
          {/* Brand + Back */}
          <div className="flex items-center gap-3">
            <Link
              to="/"
              className="inline-flex items-center gap-1.5 rounded-lg border border-line bg-surface px-2.5 py-1.5 text-xs font-semibold text-muted transition-colors hover:bg-tint hover:text-ink"
            >
              <ArrowLeft className="h-3.5 w-3.5" />
              Accueil
            </Link>
            <div>
              <h1 className="flex items-center gap-2 text-sm font-extrabold tracking-tight text-ink sm:text-base">
                NEXUS API Workbench
                <span className="rounded-full bg-accent-soft px-2 py-0.5 text-[10px] font-bold text-accent">
                  Live
                </span>
              </h1>
              <p className="hidden text-[11px] text-muted sm:block">
                Gateway <code className="text-ink">:8090</code> · Keycloak{' '}
                <code className="text-ink">:8180</code> · Collab Business{' '}
                <code className="text-ink">:8086</code>
              </p>
            </div>
          </div>

          {/* Right Controls: Quick Auth Switcher + Refresh */}
          <div className="flex flex-wrap items-center gap-2">
            {/* Compact Keycloak role switcher */}
            <div className="flex items-center gap-1 rounded-xl border border-line bg-canvas p-1">
              <button
                type="button"
                onClick={handleLogout}
                className={`rounded-lg px-2.5 py-1 text-[11px] font-semibold transition-all ${
                  !session
                    ? 'bg-slate-800 text-white shadow-sm'
                    : 'text-muted hover:text-ink'
                }`}
              >
                Anonyme
              </button>
              <button
                type="button"
                disabled={busyKey === 'kcSami'}
                onClick={() => handleLogin('sami', 'password', 'kcSami')}
                className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[11px] font-semibold transition-all ${
                  session?.username === 'sami'
                    ? 'bg-blue-600 text-white shadow-sm'
                    : 'text-muted hover:text-ink'
                }`}
              >
                {busyKey === 'kcSami' && <Loader2 className="h-3 w-3 animate-spin" />}
                sami (USER)
              </button>
              <button
                type="button"
                disabled={busyKey === 'kcAdmin'}
                onClick={() => handleLogin('admin', 'admin', 'kcAdmin')}
                className={`inline-flex items-center gap-1 rounded-lg px-2.5 py-1 text-[11px] font-semibold transition-all ${
                  session?.username === 'admin'
                    ? 'bg-emerald-600 text-white shadow-sm'
                    : 'text-muted hover:text-ink'
                }`}
              >
                {busyKey === 'kcAdmin' && <Loader2 className="h-3 w-3 animate-spin" />}
                admin (ADMIN)
              </button>
            </div>

            <ActionBtn
              onClick={refreshAll}
              busy={busyKey === 'refreshAll'}
              variant="secondary"
              size="sm"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              <span className="hidden sm:inline">Rafraîchir</span>
              <span
                className={`rounded-full px-1.5 py-0.5 text-[10px] font-bold ${
                  onlineCount === totalServices
                    ? 'bg-emerald-100 text-emerald-700'
                    : onlineCount > 0
                      ? 'bg-amber-100 text-amber-700'
                      : 'bg-rose-100 text-rose-700'
                }`}
              >
                {onlineCount}/{totalServices}
              </span>
            </ActionBtn>
          </div>
        </div>

        {/* Service Health Strip */}
        <div className="border-t border-line/70 bg-canvas/80 px-4 py-1.5 lg:px-6">
          <div className="mx-auto flex max-w-[1600px] items-center gap-1.5 overflow-x-auto text-[11px]">
            <span className="shrink-0 font-semibold text-muted">Services :</span>
            {Object.entries(serviceStatus).map(([name, ok]) => (
              <span
                key={name}
                className={`inline-flex shrink-0 items-center gap-1 rounded-full border px-2 py-0.5 font-medium ${
                  ok
                    ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                    : 'border-rose-200 bg-rose-50 text-rose-700'
                }`}
              >
                <span className={`h-1.5 w-1.5 rounded-full ${ok ? 'bg-emerald-500' : 'bg-rose-500'}`} />
                {name}
              </span>
            ))}
            {Object.keys(serviceStatus).length === 0 && (
              <span className="text-muted">Vérification en cours...</span>
            )}
          </div>
        </div>
      </header>

      {/* ==================== MAIN 3-COLUMN WORKSPACE ==================== */}
      <div className="mx-auto grid max-w-[1600px] grid-cols-1 gap-5 px-4 py-5 lg:grid-cols-12 lg:px-6">
        {/* ---------- LEFT NAV RAIL ---------- */}
        <aside className="lg:col-span-2">
          <nav className="sticky top-[106px] flex flex-row gap-1.5 overflow-x-auto pb-1 lg:flex-col lg:overflow-visible">
            {navItems.map((item) => {
              const Icon = item.icon;
              const active = tab === item.key;
              return (
                <button
                  key={item.key}
                  type="button"
                  onClick={() => setTab(item.key)}
                  className={`flex min-w-[148px] shrink-0 items-center justify-between gap-2 rounded-xl border px-3 py-2.5 text-left transition-all lg:min-w-0 ${
                    active
                      ? 'border-accent bg-accent text-white shadow-sm'
                      : 'border-line bg-surface text-ink hover:bg-tint'
                  }`}
                >
                  <div className="flex items-center gap-2.5 min-w-0">
                    <Icon className={`h-4 w-4 shrink-0 ${active ? 'text-white' : 'text-accent'}`} />
                    <div className="min-w-0">
                      <div className="truncate text-xs font-bold">{item.label}</div>
                      <div
                        className={`truncate text-[10px] ${active ? 'text-blue-100' : 'text-muted'}`}
                      >
                        {item.desc}
                      </div>
                    </div>
                  </div>
                  <span
                    className={`shrink-0 rounded-md px-1.5 py-0.5 font-mono text-[10px] font-bold ${
                      active ? 'bg-white/20 text-white' : 'bg-tint text-muted'
                    }`}
                  >
                    {item.count}
                  </span>
                </button>
              );
            })}

            {/* Session status card */}
            <div className="mt-2 hidden rounded-xl border border-line bg-surface p-3 lg:block">
              <div className="flex items-center gap-1.5 text-[11px] font-bold text-ink">
                {session ? (
                  isAdmin ? (
                    <ShieldCheck className="h-4 w-4 text-emerald-600" />
                  ) : (
                    <Lock className="h-4 w-4 text-blue-600" />
                  )
                ) : (
                  <ShieldAlert className="h-4 w-4 text-rose-500" />
                )}
                Session active
              </div>
              {session ? (
                <div className="mt-2 space-y-1.5 text-[11px]">
                  <div className="font-mono font-semibold text-ink">{session.username}</div>
                  <div className="flex flex-wrap gap-1">
                    {session.roles.map((r) => (
                      <Badge key={r} tone={r === 'ADMIN' ? 'emerald' : 'blue'}>
                        ROLE_{r}
                      </Badge>
                    ))}
                  </div>
                  <button
                    type="button"
                    onClick={() => copyText('nav-token', session.token)}
                    className="mt-1 inline-flex w-full items-center justify-center gap-1 rounded-lg border border-line bg-canvas px-2 py-1 text-[10px] font-semibold text-muted hover:text-ink"
                  >
                    {copiedId === 'nav-token' ? (
                      <>
                        <Check className="h-3 w-3 text-emerald-600" /> Token copié !
                      </>
                    ) : (
                      <>
                        <Copy className="h-3 w-3" /> Copier Bearer Token
                      </>
                    )}
                  </button>
                </div>
              ) : (
                <p className="mt-1.5 text-[11px] leading-snug text-muted">
                  Aucun JWT attaché. Les routes protégées retourneront <b>401</b>.
                </p>
              )}
            </div>
          </nav>
        </aside>

        {/* ---------- CENTER WORKSPACE ---------- */}
        <main className="space-y-4 lg:col-span-6">
          {/* Collapsible Context Bar */}
          {tab !== 'auth' && (
            <section className="overflow-hidden rounded-2xl border border-line bg-surface shadow-card">
              <button
                type="button"
                onClick={() => setShowContext((s) => !s)}
                className="flex w-full items-center justify-between px-4 py-2.5 text-left hover:bg-canvas/70"
              >
                <div className="flex items-center gap-2">
                  <span className="text-xs font-bold uppercase tracking-wider text-muted">
                    Contexte actif (IDs partagés)
                  </span>
                  <span className="rounded-full bg-tint px-2 py-0.5 text-[10px] font-semibold text-muted">
                    {orgs.length} orgs · {projects.length} projets · {budgets.length} budgets
                  </span>
                </div>
                {showContext ? (
                  <ChevronDown className="h-4 w-4 text-muted" />
                ) : (
                  <ChevronRight className="h-4 w-4 text-muted" />
                )}
              </button>
              {showContext && (
                <div className="grid grid-cols-1 gap-2.5 border-t border-line bg-canvas/30 p-3.5 sm:grid-cols-2 lg:grid-cols-3">
                  <SelectField label="User" value={userId} onChange={setUserId} options={userOptions} />
                  <SelectField label="Organization" value={orgId} onChange={setOrgId} options={orgOptions} />
                  <SelectField label="Member (org)" value={memberId} onChange={setMemberId} options={memberOptions} />
                  <SelectField label="Project" value={projectId} onChange={setProjectId} options={projectOptions} />
                  <SelectField label="Document" value={documentId} onChange={setDocumentId} options={docOptions} />
                  <SelectField label="Budget" value={budgetId} onChange={setBudgetId} options={budgetOptions} />
                </div>
              )}
            </section>
          )}

          {/* ================= TAB: AUTH & KEYCLOAK ================= */}
          {tab === 'auth' && (
            <div className="space-y-4 animate-fade-in">
              <div className="rounded-2xl border border-line bg-surface p-5 shadow-card space-y-4">
                <div className="flex flex-wrap items-start justify-between gap-2">
                  <div>
                    <h2 className="text-base font-extrabold text-ink">
                      Authentification Keycloak (Realm <code>nexus</code>)
                    </h2>
                    <p className="mt-0.5 text-xs text-muted">
                      Récupère un vrai JWT depuis <code>http://localhost:8180/realms/nexus</code> et
                      l&apos;attache automatiquement en <code>Authorization: Bearer</code> sur tout le
                      frontend.
                    </p>
                  </div>
                  <Badge tone={session ? (isAdmin ? 'emerald' : 'blue') : 'rose'}>
                    {session ? `Connecté : ${session.username}` : 'Non authentifié'}
                  </Badge>
                </div>

                {authError && (
                  <div className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-xs text-rose-700">
                    {authError}
                  </div>
                )}

                <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-3">
                  <button
                    type="button"
                    disabled={busyKey === 'kcSamiCard'}
                    onClick={() => handleLogin('sami', 'password', 'kcSamiCard')}
                    className="flex flex-col items-start rounded-xl border border-blue-200 bg-blue-50/60 p-3 text-left transition-all hover:bg-blue-50"
                  >
                    <span className="text-xs font-bold text-blue-800">sami / password</span>
                    <span className="mt-0.5 text-[11px] text-blue-600">Rôle : USER (GET/POST/PUT)</span>
                  </button>
                  <button
                    type="button"
                    disabled={busyKey === 'kcAdminCard'}
                    onClick={() => handleLogin('admin', 'admin', 'kcAdminCard')}
                    className="flex flex-col items-start rounded-xl border border-emerald-200 bg-emerald-50/60 p-3 text-left transition-all hover:bg-emerald-50"
                  >
                    <span className="text-xs font-bold text-emerald-800">admin / admin</span>
                    <span className="mt-0.5 text-[11px] text-emerald-600">Rôles : USER + ADMIN (+DELETE)</span>
                  </button>
                  <button
                    type="button"
                    onClick={handleLogout}
                    className="flex flex-col items-start rounded-xl border border-line bg-canvas p-3 text-left transition-all hover:bg-tint"
                  >
                    <span className="flex items-center gap-1 text-xs font-bold text-ink">
                      <LogOut className="h-3.5 w-3.5" /> Déconnecter
                    </span>
                    <span className="mt-0.5 text-[11px] text-muted">Tester l&apos;accès 401</span>
                  </button>
                </div>

                {/* Custom login */}
                <div className="grid grid-cols-1 gap-2 border-t border-line pt-3 sm:grid-cols-3 sm:items-end">
                  <InputField label="Username" value={customUser} onChange={setCustomUser} />
                  <InputField label="Password" type="password" value={customPass} onChange={setCustomPass} />
                  <ActionBtn
                    busy={busyKey === 'kcCustom'}
                    onClick={() => handleLogin(customUser, customPass, 'kcCustom')}
                  >
                    <KeyRound className="h-3.5 w-3.5" />
                    Obtenir JWT
                  </ActionBtn>
                </div>
              </div>

              {/* 4 TP Validation Tests */}
              <div className="rounded-2xl border border-line bg-surface p-5 shadow-card space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold text-ink">
                    Validation des droits (4 tests du TP)
                  </h3>
                  <Badge tone="slate">RBAC</Badge>
                </div>
                <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
                  <div className="rounded-xl border border-line bg-canvas/50 p-3 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-1.5">
                        <MethodPill method="GET" />
                        <span className="text-xs font-bold">1. Sans token</span>
                      </div>
                      <StatusChip result={cardResults.rbac1} />
                    </div>
                    <p className="text-[11px] text-muted">
                      Attendu : <b className="text-ink">401 Unauthorized</b>
                    </p>
                    <ActionBtn
                      size="sm"
                      variant="secondary"
                      busy={busyKey === 'rbac1'}
                      onClick={() =>
                        run('rbac1', {
                          label: 'RBAC 1 : GET /api/projects (sans jeton)',
                          method: 'GET',
                          url: '/api/projects',
                          token: null,
                          authMode: 'Anonyme',
                        })
                      }
                    >
                      <Play className="h-3 w-3" /> Tester 401
                    </ActionBtn>
                  </div>

                  <div className="rounded-xl border border-line bg-canvas/50 p-3 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-1.5">
                        <MethodPill method="GET" />
                        <span className="text-xs font-bold">2. Token actif</span>
                      </div>
                      <StatusChip result={cardResults.rbac2} />
                    </div>
                    <p className="text-[11px] text-muted">
                      Attendu : <b className="text-ink">200 OK</b> (sami ou admin)
                    </p>
                    <ActionBtn
                      size="sm"
                      busy={busyKey === 'rbac2'}
                      onClick={() =>
                        run('rbac2', {
                          label: 'RBAC 2 : GET /api/projects (token actif)',
                          method: 'GET',
                          url: '/api/projects',
                        })
                      }
                    >
                      <Play className="h-3 w-3" /> Tester 200
                    </ActionBtn>
                  </div>

                  <div className="rounded-xl border border-line bg-canvas/50 p-3 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-1.5">
                        <MethodPill method="DELETE" />
                        <span className="text-xs font-bold">3. DELETE en USER</span>
                      </div>
                      <StatusChip result={cardResults.rbac3} />
                    </div>
                    <p className="text-[11px] text-muted">
                      Attendu : <b className="text-ink">403 Forbidden</b>
                    </p>
                    <ActionBtn
                      size="sm"
                      variant="secondary"
                      busy={busyKey === 'rbac3'}
                      onClick={async () => {
                        setBusyKey('rbac3');
                        const tok = await loginKeycloak('sami', 'password');
                        if (!tok.ok || !tok.session) {
                          setAuthError(tok.error ?? 'Keycloak indisponible');
                          setBusyKey(null);
                          return;
                        }
                        await run('rbac3', {
                          label: 'RBAC 3 : DELETE projet (sami USER)',
                          method: 'DELETE',
                          url: '/api/projects/00000000-0000-0000-0000-000000000000',
                          token: tok.session.token,
                          authMode: 'sami (USER)',
                        });
                      }}
                    >
                      <Play className="h-3 w-3" /> Tester 403
                    </ActionBtn>
                  </div>

                  <div className="rounded-xl border border-line bg-canvas/50 p-3 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <div className="flex items-center gap-1.5">
                        <MethodPill method="DELETE" />
                        <span className="text-xs font-bold">4. DELETE en ADMIN</span>
                      </div>
                      <StatusChip result={cardResults.rbac4} />
                    </div>
                    <p className="text-[11px] text-muted">
                      Attendu : <b className="text-ink">204</b> (ou <b>404</b>, jamais 403)
                    </p>
                    <ActionBtn
                      size="sm"
                      variant="emerald"
                      busy={busyKey === 'rbac4'}
                      onClick={async () => {
                        setBusyKey('rbac4');
                        const tok = await loginKeycloak('admin', 'admin');
                        if (!tok.ok || !tok.session) {
                          setAuthError(tok.error ?? 'Keycloak indisponible');
                          setBusyKey(null);
                          return;
                        }
                        const target = projectId || '00000000-0000-0000-0000-000000000000';
                        await run('rbac4', {
                          label: 'RBAC 4 : DELETE projet (admin ADMIN)',
                          method: 'DELETE',
                          url: `/api/projects/${target}`,
                          token: tok.session.token,
                          authMode: 'admin (ADMIN)',
                        });
                      }}
                    >
                      <Play className="h-3 w-3" /> Tester ADMIN
                    </ActionBtn>
                  </div>
                </div>
              </div>

              {/* Decoded JWT Inspector */}
              {session && (
                <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-2.5">
                  <div className="flex items-center justify-between">
                    <h3 className="text-xs font-bold uppercase tracking-wider text-muted">
                      Claims du JWT actif (décodé)
                    </h3>
                    <button
                      type="button"
                      onClick={() => copyText('jwt-raw', session.token)}
                      className="inline-flex items-center gap-1 rounded-md border border-line bg-canvas px-2 py-1 text-[11px] font-semibold text-muted hover:text-ink"
                    >
                      {copiedId === 'jwt-raw' ? <Check className="h-3 w-3 text-emerald-600" /> : <Copy className="h-3 w-3" />}
                      {copiedId === 'jwt-raw' ? 'Copié' : 'Copier JWT'}
                    </button>
                  </div>
                  <div className="grid grid-cols-1 gap-2 text-xs sm:grid-cols-2">
                    <div className="rounded-lg bg-canvas p-2.5">
                      <div className="text-[10px] font-semibold uppercase text-muted">iss (issuer)</div>
                      <div className="mt-0.5 break-all font-mono text-[11px] text-ink">{session.iss}</div>
                    </div>
                    <div className="rounded-lg bg-canvas p-2.5">
                      <div className="text-[10px] font-semibold uppercase text-muted">realm_access.roles</div>
                      <div className="mt-1 flex flex-wrap gap-1">
                        {session.roles.map((r) => (
                          <Badge key={r} tone={r === 'ADMIN' ? 'emerald' : 'blue'}>
                            {r} → ROLE_{r}
                          </Badge>
                        ))}
                      </div>
                    </div>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* ================= TAB: CRUD (ACCORDIONS) ================= */}
          {tab === 'crud' && (
            <div className="space-y-3 animate-fade-in">
              <AccordionCard
                title="1. Utilisateurs (user-service)"
                subtitle="PostgreSQL :8081 · /api/users"
                badge="user-service"
                count={users.length}
                open={openCrud.user}
                onToggle={() => toggleCrud('user')}
              >
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="firstName" value={uFirst} onChange={setUFirst} />
                  <InputField label="lastName" value={uLast} onChange={setULast} />
                  <InputField label="email" value={uEmail} onChange={setUEmail} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
                    variant="secondary"
                    busy={busyKey === 'uList'}
                    onClick={() =>
                      run<LabUser[]>('uList', { label: 'GET /api/users', method: 'GET', url: '/api/users' }, setUsers)
                    }
                  >
                    Lister ({users.length})
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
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
                    <Trash2 className="h-3 w-3" /> Supprimer (ADMIN)
                  </ActionBtn>
                </div>
              </AccordionCard>

              <AccordionCard
                title="2. Organisations & Partenariats"
                subtitle="PostgreSQL :8083 · /api/organizations & /api/partnerships"
                badge="organization-service"
                count={orgs.length}
                open={openCrud.org}
                onToggle={() => toggleCrud('org')}
              >
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="Nouvelle org" value={orgName} onChange={setOrgName} />
                  <InputField label="Renommer org (PUT)" value={orgEditName} onChange={setOrgEditName} placeholder="Nouveau nom..." />
                  <SelectField label="Org partenaire" value={partnerOrgId} onChange={setPartnerOrgId} options={orgOptions} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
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
                    size="sm"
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
                    Partenariat (PENDING)
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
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
                    size="sm"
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
                    <Trash2 className="h-3 w-3" /> Supprimer
                  </ActionBtn>
                </div>
              </AccordionCard>

              <AccordionCard
                title="3. Projets, Membres & Tâches"
                subtitle="MySQL :8084 & :8082 · /api/projects & /api/tasks"
                badge="project + task"
                count={projects.length + tasks.length}
                open={openCrud.project}
                onToggle={() => toggleCrud('project')}
              >
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="Nom Projet" value={projName} onChange={setProjName} />
                  <InputField label="endDate" type="date" value={projEndDate} onChange={setProjEndDate} />
                  <InputField label="Rôle Membre" value={projMemberRole} onChange={setProjMemberRole} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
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
                    Ajouter User ({projectMembers.length})
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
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
                    <Trash2 className="h-3 w-3" /> Supprimer Projet
                  </ActionBtn>
                </div>

                <div className="grid grid-cols-1 gap-2 border-t border-line pt-3 sm:grid-cols-3">
                  <InputField label="Titre Tâche" value={taskTitle} onChange={setTaskTitle} />
                  <InputField label="estimatedHours" type="number" value={taskHours} onChange={setTaskHours} />
                  <SelectField
                    label="Tâche existante"
                    value={taskId}
                    onChange={setTaskId}
                    options={tasks.map((t) => ({ value: t.id, label: `${t.title} [${t.status}]` }))}
                  />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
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
                    Passer à DONE
                  </ActionBtn>
                </div>
              </AccordionCard>

              <AccordionCard
                title="4. Documents, Versions & Permissions"
                subtitle="PostgreSQL :8085 · /api/documents"
                badge="document-service"
                count={documents.length}
                open={openCrud.doc}
                onToggle={() => toggleCrud('doc')}
              >
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <InputField label="Document name" value={docName} onChange={setDocName} />
                  <InputField label="SHA-256 (64 chars)" value={docHash} onChange={setDocHash} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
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
                    Version v1
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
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
                    Permission WRITE
                  </ActionBtn>
                </div>
              </AccordionCard>

              <AccordionCard
                title="5. Discussions & Messages"
                subtitle="MongoDB :8086 · /api/discussions"
                badge="collaboration-service"
                count={discussions.length}
                open={openCrud.collab}
                onToggle={() => toggleCrud('collab')}
              >
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <InputField label="Discussion (titre)" value={discTitle} onChange={setDiscTitle} />
                  <InputField label="Message content" value={msgContent} onChange={setMsgContent} />
                  <SelectField label="Discussion" value={discussionId} onChange={setDiscussionId} options={discOptions} />
                  <SelectField label="Message" value={messageId} onChange={setMessageId} options={msgOptions} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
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
                    Envoyer Message
                  </ActionBtn>
                </div>
              </AccordionCard>

              <AccordionCard
                title="6. Budgets & Dépenses"
                subtitle="Python FastAPI / MySQL :8089 · /budgets/ & /expenses/"
                badge="budget-service"
                count={budgets.length}
                open={openCrud.budget}
                onToggle={() => toggleCrud('budget')}
              >
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <InputField label="total_amount" type="number" value={budgetTotal} onChange={setBudgetTotal} />
                  <InputField label="Dépense (≥80%)" type="number" value={expenseAmount} onChange={setExpenseAmount} />
                  <InputField label="Catégorie" value={expenseCategory} onChange={setExpenseCategory} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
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
                    Créer Dépense
                  </ActionBtn>
                </div>
              </AccordionCard>
            </div>
          )}

          {/* ================= TAB: 3 SYNC FEIGN (1 MS) ================= */}
          {tab === 'sync1' && (
            <div className="space-y-4 animate-fade-in">
              {/* S1 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="blue">S1</Badge>
                    <MethodPill method="POST" />
                    <code className="text-xs font-semibold text-ink">
                      /api/organizations/&#123;orgId&#125;/members
                    </code>
                  </div>
                  <StatusChip result={cardResults.S1} />
                </div>
                <FlowPill from="organization" via="OpenFeign" to={['user-service']} tone="blue" />
                <p className="text-xs text-muted">
                  Vérifie via OpenFeign (avec propagation JWT) que l&apos;utilisateur existe et que
                  l&apos;organisation est <code>ACTIVE</code>.
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <SelectField label="orgId" value={orgId} onChange={setOrgId} options={orgOptions} />
                  <SelectField label="userId" value={userId} onChange={setUserId} options={userOptions} />
                  <InputField label="jobTitle" value={memberJobTitle} onChange={setMemberJobTitle} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    size="sm"
                    variant="secondary"
                    busy={busyKey === 'S1err'}
                    onClick={() => {
                      if (!orgId) return;
                      run('S1err', {
                        cardKey: 'S1',
                        label: 'S1 (userId invalide → 404)',
                        method: 'POST',
                        url: `/api/organizations/${orgId}/members`,
                        data: { userId: '00000000-0000-0000-0000-000000000000', jobTitle: 'Test', status: 'ACTIVE' },
                      });
                    }}
                  >
                    Cas d&apos;erreur (404)
                  </ActionBtn>
                </div>
              </div>

              {/* S2 */}
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="blue">S2</Badge>
                    <MethodPill method="GET" />
                    <code className="text-xs font-semibold text-ink">
                      /api/audit/integrity/document/&#123;documentId&#125;
                    </code>
                  </div>
                  <StatusChip result={cardResults.S2} />
                </div>
                <FlowPill from="audit" via="OpenFeign" to={['document-service']} tone="blue" />
                <p className="text-xs text-muted">
                  Contrôle l&apos;intégrité SHA-256 du document face au journal d&apos;audit.
                </p>
                <SelectField label="documentId" value={documentId} onChange={setDocumentId} options={docOptions} />
                <ActionBtn
                  size="sm"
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
                    <Badge tone="blue">S3</Badge>
                    <MethodPill method="GET" />
                    <code className="text-xs font-semibold text-ink">
                      /api/business/messages/&#123;messageId&#125;/author-name
                    </code>
                  </div>
                  <StatusChip result={cardResults.S3} />
                </div>
                <FlowPill from="collaboration" via="OpenFeign" to={['user-service']} tone="blue" />
                <p className="text-xs text-muted">
                  Résout le nom complet de l&apos;auteur d&apos;un message (routé via Vite proxy → <code>:8086</code>).
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <SelectField label="discussionId" value={discussionId} onChange={setDiscussionId} options={discOptions} />
                  <SelectField label="messageId" value={messageId} onChange={setMessageId} options={msgOptions} />
                </div>
                <ActionBtn
                  size="sm"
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

          {/* ================= TAB: 3 SYNC MULTI-MS ================= */}
          {tab === 'syncMulti' && (
            <div className="space-y-4 animate-fade-in">
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="violet">M1</Badge>
                    <MethodPill method="GET" />
                    <code className="text-xs font-semibold text-ink">
                      /api/audit/access-review/organization/&#123;orgId&#125;
                    </code>
                  </div>
                  <StatusChip result={cardResults.M1} />
                </div>
                <FlowPill
                  from="audit"
                  via="Fan-out (3 MS)"
                  to={['organization', 'document', 'user']}
                  tone="violet"
                />
                <p className="text-xs text-muted">
                  Croise les membres de l&apos;organisation, leurs comptes et les permissions documentaires.
                </p>
                <SelectField label="organizationId" value={orgId} onChange={setOrgId} options={orgOptions} />
                <ActionBtn
                  size="sm"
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

              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="violet">M2</Badge>
                    <MethodPill method="GET" />
                    <code className="text-xs font-semibold text-ink">
                      /api/audit/governance/project/&#123;projectId&#125;
                    </code>
                  </div>
                  <StatusChip result={cardResults.M2} />
                </div>
                <FlowPill from="audit" via="Fan-out (2 MS)" to={['project', 'task']} tone="violet" />
                <p className="text-xs text-muted">
                  Agrège le projet, ses jalons et l&apos;ensemble de ses tâches / affectations.
                </p>
                <SelectField label="projectId" value={projectId} onChange={setProjectId} options={projectOptions} />
                <ActionBtn
                  size="sm"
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

              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="violet">M3</Badge>
                    <MethodPill method="GET" />
                    <code className="text-xs font-semibold text-ink">
                      /api/organizations/&#123;orgId&#125;/members/&#123;memberId&#125;/document-access
                    </code>
                  </div>
                  <StatusChip result={cardResults.M3} />
                </div>
                <FlowPill from="organization" via="Fan-out (2 MS)" to={['document', 'user']} tone="violet" />
                <p className="text-xs text-muted">
                  Identifie les documents et permissions d&apos;un membre et calcule <code>safeToRemove</code>.
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  <SelectField label="orgId" value={orgId} onChange={setOrgId} options={orgOptions} />
                  <SelectField label="memberId" value={memberId} onChange={setMemberId} options={memberOptions} />
                </div>
                <ActionBtn
                  size="sm"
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

          {/* ================= TAB: 3 ASYNC RABBITMQ ================= */}
          {tab === 'async' && (
            <div className="space-y-4 animate-fade-in">
              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="amber">A1</Badge>
                    <MethodPill method="PUT" />
                    <code className="text-xs font-semibold text-ink">
                      /api/projects/&#123;id&#125; → DONE
                    </code>
                  </div>
                  <StatusChip result={cardResults.A1} />
                </div>
                <FlowPill
                  from="project"
                  via="project.closed"
                  to={['notification-service']}
                  tone="amber"
                />
                <p className="text-xs text-muted">
                  Vérifie les tâches (<code>task-service</code>), clôture le projet et publie l&apos;événement RabbitMQ.
                </p>
                <SelectField label="projectId" value={projectId} onChange={setProjectId} options={projectOptions} />
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
                    busy={busyKey === 'A1'}
                    onClick={() => {
                      if (!selectedProject) return;
                      run<LabProject>(
                        'A1',
                        {
                          label: 'A1: PUT /api/projects/{id} → DONE',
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
                    <Send className="h-3.5 w-3.5" /> Clôturer projet
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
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
                    Notifications ({notifications.length})
                  </ActionBtn>
                </div>
              </div>

              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="amber">A2</Badge>
                    <MethodPill method="PATCH" />
                    <code className="text-xs font-semibold text-ink">
                      /api/partnerships/&#123;id&#125;/status
                    </code>
                  </div>
                  <StatusChip result={cardResults.A2} />
                </div>
                <FlowPill
                  from="organization"
                  via="partnership.suspended"
                  to={['audit-service']}
                  tone="amber"
                />
                <p className="text-xs text-muted">
                  Passe un partenariat <code>ACCEPTED</code> à <code>SUSPENDED</code> et journalise l&apos;événement côté audit.
                </p>
                <SelectField label="partnershipId" value={partnershipId} onChange={setPartnershipId} options={partnershipOptions} />
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
                    busy={busyKey === 'A2'}
                    onClick={() => {
                      if (!partnershipId) return;
                      run<LabPartnership>(
                        'A2',
                        {
                          label: 'A2: Suspendre partenariat',
                          method: 'PATCH',
                          url: `/api/partnerships/${partnershipId}/status`,
                          data: { status: 'SUSPENDED' },
                        },
                        (upd) => setPartnerships((p) => p.map((x) => (x.id === upd.id ? upd : x))),
                      );
                    }}
                  >
                    <Send className="h-3.5 w-3.5" /> Suspendre ({selectedPartnership?.status ?? '—'})
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
                    variant="secondary"
                    busy={busyKey === 'A2react'}
                    onClick={() => {
                      if (!partnershipId) return;
                      run<LabPartnership>(
                        'A2react',
                        {
                          label: 'Réactiver / Accepter partenariat',
                          method: 'PATCH',
                          url: `/api/partnerships/${partnershipId}/status`,
                          data: { status: 'ACCEPTED' },
                        },
                        (upd) => setPartnerships((p) => p.map((x) => (x.id === upd.id ? upd : x))),
                      );
                    }}
                  >
                    Accepter / Réactiver
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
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
                    Audit ({auditEvents.length})
                  </ActionBtn>
                </div>
              </div>

              <div className="rounded-2xl border border-line bg-surface p-4 shadow-card space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex items-center gap-2">
                    <Badge tone="amber">A3</Badge>
                    <MethodPill method="PUT" />
                    <code className="text-xs font-semibold text-ink">
                      /expenses/&#123;id&#125;/approve
                    </code>
                  </div>
                  <StatusChip result={cardResults.A3} />
                </div>
                <FlowPill
                  from="budget"
                  via="alert.detected"
                  to={['notification-service']}
                  tone="amber"
                />
                <p className="text-xs text-muted">
                  Vérifie le rôle <code>CHEF_PROJET</code> (<code>project-service</code>) et émet une alerte si consommé ≥ 80%.
                </p>
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-3">
                  <SelectField label="Budget" value={budgetId} onChange={setBudgetId} options={budgetOptions} />
                  <SelectField label="Dépense" value={expenseId} onChange={setExpenseId} options={expenseOptions} />
                  <SelectField label="Approbateur" value={userId} onChange={setUserId} options={userOptions} />
                </div>
                <div className="flex flex-wrap gap-2">
                  <ActionBtn
                    size="sm"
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
                    <Send className="h-3.5 w-3.5" /> Approuver dépense
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
                    variant="secondary"
                    busy={busyKey === 'A3al'}
                    onClick={() =>
                      run<LabAlert[]>('A3al', { label: 'GET /alerts/', method: 'GET', url: '/alerts/' }, setAlerts)
                    }
                  >
                    Alertes ({alerts.length})
                  </ActionBtn>
                  <ActionBtn
                    size="sm"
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
        </main>

        {/* ---------- RIGHT HTTP INSPECTOR ---------- */}
        <aside className="lg:col-span-4">
          <div className="sticky top-[106px] overflow-hidden rounded-2xl border border-slate-800 bg-sidebar text-slate-100 shadow-elevated">
            {/* Inspector Header */}
            <div className="flex items-center justify-between border-b border-white/10 px-4 py-3">
              <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-slate-200">
                <Activity className="h-4 w-4 text-blue-400" />
                Inspecteur HTTP
              </div>
              {selectedLog && (
                <div className="flex items-center gap-2">
                  <span
                    className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 font-mono text-[11px] font-bold ${
                      selectedLog.ok
                        ? 'bg-emerald-500/20 text-emerald-300'
                        : 'bg-rose-500/20 text-rose-300'
                    }`}
                  >
                    {selectedLog.status || 'ERR'}
                  </span>
                  <span className="font-mono text-[11px] text-slate-400">
                    {selectedLog.durationMs}ms
                  </span>
                </div>
              )}
            </div>

            {/* Inspector Sub-tabs */}
            <div className="flex items-center justify-between border-b border-white/10 bg-black/20 px-2 py-1.5">
              <div className="flex gap-1">
                {(
                  [
                    { k: 'response', label: 'Réponse' },
                    { k: 'request', label: 'Requête' },
                    { k: 'history', label: `Historique (${history.length})` },
                  ] as const
                ).map((t) => (
                  <button
                    key={t.k}
                    type="button"
                    onClick={() => setInspectorTab(t.k)}
                    className={`rounded-md px-2.5 py-1 text-[11px] font-semibold transition-colors ${
                      inspectorTab === t.k
                        ? 'bg-white/15 text-white'
                        : 'text-slate-400 hover:text-white'
                    }`}
                  >
                    {t.k === 'history' && <History className="mr-1 inline h-3 w-3" />}
                    {t.label}
                  </button>
                ))}
              </div>
              {selectedLog && inspectorTab !== 'history' && (
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    title="Copier cURL"
                    onClick={() => copyText('curl', buildCurlCommand(selectedLog))}
                    className="inline-flex items-center gap-1 rounded-md px-2 py-1 text-[10px] font-semibold text-slate-300 hover:bg-white/10"
                  >
                    {copiedId === 'curl' ? (
                      <Check className="h-3 w-3 text-emerald-400" />
                    ) : (
                      <Terminal className="h-3 w-3" />
                    )}
                    cURL
                  </button>
                  <button
                    type="button"
                    title="Copier JSON"
                    onClick={() =>
                      copyText(
                        'json',
                        typeof selectedLog.data === 'string'
                          ? selectedLog.data
                          : JSON.stringify(selectedLog.data, null, 2),
                      )
                    }
                    className="inline-flex items-center gap-1 rounded-md px-2 py-1 text-[10px] font-semibold text-slate-300 hover:bg-white/10"
                  >
                    {copiedId === 'json' ? (
                      <Check className="h-3 w-3 text-emerald-400" />
                    ) : (
                      <Copy className="h-3 w-3" />
                    )}
                    JSON
                  </button>
                </div>
              )}
            </div>

            {/* Inspector Body */}
            <div className="p-4 text-xs">
              {inspectorTab === 'history' ? (
                <div className="space-y-1.5">
                  <div className="mb-2 flex items-center justify-between text-[11px] text-slate-400">
                    <span>Derniers appels</span>
                    {history.length > 0 && (
                      <button
                        type="button"
                        onClick={() => {
                          setHistory([]);
                          setSelectedLog(null);
                        }}
                        className="font-semibold text-slate-300 hover:text-white"
                      >
                        Vider
                      </button>
                    )}
                  </div>
                  <div className="max-h-[460px] space-y-1.5 overflow-auto pr-1">
                    {history.length === 0 ? (
                      <p className="py-8 text-center text-slate-500">Aucun appel effectué.</p>
                    ) : (
                      history.map((item) => (
                        <button
                          key={item.id}
                          type="button"
                          onClick={() => {
                            setSelectedLog(item);
                            setInspectorTab('response');
                          }}
                          className={`flex w-full items-center justify-between gap-2 rounded-lg border px-2.5 py-2 text-left transition-colors ${
                            selectedLog?.id === item.id
                              ? 'border-blue-400/50 bg-blue-500/15'
                              : 'border-white/5 bg-white/5 hover:bg-white/10'
                          }`}
                        >
                          <div className="min-w-0">
                            <div className="truncate font-medium text-slate-100">
                              <span className="mr-1.5 font-mono text-[10px] font-bold text-blue-300">
                                {item.method}
                              </span>
                              {item.label}
                            </div>
                            <div className="mt-0.5 text-[10px] text-slate-400">
                              {item.timestamp} · {item.authMode}
                            </div>
                          </div>
                          <span
                            className={`shrink-0 font-mono text-[11px] font-bold ${
                              item.ok ? 'text-emerald-400' : 'text-rose-400'
                            }`}
                          >
                            {item.status || 'ERR'}
                          </span>
                        </button>
                      ))
                    )}
                  </div>
                </div>
              ) : selectedLog ? (
                <div className="space-y-3">
                  <div>
                    <div className="flex items-center justify-between gap-2">
                      <span className="font-semibold text-white">{selectedLog.label}</span>
                      <span className="rounded bg-white/10 px-1.5 py-0.5 text-[10px] font-medium text-slate-300">
                        {selectedLog.authMode}
                      </span>
                    </div>
                    <div className="mt-1.5 break-all rounded-lg bg-black/40 px-2.5 py-1.5 font-mono text-[11px] text-blue-300">
                      {selectedLog.method} {selectedLog.url}
                    </div>
                  </div>

                  {inspectorTab === 'request' ? (
                    <div className="space-y-2.5">
                      <div>
                        <div className="mb-1 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
                          Authorization Header
                        </div>
                        <div className="break-all rounded-lg bg-black/40 p-2 font-mono text-[10px] text-slate-300">
                          {selectedLog.tokenUsed
                            ? `Bearer ${selectedLog.tokenUsed.slice(0, 48)}…`
                            : '(aucun jeton)'}
                        </div>
                      </div>
                      <div>
                        <div className="mb-1 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
                          Request Body
                        </div>
                        <pre className="max-h-72 overflow-auto rounded-lg bg-black/40 p-2.5 font-mono text-[11px] text-amber-200">
                          {selectedLog.requestBody !== undefined
                            ? JSON.stringify(selectedLog.requestBody, null, 2)
                            : '(aucun body)'}
                        </pre>
                      </div>
                    </div>
                  ) : (
                    <div className="space-y-2.5">
                      {selectedLog.error && (
                        <div className="rounded-lg border border-rose-500/40 bg-rose-500/15 p-2.5 text-[11px] leading-snug text-rose-200">
                          {selectedLog.error}
                        </div>
                      )}
                      <pre className="max-h-[400px] overflow-auto rounded-lg bg-black/40 p-3 font-mono text-[11px] leading-relaxed text-emerald-200">
                        {selectedLog.data === null || selectedLog.data === ''
                          ? '(réponse vide / 204 No Content)'
                          : typeof selectedLog.data === 'string'
                            ? selectedLog.data
                            : JSON.stringify(selectedLog.data, null, 2)}
                      </pre>
                    </div>
                  )}
                </div>
              ) : (
                <div className="py-16 text-center text-slate-400">
                  <Terminal className="mx-auto mb-2 h-7 w-7 opacity-40" />
                  <p className="text-xs font-medium text-slate-300">Prêt à tester</p>
                  <p className="mt-1 text-[11px]">
                    Choisis un rôle Keycloak en haut puis lance un test.
                  </p>
                </div>
              )}
            </div>
          </div>
        </aside>
      </div>
    </div>
  );
}
