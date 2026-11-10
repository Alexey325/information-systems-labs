import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from './AuthContext';

// охранник: вложенные маршруты рендерятся только для вошедшего пользователя
function RequireAuth() {
    const { user } = useAuth();
    return user ? <Outlet /> : <Navigate to="/login" replace />;
}

export default RequireAuth;
