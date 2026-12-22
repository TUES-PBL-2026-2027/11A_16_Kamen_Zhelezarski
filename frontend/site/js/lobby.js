import { api } from "./api.js";
import { playFilm } from "./cycle.js";
import { byId, element } from "./dom.js";
import { Scene } from "./scene.js";

const PLAN_COLORS = {
    WALL: "#d9cca8", PLATE: "#86a8a2", SOCKET: "#c98d4b", LEVER: "#ffd24a",
    DOOR: "#c94f3b", GATE: "#8fc0e4", CRATE: "#d99c56", ICE: "#b4e0ea",
};

let scene = null;
let stopFilm = () => {};

export async function openLobby() {
    const rooms = await api.rooms();
    const plans = await Promise.all(rooms.map(({ id }) => api.room(id)));
    showProgress(rooms);
    byId("lobby").hidden = false;
    byId("room-list").replaceChildren(...rooms.map((room, index) => card(room, index + 1)));
    byId("room-list").querySelectorAll("canvas").forEach((canvas, index) => drawPlan(canvas, plans[index]));
    await showDemo();
}

export function closeLobby() {
    stopFilm();
    byId("lobby").hidden = true;
}

export const echoCount = (count) => (count === 1 ? "1 ехо" : `${count} еха`);

function showProgress(rooms) {
    const next = rooms.findIndex(({ completed }) => !completed);
    const completed = rooms.filter((room) => room.completed).length;
    byId("progress").textContent = `${completed} от ${rooms.length} преминати`;
    const target = rooms[Math.max(next, 0)];
    const label = completed === 0 ? "Започни" : next < 0 ? "Играй отначало" : `Продължи със „${target.title}“`;
    Object.assign(byId("play"), { textContent: label, onclick: () => { location.hash = target.id; } });
}

function card(room, number) {
    const link = element("a", { href: `#${room.id}` },
        element("canvas"),
        element("h3", { textContent: `${number}. ${room.title}` }),
        element("p", { textContent: room.completed ? "✓ Премината" : echoCount(room.echoLimit) }));
    return element("li", { className: room.completed ? "completed" : "" }, link);
}

/** A small floor plan, so that every room can be recognised before it is opened. */
function drawPlan(canvas, room) {
    const style = getComputedStyle(canvas);
    const width = canvas.clientWidth - 2 * parseFloat(style.paddingLeft);
    const height = canvas.clientHeight - 2 * parseFloat(style.paddingTop);
    canvas.width = width * devicePixelRatio;
    canvas.height = height * devicePixelRatio;
    const g = canvas.getContext("2d");
    const tile = Math.floor(Math.min(canvas.width / room.width, canvas.height / room.height));
    g.translate(Math.floor((canvas.width - room.width * tile) / 2), Math.floor((canvas.height - room.height * tile) / 2));
    g.scale(tile, tile);
    g.fillStyle = "#2f5963";
    g.fillRect(0, 0, room.width, room.height);
    const cells = room.objects.map(({ kind, position }) => [position, PLAN_COLORS[kind]]);
    for (const [{ x, y }, color] of [...cells, [room.spawn, "#ff7a3d"], [room.exit, "#ffd24a"]]) {
        g.fillStyle = color;
        g.fillRect(x, y, 1, 1);
    }
}

/** The first room, recorded once and played as a film. */
async function showDemo() {
    const { room, frames } = await (await fetch("demo.json")).json();
    scene ??= new Scene(byId("demo"));
    stopFilm();
    scene.show(room, frames[0]);
    stopFilm = playFilm({
        frames,
        stepMilliseconds: room.cycleSeconds * 1000 / room.stepsPerCycle,
        onStart: (frame) => scene.show(room, frame),
        onFrame: (frame) => scene.advance(frame),
    });
}
