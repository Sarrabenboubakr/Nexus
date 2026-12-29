import React, { useEffect, useState } from 'react';
import { Plus, LayoutGrid, List, Calendar, MessageSquare, X } from 'lucide-react';
import { Card, Badge, Avatar } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input, Select, Textarea } from '../../components/common/Input';
import { Modal, PageHeader, LoadingSkeleton } from '../../components/common/Modal';
import { taskService } from '../../services/taskService';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { TASK_PRIORITY_META, TASK_STATUS_META } from '../../utils/labels';
import { formatRelativeTime, formatShortDate, isOverdue } from '../../utils/format';
import type { Task, TaskComment, TaskPriority, TaskStatus } from '../../types/task';

const COLUMNS: TaskStatus[] = ['TODO', 'IN_PROGRESS', 'REVIEW', 'DONE', 'BLOCKED'];

export function TasksPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [tasks, setTasks] = useState<Task[]>([]);
  const [loading, setLoading] = useState(true);
  const [view, setView] = useState<'kanban' | 'list'>('kanban');
  const [modalOpen, setModalOpen] = useState(false);
  const [selectedTask, setSelectedTask] = useState<Task | null>(null);
  const [comments, setComments] = useState<TaskComment[]>([]);
  const [commentText, setCommentText] = useState('');
  const [form, setForm] = useState({
    title: '',
    description: '',
    projectName: 'South Bridge Logistics Hub',
    priority: 'MEDIUM' as TaskPriority,
    dueDate: '2027-01-15',
    assigneeName: 'Sana Ben Ali',
  });

  useEffect(() => {
    taskService
      .getAll()
      .then(setTasks)
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (!selectedTask) return;
    taskService.getComments(selectedTask.id).then(setComments);
  }, [selectedTask]);

  const handleStatusChange = async (taskId: number, status: TaskStatus) => {
    const updated = await taskService.update(taskId, { status });
    setTasks((prev) => prev.map((t) => (t.id === taskId ? updated : t)));
    if (selectedTask?.id === taskId) setSelectedTask(updated);
    showToast(`Task moved to ${TASK_STATUS_META[status].label}`);
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    const created = await taskService.create({
      ...form,
      projectId: 1,
      status: 'TODO',
      assigneeOrg: user?.organizationName || 'Atlas Logistics',
    });
    setTasks((prev) => [created, ...prev]);
    setModalOpen(false);
    setForm({
      title: '',
      description: '',
      projectName: 'South Bridge Logistics Hub',
      priority: 'MEDIUM',
      dueDate: '2027-01-15',
      assigneeName: 'Sana Ben Ali',
    });
    showToast('Task created');
  };

  const handleAddComment = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedTask || !commentText.trim()) return;
    const created = await taskService.addComment(selectedTask.id, {
      userId: user?.id || 'u-demo',
      authorName: user ? `${user.firstName} ${user.lastName}` : 'Sana Ben Ali',
      content: commentText.trim(),
    });
    setComments((prev) => [...prev, created]);
    setCommentText('');
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Tasks"
        description="Coordinate deliverables across partner teams with a live Kanban board and list view."
        actions={
          <>
            <div className="inline-flex rounded-xl border border-line bg-surface p-1">
              <button
                onClick={() => setView('kanban')}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                  view === 'kanban' ? 'bg-accent-soft text-accent' : 'text-muted hover:text-ink'
                }`}
              >
                <LayoutGrid className="h-3.5 w-3.5" />
                Board
              </button>
              <button
                onClick={() => setView('list')}
                className={`inline-flex items-center gap-1.5 rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                  view === 'list' ? 'bg-accent-soft text-accent' : 'text-muted hover:text-ink'
                }`}
              >
                <List className="h-3.5 w-3.5" />
                List
              </button>
            </div>
            <Button onClick={() => setModalOpen(true)}>
              <Plus className="h-4 w-4" />
              New task
            </Button>
          </>
        }
      />

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : view === 'kanban' ? (
        <div className="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-5 gap-4 items-start">
          {COLUMNS.map((status) => {
            const colTasks = tasks.filter((t) => t.status === status);
            const meta = TASK_STATUS_META[status];
            return (
              <div
                key={status}
                className="rounded-2xl border border-line bg-surface/60 p-3 min-h-[300px]"
              >
                <div className="flex items-center justify-between px-1 mb-3">
                  <div className="flex items-center gap-2">
                    <span className={`h-2 w-2 rounded-full ${meta.dot}`} />
                    <h3 className="text-xs font-bold uppercase tracking-wider text-ink">
                      {meta.label}
                    </h3>
                  </div>
                  <span className="font-mono text-xs font-semibold text-muted">
                    {colTasks.length}
                  </span>
                </div>
                <div className="space-y-3">
                  {colTasks.map((t) => {
                    const overdue = isOverdue(t.dueDate, t.status);
                    return (
                      <div
                        key={t.id}
                        onClick={() => setSelectedTask(t)}
                        className="cursor-pointer rounded-xl border border-line bg-surface p-3.5 shadow-card hover:border-accent/50 transition-all"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <Badge className={TASK_PRIORITY_META[t.priority].badge}>
                            {TASK_PRIORITY_META[t.priority].label}
                          </Badge>
                          <span className="font-mono text-[10px] text-muted">#{t.id}</span>
                        </div>
                        <h4 className="mt-2.5 text-sm font-semibold text-ink leading-snug">
                          {t.title}
                        </h4>
                        <p className="mt-1 text-xs text-muted truncate">{t.projectName}</p>
                        <div className="mt-3 pt-2.5 border-t border-line flex items-center justify-between">
                          <Avatar name={t.assigneeName || 'U'} size="xs" />
                          <span
                            className={`inline-flex items-center gap-1 text-[11px] ${
                              overdue ? 'text-red-600 font-semibold' : 'text-muted'
                            }`}
                          >
                            <Calendar className="h-3 w-3" />
                            {formatShortDate(t.dueDate)}
                          </span>
                        </div>
                      </div>
                    );
                  })}
                  {colTasks.length === 0 && (
                    <div className="rounded-xl border border-dashed border-line py-8 text-center text-xs text-muted">
                      No tasks
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-canvas text-xs uppercase tracking-wider text-muted border-b border-line">
                <tr>
                  <th className="px-5 py-3 text-left font-semibold">Task</th>
                  <th className="px-5 py-3 text-left font-semibold">Project</th>
                  <th className="px-5 py-3 text-left font-semibold">Assignee</th>
                  <th className="px-5 py-3 text-left font-semibold">Priority</th>
                  <th className="px-5 py-3 text-left font-semibold">Status</th>
                  <th className="px-5 py-3 text-left font-semibold">Due Date</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {tasks.map((t) => (
                  <tr
                    key={t.id}
                    onClick={() => setSelectedTask(t)}
                    className="cursor-pointer hover:bg-canvas/70 transition-colors"
                  >
                    <td className="px-5 py-3.5 font-medium text-ink">{t.title}</td>
                    <td className="px-5 py-3.5 text-muted">{t.projectName}</td>
                    <td className="px-5 py-3.5">
                      <div className="flex items-center gap-2">
                        <Avatar name={t.assigneeName || 'U'} size="xs" />
                        <span className="text-ink">{t.assigneeName || 'Unassigned'}</span>
                      </div>
                    </td>
                    <td className="px-5 py-3.5">
                      <Badge className={TASK_PRIORITY_META[t.priority].badge}>
                        {TASK_PRIORITY_META[t.priority].label}
                      </Badge>
                    </td>
                    <td className="px-5 py-3.5">
                      <Badge className={TASK_STATUS_META[t.status].badge}>
                        {TASK_STATUS_META[t.status].label}
                      </Badge>
                    </td>
                    <td className="px-5 py-3.5 text-muted">{formatShortDate(t.dueDate)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      {/* Task detail drawer */}
      {selectedTask && (
        <div className="fixed inset-0 z-50 flex justify-end">
          <div
            className="fixed inset-0 bg-ink/30 backdrop-blur-[1px]"
            onClick={() => setSelectedTask(null)}
          />
          <aside className="relative z-10 w-full max-w-md bg-surface h-full shadow-elevated flex flex-col animate-slide-in-right">
            <div className="flex items-start justify-between border-b border-line px-6 py-4">
              <div>
                <div className="font-mono text-xs text-muted">Task #{selectedTask.id}</div>
                <h3 className="mt-0.5 text-lg font-bold text-ink">{selectedTask.title}</h3>
              </div>
              <button
                onClick={() => setSelectedTask(null)}
                className="rounded-lg p-1.5 text-muted hover:bg-canvas hover:text-ink"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="flex-1 overflow-y-auto px-6 py-5 space-y-5">
              <p className="text-sm text-muted leading-relaxed">
                {selectedTask.description || 'No description provided.'}
              </p>

              <div className="grid grid-cols-2 gap-4">
                <Select
                  label="Status"
                  value={selectedTask.status}
                  onChange={(e) =>
                    handleStatusChange(selectedTask.id, e.target.value as TaskStatus)
                  }
                >
                  {COLUMNS.map((s) => (
                    <option key={s} value={s}>
                      {TASK_STATUS_META[s].label}
                    </option>
                  ))}
                </Select>
                <div className="space-y-1.5">
                  <div className="text-sm font-medium text-ink">Due date</div>
                  <div className="rounded-xl border border-line bg-canvas px-3.5 py-2.5 text-sm text-ink">
                    {formatShortDate(selectedTask.dueDate)}
                  </div>
                </div>
              </div>

              <div className="rounded-xl border border-line bg-canvas/70 p-4 flex items-center gap-3">
                <Avatar name={selectedTask.assigneeName || 'U'} size="sm" />
                <div>
                  <div className="text-sm font-semibold text-ink">
                    {selectedTask.assigneeName || 'Unassigned'}
                  </div>
                  <div className="text-xs text-muted">
                    {selectedTask.assigneeOrg || selectedTask.projectName}
                  </div>
                </div>
              </div>

              <div className="pt-2 border-t border-line">
                <div className="flex items-center gap-2 text-sm font-semibold text-ink mb-3">
                  <MessageSquare className="h-4 w-4 text-accent" />
                  Comments ({comments.length})
                </div>
                <div className="space-y-3 mb-4">
                  {comments.map((c) => (
                    <div key={c.id} className="rounded-xl border border-line bg-surface p-3">
                      <div className="flex items-center justify-between text-xs">
                        <span className="font-semibold text-ink">{c.authorName || 'Member'}</span>
                        <span className="text-muted">{formatRelativeTime(c.createdAt)}</span>
                      </div>
                      <p className="mt-1 text-sm text-muted">{c.content}</p>
                    </div>
                  ))}
                  {comments.length === 0 && (
                    <p className="text-xs text-muted">No comments yet.</p>
                  )}
                </div>
                <form onSubmit={handleAddComment} className="flex gap-2">
                  <input
                    value={commentText}
                    onChange={(e) => setCommentText(e.target.value)}
                    placeholder="Add a comment..."
                    className="flex-1 rounded-xl border border-line bg-surface px-3 py-2 text-sm focus:border-accent focus:outline-none focus:ring-2 focus:ring-accent/15"
                  />
                  <Button type="submit" size="sm">
                    Post
                  </Button>
                </form>
              </div>
            </div>
          </aside>
        </div>
      )}

      {/* Create Task Modal */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Create task"
        subtitle="Assign a deliverable to any participating company member."
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <Input
            label="Task title"
            value={form.title}
            onChange={(e) => setForm({ ...form, title: e.target.value })}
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
              label="Priority"
              value={form.priority}
              onChange={(e) => setForm({ ...form, priority: e.target.value as TaskPriority })}
            >
              <option value="LOW">Low</option>
              <option value="MEDIUM">Medium</option>
              <option value="HIGH">High</option>
              <option value="URGENT">Urgent</option>
            </Select>
            <Input
              label="Due date"
              type="date"
              value={form.dueDate}
              onChange={(e) => setForm({ ...form, dueDate: e.target.value })}
            />
          </div>
          <Input
            label="Assignee"
            value={form.assigneeName}
            onChange={(e) => setForm({ ...form, assigneeName: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" type="button" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit">Create task</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
