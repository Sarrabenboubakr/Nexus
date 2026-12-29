from fastapi import HTTPException
from app.clients.project_client import ensure_is_project_manager

from sqlalchemy import func
from sqlalchemy.orm import Session

from app.messaging.rabbit_publisher import publish_alert_detected
from app.models.budget_alert import AlertLevel, AlertType, BudgetAlert
from app.models.expense import Expense
from app.repositories.alert_repository import AlertRepository
from app.repositories.expense_repository import ExpenseRepository
from app.repositories.budget_repository import BudgetRepository


class ExpenseService:

    def __init__(self, db: Session):
        self.db = db
        self.repository = ExpenseRepository(db)
        self.budget_repository = BudgetRepository(db)
        self.alert_repository = AlertRepository(db)

    def get_all_expenses(self):
        return self.repository.get_all()

    def get_expense_by_id(self, expense_id: int):
        return self.repository.get_by_id(expense_id)

    def get_expenses_by_budget(self, budget_id: int):
        return self.repository.get_by_budget(budget_id)

    def get_expenses_by_status(self, status: str):
        return self.repository.get_by_status(status)

    def create_expense(self, expense_data: dict):
        budget = self.budget_repository.get_by_id(
            expense_data["budget_id"]
        )

        if budget is None:
            return None

        expense = Expense(**expense_data)
        return self.repository.create(expense)

    def update_expense(self, expense_id: int, expense_data: dict):
        expense = self.repository.get_by_id(expense_id)

        if expense is None:
            return None

        if "budget_id" in expense_data:
            budget = self.budget_repository.get_by_id(
                expense_data["budget_id"]
            )
            if budget is None:
                return None

        for key, value in expense_data.items():
            setattr(expense, key, value)

        return self.repository.update(expense)

    def delete_expense(self, expense_id: int):
        expense = self.repository.get_by_id(expense_id)

        if expense is None:
            return False

        self.repository.delete(expense)
        return True

    def approve_expense(self, expense_id: int, approver_id: str):
        expense = self.repository.get_by_id(expense_id)

        if expense is None:
            return None
        if expense.status in ("APPROVED", "REJECTED"):
            raise HTTPException(409, "Cette dépense a déjà été traitée")
        ensure_is_project_manager(expense.budget.project_id, approver_id)

        expense.status = "APPROVED"
        expense.approver_id = approver_id

        saved = self.repository.update(expense)
        self._check_budget_threshold_and_notify(saved)
        return saved

    def reject_expense(
            self,
            expense_id: int,
            approver_id: str,
            comment: str
    ):
        expense = self.repository.get_by_id(expense_id)

        if expense is None:
            return None
        if expense.status in ("APPROVED", "REJECTED"):
            raise HTTPException(409, "Cette dépense a déjà été traitée")
        ensure_is_project_manager(expense.budget.project_id, approver_id)

        expense.status = "REJECTED"
        expense.approver_id = approver_id
        expense.comment = comment

        return self.repository.update(expense)

    def _check_budget_threshold_and_notify(self, expense: Expense) -> None:
        budget = expense.budget
        if budget is None or budget.total_amount is None or budget.total_amount <= 0:
            return

        consumed = self.db.query(
            func.coalesce(func.sum(Expense.amount), 0)
        ).filter(
            Expense.budget_id == budget.id,
            Expense.status == "APPROVED"
        ).scalar()

        percentage = float(consumed / budget.total_amount * 100)
        if percentage >= 100:
            alert_type = AlertType.OVERRUN.value
            level = AlertLevel.CRITICAL.value
            message = f"Dépassement de budget #{budget.id} ({percentage:.1f}% consommé)."
            budget.status = "EXCEEDED"
            self.budget_repository.update(budget)
        elif percentage >= 80:
            alert_type = AlertType.THRESHOLD_80.value
            level = AlertLevel.WARNING.value
            message = f"Seuil de 80% atteint sur le budget #{budget.id} ({percentage:.1f}% consommé)."
        else:
            return

        existing_alerts = self.alert_repository.get_by_budget(budget.id)
        if any(a.type == alert_type for a in existing_alerts):
            return

        alert = self.alert_repository.create(BudgetAlert(
            budget_id=budget.id,
            expense_id=expense.id,
            type=alert_type,
            message=message,
            level=level,
            is_read=False,
        ))

        publish_alert_detected(
            alert_id=alert.id,
            user_id=str(expense.approver_id or expense.user_id),
            title=f"Alerte budget ({level})",
            message=alert.message,
            alert_type=alert.type,
            budget_id=budget.id,
            project_id=str(budget.project_id),
            organization_id=str(budget.organization_id),
            level=level,
        )
