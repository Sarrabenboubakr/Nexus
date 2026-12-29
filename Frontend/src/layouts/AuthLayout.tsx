import React from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, CheckCircle2 } from 'lucide-react';
import { NexucLogo } from '../components/common/NexucLogo';

const HIGHLIGHTS = [
  'Unified workspaces across partner companies',
  'Real-time Kanban boards & milestone tracking',
  'Budget envelopes with instant expense approvals',
];

export function AuthLayout({
  title,
  subtitle,
  children,
}: {
  title: string;
  subtitle: string;
  children: React.ReactNode;
}) {
  return (
    <div className="min-h-screen grid grid-cols-1 lg:grid-cols-12 bg-canvas">
      {/* Left dark brand panel */}
      <div className="hidden lg:flex lg:col-span-5 flex-col justify-between bg-sidebar text-white p-12 relative overflow-hidden">
        <div className="pointer-events-none absolute -top-24 -right-24 h-80 w-80 rounded-full bg-blue-600/25 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-24 -left-24 h-80 w-80 rounded-full bg-indigo-500/20 blur-3xl" />

        <div className="relative z-10">
          <Link to="/">
            <NexucLogo size="md" inverted />
          </Link>
        </div>

        <div className="relative z-10 space-y-6">
          <h2 className="text-3xl font-bold leading-tight text-white">
            Run multi-company projects without the email chaos.
          </h2>
          <p className="text-sm text-slate-300 leading-relaxed max-w-md">
            Bring organizations, deliverables, approvals, and team notifications together in one
            clean workspace built for fast-moving partners.
          </p>
          <ul className="space-y-3 pt-2">
            {HIGHLIGHTS.map((item) => (
              <li key={item} className="flex items-center gap-3 text-sm text-slate-200">
                <CheckCircle2 className="h-4 w-4 text-blue-400 shrink-0" />
                {item}
              </li>
            ))}
          </ul>
        </div>

        <div className="relative z-10 rounded-2xl border border-white/10 bg-white/5 p-5 backdrop-blur-sm">
          <p className="text-sm text-slate-200 leading-relaxed">
            “NEXUC replaced four disconnected spreadsheets and gave every partner team the same
            real-time view of deadlines and budgets.”
          </p>
          <div className="mt-3 text-xs text-slate-400">
            Operations Director · Atlas Logistics
          </div>
        </div>
      </div>

      {/* Right clean form panel */}
      <div className="lg:col-span-7 flex flex-col justify-between px-6 py-8 sm:px-14">
        <div className="flex items-center justify-between">
          <div className="lg:hidden">
            <Link to="/">
              <NexucLogo size="md" />
            </Link>
          </div>
          <Link
            to="/"
            className="ml-auto inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-ink transition-colors"
          >
            <ArrowLeft className="h-4 w-4" />
            Back to home
          </Link>
        </div>

        <div className="mx-auto w-full max-w-md py-10">
          <div className="rounded-2xl border border-line bg-surface p-8 shadow-card animate-fade-in">
            <h1 className="text-2xl sm:text-3xl font-bold text-ink tracking-tight">{title}</h1>
            <p className="mt-1.5 text-sm text-muted">{subtitle}</p>
            <div className="mt-7">{children}</div>
          </div>
        </div>

        <p className="text-center text-xs text-muted">
          Simulated authentication enabled · Swap to live Gateway JWT in Phase 6.
        </p>
      </div>
    </div>
  );
}
