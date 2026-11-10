import { apiFetch } from './client';
import type { CredentialsDto, User } from '../types/user';

export function fetchMe(): Promise<User> {
    return apiFetch<User>('/auth/me');
}

export function login(dto: CredentialsDto): Promise<User> {
    return apiFetch<User>('/auth/login', {
        method: 'POST',
        body: JSON.stringify(dto),
    });
}

export function register(dto: CredentialsDto): Promise<User> {
    return apiFetch<User>('/auth/register', {
        method: 'POST',
        body: JSON.stringify(dto),
    });
}

export function logout(): Promise<null> {
    return apiFetch<null>('/auth/logout', { method: 'POST' });
}
