import { apiFetch } from './client';
import type { ImportHistoryEntry } from '../types/importHistory';

export function fetchImportHistory(): Promise<ImportHistoryEntry[]> {
    return apiFetch<ImportHistoryEntry[]>('/import-history');
}
