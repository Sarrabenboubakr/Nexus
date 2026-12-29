// TEMPORARY MOCK DATA — replace with live project-service (/api/projects) in Phase 6
import type { Milestone, Project, ProjectMember, ProjectParticipant } from '../types/project';

export const mockProjects: Project[] = [
  {
    id: 1,
    organizationId: 1,
    organizationName: 'Atlas Logistics',
    name: 'South Bridge Logistics Hub',
    description: 'Joint construction and customs-ready warehouse hub connecting Rades freight lanes with regional steel suppliers.',
    startDate: '2026-01-15',
    endDate: '2026-09-30',
    status: 'ACTIVE',
    priority: 'CRITICAL',
    progress: 72,
    participatingOrgs: ['Atlas Logistics', 'Batir & Co', 'Nordic Steel'],
    budgetAllocated: 450000,
    budgetConsumed: 368500,
    createdAt: '2026-01-10T09:00:00Z',
  },
  {
    id: 2,
    organizationId: 1,
    organizationName: 'Atlas Logistics',
    name: 'Green Cold-Chain Retrofit',
    description: 'Upgrading refrigeration bays with rooftop solar arrays and automated energy monitoring.',
    startDate: '2026-03-01',
    endDate: '2026-11-15',
    status: 'ACTIVE',
    priority: 'HIGH',
    progress: 48,
    participatingOrgs: ['Atlas Logistics', 'Studio Orme', 'MedTech Solar'],
    budgetAllocated: 280000,
    budgetConsumed: 142000,
    createdAt: '2026-02-20T11:20:00Z',
  },
  {
    id: 3,
    organizationId: 2,
    organizationName: 'Batir & Co',
    name: 'Harbor Access Overpass',
    description: 'Structural reinforcement and two-lane overpass blueprint approval with municipal partners.',
    startDate: '2026-02-10',
    endDate: '2026-08-20',
    status: 'ON_HOLD',
    priority: 'MEDIUM',
    progress: 35,
    participatingOrgs: ['Batir & Co', 'Studio Orme'],
    budgetAllocated: 320000,
    budgetConsumed: 96000,
    createdAt: '2026-02-01T14:00:00Z',
  },
  {
    id: 4,
    organizationId: 3,
    organizationName: 'Studio Orme',
    name: 'Modular Office Annex',
    description: 'Fast-track design and prefab assembly for a cross-company engineering workspace.',
    startDate: '2025-11-01',
    endDate: '2026-04-30',
    status: 'COMPLETED',
    priority: 'MEDIUM',
    progress: 100,
    participatingOrgs: ['Studio Orme', 'Atlas Logistics'],
    budgetAllocated: 150000,
    budgetConsumed: 143200,
    createdAt: '2025-10-25T10:00:00Z',
  },
];

export const mockMilestones: Milestone[] = [
  { id: 101, projectId: 1, name: 'Foundation & Soil Sign-off', dueDate: '2026-03-15', status: 'COMPLETED', description: 'Geotechnical approval by Batir & Co.' },
  { id: 102, projectId: 1, name: 'Steel Truss Delivery (Lot 2)', dueDate: '2026-05-30', status: 'IN_PROGRESS', description: 'Shipment certified by Nordic Steel.' },
  { id: 103, projectId: 1, name: 'Customs Bay Commissioning', dueDate: '2026-08-15', status: 'PENDING', description: 'Final joint safety inspection.' },
  { id: 201, projectId: 2, name: 'Roof Load Assessment', dueDate: '2026-04-20', status: 'COMPLETED', description: 'Approved structural study.' },
  { id: 202, projectId: 2, name: 'Solar Inverter Installation', dueDate: '2026-07-30', status: 'IN_PROGRESS', description: 'Phase 1 array wiring.' },
];

export const mockProjectParticipants: ProjectParticipant[] = [
  { id: 1, projectId: 1, organizationId: 1, organizationName: 'Atlas Logistics', status: 'ACTIVE', invitedAt: '2026-01-10T09:00:00Z', joinedAt: '2026-01-10T09:05:00Z' },
  { id: 2, projectId: 1, organizationId: 2, organizationName: 'Batir & Co', status: 'ACTIVE', invitedAt: '2026-01-11T10:00:00Z', joinedAt: '2026-01-12T08:40:00Z' },
  { id: 3, projectId: 1, organizationId: 4, organizationName: 'Nordic Steel', status: 'ACTIVE', invitedAt: '2026-01-14T15:00:00Z', joinedAt: '2026-01-16T11:20:00Z' },
  { id: 4, projectId: 2, organizationId: 1, organizationName: 'Atlas Logistics', status: 'ACTIVE', invitedAt: '2026-02-20T11:20:00Z', joinedAt: '2026-02-20T11:20:00Z' },
  { id: 5, projectId: 2, organizationId: 3, organizationName: 'Studio Orme', status: 'ACTIVE', invitedAt: '2026-02-22T09:00:00Z', joinedAt: '2026-02-23T13:10:00Z' },
  { id: 6, projectId: 2, organizationId: 5, organizationName: 'MedTech Solar', status: 'INVITED', invitedAt: '2026-03-02T14:30:00Z', joinedAt: null },
];

export const mockProjectMembers: ProjectMember[] = [
  { id: 1, projectId: 1, userId: 1, name: 'Sana Ben Ali', role: 'Sponsor', status: 'ACTIVE', joinedAt: '2026-01-10T09:00:00Z' },
  { id: 2, projectId: 1, userId: 2, name: 'Karim Mansouri', role: 'Site Lead', status: 'ACTIVE', joinedAt: '2026-01-12T08:40:00Z' },
  { id: 3, projectId: 1, userId: 5, name: 'Nour Haddad', role: 'Supplier Liaison', status: 'ACTIVE', joinedAt: '2026-01-16T11:20:00Z' },
];
