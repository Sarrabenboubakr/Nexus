from app.config.settings import PROJECT_MANAGER_ROLES
import httpx
from fastapi import HTTPException

from app.config.settings import HTTP_TIMEOUT, PROJECT_CLOSED_STATUSES, PROJECT_SERVICE_URL


def ensure_project_is_open(project_id: str) -> None:
    try:
        response = httpx.get(
            f"{PROJECT_SERVICE_URL}/api/projects/{project_id}", timeout=HTTP_TIMEOUT
        )
    except httpx.RequestError:
        raise HTTPException(503, "project-service indisponible, budget non créé")

    if response.status_code == 404:
        raise HTTPException(404, "Projet introuvable")
    if response.is_error:
        raise HTTPException(502, "Erreur renvoyée par project-service")

    status = str(response.json().get("status") or "").upper()
    if status in PROJECT_CLOSED_STATUSES:
        raise HTTPException(409, f"Projet {status} : impossible d'ouvrir un budget")


def ensure_is_project_manager(project_id: str, user_id: str) -> None:
    try:
        response = httpx.get(
            f"{PROJECT_SERVICE_URL}/api/projects/{project_id}/members", timeout=HTTP_TIMEOUT
        )
    except httpx.RequestError:
        raise HTTPException(503, "project-service indisponible, décision impossible")

    if response.is_error:
        raise HTTPException(502, "Erreur renvoyée par project-service")

    for member in response.json():
        role = str(member.get("role") or "").upper()
        if str(member.get("userId") or "").lower() == str(user_id).lower() and role in PROJECT_MANAGER_ROLES:
            return
    raise HTTPException(403, "Seul le chef de ce projet peut décider de cette dépense")
