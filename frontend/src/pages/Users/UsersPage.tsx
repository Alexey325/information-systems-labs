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
    Stack,
} from '@mui/material';
import { fetchUsers, promoteUser } from '../../api/users';
import type { PromotionRole, User } from '../../types/user';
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
    const [promotion, setPromotion] = useState<{
        user: User;
        role: PromotionRole;
    } | null>(null);
    const promotionLabel =
        promotion?.role === 'TEACHER'
            ? 'Назначить преподавателем'
            : 'Назначить администратором';

    useEffect(() => {
        setLoading(true);
        setError(null);
        fetchUsers()
            .then(setUsers)
            .catch((err: Error) => setError(err.message))
            .finally(() => setLoading(false));
    }, [refreshKey]);

    function handleConfirmPromote() {
        if (!promotion) return;
        const { user: target, role } = promotion;
        setPromotion(null);
        setError(null);
        setInfo(null);
        promoteUser(target.id, role)
            .then(() => {
                setInfo(
                    `${target.username} теперь ${role}. Новая роль вступит в силу после его повторного входа.`,
                );
                setRefreshKey((k) => k + 1);
            })
            .catch((err: Error) => setError(err.message));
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
                                        {u.role === 'ADMIN' ? (
                                            <span className={styles.mutedCell}>
                                                —
                                            </span>
                                        ) : (
                                            <Stack
                                                direction="row"
                                                spacing={1}
                                                useFlexGap
                                                sx={{
                                                    flexWrap: 'wrap',
                                                    justifyContent: 'flex-end',
                                                }}
                                            >
                                                {u.role === 'STUDENT' && (
                                                    <Button
                                                        size="small"
                                                        variant="outlined"
                                                        onClick={() =>
                                                            setPromotion({
                                                                user: u,
                                                                role: 'TEACHER',
                                                            })
                                                        }
                                                    >
                                                        Назначить преподавателем
                                                    </Button>
                                                )}
                                                <Button
                                                    size="small"
                                                    variant="outlined"
                                                    onClick={() =>
                                                        setPromotion({
                                                            user: u,
                                                            role: 'ADMIN',
                                                        })
                                                    }
                                                >
                                                    Назначить администратором
                                                </Button>
                                            </Stack>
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
                open={promotion !== null}
                title={`${promotionLabel}?`}
                message={`Пользователь «${promotion?.user.username}» получит роль ${promotion?.role} после повторного входа.`}
                confirmLabel={promotionLabel}
                onConfirm={handleConfirmPromote}
                onCancel={() => setPromotion(null)}
            />
        </div>
    );
}

export default UsersPage;
