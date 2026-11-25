import { useEffect, useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { fetchMe } from '../api/auth';
import { ApiError } from '../api/client';

const INITIAL_VERSIONS = {
    LAB_WORKS: 0,
    DISCIPLINES: 0,
    PEOPLE: 0,
    LOCATIONS: 0,
};
type DataVersions = typeof INITIAL_VERSIONS;
type Resource = keyof DataVersions;
const RESOURCES = Object.keys(INITIAL_VERSIONS) as Resource[];

export function useDataChangeStream() {
    const [versions, setVersions] = useState(INITIAL_VERSIONS);

    useEffect(() => {
        let source: EventSource;
        let retry: number | undefined;
        let closed = false;

        function refresh(resources: Resource[]) {
            setVersions((current) => {
                const next = { ...current };
                for (const resource of resources) {
                    next[resource] += 1;
                }
                return next;
            });
        }

        async function retryConnection() {
            try {
                await fetchMe();
            } catch (error) {
                if (error instanceof ApiError && error.status === 401) return;
            }
            if (!closed) connect();
        }

        function connect() {
            source = new EventSource('/api/events');
            source.onopen = () => refresh(RESOURCES);
            source.addEventListener(
                'data-changed',
                (event: MessageEvent<string>) => {
                    const change = JSON.parse(event.data) as {
                        resources: Resource[];
                    };
                    refresh(change.resources);
                },
            );
            source.onerror = () => {
                // EventSource retries network errors itself. An HTTP error can close it permanently.
                if (source.readyState === EventSource.CLOSED) {
                    retry = window.setTimeout(
                        () => void retryConnection(),
                        5000,
                    );
                }
            };
        }

        connect();
        return () => {
            closed = true;
            window.clearTimeout(retry);
            source.close();
        };
    }, []);

    return versions;
}

export function useDataVersion(resource: Resource): number {
    return useOutletContext<DataVersions>()[resource];
}
