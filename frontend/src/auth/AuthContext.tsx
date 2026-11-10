import { createContext, useContext, useEffect, useState } from 'react';
import type { ReactNode } from 'react';
import { CircularProgress } from '@mui/material';
import * as authApi from '../api/auth';
import { setUnauthorizedHandler } from '../api/client';
import type { CredentialsDto, User } from '../types/user';
import styles from './AuthContext.module.css';

interface AuthContextValue {
    user: User | null;
    isAdmin: boolean;
    login: (dto: CredentialsDto) => Promise<User>;
    logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
    const [user, setUser] = useState<User | null>(null);
    // пока не знаем ответ /me — не показываем ни приложение, ни экран входа (иначе он "мелькнёт")
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        // любой 401 из apiFetch (сессия пропала, бэкенд перезапустили) -> пользователь сброшен,
        // охранник маршрутов сам уведёт на /login
        setUnauthorizedHandler(() => setUser(null));

        // кто я? сессия хранится в HttpOnly-cookie, JS её не видит — спрашиваем сервер.
        // этот же запрос выдаёт cookie XSRF-TOKEN, нужную для входа
        authApi
            .fetchMe()
            .then(setUser)
            .catch(() => setUser(null))
            .finally(() => setLoading(false));

        return () => setUnauthorizedHandler(null);
    }, []);

    function login(dto: CredentialsDto): Promise<User> {
        return authApi.login(dto).then((loggedIn) => {
            setUser(loggedIn);
            return loggedIn;
        });
    }

    function logout(): Promise<void> {
        return authApi
            .logout()
            .catch(() => null)
            .then(() => setUser(null));
    }

    if (loading) {
        return (
            <div className={styles.loading}>
                <CircularProgress />
            </div>
        );
    }

    return (
        <AuthContext.Provider
            value={{ user, isAdmin: user?.role === 'ADMIN', login, logout }}
        >
            {children}
        </AuthContext.Provider>
    );
}

export function useAuth(): AuthContextValue {
    const context = useContext(AuthContext);
    if (!context) {
        throw new Error('useAuth должен вызываться внутри AuthProvider');
    }
    return context;
}
