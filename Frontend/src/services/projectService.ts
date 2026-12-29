import {
  mockMilestones,
  mockProjectMembers,
  mockProjectParticipants,
  mockProjects,
} from '../mocks/mockProjects';
import type { Milestone, Project, ProjectMember, ProjectParticipant } from '../types/project';
import { apiClient, mockDelay, USE_MOCKS } from './apiClient';

let localProjects: Project[] = structuredClone(mockProjects);
let localMilestones: Milestone[] = structuredClone(mockMilestones);
let localParticipants: ProjectParticipant[] = structuredClone(mockProjectParticipants);
let localMembers: ProjectMember[] = structuredClone(mockProjectMembers);

export const projectService = {
  async getAll(organizationId?: number): Promise<Project[]> {
    if (USE_MOCKS) {
      const data = organizationId
        ? localProjects.filter((p) => p.organizationId === organizationId)
        : localProjects;
      return mockDelay(data);
    }
    const { data } = await apiClient.get<Project[]>('/api/projects', {
      params: organizationId ? { organizationId } : undefined,
    });
    return data;
  },

  async getById(id: number): Promise<Project> {
    if (USE_MOCKS) {
      const found = localProjects.find((p) => p.id === id);
      if (!found) throw { status: 404, message: 'Project not found' };
      return mockDelay(found);
    }
    const { data } = await apiClient.get<Project>(`/api/projects/${id}`);
    return data;
  },

  async create(payload: Partial<Project>): Promise<Project> {
    if (USE_MOCKS) {
      const nextId = Math.max(0, ...localProjects.map((p) => p.id)) + 1;
      const created: Project = {
        id: nextId,
        organizationId: payload.organizationId ?? 1,
        organizationName: payload.organizationName || 'Atlas Logistics',
        name: payload.name || 'Untitled Project',
        description: payload.description,
        startDate: payload.startDate,
        endDate: payload.endDate,
        status: payload.status || 'PLANNING',
        priority: payload.priority || 'MEDIUM',
        progress: 0,
        participatingOrgs: payload.participatingOrgs || ['Atlas Logistics'],
        budgetAllocated: payload.budgetAllocated ?? 0,
        budgetConsumed: 0,
        createdAt: new Date().toISOString(),
      };
      localProjects = [created, ...localProjects];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<Project>('/api/projects', payload);
    return data;
  },

  async update(id: number, payload: Partial<Project>): Promise<Project> {
    if (USE_MOCKS) {
      localProjects = localProjects.map((p) =>
        p.id === id ? { ...p, ...payload, updatedAt: new Date().toISOString() } : p,
      );
      return mockDelay(localProjects.find((p) => p.id === id)!);
    }
    const { data } = await apiClient.put<Project>(`/api/projects/${id}`, payload);
    return data;
  },

  async remove(id: number): Promise<void> {
    if (USE_MOCKS) {
      localProjects = localProjects.filter((p) => p.id !== id);
      return mockDelay(undefined);
    }
    await apiClient.delete(`/api/projects/${id}`);
  },

  async getMilestones(projectId: number): Promise<Milestone[]> {
    if (USE_MOCKS) return mockDelay(localMilestones.filter((m) => m.projectId === projectId));
    const { data } = await apiClient.get<Milestone[]>(`/api/projects/${projectId}/milestones`);
    return data;
  },

  async getParticipants(projectId: number): Promise<ProjectParticipant[]> {
    if (USE_MOCKS) return mockDelay(localParticipants.filter((p) => p.projectId === projectId));
    const { data } = await apiClient.get<ProjectParticipant[]>(
      `/api/projects/${projectId}/participants`,
    );
    return data;
  },

  async getMembers(projectId: number): Promise<ProjectMember[]> {
    if (USE_MOCKS) return mockDelay(localMembers.filter((m) => m.projectId === projectId));
    const { data } = await apiClient.get<ProjectMember[]>(`/api/projects/${projectId}/members`);
    return data;
  },
};
