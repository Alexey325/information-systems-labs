import { AppBar, Toolbar, Typography } from '@mui/material';
import { Outlet } from 'react-router-dom';
import styles from './AuthLayout.module.css';

// обёртка для страниц входа/регистрации: та же шапка, что в основном Layout, но без вкладок и пользователя
function AuthLayout() {
    return (
        <>
            <AppBar position="sticky" elevation={0}>
                <Toolbar>
                    <Typography variant="h6" className={styles.brand}>
                        Information Systems Lab 1
                    </Typography>
                </Toolbar>
            </AppBar>
            <main className={styles.content}>
                <Outlet />
            </main>
        </>
    );
}

export default AuthLayout;
