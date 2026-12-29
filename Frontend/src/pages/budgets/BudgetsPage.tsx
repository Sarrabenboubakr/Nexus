import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  Check,
  Plus,
  Wallet,
  X,
  TrendingUp,
  PiggyBank,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { Card, Badge, ProgressBar } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input, Select, Textarea } from '../../components/common/Input';
import { Modal, PageHeader, LoadingSkeleton } from '../../components/common/Modal';
import { budgetService } from '../../services/budgetService';
import { useToast } from '../../context/ToastContext';
import { ALERT_LEVEL_META, BUDGET_STATUS_META, EXPENSE_STATUS_META } from '../../utils/labels';
import { formatCurrency, formatDate } from '../../utils/format';
import type { BudgetAlert, BudgetSummary, Expense } from '../../types/budget';

export function BudgetsPage() {
  const { showToast } = useToast();
  const [budgets, setBudgets] = useState<BudgetSummary[]>([]);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [alerts, setAlerts] = useState<BudgetAlert[]>([]);
  const [loading, setLoading] = useState(true);
  const [expenseModal, setExpenseModal] = useState(false);
  const [form, setForm] = useState({
    budget_id: 1,
    category: 'Logistics',
    amount: '',
    expense_date: '2026-12-29',
    description: '',
  });

  const loadAll = () =>
    Promise.all([
      budgetService.getAll(),
      budgetService.getExpenses(),
      budgetService.getAlerts(),
    ])
      .then(([b, e, a]) => {
        setBudgets(b);
        setExpenses(e);
        setAlerts(a);
      })
      .finally(() => setLoading(false));

  useEffect(() => {
    loadAll();
  }, []);

  const handleApprove = async (id: number) => {
    await budgetService.approveExpense(id, 4);
    await loadAll();
    showToast('Expense approved & budget updated');
  };

  const handleReject = async (id: number) => {
    await budgetService.rejectExpense(id, 4, 'Rejected via Budgets dashboard');
    await loadAll();
    showToast('Expense rejected', 'info');
  };

  const handleMarkAlertRead = async (id: number) => {
    const updated = await budgetService.markAlertRead(id);
    setAlerts((prev) => prev.map((a) => (a.id === id ? updated : a)));
  };

  const handleCreateExpense = async (e: React.FormEvent) => {
    e.preventDefault();
    await budgetService.createExpense({
      budget_id: Number(form.budget_id),
      category: form.category,
      amount: Number(form.amount),
      expense_date: form.expense_date,
      description: form.description,
    });
    setExpenseModal(false);
    setForm({
      budget_id: budgets[0]?.id ?? 1,
      category: 'Logistics',
      amount: '',
      expense_date: '2026-12-29',
      description: '',
    });
    await loadAll();
    showToast('Expense submitted for approval');
  };

  if (loading) return <LoadingSkeleton rows={4} />;

  const totalAllocated = budgets.reduce((s, b) => s + b.total_amount, 0);
  const totalConsumed = budgets.reduce((s, b) => s + b.consumed_amount, 0);
  const totalRemaining = totalAllocated - totalConsumed;
  const unreadAlerts = alerts.filter((a) => !a.is_read);

  const chartData = budgets.map((b) => ({
    name: (b.project_name || `Budget ${b.id}`).split(' ').slice(0, 2).join(' '),
    Consumed: b.consumed_amount,
    Remaining: Math.max(0, b.remaining_amount),
  }));

  return (
    <div className="space-y-6 animate-fade-in">
      <PageHeader
        title="Budgets"
        description="Monitor project envelopes, approve expenses, track remaining funds, and watch consumption alerts."
        actions={
          <Button onClick={() => setExpenseModal(true)}>
            <Plus className="h-4 w-4" />
            Log expense
          </Button>
        }
      />

      {/* Alerts Banner */}
      {unreadAlerts.map((a) => (
        <div
          key={a.id}
          className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-amber-200 bg-amber-50 px-5 py-3.5 text-sm"
        >
          <div className="flex items-center gap-3">
            <AlertTriangle className="h-5 w-5 text-amber-600 shrink-0" />
            <div>
              <span className="font-semibold text-amber-900">{a.project_name}:</span>{' '}
              <span className="text-amber-800">{a.message}</span>
            </div>
            <Badge className={ALERT_LEVEL_META[a.level].badge}>
              {ALERT_LEVEL_META[a.level].label}
            </Badge>
          </div>
          <Button size="sm" variant="secondary" onClick={() => handleMarkAlertRead(a.id)}>
            Dismiss
          </Button>
        </div>
      ))}

      {/* KPI Cards */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-5">
        <Card className="p-5">
          <div className="flex items-center gap-2 text-xs font-medium text-muted">
            <Wallet className="h-4 w-4 text-accent" />
            Total Allocated
          </div>
          <div className="mt-2 text-3xl font-bold font-display text-ink">
            {formatCurrency(totalAllocated)}
          </div>
        </Card>
        <Card className="p-5">
          <div className="flex items-center gap-2 text-xs font-medium text-muted">
            <TrendingUp className="h-4 w-4 text-amber-600" />
            Total Consumed
          </div>
          <div className="mt-2 text-3xl font-bold font-display text-ink">
            {formatCurrency(totalConsumed)}
          </div>
          <div className="mt-1 text-xs text-muted">
            {((totalConsumed / Math.max(totalAllocated, 1)) * 100).toFixed(1)}% of total envelope
          </div>
        </Card>
        <Card className="p-5">
          <div className="flex items-center gap-2 text-xs font-medium text-muted">
            <PiggyBank className="h-4 w-4 text-seal" />
            Remaining Budget
          </div>
          <div className="mt-2 text-3xl font-bold font-display text-seal">
            {formatCurrency(totalRemaining)}
          </div>
        </Card>
      </div>

      {/* Chart + Project Budgets */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
        <Card className="lg:col-span-6 p-6">
          <h2 className="text-lg font-semibold text-ink mb-4">Consumption by Project</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={chartData}>
                <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
                <XAxis dataKey="name" tick={{ fill: '#64748B', fontSize: 12 }} axisLine={false} tickLine={false} />
                <YAxis
                  tick={{ fill: '#64748B', fontSize: 12 }}
                  axisLine={false}
                  tickLine={false}
                  tickFormatter={(v) => `${Math.round(v / 1000)}k`}
                />
                <Tooltip
                  contentStyle={{ borderRadius: 12, border: '1px solid #E2E8F0', fontSize: 12 }}
                  formatter={(v: number) => formatCurrency(v)}
                />
                <Bar dataKey="Consumed" stackId="a" fill="#2563EB" radius={[0, 0, 0, 0]} />
                <Bar dataKey="Remaining" stackId="a" fill="#DBEAFE" radius={[6, 6, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </Card>

        <Card className="lg:col-span-6 p-6 space-y-4">
          <h2 className="text-lg font-semibold text-ink">Project Budgets</h2>
          {budgets.map((b) => {
            const tone =
              b.consumed_percentage >= 95
                ? 'danger'
                : b.consumed_percentage >= 80
                ? 'warning'
                : 'accent';
            return (
              <div key={b.id} className="rounded-xl border border-line p-4 space-y-2">
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <div className="text-sm font-semibold text-ink">{b.project_name}</div>
                    <div className="text-xs text-muted">{b.organization_name}</div>
                  </div>
                  <Badge className={BUDGET_STATUS_META[b.status].badge}>
                    {BUDGET_STATUS_META[b.status].label}
                  </Badge>
                </div>
                <ProgressBar value={b.consumed_percentage} tone={tone} />
                <div className="flex items-center justify-between text-xs text-muted font-mono">
                  <span>
                    {formatCurrency(b.consumed_amount, b.currency)} /{' '}
                    {formatCurrency(b.total_amount, b.currency)}
                  </span>
                  <span className="font-semibold text-ink">{b.consumed_percentage}%</span>
                </div>
              </div>
            );
          })}
        </Card>
      </div>

      {/* Expenses table */}
      <Card className="overflow-hidden">
        <div className="border-b border-line px-6 py-4">
          <h2 className="text-lg font-semibold text-ink">Expenses ({expenses.length})</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-sm">
            <thead className="bg-canvas text-xs uppercase tracking-wider text-muted border-b border-line">
              <tr>
                <th className="px-6 py-3 text-left font-semibold">Category</th>
                <th className="px-6 py-3 text-left font-semibold">Project</th>
                <th className="px-6 py-3 text-left font-semibold">Submitted By</th>
                <th className="px-6 py-3 text-left font-semibold">Date</th>
                <th className="px-6 py-3 text-right font-semibold">Amount</th>
                <th className="px-6 py-3 text-left font-semibold">Status</th>
                <th className="px-6 py-3 text-right font-semibold">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-line">
              {expenses.map((ex) => (
                <tr key={ex.id} className="hover:bg-canvas/60 transition-colors">
                  <td className="px-6 py-3.5">
                    <div className="font-medium text-ink">{ex.category}</div>
                    {ex.description && (
                      <div className="text-xs text-muted line-clamp-1">{ex.description}</div>
                    )}
                  </td>
                  <td className="px-6 py-3.5 text-muted">{ex.project_name}</td>
                  <td className="px-6 py-3.5 text-muted">{ex.user_name || `User #${ex.user_id}`}</td>
                  <td className="px-6 py-3.5 text-muted">{formatDate(ex.expense_date)}</td>
                  <td className="px-6 py-3.5 text-right font-mono font-semibold text-ink">
                    {formatCurrency(ex.amount)}
                  </td>
                  <td className="px-6 py-3.5">
                    <Badge className={EXPENSE_STATUS_META[ex.status].badge}>
                      {EXPENSE_STATUS_META[ex.status].label}
                    </Badge>
                  </td>
                  <td className="px-6 py-3.5 text-right">
                    {(ex.status === 'PENDING' || ex.status === 'SUBMITTED') && (
                      <div className="inline-flex items-center gap-1.5">
                        <button
                          onClick={() => handleApprove(ex.id)}
                          className="rounded-lg bg-emerald-50 p-1.5 text-seal hover:bg-emerald-100 transition-colors"
                          title="Approve expense"
                        >
                          <Check className="h-4 w-4" />
                        </button>
                        <button
                          onClick={() => handleReject(ex.id)}
                          className="rounded-lg bg-red-50 p-1.5 text-red-600 hover:bg-red-100 transition-colors"
                          title="Reject expense"
                        >
                          <X className="h-4 w-4" />
                        </button>
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </Card>

      <Modal
        open={expenseModal}
        onClose={() => setExpenseModal(false)}
        title="Log expense"
        subtitle="Submit an expense against a project budget envelope."
      >
        <form onSubmit={handleCreateExpense} className="space-y-4">
          <Select
            label="Project budget"
            value={form.budget_id}
            onChange={(e) => setForm({ ...form, budget_id: Number(e.target.value) })}
          >
            {budgets.map((b) => (
              <option key={b.id} value={b.id}>
                {b.project_name} ({formatCurrency(b.remaining_amount)} left)
              </option>
            ))}
          </Select>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <Input
              label="Category"
              value={form.category}
              onChange={(e) => setForm({ ...form, category: e.target.value })}
              required
            />
            <Input
              label="Amount (TND)"
              type="number"
              min="1"
              step="0.01"
              value={form.amount}
              onChange={(e) => setForm({ ...form, amount: e.target.value })}
              required
            />
          </div>
          <Input
            label="Expense date"
            type="date"
            value={form.expense_date}
            onChange={(e) => setForm({ ...form, expense_date: e.target.value })}
            required
          />
          <Textarea
            label="Description"
            rows={2}
            value={form.description}
            onChange={(e) => setForm({ ...form, description: e.target.value })}
          />
          <div className="flex justify-end gap-2 pt-2">
            <Button variant="secondary" type="button" onClick={() => setExpenseModal(false)}>
              Cancel
            </Button>
            <Button type="submit">Submit expense</Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
