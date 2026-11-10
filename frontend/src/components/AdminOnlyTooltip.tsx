import { Tooltip } from '@mui/material';
import type { ReactElement } from 'react';
import { useAuth } from '../auth/AuthContext';

interface AdminOnlyTooltipProps {
    children: ReactElement;
}

// подсказка "Только для администратора" над неактивной кнопкой у USER.
// disabled-кнопка не генерирует событий мыши, поэтому Tooltip вешается на обёртку <span>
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
