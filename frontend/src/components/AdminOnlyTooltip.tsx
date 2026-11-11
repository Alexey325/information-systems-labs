import { Tooltip } from '@mui/material';
import type { ReactElement } from 'react';
import { useAuth } from '../auth/AuthContext';

interface AdminOnlyTooltipProps {
    children: ReactElement;
}

// disabled-кнопка не генерирует событий мыши, поэтому Tooltip — на обёртке <span>
function AdminOnlyTooltip({ children }: AdminOnlyTooltipProps) {
    const { isAdmin } = useAuth();

    if (isAdmin) {
        return children;
    }

    return (
        <Tooltip title="Только для администратора">
            <span>{children}</span>
        </Tooltip>
    );
}

export default AdminOnlyTooltip;
