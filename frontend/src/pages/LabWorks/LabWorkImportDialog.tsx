import { useState } from 'react';
import type { FormEvent } from 'react';
import {
    Alert,
    Box,
    Button,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    FormLabel,
    Stack,
} from '@mui/material';
import { ApiError } from '../../api/client';
import { importLabWorks } from '../../api/labworks';
import type { FieldError } from '../../types/api';

interface LabWorkImportDialogProps {
    onClose: () => void;
    onImported: () => void;
}

function LabWorkImportDialog({
    onClose,
    onImported,
}: LabWorkImportDialogProps) {
    const [file, setFile] = useState<File | null>(null);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState<{
        message: string;
        fields: FieldError[];
    } | null>(null);

    async function handleSubmit(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        if (!file || submitting) return;

        setError(null);
        setSubmitting(true);

        try {
            await importLabWorks(file);
        } catch (error) {
            if (error instanceof ApiError) {
                setError({
                    message: error.message,
                    fields: error.problemDetail?.errors ?? [],
                });
            } else {
                setError({ message: 'Не удалось отправить файл', fields: [] });
            }
            return;
        } finally {
            setSubmitting(false);
        }

        onImported();
    }

    return (
        <Dialog
            open
            onClose={submitting ? undefined : onClose}
            aria-labelledby="labwork-import-title"
            maxWidth="sm"
            fullWidth
        >
            <DialogTitle id="labwork-import-title">Импорт из JSON</DialogTitle>
            <form onSubmit={handleSubmit}>
                <DialogContent>
                    <Stack spacing={1.5}>
                        <FormLabel htmlFor="labwork-import-file">
                            JSON-файл с массивом лабораторных работ
                        </FormLabel>
                        <input
                            id="labwork-import-file"
                            type="file"
                            accept=".json,application/json"
                            disabled={submitting}
                            onChange={(event) => {
                                setFile(event.target.files?.[0] ?? null);
                                setError(null);
                            }}
                        />
                        {error && (
                            <Alert severity="error">
                                {error.message}
                                {error.fields.length > 0 && (
                                    <Box
                                        component="ul"
                                        sx={{ mt: 1, mb: 0, pl: 2 }}
                                    >
                                        {error.fields.map((field) => (
                                            <li key={JSON.stringify(field)}>
                                                {field.record != null
                                                    ? `Запись ${field.record}, `
                                                    : ''}
                                                {field.field} — {field.message}
                                            </li>
                                        ))}
                                    </Box>
                                )}
                            </Alert>
                        )}
                    </Stack>
                </DialogContent>
                <DialogActions>
                    <Button onClick={onClose} disabled={submitting}>
                        Отмена
                    </Button>
                    <Button
                        type="submit"
                        variant="contained"
                        disabled={!file || submitting}
                    >
                        {submitting ? 'Импортируем…' : 'Импортировать'}
                    </Button>
                </DialogActions>
            </form>
        </Dialog>
    );
}

export default LabWorkImportDialog;
