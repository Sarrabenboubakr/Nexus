import { Link } from 'react-router-dom';
import {
  ArrowRight,
  Bell,
  Building2,
  CheckCircle2,
  CheckSquare,
  FolderKanban,
  Handshake,
  Sparkles,
  Users,
  Wallet,
} from 'lucide-react';
import { PublicLayout } from '../layouts/PublicLayout';
import { Button } from '../components/common/Button';

const MODULES = [
  {
    icon: Building2,
    title: 'Organizations',
    desc: 'Create company profiles, structure internal teams, and manage cross-org membership.',
    span: 'lg:col-span-4',
  },
  {
    icon: Handshake,
    title: 'Collaborations',
    desc: 'Send and accept partner invitations and keep discussions attached to real work.',
    span: 'lg:col-span-4',
  },
  {
    icon: FolderKanban,
    title: 'Projects & Milestones',
    desc: 'Plan shared roadmaps with participating organizations and live completion tracking.',
    span: 'lg:col-span-4',
  },
  {
    icon: CheckSquare,
    title: 'Tasks & Kanban',
    desc: 'Move tasks from To Do to Done with priorities, assignees, deadlines, and comments.',
    span: 'lg:col-span-6',
  },
  {
    icon: Wallet,
    title: 'Budgets & Expenses',
    desc: 'Monitor allocated vs. consumed budgets, approve or reject expenses, and catch 80% alerts.',
    span: 'lg:col-span-6',
  },
  {
    icon: Users,
    title: 'Users & Roles',
    desc: 'Directory with clear permissions for admins, project managers, finance leads, and viewers.',
    span: 'lg:col-span-6',
  },
  {
    icon: Bell,
    title: 'Notifications',
    desc: 'Real-time inbox for approaching deadlines, partnership requests, and budget alerts.',
    span: 'lg:col-span-6',
  },
];

const STEPS = [
  {
    number: '01',
    title: 'Set up your workspace',
    desc: 'Create your organization profile, invite your core team, and assign roles.',
  },
  {
    number: '02',
    title: 'Connect partner companies',
    desc: 'Send collaboration requests and add external organizations to shared projects.',
  },
  {
    number: '03',
    title: 'Ship together on budget',
    desc: 'Track milestones, execute tasks on Kanban, approve expenses, and stay notified.',
  },
];

const TRUSTED = ['Atlas Logistics', 'Batir & Co', 'Studio Orme', 'Nordic Steel', 'MedTech Solar'];

export function LandingPage() {
  return (
    <PublicLayout>
      {/* Centered Hero with subtle SaaS grid */}
      <section className="relative overflow-hidden border-b border-line bg-grid-subtle">
        <div className="pointer-events-none absolute inset-x-0 top-0 h-64 bg-gradient-to-b from-blue-50/80 to-transparent" />
        <div className="relative mx-auto max-w-6xl px-6 pt-16 pb-20 lg:pt-24 lg:pb-24 text-center">
          <div className="inline-flex items-center gap-2 rounded-full border border-blue-200 bg-accent-soft px-3.5 py-1 text-xs font-semibold text-accent mb-6 animate-fade-in">
            <Sparkles className="h-3.5 w-3.5" />
            Built for modern multi-company teams
          </div>

          <h1 className="mx-auto max-w-4xl text-4xl sm:text-6xl lg:text-[64px] font-extrabold tracking-[-0.035em] leading-[1.04] text-ink">
            Collaborate across companies in one unified workspace.
          </h1>

          <p className="mx-auto mt-6 max-w-2xl text-lg text-muted leading-relaxed">
            NEXUC connects partner organizations around shared projects, Kanban tasks, controlled
            budgets, and instant notifications — replacing scattered emails and spreadsheets.
          </p>

          <div className="mt-9 flex flex-wrap items-center justify-center gap-3">
            <Link to="/register">
              <Button size="lg" className="rounded-xl px-7">
                Create free workspace
                <ArrowRight className="h-4 w-4" />
              </Button>
            </Link>
            <Link to="/login">
              <Button size="lg" variant="secondary" className="rounded-xl px-7">
                Open live demo
              </Button>
            </Link>
          </div>

          {/* Product UI Preview Mockup */}
          <div
            id="platform"
            className="mx-auto mt-14 max-w-5xl rounded-2xl border border-line bg-surface p-2 shadow-glow text-left"
          >
            <div className="flex items-center justify-between border-b border-line px-4 py-2.5 bg-canvas/80 rounded-t-xl">
              <div className="flex items-center gap-1.5">
                <span className="h-2.5 w-2.5 rounded-full bg-red-400" />
                <span className="h-2.5 w-2.5 rounded-full bg-amber-400" />
                <span className="h-2.5 w-2.5 rounded-full bg-emerald-400" />
              </div>
              <div className="rounded-md bg-surface border border-line px-3 py-0.5 text-[11px] font-medium text-muted">
                app.nexuc.io / dashboard
              </div>
              <div className="w-10" />
            </div>

            <div className="grid grid-cols-1 md:grid-cols-12 min-h-[280px] overflow-hidden rounded-b-xl">
              {/* Mock mini sidebar */}
              <div className="hidden md:flex md:col-span-3 flex-col gap-1.5 bg-sidebar p-4 text-xs text-slate-300">
                <div className="font-display font-bold text-white text-sm mb-3">NEXUC</div>
                <div className="rounded-lg bg-accent px-3 py-2 font-medium text-white">Dashboard</div>
                <div className="rounded-lg px-3 py-2">Projects</div>
                <div className="rounded-lg px-3 py-2">Tasks</div>
                <div className="rounded-lg px-3 py-2">Budgets</div>
                <div className="rounded-lg px-3 py-2">Organizations</div>
                <div className="rounded-lg px-3 py-2">Collaborations</div>
              </div>

              {/* Mock dashboard content */}
              <div className="md:col-span-9 bg-canvas p-5 space-y-4">
                <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                  {[
                    { label: 'Projects', val: '4', tone: 'text-accent' },
                    { label: 'Partners', val: '5', tone: 'text-seal' },
                    { label: 'Open Tasks', val: '6', tone: 'text-amber-600' },
                    { label: 'Budget Left', val: '450k', tone: 'text-ink' },
                  ].map((k) => (
                    <div key={k.label} className="rounded-xl border border-line bg-surface p-3">
                      <div className="text-[11px] text-muted">{k.label}</div>
                      <div className={`mt-1 text-xl font-bold font-display ${k.tone}`}>{k.val}</div>
                    </div>
                  ))}
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div className="rounded-xl border border-line bg-surface p-4 space-y-2.5">
                    <div className="text-xs font-semibold text-ink">Active Projects</div>
                    {[
                      { name: 'South Bridge Hub', pct: 72 },
                      { name: 'Cold-Chain Retrofit', pct: 48 },
                      { name: 'Harbor Overpass', pct: 35 },
                    ].map((p) => (
                      <div key={p.name} className="space-y-1">
                        <div className="flex justify-between text-[11px]">
                          <span className="text-ink font-medium">{p.name}</span>
                          <span className="text-muted">{p.pct}%</span>
                        </div>
                        <div className="h-1.5 rounded-full bg-slate-100 overflow-hidden">
                          <div className="h-full rounded-full bg-accent" style={{ width: `${p.pct}%` }} />
                        </div>
                      </div>
                    ))}
                  </div>

                  <div className="rounded-xl border border-line bg-surface p-4 space-y-2.5">
                    <div className="text-xs font-semibold text-ink">Recent Milestones</div>
                    {[
                      'Lot 2 shipping manifest confirmed',
                      'Solar inverter load test approved',
                      'MedTech Solar partnership invited',
                    ].map((item) => (
                      <div key={item} className="flex items-center gap-2 text-xs text-muted">
                        <CheckCircle2 className="h-3.5 w-3.5 text-seal shrink-0" />
                        <span>{item}</span>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Partner strip */}
      <section className="border-b border-line bg-surface py-10">
        <div className="mx-auto max-w-6xl px-6 text-center">
          <p className="text-xs font-semibold uppercase tracking-widest text-muted mb-6">
            Connecting teams across partner organizations
          </p>
          <div className="flex flex-wrap items-center justify-center gap-x-10 gap-y-4">
            {TRUSTED.map((name) => (
              <span key={name} className="text-base font-display font-bold text-slate-400">
                {name}
              </span>
            ))}
          </div>
        </div>
      </section>

      {/* Bento grid modules */}
      <section id="modules" className="bg-canvas py-20">
        <div className="mx-auto max-w-6xl px-6">
          <div className="max-w-2xl">
            <h2 className="text-3xl sm:text-4xl font-bold text-ink">
              Seven core modules. Zero friction.
            </h2>
            <p className="mt-3 text-base text-muted">
              Every team gets the tools they need to execute across company boundaries.
            </p>
          </div>
          <div className="mt-12 grid grid-cols-1 md:grid-cols-2 lg:grid-cols-12 gap-5">
            {MODULES.map((m) => {
              const Icon = m.icon;
              return (
                <div
                  key={m.title}
                  className={`${m.span} rounded-2xl border border-line bg-surface p-6 shadow-card hover:border-blue-200 hover:shadow-elevated transition-all`}
                >
                  <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-accent-soft text-accent">
                    <Icon className="h-5 w-5" />
                  </div>
                  <h3 className="mt-4 text-lg font-bold text-ink">{m.title}</h3>
                  <p className="mt-1.5 text-sm text-muted leading-relaxed">{m.desc}</p>
                </div>
              );
            })}
          </div>
        </div>
      </section>

      {/* How it works */}
      <section id="workflow" className="border-t border-line bg-surface py-20">
        <div className="mx-auto max-w-6xl px-6">
          <div className="text-center max-w-2xl mx-auto">
            <h2 className="text-3xl sm:text-4xl font-bold text-ink">
              From onboarding to delivery in three steps
            </h2>
          </div>
          <div className="mt-12 grid grid-cols-1 md:grid-cols-3 gap-6">
            {STEPS.map((s) => (
              <div key={s.number} className="rounded-2xl border border-line bg-canvas p-7">
                <div className="inline-flex h-9 w-9 items-center justify-center rounded-lg bg-accent text-white text-xs font-bold font-mono">
                  {s.number}
                </div>
                <h3 className="mt-4 text-xl font-bold text-ink">{s.title}</h3>
                <p className="mt-2 text-sm text-muted leading-relaxed">{s.desc}</p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Dark CTA banner */}
      <section className="py-16 bg-surface">
        <div className="mx-auto max-w-6xl px-6">
          <div className="relative overflow-hidden rounded-3xl bg-sidebar px-8 py-14 sm:px-14 text-center text-white">
            <div className="pointer-events-none absolute -top-24 left-1/2 -translate-x-1/2 h-64 w-96 rounded-full bg-blue-600/30 blur-3xl" />
            <div className="relative z-10 max-w-2xl mx-auto">
              <h2 className="text-3xl sm:text-4xl font-bold">
                Ready to bring your partner projects together?
              </h2>
              <p className="mt-3 text-slate-300 text-base">
                Start exploring the interactive workspace with pre-loaded organizations, tasks, and
                budgets.
              </p>
              <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
                <Link to="/register">
                  <Button size="lg" className="rounded-xl px-7">
                    Get started free
                    <ArrowRight className="h-4 w-4" />
                  </Button>
                </Link>
                <Link to="/login">
                  <Button
                    size="lg"
                    variant="secondary"
                    className="rounded-xl px-7 bg-white/10 text-white border-white/20 hover:bg-white/20"
                  >
                    Sign in
                  </Button>
                </Link>
              </div>
            </div>
          </div>
        </div>
      </section>
    </PublicLayout>
  );
}
