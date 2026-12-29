import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Plus, Search, Calendar, Building2, ArrowRight, FolderKanban } from 'lucide-react';
import { Card, Badge, ProgressBar } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input, Select, Textarea } from '../../components/common/Input';
import { Modal, PageHeader, LoadingSkeleton, EmptyState } from '../../components/common/Modal';
import { projectService } from '../../services/projectService';
import { useToast } from '../../context/ToastContext';
import { PROJECT_PRIORITY_META, PROJECT_STATUS_META } from '../../utils/labels';
import { formatDate } from '../../utils/format';
import type { Project, ProjectPriority, ProjectStatus } from '../../types/project';

export function ProjectsListPage() {
  const { showToast } = useToast();
  const [projects, setProjects] = useState<Project[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({
    name: '',
    description: '',
    status: 'PLANNING' as ProjectStatus,
    priority: 'MEDIUM' as ProjectPriority,
    startDate: '2027-01-05',
    endDate: '2027-06-30',
  });

  useEffect(() => {
    projectService
      .getAll()
      .then(setProjects)
      .finally(() => setLoading(false));
  }, []);

  const filtered = projects.filter((p) => {
    const matchText = `${p.name} ${p.description ?? ''}`.toLowerCase().includes(search.toLowerCase());
    const matchStatus = statusFilter === 'ALL' || p.status === statusFilter;
    return matchText && matchStatus;
  });

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    const created = await projectService.create(form);
    setProjects((prev) => [created, ...prev]);
    setModalOpen(false);
    setForm({
      name: '',
      description: '',
      status: 'PLANNING',
      priority: 'MEDIUM',
      startDate: '2027-01-05',
      endDate: '2027-06-30',
    });
    showToast(`Project "${created.name}" created`);
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Projects"
        description="Track shared cross-company projects, milestones, progress, and partner participation."
        actions={
          <Button onClick={() => setModalOpen(true)}>
            <Plus className="h-4 w-4" />
            New project
          </Button>
        }
      />

      <div className="flex flex-col sm:flex-row gap-3">
        <div className="relative flex-1 max-w-md">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
          <Input
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search projects..."
            className="pl-9"
          />
        </div>
        <Select
          value={statusFilter}
          onChange={(e) => setStatusFilter(e.target.value)}
          className="sm:w-48"
        >
          <option value="ALL">All statuses</option>
          <option value="PLANNING">Planning</option>
          <option value="ACTIVE">Active</option>
          <option value="ON_HOLD">On Hold</option>
          <option value="COMPLETED">Completed</option>
        </Select>
      </div>

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<FolderKanban className="h-6 w-6" />}
          title="No projects match your filter"
          description="Create a new shared project or clear your search criteria."
          action={<Button onClick={() => setModalOpen(true)}>Create project</Button>}
        />
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-2 gap-5">
          {filtered.map((p) => (
            <Link key={p.id} to={`/app/projects/${p.id}`}>
              <Card className="p-6 h-full flex flex-col hover:border-accent/40 hover:shadow-elevated transition-all">
                <div className="flex items-start justify-between gap-3">
                  <div className="flex flex-wrap items-center gap-2">
                    <Badge className={PROJECT_STATUS_META[p.status].badge}>
                      {PROJECT_STATUS_META[p.status].label}
                    </Badge>
                    <Badge className={PROJECT_PRIORITY_META[p.priority].badge}>
                      {PROJECT_PRIORITY_META[p.priority].label}
                    </Badge>
                  </div>
                  <ArrowRight className="h-4 w-4 text-muted shrink-0" />
                </div>

                <h3 className="mt-4 text-xl font-semibold text-ink">{p.name}</h3>
                <p className="mt-1.5 text-sm text-muted line-clamp-2 flex-1">
                  {p.description || 'No description provided.'}
                </p>

                <div className="mt-5 space-y-2">
                  <div className="flex items-center justify-between text-xs">
                    <span className="text-muted font-medium">Progress</span>
                    <span className="font-mono font-semibold text-ink">{p.progress ?? 0}%</span>
                  </div>
                  <ProgressBar
                    value={p.progress ?? 0}
                    tone={p.progress === 100 ? 'seal' : 'accent'}
                  />
                </div>

                <div className="mt-5 pt-4 border-t border-line flex flex-wrap items-center justify-between gap-2 text-xs text-muted">
                  <span className="inline-flex items-center gap-1.5">
                    <Building2 className="h-3.5 w-3.5 text-accent" />
                    {(p.participatingOrgs || [p.organizationName || 'Atlas']).join(' · ')}
                  </span>
                  <span className="inline-flex items-center gap-1">
                    <Calendar className="h-3.5 w-3.5" />
                    {formatDate(p.endDate)}
                  </span>
                </div>
              </Card>
            </Link>
          ))}
        </div>
      )}

      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Create project"
        subtitle="Launch a collaborative project across organizations."
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Project name"
            value={form.name}
            onChange={(e) => setForm({ ...form, name: e.target.value })}
            required
          />
          <Textarea
            label="Description"
            rows={3}
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Select
              label="Status"
              value={form.status}
              onChange={(e) => setForm({ ...form, status: e.target.value as ProjectStatus })}
            >
              <option value="PLANNING">Planning</option>
              <option value="ACTIVE">Active</option>
              <option value="ON_HOLD">On Hold</option>
              <option value="COMPLETED">Completed</option>
            </Select>
            <Select
              label="Priority"
              value={form.priority}
              onChange={(e) => setForm({ ...form, priority: e.target.value as ProjectPriority })}
            >
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
              <option value="CRITICAL">Critical</option>
            </Select>
          </div>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Start date"
              type="date"
              value={form.startDate}
              onChange={(e) => setForm({ ...form, startDate: e.target.value })}
            />
            <Input
              label="Target end date"
              type="date"
              value={form.endDate}
              onChange={(e) => setForm({ ...form, endDate: e.target.value })}
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" type="button" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit">Create project</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
