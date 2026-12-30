import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Mail, MapPin, Phone, Plus, Trash2, Users } from 'lucide-react';
import { Card, Badge, Avatar } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input, Select } from '../../components/common/Input';
import { Modal, PageHeader, LoadingSkeleton } from '../../components/common/Modal';
import { organizationService } from '../../services/organizationService';
import { useToast } from '../../context/ToastContext';
import type { Organization, OrganizationMember, Team } from '../../types/organization';

export function OrganizationDetailsPage() {
  const { id = '' } = useParams();
  const { showToast } = useToast();
  const [org, setOrg] = useState<Organization | null>(null);
  const [teams, setTeams] = useState<Team[]>([]);
  const [members, setMembers] = useState<OrganizationMember[]>([]);
  const [loading, setLoading] = useState(true);
  const [memberModal, setMemberModal] = useState(false);
  const [form, setForm] = useState({ fullName: '', email: '', role: 'MEMBER', teamName: '' });

  useEffect(() => {
    Promise.all([
      organizationService.getById(id),
      organizationService.getTeamsByOrg(id),
      organizationService.getMembersByOrg(id),
    ])
      .then(([o, t, m]) => {
        setOrg(o);
        setTeams(t);
        setMembers(m);
      })
      .finally(() => setLoading(false));
  }, [id]);

  const handleAddMember = async (e: React.FormEvent) => {
    e.preventDefault();
    const created = await organizationService.addMember(id, form);
    setMembers((prev) => [created, ...prev]);
    setMemberModal(false);
    setForm({ fullName: '', email: '', role: 'MEMBER', teamName: '' });
    showToast(`${created.fullName} added to ${org?.name}`);
  };

  const handleRemoveMember = async (memberId: string) => {
    await organizationService.removeMember(id, memberId);
    setMembers((prev) => prev.filter((m) => m.id !== memberId));
    showToast('Member removed', 'info');
  };

  if (loading) return <LoadingSkeleton rows={4} />;
  if (!org) {
    return (
      <div className="space-y-4">
        <p className="text-muted">Organization not found.</p>
        <Link to="/app/organizations" className="text-accent hover:underline text-sm font-medium">
          Back to organizations
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-6 animate-fade-in">
      <Link
        to="/app/organizations"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-muted hover:text-ink"
      >
        <ArrowLeft className="h-4 w-4" />
        Back to organizations
      </Link>

      <PageHeader
        title={org.name}
        description={org.description || 'Organization profile and team management.'}
        actions={
          <Button onClick={() => setMemberModal(true)}>
            <Plus className="h-4 w-4" />
            Add member
          </Button>
        }
      />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <Card className="p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-ink">Organization Profile</h2>
            <Badge
              className={
                org.status === 'ACTIVE'
                  ? 'bg-emerald-50 text-seal border-emerald-200'
                  : 'bg-amber-50 text-amber-700 border-amber-200'
              }
            >
              {org.status}
            </Badge>
          </div>
          <div className="space-y-3 text-sm text-muted">
            <div className="flex items-center gap-2.5">
              <Mail className="h-4 w-4 text-accent shrink-0" />
              <span className="truncate">{org.email || '—'}</span>
            </div>
            <div className="flex items-center gap-2.5">
              <Phone className="h-4 w-4 text-accent shrink-0" />
              <span>{org.phone || '—'}</span>
            </div>
            <div className="flex items-center gap-2.5">
              <MapPin className="h-4 w-4 text-accent shrink-0" />
              <span>{org.address || '—'}</span>
            </div>
          </div>

          <div className="pt-4 border-t border-line">
            <h3 className="text-xs font-semibold uppercase tracking-wider text-muted mb-3">
              Teams ({teams.length})
            </h3>
            {teams.length === 0 ? (
              <p className="text-xs text-muted">No teams configured yet.</p>
            ) : (
              <div className="space-y-2">
                {teams.map((t) => (
                  <div key={t.id} className="rounded-xl border border-line bg-canvas px-3 py-2">
                    <div className="text-sm font-medium text-ink">{t.name}</div>
                    {t.description && <div className="text-xs text-muted">{t.description}</div>}
                  </div>
                ))}
              </div>
            )}
          </div>
        </Card>

        <Card className="lg:col-span-2 overflow-hidden">
          <div className="flex items-center justify-between border-b border-line px-6 py-4">
            <div className="flex items-center gap-2">
              <Users className="h-4 w-4 text-accent" />
              <h2 className="text-base font-semibold text-ink">Members ({members.length})</h2>
            </div>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-canvas text-xs uppercase tracking-wider text-muted border-b border-line">
                <tr>
                  <th className="px-6 py-3 text-left font-semibold">Member</th>
                  <th className="px-6 py-3 text-left font-semibold">Team</th>
                  <th className="px-6 py-3 text-left font-semibold">Role</th>
                  <th className="px-6 py-3 text-left font-semibold">Status</th>
                  <th className="px-6 py-3 text-right font-semibold">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {members.map((m) => (
                  <tr key={m.id} className="hover:bg-canvas/60 transition-colors">
                    <td className="px-6 py-3.5">
                      <div className="flex items-center gap-3">
                        <Avatar name={m.fullName || m.email || 'Member'} size="sm" />
                        <div>
                          <div className="font-medium text-ink">{m.fullName || 'Unnamed'}</div>
                          <div className="text-xs text-muted">{m.email}</div>
                        </div>
                      </div>
                    </td>
                    <td className="px-6 py-3.5 text-muted">{m.teamName || 'General'}</td>
                    <td className="px-6 py-3.5">
                      <Badge className="bg-indigo-50 text-accent border-indigo-200">{m.role}</Badge>
                    </td>
                    <td className="px-6 py-3.5">
                      <Badge className="bg-emerald-50 text-seal border-emerald-200">{m.status}</Badge>
                    </td>
                    <td className="px-6 py-3.5 text-right">
                      <button
                        onClick={() => handleRemoveMember(m.id)}
                        className="rounded-lg p-1.5 text-muted hover:bg-red-50 hover:text-red-600 transition-colors"
                        aria-label="Remove member"
                      >
                        <Trash2 className="h-4 w-4" />
                      </button>
                    </td>
                  </tr>
                ))}
                {members.length === 0 && (
                  <tr>
                    <td colSpan={5} className="px-6 py-10 text-center text-muted">
                      No members in this organization yet.
                    </td>
                  </tr>
                )}
              </tbody>
            </table>
          </div>
        </Card>
      </div>

      <Modal
        open={memberModal}
        onClose={() => setMemberModal(false)}
        title="Add member"
        subtitle={`Invite a collaborator into ${org.name}.`}
      >
        <form onSubmit={handleAddMember} className="space-y-4">
          <Input
            label="Full name"
            value={form.fullName}
            onChange={(e) => setForm({ ...form, fullName: e.target.value })}
            required
          />
          <Input
            label="Email"
            type="email"
            value={form.email}
            onChange={(e) => setForm({ ...form, email: e.target.value })}
            required
          />
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Select
              label="Role"
              value={form.role}
              onChange={(e) => setForm({ ...form, role: e.target.value })}
            >
              <option value="ADMIN">Admin</option>
              <option value="PROJECT_MANAGER">Project Manager</option>
              <option value="FINANCE_LEAD">Finance Lead</option>
              <option value="MEMBER">Member</option>
            </Select>
            <Input
              label="Team"
              value={form.teamName}
              onChange={(e) => setForm({ ...form, teamName: e.target.value })}
              placeholder="Operations"
            />
          </div>
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" type="button" onClick={() => setMemberModal(false)}>
              Cancel
            </Button>
            <Button type="submit">Add member</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
