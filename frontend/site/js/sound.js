/** Short sounds made in the browser, so the game needs no audio files. */

const STORAGE_KEY = "echo12-sound";
const VICTORY_NOTES = [392, 523, 659, 784];

let context = null;
let enabled = localStorage.getItem(STORAGE_KEY) !== "off";

function tone(frequency, { to = frequency, length = 0.12, volume = 0.08, type = "triangle", delay = 0 } = {}) {
    if (!enabled) {
        return;
    }
    context ??= new AudioContext();
    const start = context.currentTime + delay;
    const oscillator = new OscillatorNode(context, { type, frequency });
    const gain = new GainNode(context, { gain: volume });
    oscillator.frequency.exponentialRampToValueAtTime(to, start + length);
    gain.gain.setValueAtTime(volume, start);
    gain.gain.exponentialRampToValueAtTime(0.0001, start + length);
    oscillator.connect(gain).connect(context.destination);
    oscillator.start(start);
    oscillator.stop(start + length);
}

const SOUNDS = {
    WALK: () => tone(150, { to: 90, length: 0.05, volume: 0.03 }),
    PUSH: () => tone(95, { to: 60, length: 0.16, volume: 0.09, type: "sawtooth" }),
    PLATE: (active) => tone(active ? 330 : 247, { to: active ? 440 : 196, length: 0.1 }),
    SOCKET: () => tone(262, { to: 784, length: 0.3, volume: 0.1 }),
    LEVER: () => tone(520, { to: 180, length: 0.09, volume: 0.09, type: "square" }),
    DOOR: (active) => tone(active ? 110 : 180, { to: active ? 220 : 70, length: 0.22, type: "sawtooth", volume: 0.05 }),
    GATE: (active) => tone(active ? 140 : 210, { to: active ? 260 : 80, length: 0.22, type: "sawtooth", volume: 0.05 }),
    ICE: () => [1400, 1900, 2500].forEach((pitch, index) => tone(pitch, { to: 500, length: 0.12, delay: index * 0.03, volume: 0.05 })),
};

export const sound = {
    isEnabled: () => enabled,

    toggle() {
        enabled = !enabled;
        localStorage.setItem(STORAGE_KEY, enabled ? "on" : "off");
    },

    /** Echoes walk silently, otherwise the player cannot hear their own steps. */
    playChanges(changes, player) {
        const heard = changes.filter((change) => change.type !== "WALK" || change.hero === player);
        new Map(heard.map((change) => [change.type, change])).forEach(({ type, active }) => SOUNDS[type](active));
    },

    tick: () => tone(880, { length: 0.05, volume: 0.05 }),
    rewind: () => tone(600, { to: 120, length: 0.35, volume: 0.07 }),
    victory: () => VICTORY_NOTES.forEach((note, index) => tone(note, { length: 0.4, delay: index * 0.11, volume: 0.09 })),
};
