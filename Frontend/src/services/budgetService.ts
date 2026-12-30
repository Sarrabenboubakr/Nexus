import { mockBudgetAlerts, mockBudgets, mockExpenses } from '../mocks/mockBudgets';
import type { BudgetAlert, BudgetSummary, Expense } from '../types/budget';
import { apiClient, mockDelay, USE_MOCKS } from './apiClient';

let localBudgets: BudgetSummary[] = structuredClone(mockBudgets);
let localExpenses: Expense[] = structuredClone(mockExpenses);
let localAlerts: BudgetAlert[] = structuredClone(mockBudgetAlerts);

function recomputeBudgetSummary(budgetId: number) {
  const consumed = localExpenses
    .filter((e) => e.budget_id === budgetId && e.status === 'APPROVED')
    .reduce((sum, e) => sum + e.amount, 0);

  localBudgets = localBudgets.map((b) => {
    if (b.id !== budgetId) return b;
    const pct = b.total_amount > 0 ? Number(((consumed / b.total_amount) * 100).toFixed(1)) : 0;
    return {
      ...b,
      consumed_amount: consumed,
      remaining_amount: b.total_amount - consumed,
      consumed_percentage: pct,
      status: consumed > b.total_amount ? 'EXCEEDED' : b.status,
    };
  });
}

export const budgetService = {
  async getAll(): Promise<BudgetSummary[]> {
    if (USE_MOCKS) return mockDelay(localBudgets);
    const { data } = await apiClient.get<BudgetSummary[]>('/budgets/');
    return data;
  },

  async getExpenses(): Promise<Expense[]> {
    if (USE_MOCKS) return mockDelay(localExpenses);
    const { data } = await apiClient.get<Expense[]>('/expenses/');
    return data;
  },

  async createExpense(payload: Partial<Expense>): Promise<Expense> {
    if (USE_MOCKS) {
      const nextId = Math.max(500, ...localExpenses.map((e) => e.id)) + 1;
      const budget = localBudgets.find((b) => b.id === payload.budget_id);
      const created: Expense = {
        id: nextId,
        budget_id: payload.budget_id ?? 1,
        project_name: budget?.project_name,
        category: payload.category || 'Operations',
        amount: Number(payload.amount ?? 0),
        description: payload.description,
        expense_date: payload.expense_date || new Date().toISOString().slice(0, 10),
        user_id: payload.user_id ?? 1,
        user_name: payload.user_name || 'Sana Ben Ali',
        status: 'PENDING',
        created_at: new Date().toISOString(),
      };
      localExpenses = [created, ...localExpenses];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<Expense>('/expenses/', payload);
    return data;
  },

  async approveExpense(expenseId: number, approverId: number): Promise<Expense> {
    if (USE_MOCKS) {
      let targetBudgetId = 0;
      localExpenses = localExpenses.map((e) => {
        if (e.id !== expenseId) return e;
        targetBudgetId = e.budget_id;
        return { ...e, status: 'APPROVED', approver_id: approverId };
      });
      if (targetBudgetId) recomputeBudgetSummary(targetBudgetId);
      return mockDelay(localExpenses.find((e) => e.id === expenseId)!);
    }
    const { data } = await apiClient.put<Expense>(`/expenses/${expenseId}/approve`, null, {
      params: { approver_id: approverId },
    });
    return data;
  },

  async rejectExpense(expenseId: number, approverId: number, comment?: string): Promise<Expense> {
    if (USE_MOCKS) {
      localExpenses = localExpenses.map((e) =>
        e.id === expenseId ? { ...e, status: 'REJECTED', approver_id: approverId, comment } : e,
      );
      return mockDelay(localExpenses.find((e) => e.id === expenseId)!);
    }
    const { data } = await apiClient.put<Expense>(`/expenses/${expenseId}/reject`, null, {
      params: { approver_id: approverId, comment },
    });
    return data;
  },

  async getAlerts(): Promise<BudgetAlert[]> {
    if (USE_MOCKS) return mockDelay(localAlerts);
    const { data } = await apiClient.get<BudgetAlert[]>('/alerts/');
    return data;
  },

  async markAlertRead(alertId: number): Promise<BudgetAlert> {
    if (USE_MOCKS) {
      localAlerts = localAlerts.map((a) => (a.id === alertId ? { ...a, is_read: true } : a));
      return mockDelay(localAlerts.find((a) => a.id === alertId)!);
    }
    const { data } = await apiClient.put<BudgetAlert>(`/alerts/${alertId}/read`);
    return data;
  },
};
