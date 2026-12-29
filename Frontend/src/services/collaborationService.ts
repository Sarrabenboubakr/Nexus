import { mockDiscussions, mockMessages, mockPartnerships } from '../mocks/mockCollaborations';
import type {
  CollaborationMessage,
  Discussion,
  Partnership,
  PartnershipStatus,
} from '../types/collaboration';
import { apiClient, mockDelay, USE_MOCKS } from './apiClient';

let localPartnerships: Partnership[] = structuredClone(mockPartnerships);
let localDiscussions: Discussion[] = structuredClone(mockDiscussions);
let localMessages: CollaborationMessage[] = structuredClone(mockMessages);

export const collaborationService = {
  async getPartnerships(): Promise<Partnership[]> {
    if (USE_MOCKS) return mockDelay(localPartnerships);
    const { data } = await apiClient.get<Partnership[]>('/api/partnerships');
    return data;
  },

  async createPartnership(payload: Partial<Partnership>): Promise<Partnership> {
    if (USE_MOCKS) {
      const created: Partnership = {
        id: `p-${crypto.randomUUID().slice(0, 8)}`,
        organizationId: payload.organizationId || 'org-atlas-001',
        organizationName: payload.organizationName || 'Atlas Logistics',
        partnerOrganizationId: payload.partnerOrganizationId || '',
        partnerOrganizationName: payload.partnerOrganizationName || 'Partner Org',
        invitedByName: payload.invitedByName || 'Sana Ben Ali',
        direction: 'SENT',
        status: 'PENDING',
        message: payload.message,
        sharedProjectsCount: 0,
        createdAt: new Date().toISOString(),
      };
      localPartnerships = [created, ...localPartnerships];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<Partnership>('/api/partnerships', payload);
    return data;
  },

  async updatePartnershipStatus(id: string, status: PartnershipStatus): Promise<Partnership> {
    if (USE_MOCKS) {
      localPartnerships = localPartnerships.map((p) =>
        p.id === id
          ? {
              ...p,
              status,
              acceptedAt: status === 'ACCEPTED' || status === 'ACTIVE' ? new Date().toISOString() : p.acceptedAt,
            }
          : p,
      );
      return mockDelay(localPartnerships.find((p) => p.id === id)!);
    }
    const { data } = await apiClient.patch<Partnership>(`/api/partnerships/${id}/status`, { status });
    return data;
  },

  async getDiscussions(): Promise<Discussion[]> {
    if (USE_MOCKS) return mockDelay(localDiscussions);
    const { data } = await apiClient.get<Discussion[]>('/api/discussions');
    return data;
  },

  async getMessages(discussionId: string): Promise<CollaborationMessage[]> {
    if (USE_MOCKS) return mockDelay(localMessages.filter((m) => m.discussionId === discussionId));
    const { data } = await apiClient.get<CollaborationMessage[]>(
      `/api/discussions/${discussionId}/messages`,
    );
    return data;
  },

  async sendMessage(
    discussionId: string,
    payload: { authorId: string; authorName: string; authorOrg?: string; content: string },
  ): Promise<CollaborationMessage> {
    if (USE_MOCKS) {
      const created: CollaborationMessage = {
        id: `msg-${crypto.randomUUID().slice(0, 8)}`,
        discussionId,
        authorId: payload.authorId,
        authorName: payload.authorName,
        authorOrg: payload.authorOrg,
        content: payload.content,
        sentAt: new Date().toISOString(),
        mentions: [],
      };
      localMessages = [...localMessages, created];
      localDiscussions = localDiscussions.map((d) =>
        d.id === discussionId ? { ...d, messageCount: (d.messageCount ?? 0) + 1 } : d,
      );
      return mockDelay(created);
    }
    const { data } = await apiClient.post<CollaborationMessage>(
      `/api/discussions/${discussionId}/messages`,
      payload,
    );
    return data;
  },
};
