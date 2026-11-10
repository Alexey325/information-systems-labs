import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import { Alert, Button, Paper, TextField, Typography } from '@mui/material';
import { ApiError } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';
import styles from './AuthPage.module.css';

interface LoginLocationState {
    registeredUsername?: string;
}

function LoginPage() {
    const { user, login } = useAuth();
    const navigate = useNavigate();
    const location = useLocation();
    const registeredUsername = (location.state as LoginLocationState | null)
        ?.registeredUsername;

    const [username, setUsername] = useState(registeredUsername ?? '');
    const [password, setPassword] = useState('');
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);

    // уже вошёл (например, открыл /login вручную) — на главную
    if (user) {
        return <Navigate to="/" replace />;
    }

    function handleSubmit(e: FormEvent) {
        e.preventDefault();
        setError(null);
        setSubmitting(true);

        login({ username, password })
            .then(() => navigate('/', { replace: true }))
            .catch((err: unknown) => {
                if (err instanceof ApiError && err.status === 401) {
                    setError('Неверный логин или пароль');
                } else if (err instanceof ApiError && err.status === 400) {
                    setError('Заполните логин и пароль');
                } else if (err instanceof ApiError) {
                    setError(err.problemDetail?.detail ?? err.message);
                } else {
                    setError('Сервер недоступен');
                }
            })
            .finally(() => setSubmitting(false));
    }

    return (
        <Paper className={styles.card}>
            <div className={styles.header}>
                <Typography variant="h5" className={styles.title}>
                    Вход
                </Typography>
            </div>

            <form onSubmit={handleSubmit} className={styles.form}>
                {registeredUsername && !error && (
                    <Alert severity="success">Аккаунт создан, войдите</Alert>
                )}
                {error && <Alert severity="error">{error}</Alert>}

                <TextField
                    label="Логин"
                    value={username}
                    onChange={(e) => setUsername(e.target.value)}
                    autoComplete="username"
                    autoFocus={!registeredUsername}
                    required
                    fullWidth
                    className={styles.field}
                />
                <TextField
                    label="Пароль"
                    type="password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    autoComplete="current-password"
                    autoFocus={Boolean(registeredUsername)}
                    required
                    fullWidth
                    className={styles.field}
                />
                <Button
                    type="submit"
                    variant="contained"
                    size="large"
                    disabled={submitting}
                    className={styles.submit}
                >
                    Войти
                </Button>
            </form>

            <div className={styles.footer}>
                Нет аккаунта?{' '}
                <Link to="/register" className={styles.link}>
                    Зарегистрироваться
                </Link>
            </div>
        </Paper>
    );
}

export default LoginPage;
