import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from './AuthContext';

function RequireAdmin() {
    const { isAdmin } = useAuth();
    return isAdmin ? <Outlet /> : <Navigate to="/" replace />;
}

export default RequireAdmin;
