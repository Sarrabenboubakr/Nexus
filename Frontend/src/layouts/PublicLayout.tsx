import React from 'react';
import { Link } from 'react-router-dom';
import { NexucLogo } from '../components/common/NexucLogo';
import { Button } from '../components/common/Button';

export function PublicLayout({ children }: { children: React.ReactNode }) {
  return (
    <div className="min-h-screen bg-surface text-ink flex flex-col">
      <header className="sticky top-0 z-30 border-b border-line/80 bg-surface/85 backdrop-blur-lg">
        <div className="mx-auto flex max-w-7xl items-center justify-between px-6 h-16">
          <Link to="/" className="hover:opacity-90 transition-opacity">
            <NexucLogo size="md" />
          </Link>
          <nav className="hidden md:flex items-center gap-8 text-sm font-medium text-muted">
            <a href="#platform" className="hover:text-ink transition-colors">
              Platform
            </a>
            <a href="#workflow" className="hover:text-ink transition-colors">
              Workflow
            </a>
            <a href="#modules" className="hover:text-ink transition-colors">
              Modules
            </a>
          </nav>
          <div className="flex items-center gap-2.5">
            <Link to="/lab">
              <Button variant="secondary" size="sm">
                Lab API (9 tests)
              </Button>
            </Link>
            <Link to="/login">
              <Button variant="ghost" size="sm">
                Sign in
              </Button>
            </Link>
            <Link to="/register">
              <Button variant="primary" size="sm" className="px-4 py-2 rounded-lg">
                Start free
              </Button>
            </Link>
          </div>
        </div>
      </header>

      <main className="flex-1">{children}</main>

      <footer className="border-t border-line bg-canvas">
        <div className="mx-auto max-w-7xl px-6 py-12 grid grid-cols-1 md:grid-cols-4 gap-8 text-sm">
          <div className="space-y-3 md:col-span-2">
            <NexucLogo size="sm" />
            <p className="text-muted max-w-sm leading-relaxed">
              The modern workspace connecting partner companies around shared projects, live tasks,
              controlled budgets, and instant notifications.
            </p>
          </div>
          <div className="space-y-2.5">
            <div className="font-semibold text-ink">Product</div>
            <div className="flex flex-col gap-2 text-muted">
              <a href="#platform" className="hover:text-ink">Overview</a>
              <a href="#modules" className="hover:text-ink">7 Core Modules</a>
              <a href="#workflow" className="hover:text-ink">How it works</a>
            </div>
          </div>
          <div className="space-y-2.5">
            <div className="font-semibold text-ink">Workspace</div>
            <div className="flex flex-col gap-2 text-muted">
              <Link to="/login" className="hover:text-ink">Sign in</Link>
              <Link to="/register" className="hover:text-ink">Create account</Link>
              <Link to="/forgot-password" className="hover:text-ink">Reset password</Link>
            </div>
          </div>
        </div>
        <div className="border-t border-line">
          <div className="mx-auto max-w-7xl px-6 py-5 flex flex-wrap items-center justify-between gap-3 text-xs text-muted">
            <span>© 2026 NEXUC. Multi-company project collaboration platform.</span>
            <span>Built with React, TypeScript & Spring Cloud microservices.</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
