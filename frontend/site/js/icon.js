import * as sprites from "./sprites.js";

const SIZE = 40;
const LOOK = { active: 0, signs: [0], lamps: [false], powered: false, loaded: false };

const DRAW = {
    PLATE: sprites.plate,
    SOCKET: sprites.socket,
    LEVER: sprites.lever,
    DOOR: sprites.barrier,
    GATE: sprites.barrier,
    CRATE: sprites.crate,
    ICE: sprites.ice,
};

/** A small picture of an object for the list beside the room. */
export function icon(kind) {
    const canvas = document.createElement("canvas");
    canvas.width = SIZE * devicePixelRatio;
    canvas.height = SIZE * devicePixelRatio;
    const g = canvas.getContext("2d");
    // Tall objects need room above the cell.
    const unit = canvas.width / 1.45;
    g.setTransform(unit, 0, 0, unit, unit * 0.22, unit * 0.42);
    DRAW[kind](g, { ...LOOK, kind, active: kind === "ICE" ? 1 : 0 });
    return canvas;
}
