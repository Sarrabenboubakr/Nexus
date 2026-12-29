import { mockOrganizations, mockOrgMembers, mockTeams } from '../mocks/mockOrganizations';
import type { Organization, OrganizationMember, Team } from '../types/organization';
import { apiClient, mockDelay, USE_MOCKS } from './apiClient';

let localOrgs: Organization[] = structuredClone(mockOrganizations);
let localTeams: Team[] = structuredClone(mockTeams);
let localMembers: OrganizationMember[] = structuredClone(mockOrgMembers);

export const organizationService = {
  async getAll(): Promise<Organization[]> {
    if (USE_MOCKS) return mockDelay(localOrgs);
    const { data } = await apiClient.get<Organization[]>('/api/organizations');
    return data;
  },

  async getById(id: string): Promise<Organization> {
    if (USE_MOCKS) {
      const found = localOrgs.find((o) => o.id === id);
      if (!found) throw { status: 404, message: 'Organization not found' };
      return mockDelay(found);
    }
    const { data } = await apiClient.get<Organization>(`/api/organizations/${id}`);
    return data;
  },

  async create(payload: Partial<Organization>): Promise<Organization> {
    if (USE_MOCKS) {
      const created: Organization = {
        id: `org-${crypto.randomUUID().slice(0, 8)}`,
        name: payload.name || 'New Organization',
        description: payload.description,
        industry: payload.industry,
        email: payload.email,
        phone: payload.phone,
        address: payload.address,
        website: payload.website,
        status: payload.status || 'ACTIVE',
        memberCount: 1,
        teamCount: 0,
        activeProjects: 0,
        createdAt: new Date().toISOString(),
      };
      localOrgs = [created, ...localOrgs];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<Organization>('/api/organizations', payload);
    return data;
  },

  async update(id: string, payload: Partial<Organization>): Promise<Organization> {
    if (USE_MOCKS) {
      localOrgs = localOrgs.map((o) =>
        o.id === id ? { ...o, ...payload, updatedAt: new Date().toISOString() } : o,
      );
      return mockDelay(localOrgs.find((o) => o.id === id)!);
    }
    const { data } = await apiClient.put<Organization>(`/api/organizations/${id}`, payload);
    return data;
  },

  async remove(id: string): Promise<void> {
    if (USE_MOCKS) {
      localOrgs = localOrgs.filter((o) => o.id !== id);
      return mockDelay(undefined);
    }
    await apiClient.delete(`/api/organizations/${id}`);
  },

  async getTeamsByOrg(orgId: string): Promise<Team[]> {
    if (USE_MOCKS) return mockDelay(localTeams.filter((t) => t.organizationId === orgId));
    const { data } = await apiClient.get<Team[]>(`/api/organizations/${orgId}/teams`);
    return data;
  },

  async getMembersByOrg(orgId: string): Promise<OrganizationMember[]> {
    if (USE_MOCKS) return mockDelay(localMembers.filter((m) => m.organizationId === orgId));
    const { data } = await apiClient.get<OrganizationMember[]>(`/api/organizations/${orgId}/members`);
    return data;
  },

  async addMember(orgId: string, payload: Partial<OrganizationMember>): Promise<OrganizationMember> {
    if (USE_MOCKS) {
      const created: OrganizationMember = {
        id: `m-${crypto.randomUUID().slice(0, 8)}`,
        organizationId: orgId,
        fullName: payload.fullName || 'New Member',
        email: payload.email || '',
        role: payload.role || 'MEMBER',
        teamName: payload.teamName,
        status: 'ACTIVE',
        joinedAt: new Date().toISOString(),
      };
      localMembers = [created, ...localMembers];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<OrganizationMember>(`/api/organizations/${orgId}/members`, payload);
    return data;
  },

  async removeMember(orgId: string, memberId: string): Promise<void> {
    if (USE_MOCKS) {
      localMembers = localMembers.filter((m) => m.id !== memberId);
      return mockDelay(undefined);
    }
    await apiClient.delete(`/api/organizations/${orgId}/members/${memberId}`);
  },
};
