import { api } from "./api.js";

/** How long the last picture of a film stays before the film starts again. */
const PAUSE_STEPS = 6;

/** Waits, but not after the cycle has been stopped. */
const pause = (milliseconds, signal) => new Promise((resolve) => {
    setTimeout(resolve, milliseconds);
    signal.addEventListener("abort", resolve, { once: true });
});

export const stepMilliseconds = (room) => room.cycleSeconds * 1000 / room.stepsPerCycle;

/**
 * Plays the steps of one cycle in real time. Every step sends the current key to the backend,
 * which answers with the new state of the room.
 */
export async function playCycle({ room, gameId, input, onStep, signal }) {
    while (!signal.aborted) {
        const nextStep = pause(stepMilliseconds(room), signal);
        const key = input.next();
        const snapshot = await api.step(gameId, key);
        onStep(key, snapshot);
        if (snapshot.over) {
            return;
        }
        await nextStep;
    }
}

/** Repeats a finished cycle like a film, beginning with a pause. Returns a function that stops it. */
export function playFilm({ scene, room, frames, onFrame = () => {} }) {
    let index = frames.length;
    const timer = setInterval(() => {
        const frame = frames[index];
        index = (index + 1) % (frames.length + PAUSE_STEPS);
        if (!frame) {
            return;
        }
        if (frame.step === 0) {
            scene.show(room, frame);
        } else {
            scene.advance(frame);
        }
        onFrame(frame);
    }, stepMilliseconds(room));
    return () => clearInterval(timer);
}
