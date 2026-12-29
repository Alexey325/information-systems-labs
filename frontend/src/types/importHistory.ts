export interface ImportHistoryEntry {
    id: number;
    status: 'SUCCESS' | 'FAILED';
    username: string;
    importedCount: number | null;
    hasFile: boolean;
}
