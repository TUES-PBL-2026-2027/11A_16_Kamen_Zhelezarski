import { api, ApiError } from "./api.js";
import { playCycle, playFilm } from "./cycle.js";
import { byId, element } from "./dom.js";
import { icon } from "./icon.js";
import { Input } from "./input.js";
import { KINDS } from "./kinds.js";
import { echoCount } from "./lobby.js";
import { Scene } from "./scene.js";
import { sound } from "./sound.js";
import { Timeline } from "./timeline.js";

const COUNTDOWN_SECONDS = 3;
const NOT_FOUND = 404;

/** Leads the player through one room: plan, play a cycle, decide what happens with the recording. */
export class RoomScreen {
    #scene = new Scene(byId("scene"));
    #timeline = new Timeline(byId("timeline"));
    #input = new Input();
    #room;
    #nextRoomId;
    #gameId;
    #echoes;
    #recording;
    #frames;
    #cycles;
    #openedHints;
    #actions = [];
    #isWaiting = false;
    #cycle = null;
    #stopFilm = () => {};
    #onError;

    constructor(onError) {
        this.#onError = onError;
        document.addEventListener("keydown", (event) => this.#keyDown(event));
        document.addEventListener("keyup", (event) => this.#input.release(event.code));
        addEventListener("blur", () => this.#input.clear());
        byId("scene").addEventListener("mousemove", (event) => this.#explain(event));
        byId("scene").addEventListener("mouseleave", () => { byId("tooltip").hidden = true; });
        byId("hint").addEventListener("click", () => this.#try(() => this.#openHint()));
        byId("sound").addEventListener("click", () => this.#toggleSound());
        this.#showSound();
    }

    async open(roomId) {
        const [room, rooms] = await Promise.all([api.room(roomId), api.rooms()]);
        const index = rooms.findIndex(({ id }) => id === roomId);
        this.#room = room;
        this.#nextRoomId = rooms[index + 1]?.id;
        this.#openedHints = 0;
        byId("room-title").textContent = `${index + 1}. ${room.title}`;
        byId("room-goal").textContent = `${room.goal} Имаш ${echoCount(room.echoLimit)}.`;
        byId("hints").replaceChildren();
        this.#showLegend();
        this.#showHintButton();
        await this.#enter();
        byId("room").hidden = false;
    }

    close() {
        this.#cycle?.abort();
        this.#cycle = null;
        this.#stopFilm();
        this.#room = null;
        byId("room").hidden = true;
    }

    async #enter() {
        const { id, cycle } = await api.enterRoom(this.#room.id);
        this.#gameId = id;
        this.#echoes = [];
        this.#cycles = 1;
        this.#prepare(cycle);
    }

    /** The beginning of a cycle. The clock waits for the first key. */
    #prepare(snapshot) {
        this.#stopFilm();
        this.#cycle = null;
        this.#recording = [];
        this.#frames = [snapshot];
        this.#input.clear();
        this.#scene.show(this.#room, snapshot);
        this.#showTimeline((index) => this.#try(() => this.#removeEcho(index)));
        const companions = this.#echoes.length === 0 ? "" : "Ехата тръгват заедно с теб. ";
        this.#say(`${companions}Тръгни със стрелките или натисни интервал, за да изчакаш.`);
        this.#isWaiting = true;
    }

    async #play(firstKey) {
        const cycle = new AbortController();
        this.#cycle = cycle;
        this.#input.press(firstKey);
        document.activeElement?.blur();
        this.#showTimeline();
        this.#say("Времето тече.", { label: "Спри", keys: ["KeyR", "Escape"], hint: "R", run: () => cycle.abort() });
        // The player may leave the room in the middle of a step. Then its answer belongs to nobody.
        const isCurrent = () => this.#cycle === cycle;
        try {
            await playCycle({
                gameId: this.#gameId,
                stepMilliseconds: this.#stepMilliseconds,
                input: this.#input,
                signal: cycle.signal,
                onStep: (key, snapshot) => isCurrent() && this.#showStep(key, snapshot),
            });
        } finally {
            if (isCurrent()) {
                this.#finish();
            }
        }
    }

    #showStep(key, snapshot) {
        this.#recording.push(key);
        this.#frames.push(snapshot);
        this.#timeline.addStep(key);
        this.#timeline.moveTo(snapshot.step);
        sound.playChanges(this.#scene.advance(snapshot), this.#echoes.length);
        const stepsPerSecond = this.#room.stepsPerCycle / this.#room.cycleSeconds;
        const left = this.#room.stepsPerCycle - snapshot.step;
        if (left > 0 && left <= COUNTDOWN_SECONDS * stepsPerSecond && left % stepsPerSecond === 0) {
            sound.tick();
        }
    }

    #finish() {
        this.#scene.rest();
        const last = this.#frames.at(-1);
        this.#cycle = null;
        if (last.solved) {
            this.#win();
        } else {
            this.#askAboutRecording(last.over);
        }
    }

    #askAboutRecording(timeIsUp) {
        const isFull = this.#echoes.length === this.#room.echoLimit;
        const keep = {
            label: "Запази като ехо", keys: ["Enter"], hint: "Enter", primary: true,
            run: () => this.#changeEchoes(api.keepAsEcho(this.#gameId), () => this.#echoes.push(this.#recording)),
        };
        const replace = this.#echoes.map((_, index) => ({
            label: `Замени ехо ${index + 1}`, keys: [`Digit${index + 1}`, `Numpad${index + 1}`], hint: index + 1, primary: isFull,
            run: () => this.#changeEchoes(api.replaceEcho(this.#gameId, index), () => { this.#echoes[index] = this.#recording; }),
        }));
        const discard = {
            label: "Отхвърли", keys: ["KeyR", "Escape"], hint: "R",
            run: () => this.#changeEchoes(api.startCycle(this.#gameId), () => {}),
        };
        this.#say(timeIsUp ? "12-те секунди изтекоха. Какво да стане със записа?" : "Какво да стане със записа?",
            ...(isFull ? [] : [keep]), ...replace, discard);
    }

    async #changeEchoes(request, remember) {
        this.#actions = [];
        const snapshot = await request;
        remember();
        this.#cycles++;
        sound.rewind();
        this.#prepare(snapshot);
    }

    async #removeEcho(index) {
        const snapshot = await api.removeEcho(this.#gameId, index);
        this.#echoes.splice(index, 1);
        this.#prepare(snapshot);
    }

    #win() {
        sound.victory();
        this.#scene.celebrate();
        const again = { label: "Играй пак", keys: ["KeyR"], hint: "R", run: () => { this.#stopFilm(); return this.#enter(); } };
        const next = this.#nextRoomId
            ? { label: "Следваща стая", keys: ["Enter"], hint: "Enter", primary: true, run: () => { location.hash = this.#nextRoomId; } }
            : { label: "Към стаите", keys: ["Enter"], hint: "Enter", primary: true, run: () => { location.hash = ""; } };
        const cycles = this.#cycles === 1 ? "1 цикъл" : `${this.#cycles} цикъла`;
        this.#say(`Излезе! Трябваха ти ${cycles}. Ето как изглеждаше.`, next, again);
        const frames = this.#frames;
        this.#stopFilm = playFilm({
            frames: [...Array(6).fill(frames.at(-1)), ...frames],
            stepMilliseconds: this.#stepMilliseconds,
            onStart: () => {},
            onFrame: (frame) => {
                this.#timeline.moveTo(frame.step);
                if (frame.step === 0) {
                    this.#scene.show(this.#room, frame);
                } else {
                    this.#scene.advance(frame);
                }
            },
        });
    }

    get #stepMilliseconds() {
        return this.#room.cycleSeconds * 1000 / this.#room.stepsPerCycle;
    }

    #showTimeline(onRemove) {
        this.#timeline.show({ ...this.#room, echoes: this.#echoes, onRemove });
    }

    #say(message, ...actions) {
        this.#actions = actions;
        this.#isWaiting = false;
        byId("message").textContent = message;
        byId("actions").replaceChildren(...actions.map(({ label, hint, primary, run }) => element("button",
            { className: primary ? "primary" : "quiet", onclick: () => this.#try(run) }, label, element("kbd", { textContent: hint }))));
    }

    #keyDown(event) {
        const isForButton = ["Enter", "Space"].includes(event.code) && event.target.matches?.("button:focus-visible, a:focus-visible");
        if (!this.#room || event.ctrlKey || event.metaKey || event.altKey || isForButton) {
            return;
        }
        const action = this.#actions.find(({ keys }) => keys.includes(event.code));
        const isMove = (this.#isWaiting || this.#cycle) && Input.knows(event.code);
        if (!action && !isMove) {
            return;
        }
        event.preventDefault();
        // The browser repeats a key while it is held. The input already remembers which arrows are down.
        if (event.repeat) {
            return;
        }
        if (action) {
            this.#try(action.run);
        } else if (this.#isWaiting) {
            this.#try(() => this.#play(event.code));
        } else {
            this.#input.press(event.code);
        }
    }

    async #try(action) {
        try {
            await action();
        } catch (error) {
            if (error instanceof ApiError && error.status === NOT_FOUND) {
                await this.#recover();
            } else {
                this.#onError(error);
            }
        }
    }

    /** Games live in the memory of the backend, so a new version of it does not know them. */
    async #recover() {
        try {
            await this.#enter();
            byId("message").textContent = "Сървърът беше обновен и стаята започва отначало. Тръгни със стрелките.";
        } catch (error) {
            this.#onError(error);
        }
    }

    #showLegend() {
        const kinds = Object.keys(KINDS).filter((kind) => this.#room.objects.some((object) => object.kind === kind));
        byId("legend").replaceChildren(...kinds.flatMap((kind) => [
            element("dt", {}, icon(kind)),
            element("dd", {}, element("strong", { textContent: KINDS[kind].name }), KINDS[kind].rule),
        ]));
    }

    #showHintButton() {
        const left = this.#room.hintCount - this.#openedHints;
        byId("hint").hidden = left === 0;
        byId("hint").textContent = this.#openedHints === 0 ? "Отвори подсказка" : "Отвори следващата";
    }

    async #openHint() {
        const { text } = await api.hint(this.#room.id, this.#openedHints + 1);
        this.#openedHints++;
        byId("hints").append(element("li", { textContent: text }));
        this.#showHintButton();
    }

    #explain(event) {
        const kind = KINDS[this.#scene.objectAt(event.clientX, event.clientY)];
        const tooltip = byId("tooltip");
        tooltip.hidden = !kind;
        if (kind) {
            tooltip.textContent = `${kind.name}. ${kind.rule}`;
            tooltip.style.translate = `${event.offsetX + 16}px ${event.offsetY + 16}px`;
        }
    }

    #toggleSound() {
        sound.toggle();
        this.#showSound();
    }

    #showSound() {
        byId("sound").textContent = sound.isEnabled() ? "Звук: да" : "Звук: не";
        byId("sound").setAttribute("aria-pressed", sound.isEnabled());
    }
}
