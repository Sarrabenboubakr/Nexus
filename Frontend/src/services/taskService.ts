import { mockTaskComments, mockTasks } from '../mocks/mockTasks';
import type { Task, TaskComment } from '../types/task';
import { apiClient, mockDelay, USE_MOCKS } from './apiClient';

let localTasks: Task[] = structuredClone(mockTasks);
let localComments: TaskComment[] = structuredClone(mockTaskComments);

export const taskService = {
  async getAll(): Promise<Task[]> {
    if (USE_MOCKS) return mockDelay(localTasks);
    const { data } = await apiClient.get<Task[]>('/api/tasks');
    return data;
  },

  async getById(id: number): Promise<Task> {
    if (USE_MOCKS) {
      const found = localTasks.find((t) => t.id === id);
      if (!found) throw { status: 404, message: 'Task not found' };
      return mockDelay(found);
    }
    const { data } = await apiClient.get<Task>(`/api/tasks/${id}`);
    return data;
  },

  async create(payload: Partial<Task>): Promise<Task> {
    if (USE_MOCKS) {
      const nextId = Math.max(1000, ...localTasks.map((t) => t.id)) + 1;
      const created: Task = {
        id: nextId,
        projectId: payload.projectId ?? 1,
        projectName: payload.projectName || 'South Bridge Logistics Hub',
        title: payload.title || 'New Task',
        description: payload.description,
        priority: payload.priority || 'MEDIUM',
        status: payload.status || 'TODO',
        startDate: payload.startDate,
        dueDate: payload.dueDate,
        estimatedHours: payload.estimatedHours,
        assigneeId: payload.assigneeId,
        assigneeName: payload.assigneeName,
        assigneeOrg: payload.assigneeOrg,
        createdAt: new Date().toISOString(),
      };
      localTasks = [created, ...localTasks];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<Task>('/api/tasks', payload);
    return data;
  },

  async update(id: number, payload: Partial<Task>): Promise<Task> {
    if (USE_MOCKS) {
      localTasks = localTasks.map((t) =>
        t.id === id ? { ...t, ...payload, updatedAt: new Date().toISOString() } : t,
      );
      return mockDelay(localTasks.find((t) => t.id === id)!);
    }
    const { data } = await apiClient.put<Task>(`/api/tasks/${id}`, payload);
    return data;
  },

  async remove(id: number): Promise<void> {
    if (USE_MOCKS) {
      localTasks = localTasks.filter((t) => t.id !== id);
      return mockDelay(undefined);
    }
    await apiClient.delete(`/api/tasks/${id}`);
  },

  async getComments(taskId: number): Promise<TaskComment[]> {
    if (USE_MOCKS) return mockDelay(localComments.filter((c) => c.taskId === taskId));
    const { data } = await apiClient.get<TaskComment[]>('/api/task-comments');
    return data.filter((c) => c.taskId === taskId);
  },

  async addComment(taskId: number, payload: { userId: string; authorName: string; content: string }): Promise<TaskComment> {
    if (USE_MOCKS) {
      const created: TaskComment = {
        id: Math.max(0, ...localComments.map((c) => c.id)) + 1,
        taskId,
        userId: payload.userId,
        authorName: payload.authorName,
        content: payload.content,
        createdAt: new Date().toISOString(),
      };
      localComments = [...localComments, created];
      return mockDelay(created);
    }
    const { data } = await apiClient.post<TaskComment>('/api/task-comments', {
      task: { id: taskId },
      userId: payload.userId,
      content: payload.content,
    });
    return data;
  },
};
