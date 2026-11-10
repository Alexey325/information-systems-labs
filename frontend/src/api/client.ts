import type { ProblemDetail } from '../types/api';

const BASE_URL = '/api';

// методы, которые меняют данные: для них Spring Security требует CSRF-токен в заголовке
const UNSAFE_METHODS = ['POST', 'PUT', 'PATCH', 'DELETE'];

export class ApiError extends Error {
    status: number;
    problemDetail: ProblemDetail | null;

    constructor(status: number, problemDetail: ProblemDetail | null) {
        super(problemDetail?.detail ?? `HTTP ${status}`);
        this.status = status;
        this.problemDetail = problemDetail;
    }
}

// что делать при 401 (сессии нет или она пропала) — регистрирует AuthContext.
// apiFetch — обычная функция, не React-компонент, поэтому доступа к контексту/роутеру у неё нет
let onUnauthorized: (() => void) | null = null;

export function setUnauthorizedHandler(handler: (() => void) | null) {
    onUnauthorized = handler;
}

// cookie XSRF-TOKEN выдаёт сервер (csrf.spa()); читаем её перед КАЖДЫМ запросом —
// после выхода сервер её стирает и потом выдаёт новую
function readCookie(name: string): string | null {
    const match = document.cookie
        .split('; ')
        .find((row) => row.startsWith(`${name}=`));
    return match ? decodeURIComponent(match.substring(name.length + 1)) : null;
}

// учебное логирование ответов бэкенда в консоль браузера (DevTools → Console, фильтр "[API]").
// Не логируем GET-списки коллекций — их много и они однотипные. Выключить: false
const LOG_API_RESPONSES = true;
const COLLECTION_LIST_PATH =
    /^\/(labworks|disciplines|locations|persons|users)(\?.*)?$/;

function logResponse(
    method: string,
    path: string,
    status: number,
    body: unknown,
) {
    if (!LOG_API_RESPONSES) return;
    if (method === 'GET' && COLLECTION_LIST_PATH.test(path)) return;
    console.log(`[API] ${method} ${path} → ${status}`, body);
}

// после выхода сервер стирает cookie XSRF-TOKEN, а новую выдаёт только в ответ на запрос.
// Если токена нет — делаем лёгкий GET (любой ответ, даже 401, приносит новую cookie).
// Обычный fetch, не apiFetch: 401 здесь ожидаем и не должен сбрасывать пользователя
function ensureCsrfToken(): Promise<string | null> {
    const existing = readCookie('XSRF-TOKEN');
    if (existing) {
        return Promise.resolve(existing);
    }
    return fetch(`${BASE_URL}/auth/me`)
        .then((response) => {
            logResponse(
                'GET',
                '/auth/me (получение CSRF-токена)',
                response.status,
                null,
            );
        })
        .catch(() => null)
        .then(() => readCookie('XSRF-TOKEN'));
}

export function apiFetch<T>(
    path: string,
    options: RequestInit = {},
): Promise<T> {
    const method = (options.method ?? 'GET').toUpperCase();
    const headers = new Headers(options.headers);
    headers.set('Content-Type', 'application/json');

    const csrfReady: Promise<string | null> = UNSAFE_METHODS.includes(method)
        ? ensureCsrfToken()
        : Promise.resolve(null);

    return csrfReady
        .then((csrfToken) => {
            if (csrfToken) {
                headers.set('X-XSRF-TOKEN', csrfToken);
            }
            return fetch(`${BASE_URL}${path}`, { ...options, headers });
        })
        .then((response) => {
            // 204 — тела нет; в остальных случаях JSON (данные или ProblemDetail)
            const bodyPromise: Promise<unknown> =
                response.status === 204
                    ? Promise.resolve(null)
                    : response.json().catch(() => null);

            return bodyPromise.then((body) => {
                logResponse(method, path, response.status, body);

                if (!response.ok) {
                    if (response.status === 401 && onUnauthorized) {
                        onUnauthorized();
                    }
                    throw new ApiError(
                        response.status,
                        body as ProblemDetail | null,
                    );
                }

                return body as T;
            });
        });
}
