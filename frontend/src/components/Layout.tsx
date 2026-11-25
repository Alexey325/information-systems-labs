import { AppBar, Toolbar, Typography, Tabs, Tab, Button } from '@mui/material';
import LogoutIcon from '@mui/icons-material/Logout';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import { useDataChangeStream } from '../events/dataChanges';
import styles from './Layout.module.css';

const NAV_ITEMS = [
    { label: 'LabWork', path: '/' },
    { label: 'Discipline', path: '/disciplines' },
    { label: 'Location', path: '/locations' },
    { label: 'Person', path: '/people' },
    { label: 'Спецоперации', path: '/special-operations' },
];

const ADMIN_NAV_ITEMS = [{ label: 'Пользователи', path: '/users' }];

function Layout() {
    const location = useLocation();
    const navigate = useNavigate();
    const { user, isAdmin, logout } = useAuth();
    const dataVersions = useDataChangeStream();

    const navItems = isAdmin ? [...NAV_ITEMS, ...ADMIN_NAV_ITEMS] : NAV_ITEMS;
    const currentTab =
        navItems.find((item) => item.path === location.pathname)?.path ?? false;

    function handleLogout() {
        logout().then(() => navigate('/login', { replace: true }));
    }

    return (
        <>
            <AppBar position="sticky" elevation={0}>
                <Toolbar>
                    <Typography variant="h6" className={styles.brand}>
                        Information Systems Lab 1
                    </Typography>
                    <div className={styles.userBlock}>
                        <span className={styles.username}>
                            {user?.username}
                        </span>
                        <span className={styles.roleBadge}>{user?.role}</span>
                        <Button
                            color="inherit"
                            size="small"
                            startIcon={<LogoutIcon />}
                            onClick={handleLogout}
                        >
                            Выйти
                        </Button>
                    </div>
                </Toolbar>
                <Tabs
                    value={currentTab}
                    onChange={(_, value: string) => navigate(value)}
                    className={styles.tabs}
                >
                    {navItems.map((item) => (
                        <Tab
                            key={item.path}
                            label={item.label}
                            value={item.path}
                        />
                    ))}
                </Tabs>
            </AppBar>
            <Outlet context={dataVersions} />
        </>
    );
}

export default Layout;
