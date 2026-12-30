import { useEffect, useState } from 'react';
import { Bell, CheckCheck, Check, Trash2, AlertTriangle, Handshake, Clock, Info } from 'lucide-react';
import { Card, Badge } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { PageHeader, LoadingSkeleton, EmptyState } from '../../components/common/Modal';
import { notificationService } from '../../services/notificationService';
import { useToast } from '../../context/ToastContext';
import { formatRelativeTime } from '../../utils/format';
import type { AppNotification } from '../../types/notification';

export function NotificationsPage() {
  const { showToast } = useToast();
  const [items, setItems] = useState<AppNotification[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<'ALL' | 'UNREAD' | 'READ'>('ALL');

  useEffect(() => {
    notificationService
      .getAll()
      .then(setItems)
      .finally(() => setLoading(false));
  }, []);

  const unreadCount = items.filter((n) => !n.isRead).length;
  const filtered = items.filter((n) => {
    if (filter === 'UNREAD') return !n.isRead;
    if (filter === 'READ') return n.isRead;
    return true;
  });

  const handleMarkRead = async (id: string) => {
    const updated = await notificationService.markAsRead(id);
    setItems((prev) => prev.map((n) => (n.id === id ? updated : n)));
  };

  const handleMarkAllRead = async () => {
    const updated = await notificationService.markAllAsRead();
    setItems(updated);
    showToast('All notifications marked as read');
  };

  const handleDelete = async (id: string) => {
    await notificationService.remove(id);
    setItems((prev) => prev.filter((n) => n.id !== id));
    showToast('Notification removed', 'info');
  };

  const renderIcon = (type: string) => {
    if (type === 'BUDGET_ALERT') return <AlertTriangle className="h-4 w-4 text-amber-600" />;
    if (type === 'COLLABORATION') return <Handshake className="h-4 w-4 text-seal" />;
    if (type === 'TASK_DEADLINE') return <Clock className="h-4 w-4 text-accent" />;
    return <Info className="h-4 w-4 text-slate-600" />;
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Notifications"
        description="Stay on top of task deadlines, budget threshold alerts, and collaboration updates."
        actions={
          <Button variant="secondary" onClick={handleMarkAllRead} disabled={unreadCount === 0}>
            <CheckCheck className="h-4 w-4" />
            Mark all as read
          </Button>
        }
      />

      <div className="flex flex-wrap gap-2">
        {(['ALL', 'UNREAD', 'READ'] as const).map((tab) => (
          <button
            key={tab}
            onClick={() => setFilter(tab)}
            className={`rounded-full px-4 py-1.5 text-xs font-semibold border transition-colors ${
              filter === tab
                ? 'border-accent bg-accent-soft text-accent'
                : 'border-line bg-surface text-muted hover:text-ink'
            }`}
          >
            {tab === 'ALL'
              ? `All (${items.length})`
              : tab === 'UNREAD'
              ? `Unread (${unreadCount})`
              : `Read (${items.length - unreadCount})`}
          </button>
        ))}
      </div>

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Bell className="h-6 w-6" />}
          title="All caught up"
          description="No notifications match the current filter."
        />
      ) : (
        <Card className="divide-y divide-line overflow-hidden">
          {filtered.map((n) => (
            <div
              key={n.id}
              className={`flex flex-col sm:flex-row sm:items-center justify-between gap-4 px-5 py-4 transition-colors ${
                n.isRead ? 'bg-surface' : 'bg-accent-soft/35'
              }`}
            >
              <div className="flex items-start gap-3.5 min-w-0">
                <div className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-surface border border-line">
                  {renderIcon(n.type)}
                </div>
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <h3 className="text-sm font-semibold text-ink">{n.title}</h3>
                    {!n.isRead && (
                      <Badge className="bg-accent text-white border-accent px-2 py-0 text-[10px]">
                        New
                      </Badge>
                    )}
                  </div>
                  <p className="mt-0.5 text-sm text-muted">{n.message}</p>
                  <p className="mt-1 text-xs text-muted">{formatRelativeTime(n.createdAt)}</p>
                </div>
              </div>

              <div className="flex items-center gap-2 shrink-0 self-end sm:self-center">
                {!n.isRead && (
                  <Button size="sm" variant="secondary" onClick={() => handleMarkRead(n.id)}>
                    <Check className="h-3.5 w-3.5" />
                    Read
                  </Button>
                )}
                <button
                  onClick={() => handleDelete(n.id)}
                  className="rounded-lg p-2 text-muted hover:bg-red-50 hover:text-red-600 transition-colors"
                  aria-label="Delete notification"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </Card>
      )}
    </div>
  );
}
