import { useEffect, useState } from 'react';
import {
    Paper,
    Typography,
    Button,
    Table,
    TableBody,
    TableCell,
    TableContainer,
    TableHead,
    TableRow,
    Alert,
    CircularProgress,
} from '@mui/material';
import { fetchUsers, promoteUser } from '../../api/users';
import type { User } from '../../types/user';
import { useAuth } from '../../auth/AuthContext';
import ConfirmDialog from '../../components/ConfirmDialog';
import styles from './UsersPage.module.css';

function UsersPage() {
    const { user: currentUser } = useAuth();
    const [users, setUsers] = useState<User[]>([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState<string | null>(null);
    const [info, setInfo] = useState<string | null>(null);
    const [refreshKey, setRefreshKey] = useState(0);
    const [promoteTarget, setPromoteTarget] = useState<User | null>(null);

    useEffect(() => {
        setLoading(true);
        setError(null);
        fetchUsers()
            .then(setUsers)
            .catch((err: Error) => setError(err.message))
            .finally(() => setLoading(false));
    }, [refreshKey]);

    function handleConfirmPromote() {
        if (!promoteTarget) return;
        const target = promoteTarget;
        promoteUser(target.id)
            .then(() => {
                // в сессии пользователя лежит снимок прав на момент входа
                setInfo(
                    `${target.username} теперь ADMIN. Новая роль вступит в силу после его повторного входа.`,
                );
                setRefreshKey((k) => k + 1);
            })
            .catch((err: Error) => setError(err.message))
            .finally(() => setPromoteTarget(null));
    }

    return (
        <div className={styles.page}>
            <Paper className={styles.headerCard}>
                <Typography variant="h5" className={styles.title}>
                    Пользователи
                </Typography>
                <span className={styles.totalBadge}>Всего: {users.length}</span>
            </Paper>

            {error && <Alert severity="error">{error}</Alert>}
            {info && (
                <Alert severity="info" onClose={() => setInfo(null)}>
                    {info}
                </Alert>
            )}

            <Paper className={styles.tableCard}>
                <TableContainer className={styles.tableScroll}>
                    <Table size="small" className={styles.table}>
                        <TableHead>
                            <TableRow>
                                <TableCell className={styles.headCell}>
                                    ID
                                </TableCell>
                                <TableCell className={styles.headCell}>
                                    Username
                                </TableCell>
                                <TableCell className={styles.headCell}>
                                    Role
                                </TableCell>
                                <TableCell
                                    className={styles.headCell}
                                    align="right"
                                >
                                    Действия
                                </TableCell>
                            </TableRow>
                        </TableHead>
                        <TableBody>
                            {users.map((u) => (
                                <TableRow key={u.id} hover>
                                    <TableCell>{u.id}</TableCell>
                                    <TableCell>
                                        {u.username}
                                        {u.id === currentUser?.id && (
                                            <span className={styles.mutedCell}>
                                                {' '}
                                                (вы)
                                            </span>
                                        )}
                                    </TableCell>
                                    <TableCell>
                                        <span
                                            className={`${styles.roleBadge} ${
                                                u.role === 'ADMIN'
                                                    ? styles.roleBadgeAdmin
                                                    : ''
                                            }`}
                                        >
                                            {u.role}
                                        </span>
                                    </TableCell>
                                    <TableCell align="right">
                                        {u.role === 'USER' ? (
                                            <Button
                                                size="small"
                                                variant="outlined"
                                                onClick={() =>
                                                    setPromoteTarget(u)
                                                }
                                            >
                                                Сделать админом
                                            </Button>
                                        ) : (
                                            <span className={styles.mutedCell}>
                                                —
                                            </span>
                                        )}
                                    </TableCell>
                                </TableRow>
                            ))}
                            {!loading && users.length === 0 && (
                                <TableRow>
                                    <TableCell
                                        colSpan={4}
                                        align="center"
                                        className={styles.emptyCell}
                                    >
                                        Ничего не найдено
                                    </TableCell>
                                </TableRow>
                            )}
                        </TableBody>
                    </Table>
                </TableContainer>

                {loading && (
                    <div className={styles.loadingRow}>
                        <CircularProgress size={24} />
                    </div>
                )}
            </Paper>

            <ConfirmDialog
                open={promoteTarget !== null}
                title="Сделать администратором?"
                message={`Пользователь "${promoteTarget?.username}" получит полный доступ. Понизить роль обратно будет нельзя.`}
                confirmLabel="Сделать админом"
                onConfirm={handleConfirmPromote}
                onCancel={() => setPromoteTarget(null)}
            />
        </div>
    );
}

export default UsersPage;
