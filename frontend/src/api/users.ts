import { apiFetch } from './client';
import type { User } from '../types/user';

export function fetchUsers(): Promise<User[]> {
    return apiFetch<User[]>('/users');
}

export function promoteUser(id: number): Promise<User> {
    return apiFetch<User>(`/users/${id}/promote`, { method: 'POST' });
}
