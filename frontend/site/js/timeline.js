import { element } from "./dom.js";

const SIGNS = { UP: "↑", DOWN: "↓", LEFT: "←", RIGHT: "→", INTERACT: "●", WAIT: "·" };

/** Shows second by second what every version of the hero does. */
export class Timeline {
    #container;
    #playhead;
    #playerSteps;
    #stepsPerCycle;

    constructor(container) {
        this.#container = container;
    }

    show({ stepsPerCycle, cycleSeconds, echoLimit, echoes, onRemove }) {
        this.#stepsPerCycle = stepsPerCycle;
        const tracks = [];
        for (let index = 0; index < echoLimit; index++) {
            const echo = echoes[index];
            const track = this.#track(echo ? `Ехо ${index + 1}` : "Свободно ехо", `var(--echo-${index})`, echo ?? []);
            track.classList.toggle("free", !echo);
            if (echo && onRemove) {
                track.append(element("button", {
                    textContent: "✕", title: `Изтрий ехо ${index + 1}`, ariaLabel: `Изтрий ехо ${index + 1}`,
                    onclick: () => onRemove(index),
                }));
            }
            tracks.push(track);
        }
        const player = this.#track("Ти", "var(--player)", []);
        this.#playerSteps = player.querySelector(".steps");
        this.#playhead = element("div", { className: "playhead" });
        const seconds = element("div", { className: "seconds" },
            ...Array.from({ length: cycleSeconds }, (_, second) => element("span", { textContent: second })));
        seconds.style.setProperty("--count", cycleSeconds);
        this.#container.style.setProperty("--steps", stepsPerCycle);
        this.#container.replaceChildren(...tracks, player, seconds, this.#playhead);
        this.moveTo(0);
    }

    addStep(key) {
        this.#playerSteps.append(this.#step(key));
    }

    moveTo(step) {
        this.#playhead.style.setProperty("--at", step / this.#stepsPerCycle);
    }

    #track(name, color, keys) {
        const track = element("div", { className: "track" },
            element("span", { className: "name", textContent: name }),
            element("div", { className: "steps" }, ...keys.map((key) => this.#step(key))));
        track.style.setProperty("--color", color);
        return track;
    }

    #step(key) {
        const step = element("i", { textContent: SIGNS[key] });
        step.dataset.key = key;
        return step;
    }
}
