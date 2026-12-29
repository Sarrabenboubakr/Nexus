import json
import logging

import pika

from app.config.settings import (
    RABBITMQ_ALERT_ROUTING_KEY,
    RABBITMQ_EXCHANGE,
    RABBITMQ_HOST,
    RABBITMQ_PASSWORD,
    RABBITMQ_PORT,
    RABBITMQ_USER,
)

logger = logging.getLogger(__name__)


def publish_alert_detected(
    alert_id: int | str,
    user_id: str,
    title: str,
    message: str,
    alert_type: str,
    budget_id: int | None = None,
    project_id: str | None = None,
    organization_id: str | None = None,
    level: str | None = None,
) -> bool:
    """Publie un événement `alert.detected` sur `nexus.exchange` (consommé par notification-service)."""
    payload = {
        "alertId": str(alert_id),
        "budgetId": budget_id,
        "projectId": project_id,
        "organizationId": organization_id,
        "userId": str(user_id),
        "title": title,
        "message": message,
        "type": alert_type,
        "level": level or "INFO",
    }

    try:
        credentials = pika.PlainCredentials(RABBITMQ_USER, RABBITMQ_PASSWORD)
        parameters = pika.ConnectionParameters(
            host=RABBITMQ_HOST,
            port=RABBITMQ_PORT,
            credentials=credentials,
            blocked_connection_timeout=5,
            socket_timeout=5,
        )
        connection = pika.BlockingConnection(parameters)
        try:
            channel = connection.channel()
            channel.exchange_declare(
                exchange=RABBITMQ_EXCHANGE,
                exchange_type="topic",
                durable=True,
            )
            channel.basic_publish(
                exchange=RABBITMQ_EXCHANGE,
                routing_key=RABBITMQ_ALERT_ROUTING_KEY,
                body=json.dumps(payload),
                properties=pika.BasicProperties(
                    content_type="application/json",
                    delivery_mode=2,
                ),
            )
        finally:
            connection.close()

        logger.info(
            "Événement RabbitMQ publié [exchange=%s, key=%s, alertId=%s, userId=%s]",
            RABBITMQ_EXCHANGE,
            RABBITMQ_ALERT_ROUTING_KEY,
            alert_id,
            user_id,
        )
        return True
    except Exception as exc:
        logger.error(
            "Échec publication RabbitMQ alert.detected (alertId=%s) : %s",
            alert_id,
            exc,
        )
        return False
