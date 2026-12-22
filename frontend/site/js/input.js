const KEYS = {
    ArrowUp: "UP", KeyW: "UP",
    ArrowDown: "DOWN", KeyS: "DOWN",
    ArrowLeft: "LEFT", KeyA: "LEFT",
    ArrowRight: "RIGHT", KeyD: "RIGHT",
    Space: "INTERACT",
};

/** A quick "lever, then left" fits here. More would keep the hero walking after the player has stopped. */
const MAX_TAPS = 2;

/** Remembers which key should be used for the next step. */
export class Input {
    #held = [];
    #taps = [];

    static knows(code) {
        return code in KEYS;
    }

    press(code) {
        const key = KEYS[code];
        if (this.#taps.length < MAX_TAPS) {
            this.#taps.push(key);
        }
        // A held arrow keeps walking, but a held lever key must not pull twice.
        if (key !== "INTERACT" && !this.#held.includes(key)) {
            this.#held.push(key);
        }
    }

    release(code) {
        this.#held = this.#held.filter((key) => key !== KEYS[code]);
    }

    clear() {
        this.#held = [];
        this.#taps = [];
    }

    next() {
        return this.#taps.shift() ?? this.#held.at(-1) ?? "WAIT";
    }
}
