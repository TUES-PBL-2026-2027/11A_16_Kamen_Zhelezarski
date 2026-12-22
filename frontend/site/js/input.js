const KEYS = {
    ArrowUp: "UP", KeyW: "UP",
    ArrowDown: "DOWN", KeyS: "DOWN",
    ArrowLeft: "LEFT", KeyA: "LEFT",
    ArrowRight: "RIGHT", KeyD: "RIGHT",
    Space: "INTERACT",
};

/** Remembers which key should be used for the next step. */
export class Input {
    #held = [];
    #tapped = null;

    static knows(code) {
        return code in KEYS;
    }

    press(code) {
        const key = KEYS[code];
        this.#tapped = key;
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
        this.#tapped = null;
    }

    next() {
        const key = this.#tapped ?? this.#held.at(-1) ?? "WAIT";
        this.#tapped = null;
        return key;
    }
}
