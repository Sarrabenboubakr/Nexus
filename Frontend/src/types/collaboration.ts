export type PartnershipStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED' | 'ACTIVE' | 'REVOKED';

export interface Partnership {
  id: string; // UUID in organization-service
  organizationId: string;
  organizationName?: string;
  partnerOrganizationId: string;
  partnerOrganizationName?: string;
  invitedBy?: string;
  invitedByName?: string;
  direction?: 'SENT' | 'RECEIVED';
  status: PartnershipStatus;
  createdAt?: string;
  acceptedAt?: string;
  message?: string;
  sharedProjectsCount?: number;
}

export interface Discussion {
  id: string; // MongoDB ObjectId string in collaboration-service
  titre: string;
  description?: string;
  createdBy: string;
  createdByName?: string;
  createdAt?: string;
  closed: boolean;
  messageCount?: number;
  projectName?: string;
}

export interface Mention {
  mentionedUserId: string;
  mentionedUserName?: string;
  mentionedAt?: string;
}

export interface CollaborationMessage {
  id: string;
  discussionId: string;
  authorId: string;
  authorName?: string;
  authorOrg?: string;
  content: string;
  sentAt?: string;
  mentions: Mention[];
}
