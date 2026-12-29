import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Building2, Plus, Search, Users, FolderKanban, ArrowRight } from 'lucide-react';
import { Card, Badge } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input, Textarea } from '../../components/common/Input';
import { Modal, PageHeader, LoadingSkeleton, EmptyState } from '../../components/common/Modal';
import { organizationService } from '../../services/organizationService';
import { useToast } from '../../context/ToastContext';
import type { Organization } from '../../types/organization';

export function OrganizationsListPage() {
  const { showToast } = useToast();
  const [orgs, setOrgs] = useState<Organization[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({ name: '', industry: '', email: '', address: '', description: '' });
  const [submitting, setSubmitting] = useState(false);

  const load = () =>
    organizationService
      .getAll()
      .then(setOrgs)
      .finally(() => setLoading(false));

  useEffect(() => {
    load();
  }, []);

  const filtered = orgs.filter((o) =>
    `${o.name} ${o.industry ?? ''} ${o.address ?? ''}`.toLowerCase().includes(search.toLowerCase()),
  );

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    try {
      const created = await organizationService.create(form);
      setOrgs((prev) => [created, ...prev]);
      setModalOpen(false);
      setForm({ name: '', industry: '', email: '', address: '', description: '' });
      showToast(`${created.name} created`);
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Organizations"
        description="Manage partner companies, organization profiles, and internal teams."
        actions={
          <Button onClick={() => setModalOpen(true)}>
            <Plus className="h-4 w-4" />
            New organization
          </Button>
        }
      />

      <div className="relative max-w-md">
        <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
        <Input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search organizations by name or industry..."
          className="pl-9"
        />
      </div>

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Building2 className="h-6 w-6" />}
          title="No organizations found"
          description="Try another search query or add a new partner company."
          action={<Button onClick={() => setModalOpen(true)}>Add organization</Button>}
        />
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-5">
          {filtered.map((org) => (
            <Link key={org.id} to={`/app/organizations/${org.id}`}>
              <Card className="p-6 h-full flex flex-col hover:border-accent/40 hover:shadow-elevated transition-all">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-accent-soft text-accent font-display font-bold text-lg">
                    {org.name.slice(0, 2).toUpperCase()}
                  </div>
                  <Badge
                    className={
                      org.status === 'ACTIVE'
                        ? 'bg-emerald-50 text-seal border-emerald-200'
                        : 'bg-amber-50 text-amber-700 border-amber-200'
                    }
                  >
                    {org.status === 'ACTIVE' ? 'Active' : org.status}
                  </Badge>
                </div>
                <h3 className="mt-4 text-lg font-semibold text-ink">{org.name}</h3>
                <p className="text-xs font-medium text-accent mt-0.5">
                  {org.industry || 'Partner Organization'}
                </p>
                <p className="mt-2.5 text-sm text-muted line-clamp-2 flex-1">
                  {org.description || 'No description provided yet.'}
                </p>
                <div className="mt-5 pt-4 border-t border-line flex items-center justify-between text-xs text-muted">
                  <div className="flex items-center gap-4">
                    <span className="inline-flex items-center gap-1">
                      <Users className="h-3.5 w-3.5" />
                      {org.memberCount ?? 0} members
                    </span>
                    <span className="inline-flex items-center gap-1">
                      <FolderKanban className="h-3.5 w-3.5" />
                      {org.activeProjects ?? 0} projects
                    </span>
                  </div>
                  <ArrowRight className="h-4 w-4 text-accent" />
                </div>
              </Card>
            </Link>
          ))}
        </div>
      )}

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="New organization"
        subtitle="Register a company profile in the workspace."
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Organization name"
            value={form.name}
            onChange={(e) => setForm({ ...form, name: e.target.value })}
            required
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Industry"
              value={form.industry}
              onChange={(e) => setForm({ ...form, industry: e.target.value })}
              placeholder="Logistics, Engineering..."
            />
            <Input
              label="Contact email"
              type="email"
              value={form.email}
              onChange={(e) => setForm({ ...form, email: e.target.value })}
            />
          </div>
          <Input
            label="Address"
            value={form.address}
            onChange={(e) => setForm({ ...form, address: e.target.value })}
          />
          <Textarea
            label="Description"
            rows={3}
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" type="button" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" loading={submitting}>
              Create organization
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
