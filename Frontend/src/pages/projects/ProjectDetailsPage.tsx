import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Building2, Calendar, Flag, CheckCircle2 } from 'lucide-react';
import { Card, Badge, ProgressBar } from '../../components/common/Card';
import { PageHeader, LoadingSkeleton } from '../../components/common/Modal';
import { Button } from '../../components/common/Button';
import { projectService } from '../../services/projectService';
import { taskService } from '../../services/taskService';
import { PROJECT_PRIORITY_META, PROJECT_STATUS_META, TASK_STATUS_META } from '../../utils/labels';
import { formatCurrency, formatDate } from '../../utils/format';
import type { Milestone, Project, ProjectParticipant } from '../../types/project';
import type { Task } from '../../types/task';

export function ProjectDetailsPage() {
  const { id } = useParams();
  const projectId = Number(id);
  const [project, setProject] = useState<Project | null>(null);
  const [milestones, setMilestones] = useState<Milestone[]>([]);
  const [participants, setParticipants] = useState<ProjectParticipant[]>([]);
  const [tasks, setTasks] = useState<Task[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      projectService.getById(projectId),
      projectService.getMilestones(projectId),
      projectService.getParticipants(projectId),
      taskService.getAll(),
    ])
      .then(([p, m, part, allTasks]) => {
        setProject(p);
        setMilestones(m);
        setParticipants(part);
        setTasks(allTasks.filter((t) => t.projectId === projectId));
      })
      .finally(() => setLoading(false));
  }, [projectId]);

  if (loading) return <LoadingSkeleton rows={4} />;
  if (!project) {
    return (
      <div className="space-y-3">
        <p className="text-muted">Project not found.</p>
        <Link to="/app/projects" className="text-accent hover:underline text-sm font-medium">
          Back to projects
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <Link
        to="/app/projects"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-ink"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to projects
      </Link>

      <PageHeader
        title={project.name}
        description={project.description}
        actions={
          <Link to="/app/tasks">
            <Button>Open Task Board</Button>
          </Link>
        }
      />

      <div className="grid grid-cols-1 md:grid-cols-4 gap-4">
        <Card className="p-5">
          <div className="text-xs font-medium text-muted mb-2">Status & Priority</div>
          <div className="flex flex-wrap gap-2">
            <Badge className={PROJECT_STATUS_META[project.status].badge}>
              {PROJECT_STATUS_META[project.status].label}
            </Badge>
            <Badge className={PROJECT_PRIORITY_META[project.priority].badge}>
              {PROJECT_PRIORITY_META[project.priority].label}
            </Badge>
          </div>
        </Card>
        <Card className="p-5">
          <div className="text-xs font-medium text-muted mb-2">Overall Progress</div>
          <div className="flex items-center gap-3">
            <ProgressBar value={project.progress ?? 0} tone="accent" className="flex-1" />
            <span className="font-mono text-sm font-bold text-ink">{project.progress ?? 0}%</span>
          </div>
        </Card>
        <Card className="p-5">
          <div className="text-xs font-medium text-muted mb-1 flex items-center gap-1.5">
            <Calendar className="h-3.5 w-3.5" />
            Schedule
          </div>
          <div className="text-sm font-semibold text-ink">
            {formatDate(project.startDate)} → {formatDate(project.endDate)}
          </div>
        </Card>
        <Card className="p-5">
          <div className="text-xs font-medium text-muted mb-1">Budget Snapshot</div>
          <div className="text-sm font-semibold text-ink">
            {formatCurrency(project.budgetConsumed ?? 0)} /{' '}
            {formatCurrency(project.budgetAllocated ?? 0)}
          </div>
        </Card>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <Card className="p-6">
          <div className="flex items-center gap-2 mb-4">
            <Flag className="h-4 w-4 text-accent" />
            <h2 className="text-base font-semibold text-ink">Milestones ({milestones.length})</h2>
          </div>
          <div className="space-y-3">
            {milestones.map((m) => (
              <div key={m.id} className="rounded-xl border border-line p-3.5">
                <div className="flex items-start justify-between gap-2">
                  <span className="text-sm font-semibold text-ink">{m.name}</span>
                  <CheckCircle2
                    className={`h-4 w-4 shrink-0 ${
                      m.status === 'COMPLETED' ? 'text-seal' : 'text-slate-300'
                    }`}
                  />
                </div>
                {m.description && <p className="mt-1 text-xs text-muted">{m.description}</p>}
                <p className="mt-2 text-[11px] font-medium text-muted">
                  Due {formatDate(m.dueDate)} · {m.status}
                </p>
              </div>
            ))}
            {milestones.length === 0 && (
              <p className="text-sm text-muted">No milestones recorded yet.</p>
            )}
          </div>
        </Card>

        <Card className="p-6">
          <div className="flex items-center gap-2 mb-4">
            <Building2 className="h-4 w-4 text-accent" />
            <h2 className="text-base font-semibold text-ink">
              Participating Organizations ({participants.length})
            </h2>
          </div>
          <div className="space-y-3">
            {participants.map((part) => (
              <div
                key={part.id}
                className="flex items-center justify-between rounded-xl border border-line p-3.5"
              >
                <div>
                  <div className="text-sm font-semibold text-ink">
                    {part.organizationName || `Org #${part.organizationId}`}
                  </div>
                  <div className="text-xs text-muted">
                    Invited {formatDate(part.invitedAt)}
                  </div>
                </div>
                <Badge
                  className={
                    part.status === 'ACTIVE'
                      ? 'bg-emerald-50 text-seal border-emerald-200'
                      : 'bg-amber-50 text-amber-700 border-amber-200'
                  }
                >
                  {part.status}
                </Badge>
              </div>
            ))}
          </div>
        </Card>

        <Card className="p-6">
          <h2 className="text-base font-semibold text-ink mb-4">Project Tasks ({tasks.length})</h2>
          <div className="space-y-2.5">
            {tasks.map((t) => (
              <Link
                key={t.id}
                to="/app/tasks"
                className="block rounded-xl border border-line p-3 hover:border-accent/40 transition-colors"
              >
                <div className="flex items-start justify-between gap-2">
                  <span className="text-sm font-medium text-ink">{t.title}</span>
                  <Badge className={TASK_STATUS_META[t.status].badge}>
                    {TASK_STATUS_META[t.status].label}
                  </Badge>
                </div>
                <div className="mt-1 text-xs text-muted">
                  {t.assigneeName || 'Unassigned'} · Due {formatDate(t.dueDate)}
                </div>
              </Link>
            ))}
            {tasks.length === 0 && <p className="text-sm text-muted">No tasks assigned yet.</p>}
          </div>
        </Card>
      </div>
    </div>
  );
}
