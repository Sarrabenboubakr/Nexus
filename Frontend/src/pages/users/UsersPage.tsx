import React, { useEffect, useState } from 'react';
import { Plus, Search, Shield, Mail, Phone } from 'lucide-react';
import { Card, Badge, Avatar } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input, Select } from '../../components/common/Input';
import { Modal, PageHeader, LoadingSkeleton } from '../../components/common/Modal';
import { userService } from '../../services/userService';
import { useToast } from '../../context/ToastContext';
import { USER_ROLE_LABELS } from '../../utils/labels';
import type { User, UserRole } from '../../types/user';

const ROLE_COLORS: Record<UserRole, string> = {
  ADMIN: 'bg-indigo-50 text-accent border-indigo-200',
  PROJECT_MANAGER: 'bg-emerald-50 text-seal border-emerald-200',
  FINANCE_LEAD: 'bg-amber-50 text-amber-700 border-amber-200',
  MEMBER: 'bg-slate-100 text-slate-700 border-slate-200',
  VIEWER: 'bg-slate-50 text-slate-500 border-slate-200',
};

export function UsersPage() {
  const { showToast } = useToast();
  const [users, setUsers] = useState<User[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [selectedUser, setSelectedUser] = useState<User | null>(null);
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    phone: '',
    role: 'MEMBER' as UserRole,
    organizationName: 'Atlas Logistics',
    jobTitle: '',
  });

  useEffect(() => {
    userService
      .getAll()
      .then(setUsers)
      .finally(() => setLoading(false));
  }, []);

  const filtered = users.filter((u) =>
    `${u.firstName} ${u.lastName} ${u.email} ${u.organizationName ?? ''}`
      .toLowerCase()
      .includes(search.toLowerCase()),
  );

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    const created = await userService.create(form);
    setUsers((prev) => [created, ...prev]);
    setModalOpen(false);
    setForm({
      firstName: '',
      lastName: '',
      email: '',
      phone: '',
      role: 'MEMBER',
      organizationName: 'Atlas Logistics',
      jobTitle: '',
    });
    showToast(`${created.firstName} ${created.lastName} added`);
  };

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Users & Roles"
        description="Manage workspace users, profiles, organization memberships, and access roles."
        actions={
          <Button onClick={() => setModalOpen(true)}>
            <Plus className="h-4 w-4" />
            Invite user
          </Button>
        }
      />

      <div className="relative max-w-md">
        <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted" />
        <Input
          value={search}
          onChange={(e) => setSearch(e.target.value)}
          placeholder="Search users by name, email, or company..."
          className="pl-9"
        />
      </div>

      {loading ? (
        <LoadingSkeleton rows={4} />
      ) : (
        <Card className="overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="bg-canvas text-xs uppercase tracking-wider text-muted border-b border-line">
                <tr>
                  <th className="px-6 py-3 text-left font-semibold">User</th>
                  <th className="px-6 py-3 text-left font-semibold">Organization</th>
                  <th className="px-6 py-3 text-left font-semibold">Role</th>
                  <th className="px-6 py-3 text-left font-semibold">Status</th>
                  <th className="px-6 py-3 text-left font-semibold">Phone</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-line">
                {filtered.map((u) => {
                  const full = `${u.firstName} ${u.lastName}`;
                  const role = u.role || 'MEMBER';
                  return (
                    <tr
                      key={u.id}
                      onClick={() => setSelectedUser(u)}
                      className="cursor-pointer hover:bg-canvas/70 transition-colors"
                    >
                      <td className="px-6 py-3.5">
                        <div className="flex items-center gap-3">
                          <Avatar name={full} size="sm" />
                          <div>
                            <div className="font-semibold text-ink">{full}</div>
                            <div className="text-xs text-muted">{u.email}</div>
                          </div>
                        </div>
                      </td>
                      <td className="px-6 py-3.5">
                        <div className="text-ink font-medium">{u.organizationName || '—'}</div>
                        <div className="text-xs text-muted">{u.jobTitle || 'Collaborator'}</div>
                      </td>
                      <td className="px-6 py-3.5">
                        <Badge className={ROLE_COLORS[role]}>
                          <Shield className="h-3 w-3" />
                          {USER_ROLE_LABELS[role]}
                        </Badge>
                      </td>
                      <td className="px-6 py-3.5">
                        <Badge
                          className={
                            u.status === 'ACTIVE'
                              ? 'bg-emerald-50 text-seal border-emerald-200'
                              : 'bg-amber-50 text-amber-700 border-amber-200'
                          }
                        >
                          {u.status || 'ACTIVE'}
                        </Badge>
                      </td>
                      <td className="px-6 py-3.5 text-muted">{u.phone || '—'}</td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </Card>
      )}

      {/* User profile modal */}
      <Modal
        open={Boolean(selectedUser)}
        onClose={() => setSelectedUser(null)}
        title={selectedUser ? `${selectedUser.firstName} ${selectedUser.lastName}` : ''}
        subtitle={selectedUser?.jobTitle || 'Workspace member'}
      >
        {selectedUser && (
          <div className="space-y-4">
            <div className="flex items-center gap-4">
              <Avatar name={`${selectedUser.firstName} ${selectedUser.lastName}`} size="lg" />
              <div>
                <div className="font-semibold text-ink">{selectedUser.organizationName}</div>
                <Badge className={ROLE_COLORS[selectedUser.role || 'MEMBER']}>
                  {USER_ROLE_LABELS[selectedUser.role || 'MEMBER']}
                </Badge>
              </div>
            </div>
            <div className="rounded-xl border border-line bg-canvas p-4 space-y-2.5 text-sm">
              <div className="flex items-center gap-2 text-muted">
                <Mail className="h-4 w-4 text-accent" />
                {selectedUser.email}
              </div>
              <div className="flex items-center gap-2 text-muted">
                <Phone className="h-4 w-4 text-accent" />
                {selectedUser.phone || 'No phone number'}
              </div>
            </div>
            <div className="rounded-xl border border-line p-4">
              <div className="text-xs font-semibold uppercase tracking-wider text-muted mb-2">
                Permissions preview
              </div>
              <ul className="text-sm text-ink space-y-1">
                <li>• View shared projects & assigned tasks</li>
                {(selectedUser.role === 'ADMIN' || selectedUser.role === 'PROJECT_MANAGER') && (
                  <li>• Create projects, invite partner organizations</li>
                )}
                {(selectedUser.role === 'ADMIN' || selectedUser.role === 'FINANCE_LEAD') && (
                  <li>• Approve or reject project budget expenses</li>
                )}
              </ul>
            </div>
          </div>
        )}
      </Modal>

      {/* Invite User Modal */}
      <Modal
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title="Invite user"
        subtitle="Add a collaborator to the NEXUC directory."
      >
        <form onSubmit={handleCreate} className="space-y-4">
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="First name"
              value={form.firstName}
              onChange={(e) => setForm({ ...form, firstName: e.target.value })}
              required
            />
            <Input
              label="Last name"
              value={form.lastName}
              onChange={(e) => setForm({ ...form, lastName: e.target.value })}
              required
            />
          </div>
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
              onChange={(e) => setForm({ ...form, role: e.target.value as UserRole })}
            >
              <option value="ADMIN">Admin</option>
              <option value="PROJECT_MANAGER">Project Manager</option>
              <option value="FINANCE_LEAD">Finance Lead</option>
              <option value="MEMBER">Member</option>
              <option value="VIEWER">Viewer</option>
            </Select>
            <Input
              label="Organization"
              value={form.organizationName}
              onChange={(e) => setForm({ ...form, organizationName: e.target.value })}
            />
          </div>
          <Input
            label="Phone"
            value={form.phone}
            onChange={(e) => setForm({ ...form, phone: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" type="button" onClick={() => setModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit">Add user</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
