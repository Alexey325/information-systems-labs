export type Role = 'STUDENT' | 'TEACHER' | 'ADMIN';

export type PromotionRole = Exclude<Role, 'STUDENT'>;

export interface User {
    id: number;
    username: string;
    role: Role;
}

export interface CredentialsDto {
    username: string;
    password: string;
}
