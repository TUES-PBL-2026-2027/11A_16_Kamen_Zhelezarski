import { api } from "./api.js";

const pause = (milliseconds) => new Promise((resolve) => setTimeout(resolve, milliseconds));

/**
 * Plays the steps of one cycle in real time. Every step sends the current key to the backend,
 * which answers with the new state of the room.
 */
export async function playCycle({ gameId, stepMilliseconds, input, onStep, signal }) {
    while (!signal.aborted) {
        const nextStep = pause(stepMilliseconds);
        const key = input.next();
        const snapshot = await api.step(gameId, key);
        onStep(key, snapshot);
        if (snapshot.over) {
            return;
        }
        await nextStep;
    }
}

/** Repeats finished steps like a film and returns a function that stops it. */
export function playFilm({ frames, stepMilliseconds, onStart, onFrame }) {
    const PAUSE_STEPS = 6;
    let index = 0;
    const timer = setInterval(() => {
        if (index === 0) {
            onStart(frames[0]);
        } else if (index < frames.length) {
            onFrame(frames[index]);
        }
        index = (index + 1) % (frames.length + PAUSE_STEPS);
    }, stepMilliseconds);
    return () => clearInterval(timer);
}
