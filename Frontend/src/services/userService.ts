import { mockUsers } from '../mocks/mockUsers';
import type { User, UserRequest } from '../types/user';
import { apiClient, mockDelay, USE_MOCKS } from './apiClient';

let localUsers: User[] = structuredClone(mockUsers);

export const userService = {
  async getAll(): Promise<User[]> {
    if (USE_MOCKS) return mockDelay(localUsers);
    const { data } = await apiClient.get<User[]>('/api/users');
    return data;
  },

  async getById(id: string): Promise<User> {
    if (USE_MOCKS) {
      const found = localUsers.find((u) => u.id === id);
      if (!found) throw { status: 404, message: 'User not found' };
      return mockDelay(found);
    }
    const { data } = await apiClient.get<User>(`/api/users/${id}`);
    return data;
  },

  async create(payload: UserRequest & Partial<User>): Promise<User> {
    if (USE_MOCKS) {
      const created: User = {
        id: `u-${crypto.randomUUID()}`,
        firstName: payload.firstName,
        lastName: payload.lastName,
        email: payload.email,
        phone: payload.phone,
        role: payload.role ?? 'MEMBER',
        organizationName: payload.organizationName ?? 'Atlas Logistics',
        jobTitle: payload.jobTitle ?? 'Collaborator',
        status: payload.status ?? 'ACTIVE',
        createdAt: new Date().toISOString(),
      };
      localUsers = [created, ...localUsers];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<User>('/api/users', {
      firstName: payload.firstName,
      lastName: payload.lastName,
      email: payload.email,
      phone: payload.phone,
    });
    return data;
  },

  async update(id: string, payload: UserRequest & Partial<User>): Promise<User> {
    if (USE_MOCKS) {
      localUsers = localUsers.map((u) =>
        u.id === id ? { ...u, ...payload, updatedAt: new Date().toISOString() } : u,
      );
      const updated = localUsers.find((u) => u.id === id)!;
      return mockDelay(updated);
    }
    const { data } = await apiClient.put<User>(`/api/users/${id}`, {
      firstName: payload.firstName,
      lastName: payload.lastName,
      email: payload.email,
      phone: payload.phone,
    });
    return data;
  },

  async remove(id: string): Promise<void> {
    if (USE_MOCKS) {
      localUsers = localUsers.filter((u) => u.id !== id);
      return mockDelay(undefined);
    }
    await apiClient.delete(`/api/users/${id}`);
  },
};
