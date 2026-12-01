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
    canEdit: boolean;
    login: (dto: CredentialsDto) => Promise<User>;
    logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
    const [user, setUser] = useState<User | null>(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        setUnauthorizedHandler(() => setUser(null));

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
            value={{
                user,
                isAdmin: user?.role === 'ADMIN',
                canEdit: user?.role === 'TEACHER' || user?.role === 'ADMIN',
                login,
                logout,
            }}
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
