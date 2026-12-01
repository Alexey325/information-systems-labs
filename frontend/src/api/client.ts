import type { ProblemDetail } from '../types/api';

const BASE_URL = '/api';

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

let onUnauthorized: (() => void) | null = null;

export function setUnauthorizedHandler(handler: (() => void) | null) {
    onUnauthorized = handler;
}

function readCookie(name: string): string | null {
    const match = document.cookie
        .split('; ')
        .find((row) => row.startsWith(`${name}=`));
    return match ? decodeURIComponent(match.substring(name.length + 1)) : null;
}

// после выхода XSRF-TOKEN стёрта: любой GET (даже 401) приносит новую. Не apiFetch — 401 тут ожидаем
function ensureCsrfToken(): Promise<string | null> {
    const existing = readCookie('XSRF-TOKEN');
    if (existing) {
        return Promise.resolve(existing);
    }
    return fetch(`${BASE_URL}/auth/me`)
        .catch(() => null)
        .then(() => readCookie('XSRF-TOKEN'));
}

export function apiFetch<T>(
    path: string,
    options: RequestInit = {},
): Promise<T> {
    const method = (options.method ?? 'GET').toUpperCase();
    const headers = new Headers(options.headers);
    if (!(options.body instanceof FormData) && !headers.has('Content-Type')) {
        headers.set('Content-Type', 'application/json');
    }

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
            const bodyPromise: Promise<unknown> =
                response.status === 204
                    ? Promise.resolve(null)
                    : response.json().catch(() => null);

            return bodyPromise.then((body) => {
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
