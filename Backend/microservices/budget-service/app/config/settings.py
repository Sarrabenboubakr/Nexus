import os

PROJECT_SERVICE_URL = os.getenv("PROJECT_SERVICE_URL", "http://localhost:8084")
HTTP_TIMEOUT = float(os.getenv("HTTP_TIMEOUT", "3"))
# Statuts qui interdisent d'ouvrir un budget (à ajuster après vérification)
PROJECT_CLOSED_STATUSES = {
    "CLOTURE", "ANNULE", "TERMINE", "CLOSED", "CANCELLED", "COMPLETED", "ARCHIVED"
}
PROJECT_MANAGER_ROLES = {"CHEF_PROJET", "CHEF_DE_PROJET", "PROJECT_MANAGER"}
