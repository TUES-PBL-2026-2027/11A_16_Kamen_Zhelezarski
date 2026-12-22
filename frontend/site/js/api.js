/** The only file that knows the addresses of the backend. */

const TIMEOUT_MILLISECONDS = 5000;

export class ApiError extends Error {
    constructor(status, detail) {
        super(detail);
        this.status = status;
    }
}

async function request(method, path) {
    const response = await fetch(`/api${path}`, { method, signal: AbortSignal.timeout(TIMEOUT_MILLISECONDS) });
    if (!response.ok) {
        const problem = await response.json().catch(() => ({}));
        throw new ApiError(response.status, problem.detail ?? response.statusText);
    }
    return response.json();
}

export const api = {
    rooms: () => request("GET", "/rooms"),
    room: (roomId) => request("GET", `/rooms/${roomId}`),
    hint: (roomId, number) => request("GET", `/rooms/${roomId}/hints/${number}`),
    enterRoom: (roomId) => request("POST", `/rooms/${roomId}/games`),
    step: (gameId, key) => request("POST", `/games/${gameId}/steps/${key}`),
    startCycle: (gameId) => request("POST", `/games/${gameId}/cycles`),
    keepAsEcho: (gameId) => request("POST", `/games/${gameId}/echoes`),
    replaceEcho: (gameId, index) => request("PUT", `/games/${gameId}/echoes/${index}`),
    removeEcho: (gameId, index) => request("DELETE", `/games/${gameId}/echoes/${index}`),
};
