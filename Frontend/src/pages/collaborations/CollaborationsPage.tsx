import React, { useEffect, useState } from 'react';
import {
  Check,
  X,
  Plus,
  Send,
  Handshake,
  MessageSquare,
  ArrowUpRight,
  ArrowDownLeft,
} from 'lucide-react';
import { Card, Badge, Avatar } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input, Textarea } from '../../components/common/Input';
import { Modal, PageHeader, LoadingSkeleton } from '../../components/common/Modal';
import { collaborationService } from '../../services/collaborationService';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { PARTNERSHIP_STATUS_META } from '../../utils/labels';
import { formatDate, formatRelativeTime } from '../../utils/format';
import type { CollaborationMessage, Discussion, Partnership } from '../../types/collaboration';

export function CollaborationsPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [tab, setTab] = useState<'requests' | 'discussions'>('requests');
  const [directionFilter, setDirectionFilter] = useState<'ALL' | 'SENT' | 'RECEIVED'>('ALL');
  const [partnerships, setPartnerships] = useState<Partnership[]>([]);
  const [discussions, setDiscussions] = useState<Discussion[]>([]);
  const [selectedDisc, setSelectedDisc] = useState<Discussion | null>(null);
  const [messages, setMessages] = useState<CollaborationMessage[]>([]);
  const [msgText, setMsgText] = useState('');
  const [loading, setLoading] = useState(true);
  const [inviteOpen, setInviteOpen] = useState(false);
  const [inviteForm, setInviteForm] = useState({ partnerOrganizationName: '', message: '' });

  useEffect(() => {
    Promise.all([
      collaborationService.getPartnerships(),
      collaborationService.getDiscussions(),
    ])
      .then(([p, d]) => {
        setPartnerships(p);
        setDiscussions(d);
        if (d.length > 0) setSelectedDisc(d[0]);
      })
      .finally(() => setLoading(false));
  }, []);

  useEffect(() => {
    if (!selectedDisc) return;
    collaborationService.getMessages(selectedDisc.id).then(setMessages);
  }, [selectedDisc]);

  const handleStatus = async (id: string, status: 'ACCEPTED' | 'REJECTED') => {
    const updated = await collaborationService.updatePartnershipStatus(id, status);
    setPartnerships((prev) => prev.map((p) => (p.id === id ? updated : p)));
    showToast(`Collaboration ${status.toLowerCase()}`, status === 'ACCEPTED' ? 'success' : 'info');
  };

  const handleInvite = async (e: React.FormEvent) => {
    e.preventDefault();
    const created = await collaborationService.createPartnership({
      partnerOrganizationName: inviteForm.partnerOrganizationName,
      message: inviteForm.message,
      invitedByName: user ? `${user.firstName} ${user.lastName}` : 'Sana Ben Ali',
      organizationName: user?.organizationName || 'Atlas Logistics',
    });
    setPartnerships((prev) => [created, ...prev]);
    setInviteOpen(false);
    setInviteForm({ partnerOrganizationName: '', message: '' });
    showToast(`Invitation sent to ${created.partnerOrganizationName}`);
  };

  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedDisc || !msgText.trim()) return;
    const created = await collaborationService.sendMessage(selectedDisc.id, {
      authorId: user?.id || 'u-demo',
      authorName: user ? `${user.firstName} ${user.lastName}` : 'Sana Ben Ali',
      authorOrg: user?.organizationName || 'Atlas Logistics',
      content: msgText.trim(),
    });
    setMessages((prev) => [...prev, created]);
    setMsgText('');
  };

  const filteredPartnerships = partnerships.filter(
    (p) => directionFilter === 'ALL' || p.direction === directionFilter,
  );

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Collaborations"
        description="Manage inter-company partnership invitations and threaded cross-organization discussions."
        actions={
          <Button onClick={() => setInviteOpen(true)}>
            <Plus className="h-4 w-4" />
            Invite partner
          </Button>
        }
      />

      <div className="inline-flex rounded-xl border border-line bg-surface p-1">
        <button
          onClick={() => setTab('requests')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${
            tab === 'requests' ? 'bg-accent-soft text-accent' : 'text-muted hover:text-ink'
          }`}
        >
          <Handshake className="h-4 w-4" />
          Partnerships ({partnerships.length})
        </button>
        <button
          onClick={() => setTab('discussions')}
          className={`inline-flex items-center gap-2 rounded-lg px-4 py-2 text-sm font-semibold transition-colors ${
            tab === 'discussions' ? 'bg-accent-soft text-accent' : 'text-muted hover:text-ink'
          }`}
        >
          <MessageSquare className="h-4 w-4" />
          Discussions ({discussions.length})
        </button>
      </div>

      {loading ? (
        <LoadingSkeleton rows={3} />
      ) : tab === 'requests' ? (
        <div className="space-y-4">
          <div className="flex flex-wrap gap-2">
            {(['ALL', 'RECEIVED', 'SENT'] as const).map((dir) => (
              <button
                key={dir}
                onClick={() => setDirectionFilter(dir)}
                className={`rounded-full px-3.5 py-1.5 text-xs font-semibold border transition-colors ${
                  directionFilter === dir
                    ? 'border-accent bg-accent-soft text-accent'
                    : 'border-line bg-surface text-muted hover:text-ink'
                }`}
              >
                {dir === 'ALL' ? 'All requests' : dir === 'RECEIVED' ? 'Received' : 'Sent'}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
            {filteredPartnerships.map((p) => {
              const meta = PARTNERSHIP_STATUS_META[p.status];
              return (
                <Card key={p.id} className="p-5 flex flex-col gap-4">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-accent-soft text-accent">
                        {p.direction === 'RECEIVED' ? (
                          <ArrowDownLeft className="h-5 w-5" />
                        ) : (
                          <ArrowUpRight className="h-5 w-5" />
                        )}
                      </div>
                      <div>
                        <h3 className="text-base font-semibold text-ink">
                          {p.direction === 'RECEIVED'
                            ? p.organizationName
                            : p.partnerOrganizationName}
                        </h3>
                        <p className="text-xs text-muted">
                          {p.direction === 'RECEIVED' ? 'Received from' : 'Sent to partner'} ·{' '}
                          {formatDate(p.createdAt)}
                        </p>
                      </div>
                    </div>
                    <Badge className={meta.badge}>{meta.label}</Badge>
                  </div>

                  {p.message && (
                    <p className="text-sm text-muted bg-canvas rounded-xl p-3 border border-line">
                      {p.message}
                    </p>
                  )}

                  <div className="flex items-center justify-between pt-2 border-t border-line text-xs text-muted">
                    <span>
                      By <strong className="text-ink">{p.invitedByName || 'Member'}</strong> ·{' '}
                      {p.sharedProjectsCount ?? 0} shared project(s)
                    </span>
                    {p.status === 'PENDING' && p.direction === 'RECEIVED' && (
                      <div className="flex items-center gap-2">
                        <Button
                          size="sm"
                          variant="secondary"
                          onClick={() => handleStatus(p.id, 'REJECTED')}
                        >
                          <X className="h-3.5 w-3.5" />
                          Decline
                        </Button>
                        <Button
                          size="sm"
                          variant="seal"
                          onClick={() => handleStatus(p.id, 'ACCEPTED')}
                        >
                          <Check className="h-3.5 w-3.5" />
                          Accept
                        </Button>
                      </div>
                    )}
                  </div>
                </Card>
              );
            })}
          </div>
        </div>
      ) : (
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
          <Card className="lg:col-span-4 p-3 space-y-1.5">
            {discussions.map((d) => (
              <button
                key={d.id}
                onClick={() => setSelectedDisc(d)}
                className={`w-full text-left rounded-xl p-3.5 transition-colors ${
                  selectedDisc?.id === d.id
                    ? 'bg-accent-soft border border-accent/30'
                    : 'hover:bg-canvas border border-transparent'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <span className="text-sm font-semibold text-ink">{d.titre}</span>
                  <span className="font-mono text-[11px] text-muted">{d.messageCount ?? 0}</span>
                </div>
                <p className="mt-0.5 text-xs text-muted truncate">{d.projectName}</p>
              </button>
            ))}
          </Card>

          <Card className="lg:col-span-8 flex flex-col min-h-[420px]">
            {selectedDisc ? (
              <>
                <div className="border-b border-line px-5 py-4">
                  <h3 className="text-base font-semibold text-ink">{selectedDisc.titre}</h3>
                  <p className="text-xs text-muted mt-0.5">{selectedDisc.description}</p>
                </div>
                <div className="flex-1 overflow-y-auto p-5 space-y-4">
                  {messages.map((m) => (
                    <div key={m.id} className="flex gap-3">
                      <Avatar name={m.authorName || 'User'} size="sm" />
                      <div className="flex-1 rounded-2xl border border-line bg-canvas/70 px-4 py-3">
                        <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                          <span>
                            <strong className="text-ink">{m.authorName}</strong>{' '}
                            <span className="text-muted">· {m.authorOrg}</span>
                          </span>
                          <span className="text-muted">{formatRelativeTime(m.sentAt)}</span>
                        </div>
                        <p className="mt-1.5 text-sm text-ink leading-relaxed">{m.content}</p>
                      </div>
                    </div>
                  ))}
                </div>
                <form
                  onSubmit={handleSendMessage}
                  className="border-t border-line p-4 flex items-center gap-2.5"
                >
                  <input
                    value={msgText}
                    onChange={(e) => setMsgText(e.target.value)}
                    placeholder="Write a message (use @name to mention)..."
                    className="flex-1 rounded-xl border border-line bg-canvas px-3.5 py-2.5 text-sm focus:border-accent focus:bg-surface focus:outline-none focus:ring-2 focus:ring-accent/15"
                  />
                  <Button type="submit">
                    <Send className="h-4 w-4" />
                    Send
                  </Button>
                </form>
              </>
            ) : (
              <div className="p-10 text-center text-sm text-muted">
                Select a discussion thread to view messages.
              </div>
            )}
          </Card>
        </div>
      )}

      <Modal
        open={inviteOpen}
        onClose={() => setInviteOpen(false)}
        title="Send partnership invitation"
        subtitle="Request a formal collaboration with another organization."
      >
        <form onSubmit={handleInvite} className="space-y-4">
          <Input
            label="Partner organization name"
            value={inviteForm.partnerOrganizationName}
            onChange={(e) =>
              setInviteForm({ ...inviteForm, partnerOrganizationName: e.target.value })
            }
            placeholder="e.g. Nordic Steel"
            required
          />
          <Textarea
            label="Message"
            rows={3}
            value={inviteForm.message}
            onChange={(e) => setInviteForm({ ...inviteForm, message: e.target.value })}
            placeholder="Share context about the joint project..."
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" type="button" onClick={() => setInviteOpen(false)}>
              Cancel
            </Button>
            <Button type="submit">Send invitation</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
