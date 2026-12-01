import { apiFetch } from './client';
import type { PromotionRole, User } from '../types/user';

export function fetchUsers(): Promise<User[]> {
    return apiFetch<User[]>('/users');
}

export function promoteUser(id: number, role: PromotionRole): Promise<User> {
    return apiFetch<User>(`/users/${id}/promote?role=${role}`, {
        method: 'POST',
    });
}
