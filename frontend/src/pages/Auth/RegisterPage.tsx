import { useState } from 'react';
import type { FormEvent } from 'react';
import { Link, Navigate, useNavigate } from 'react-router-dom';
import { Alert, Button, Paper, TextField, Typography } from '@mui/material';
import { ApiError } from '../../api/client';
import { register } from '../../api/auth';
import { useAuth } from '../../auth/AuthContext';
import styles from './AuthPage.module.css';

type FieldErrors = Partial<Record<'username' | 'password', string>>;

function RegisterPage() {
    const { user } = useAuth();
    const navigate = useNavigate();

    const [username, setUsername] = useState('');
    const [password, setPassword] = useState('');
    const [fieldErrors, setFieldErrors] = useState<FieldErrors>({});
    const [error, setError] = useState<string | null>(null);
    const [submitting, setSubmitting] = useState(false);

    if (user) {
        return <Navigate to="/" replace />;
    }

    function handleSubmit(e: FormEvent) {
        e.preventDefault();
        setError(null);
        setFieldErrors({});
        setSubmitting(true);

        register({ username, password })
            // без автовхода: после регистрации — на страницу входа с подставленным логином
            .then((created) =>
                navigate('/login', {
                    state: { registeredUsername: created.username },
                }),
            )
            .catch((err: unknown) => {
                if (err instanceof ApiError && err.status === 400) {
                    // ошибки валидации полей (@NotBlank, @MaxBytes) — под нужными полями
                    const errors: FieldErrors = {};
                    for (const fe of err.problemDetail?.errors ?? []) {
                        if (
                            fe.field === 'username' ||
                            fe.field === 'password'
                        ) {
                            errors[fe.field] = fe.message;
                        }
                    }
                    setFieldErrors(errors);
                } else if (err instanceof ApiError && err.status === 409) {
                    setFieldErrors({ username: 'Этот логин уже занят' });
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
                    Регистрация
                </Typography>
            </div>

            <form onSubmit={handleSubmit} className={styles.form}>
                {error && <Alert severity="error">{error}</Alert>}

                <TextField
                    label="Логин"
                    value={username}
                    onChange={(e) => setUsername(e.target.value)}
                    error={Boolean(fieldErrors.username)}
                    helperText={fieldErrors.username}
                    autoComplete="username"
                    autoFocus
                    required
                    fullWidth
                    className={styles.field}
                />
                <TextField
                    label="Пароль"
                    type="password"
                    value={password}
                    onChange={(e) => setPassword(e.target.value)}
                    error={Boolean(fieldErrors.password)}
                    helperText={fieldErrors.password}
                    autoComplete="new-password"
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
                    Зарегистрироваться
                </Button>
            </form>

            <div className={styles.footer}>
                Уже есть аккаунт?{' '}
                <Link to="/login" className={styles.link}>
                    Войти
                </Link>
            </div>
        </Paper>
    );
}

export default RegisterPage;
