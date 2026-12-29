import { useEffect, useState } from 'react';
import {
    Alert,
    Box,
    Button,
    Chip,
    CircularProgress,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    Table,
    TableBody,
    TableCell,
    TableContainer,
    TableHead,
    TableRow,
} from '@mui/material';
import { fetchImportHistory } from '../../api/importHistory';
import type { ImportHistoryEntry } from '../../types/importHistory';

type HistoryState =
    | { status: 'loading' }
    | { status: 'ready'; entries: ImportHistoryEntry[] }
    | { status: 'error'; message: string };

function ImportHistoryDialog({ onClose }: { onClose: () => void }) {
    const [history, setHistory] = useState<HistoryState>({ status: 'loading' });

    useEffect(() => {
        let current = true;
        fetchImportHistory()
            .then((entries) => {
                if (current) setHistory({ status: 'ready', entries });
            })
            .catch((error: unknown) => {
                if (current) {
                    setHistory({
                        status: 'error',
                        message:
                            error instanceof Error
                                ? error.message
                                : 'Не удалось загрузить историю импорта',
                    });
                }
            });
        return () => {
            current = false;
        };
    }, []);

    return (
        <Dialog
            open
            onClose={onClose}
            aria-labelledby="import-history-title"
            fullWidth
            maxWidth="md"
        >
            <DialogTitle id="import-history-title">История импорта</DialogTitle>
            <DialogContent dividers>
                {history.status === 'loading' && (
                    <Box
                        sx={{ display: 'flex', justifyContent: 'center', p: 2 }}
                    >
                        <CircularProgress
                            size={24}
                            aria-label="Загрузка истории"
                        />
                    </Box>
                )}
                {history.status === 'error' && (
                    <Alert severity="error">{history.message}</Alert>
                )}
                {history.status === 'ready' && (
                    <TableContainer>
                        <Table
                            size="small"
                            aria-label="Операции импорта"
                            sx={{
                                '& .MuiTableCell-root': {
                                    px: 2.5,
                                    py: 1.25,
                                    whiteSpace: 'nowrap',
                                },
                            }}
                        >
                            <TableHead>
                                <TableRow>
                                    <TableCell>ID операции</TableCell>
                                    <TableCell>Статус</TableCell>
                                    <TableCell>Пользователь</TableCell>
                                    <TableCell align="right">
                                        Добавлено работ
                                    </TableCell>
                                    <TableCell>Файл</TableCell>
                                </TableRow>
                            </TableHead>
                            <TableBody>
                                {history.entries.map((entry) => {
                                    const success = entry.status === 'SUCCESS';
                                    return (
                                        <TableRow key={entry.id} hover>
                                            <TableCell>{entry.id}</TableCell>
                                            <TableCell>
                                                <Chip
                                                    size="small"
                                                    variant="outlined"
                                                    color={
                                                        success
                                                            ? 'success'
                                                            : 'error'
                                                    }
                                                    label={
                                                        success
                                                            ? 'Успешно'
                                                            : 'Ошибка'
                                                    }
                                                />
                                            </TableCell>
                                            <TableCell>
                                                {entry.username}
                                            </TableCell>
                                            <TableCell align="right">
                                                {success
                                                    ? entry.importedCount
                                                    : '—'}
                                            </TableCell>
                                            <TableCell>
                                                {entry.hasFile && (
                                                    <Button
                                                        component="a"
                                                        href={`/api/import-history/${entry.id}/file`}
                                                        download
                                                        size="small"
                                                        aria-label={`Скачать файл импорта ${entry.id}`}
                                                    >
                                                        Скачать
                                                    </Button>
                                                )}
                                            </TableCell>
                                        </TableRow>
                                    );
                                })}
                                {history.entries.length === 0 && (
                                    <TableRow>
                                        <TableCell
                                            colSpan={5}
                                            align="center"
                                            sx={{ color: 'text.secondary' }}
                                        >
                                            История импорта пока пуста
                                        </TableCell>
                                    </TableRow>
                                )}
                            </TableBody>
                        </Table>
                    </TableContainer>
                )}
            </DialogContent>
            <DialogActions>
                <Button onClick={onClose}>Закрыть</Button>
            </DialogActions>
        </Dialog>
    );
}

export default ImportHistoryDialog;
