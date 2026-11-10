import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from './AuthContext';

// охранник для админских страниц. Это только UI: реальная защита — на бэкенде (403)
function RequireAdmin() {
    const { isAdmin } = useAuth();
    return isAdmin ? <Outlet /> : <Navigate to="/" replace />;
}

export default RequireAdmin;
