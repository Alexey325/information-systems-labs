import { Tooltip } from '@mui/material';
import type { ReactElement } from 'react';
import { useAuth } from '../auth/AuthContext';

interface EditAccessTooltipProps {
    children: ReactElement;
}

// disabled-кнопка не генерирует событий мыши, поэтому Tooltip — на обёртке <span>
function EditAccessTooltip({ children }: EditAccessTooltipProps) {
    const { canEdit } = useAuth();

    if (canEdit) {
        return children;
    }

    return (
        <Tooltip title="Доступно преподавателю и администратору">
            <span>{children}</span>
        </Tooltip>
    );
}

export default EditAccessTooltip;
