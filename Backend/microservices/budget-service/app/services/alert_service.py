
from sqlalchemy.orm import Session

from app.messaging.rabbit_publisher import publish_alert_detected
from app.models.budget_alert import BudgetAlert
from app.repositories.alert_repository import AlertRepository
from app.repositories.budget_repository import BudgetRepository
from app.repositories.expense_repository import ExpenseRepository


class AlertService:

    def __init__(self, db: Session):
        self.db = db
        self.repository = AlertRepository(db)
        self.budget_repository = BudgetRepository(db)
        self.expense_repository = ExpenseRepository(db)

    def get_all_alerts(self):
        return self.repository.get_all()

    def get_alert_by_id(self, alert_id: int):
        return self.repository.get_by_id(alert_id)

    def get_alerts_by_budget(self, budget_id: int):
        return self.repository.get_by_budget(budget_id)

    def get_unread_alerts(self):
        return self.repository.get_unread()

    def create_alert(self, alert_data: dict):
        budget = self.budget_repository.get_by_id(
            alert_data["budget_id"]
        )

        if budget is None:
            return None

        alert = BudgetAlert(**alert_data)
        saved = self.repository.create(alert)

        target_user_id = str(budget.organization_id)
        if saved.expense_id is not None:
            expense = self.expense_repository.get_by_id(saved.expense_id)
            if expense is not None and expense.user_id:
                target_user_id = str(expense.user_id)

        publish_alert_detected(
            alert_id=saved.id,
            user_id=target_user_id,
            title=f"Alerte budget ({saved.level or 'INFO'})",
            message=saved.message,
            alert_type=saved.type,
            budget_id=saved.budget_id,
            project_id=str(budget.project_id),
            organization_id=str(budget.organization_id),
            level=saved.level,
        )
        return saved

    def mark_alert_as_read(self, alert_id: int):
        alert = self.repository.get_by_id(alert_id)

        if alert is None:
            return None

        return self.repository.mark_as_read(alert)

    def delete_alert(self, alert_id: int):
        alert = self.repository.get_by_id(alert_id)

        if alert is None:
            return False

        self.repository.delete(alert)
        return True
