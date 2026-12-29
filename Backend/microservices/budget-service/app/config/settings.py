import os

PROJECT_SERVICE_URL = os.getenv("PROJECT_SERVICE_URL", "http://localhost:8084")
HTTP_TIMEOUT = float(os.getenv("HTTP_TIMEOUT", "3"))
# Statuts qui interdisent d'ouvrir un budget (à ajuster après vérification)
PROJECT_CLOSED_STATUSES = {
    "CLOTURE", "ANNULE", "TERMINE", "CLOSED", "CANCELLED", "COMPLETED", "ARCHIVED"
}
PROJECT_MANAGER_ROLES = {"CHEF_PROJET", "CHEF_DE_PROJET", "PROJECT_MANAGER"}

# RabbitMQ (exchange partagé avec les microservices Spring Boot)
RABBITMQ_HOST = os.getenv("RABBITMQ_HOST", "localhost")
RABBITMQ_PORT = int(os.getenv("RABBITMQ_PORT", "5672"))
RABBITMQ_USER = os.getenv("RABBITMQ_USER", "guest")
RABBITMQ_PASSWORD = os.getenv("RABBITMQ_PASSWORD", "guest")
RABBITMQ_EXCHANGE = os.getenv("RABBITMQ_EXCHANGE", "nexus.exchange")
RABBITMQ_ALERT_ROUTING_KEY = os.getenv("RABBITMQ_ALERT_ROUTING_KEY", "alert.detected")
