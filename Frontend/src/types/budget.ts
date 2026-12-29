// Values aligned with FastAPI SQLAlchemy/Pydantic models in budget-service
export type BudgetStatus = 'ACTIVE' | 'CLOSED' | 'EXCEEDED';
export type ExpenseStatus = 'PENDING' | 'SUBMITTED' | 'APPROVED' | 'REJECTED';
export type AlertType = 'THRESHOLD_80' | 'OVERRUN' | 'ANOMALY' | 'FORECAST';
export type AlertLevel = 'INFO' | 'WARNING' | 'CRITICAL';

export interface Budget {
  id: number;
  project_id: number;
  project_name?: string;
  organization_id: number;
  organization_name?: string;
  total_amount: number;
  currency: string;
  status: BudgetStatus;
  start_date?: string | null;
  end_date?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface BudgetSummary extends Budget {
  consumed_amount: number;
  remaining_amount: number;
  consumed_percentage: number;
}

export interface Expense {
  id: number;
  budget_id: number;
  project_name?: string;
  category: string;
  amount: number;
  description?: string | null;
  expense_date: string;
  user_id: number;
  user_name?: string;
  status: ExpenseStatus;
  approver_id?: number | null;
  comment?: string | null;
  created_at?: string;
  updated_at?: string;
}

export interface BudgetAlert {
  id: number;
  budget_id: number;
  project_name?: string;
  expense_id?: number | null;
  type: AlertType;
  message: string;
  level: AlertLevel;
  ai_score?: number | null;
  is_read: boolean;
  created_at?: string;
}
