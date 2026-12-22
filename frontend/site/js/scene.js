import { changesBetween, samePlace } from "./changes.js";
import { stepMilliseconds } from "./cycle.js";
import * as sprites from "./sprites.js";
import { COLORS } from "./sprites.js";

const TRAIL_LENGTH = 14;
/** How much of the outer wall is visible around the room, in cells. */
const BORDER = 0.35;
/** Heroes in the same cell stand a little apart, so that all of them are visible. */
const HERO_OFFSETS = [{ x: -0.13, y: -0.07 }, { x: 0.13, y: -0.07 }];
const PLAYER_OFFSET = { x: 0, y: 0.05 };
const calm = matchMedia("(prefers-reduced-motion: reduce)");

const mix = (from, to, amount) => from + (to - from) * amount;

/** Draws a room and moves everything smoothly from one snapshot to the next. */
export class Scene {
    #canvas;
    #g;
    #lights = document.createElement("canvas");
    #room = null;
    #kinds = new Map();
    #walls = new Set();
    #signs = new Map();
    #sources = new Map();
    #before;
    #now;
    #changedAt = 0;
    #actors = [];
    #levels = new Map();
    #particles = [];
    #shake = 0;
    #darkness = 0;
    #running = false;
    #lastFrame = 0;

    constructor(canvas) {
        this.#canvas = canvas;
        this.#g = canvas.getContext("2d");
        requestAnimationFrame((time) => this.#frame(time));
    }

    /** Shows the beginning of a cycle without any movement. */
    show(room, snapshot) {
        this.#room = room;
        this.#before = snapshot;
        this.#now = snapshot;
        this.#running = false;
        this.#particles = [];
        this.#levels = new Map(snapshot.objects.map((object) => [object.number, Number(object.active)]));
        this.#actors = snapshot.heroes.map(() => ({ facing: "DOWN", trail: [] }));
        this.#describeRoom();
    }

    /** Moves to the next snapshot and returns what changed. */
    advance(snapshot) {
        const changes = changesBetween(this.#room, this.#now, snapshot);
        this.#before = this.#now;
        this.#now = snapshot;
        this.#changedAt = performance.now();
        this.#running = !snapshot.over;
        changes.filter((change) => change.type === "WALK").forEach((change) => this.#turn(change));
        changes.forEach((change) => this.#react(change));
        return changes;
    }

    /** Lights the whole room, so that the player can plan. */
    rest() {
        this.#running = false;
    }

    celebrate() {
        for (const color of [COLORS.power, COLORS.cream, COLORS.player]) {
            this.#burst(this.#room.exit, color, 26, 3.4);
        }
    }

    objectAt(clientX, clientY) {
        const area = this.#canvas.getBoundingClientRect();
        const { tile, left, top } = this.#layout(area.width, area.height);
        const cell = {
            x: Math.floor((clientX - area.left - left) / tile),
            y: Math.floor((clientY - area.top - top) / tile),
        };
        const found = this.#now?.objects.find((object) => samePlace(object.position, cell));
        return found && this.#kinds.get(found.number);
    }

    #describeRoom() {
        const { objects, links } = this.#room;
        this.#kinds = new Map(objects.map((object) => [object.number, object.kind]));
        this.#walls = new Set(objects.filter(({ kind }) => kind === "WALL").map(({ position }) => `${position.x},${position.y}`));
        const barriers = objects.filter(({ kind }) => kind === "DOOR" || kind === "GATE").map(({ number }) => number);
        this.#signs = new Map(objects.map(({ number }) => [number, barriers.flatMap((barrier, sign) =>
            number === barrier || links.some((link) => link.source === number && link.target === barrier) ? [sign] : [])]));
        this.#sources = new Map(barriers.map((barrier) =>
            [barrier, links.filter((link) => link.target === barrier).map((link) => link.source)]));
    }

    #turn({ hero, position }) {
        const from = this.#before.heroes[hero];
        const [dx, dy] = [position.x - from.x, position.y - from.y];
        this.#actors[hero].facing = dx > 0 ? "RIGHT" : dx < 0 ? "LEFT" : dy > 0 ? "DOWN" : "UP";
    }

    #react({ type, active, position }) {
        if (type === "ICE") {
            this.#burst(position, "#d9f3f8", 18, 2.4);
            this.#shake = 1;
        } else if (type === "DOOR" || type === "GATE") {
            this.#burst(position, active ? COLORS.power : "#c9b98f", 8, 1.6);
            this.#shake = Math.max(this.#shake, active ? 0 : 0.5);
        } else if (type === "SOCKET" || type === "LEVER") {
            this.#burst(position, COLORS.power, 12, 2);
        }
    }

    #burst({ x, y }, color, count, speed) {
        if (calm.matches) {
            return;
        }
        for (let index = 0; index < count; index++) {
            const angle = Math.random() * Math.PI * 2;
            const force = speed * (0.35 + Math.random() * 0.65);
            this.#particles.push({
                x: x + 0.5, y: y + 0.4, color, life: 1, size: 0.04 + Math.random() * 0.06,
                dx: Math.cos(angle) * force, dy: Math.sin(angle) * force - 1,
            });
        }
    }

    #layout(width, height) {
        const { width: columns, height: rows } = this.#room;
        const [modelColumns, modelRows] = [columns + 2 * BORDER, rows + 2 * BORDER + 2 * sprites.HEIGHT];
        const tile = Math.min(width / modelColumns, height / modelRows);
        return {
            tile,
            left: (width - columns * tile) / 2,
            top: (height - modelRows * tile) / 2 + (BORDER + sprites.HEIGHT) * tile,
        };
    }

    #frame(time) {
        requestAnimationFrame((next) => this.#frame(next));
        const { clientWidth: width, clientHeight: height } = this.#canvas;
        if (!this.#room || width === 0) {
            return;
        }
        const seconds = Math.min((time - this.#lastFrame) / 1000, 0.05);
        this.#lastFrame = time;
        this.#animate(seconds);

        const density = devicePixelRatio;
        for (const canvas of [this.#canvas, this.#lights]) {
            if (canvas.width !== Math.round(width * density) || canvas.height !== Math.round(height * density)) {
                canvas.width = Math.round(width * density);
                canvas.height = Math.round(height * density);
            }
        }
        const { tile, left, top } = this.#layout(width, height);
        const jolt = calm.matches ? 0 : this.#shake * 0.05 * Math.sin(time / 18);
        const place = (g) => g.setTransform(tile * density, 0, 0, tile * density,
            (left + jolt * tile) * density, top * density);

        this.#g.setTransform(1, 0, 0, 1, 0, 0);
        this.#g.clearRect(0, 0, this.#canvas.width, this.#canvas.height);
        place(this.#g);
        const heroes = this.#heroPositions();
        this.#g.save();
        this.#cutOut();
        this.#drawGround(time);
        this.#drawTrails(heroes);
        this.#drawTall(heroes);
        this.#drawLight(place, heroes);
        this.#g.restore();
        this.#drawParticles();
    }

    #animate(seconds) {
        for (const object of this.#now.objects) {
            const level = this.#levels.get(object.number);
            const target = Number(object.active);
            this.#levels.set(object.number, level + Math.sign(target - level) * Math.min(Math.abs(target - level), seconds * 6));
        }
        this.#shake = Math.max(0, this.#shake - seconds * 3);
        this.#darkness = mix(this.#darkness, this.#running ? 0.5 : 0.12, Math.min(1, seconds * 5));
        for (const particle of this.#particles) {
            particle.x += particle.dx * seconds;
            particle.y += particle.dy * seconds;
            particle.dy += 5 * seconds;
            particle.life -= seconds * 1.5;
        }
        this.#particles = this.#particles.filter(({ life }) => life > 0);
    }

    #progress() {
        return Math.min(1, (performance.now() - this.#changedAt) / stepMilliseconds(this.#room));
    }

    #between(from, to) {
        const progress = this.#progress();
        return { x: mix(from.x, to.x, progress), y: mix(from.y, to.y, progress) };
    }

    #heroPositions() {
        const last = this.#now.heroes.length - 1;
        return this.#now.heroes.map((position, index) => {
            const offset = index === last ? PLAYER_OFFSET : HERO_OFFSETS[index];
            const { x, y } = this.#between(this.#before.heroes[index], position);
            return {
                x: x + offset.x,
                y: y + offset.y,
                color: index === last ? COLORS.player : COLORS.echoes[index],
                isPlayer: index === last,
                label: index === last ? "" : String(index + 1),
                facing: this.#actors[index].facing,
                stride: samePlace(this.#before.heroes[index], position) ? 0 : this.#progress(),
            };
        });
    }

    #at(x, y, draw) {
        this.#g.save();
        this.#g.translate(x, y);
        draw(this.#g);
        this.#g.restore();
    }

    /** Draws the front of the model and keeps everything else inside its top edges. */
    #cutOut() {
        const g = this.#g;
        const top = -BORDER - sprites.HEIGHT;
        const columns = this.#room.width + 2 * BORDER;
        const rows = this.#room.height + BORDER - top;
        g.fillStyle = "#6f6449";
        g.beginPath();
        g.roundRect(-BORDER, top + sprites.HEIGHT, columns, rows, 0.2);
        g.fill();
        g.beginPath();
        g.roundRect(-BORDER, top, columns, rows, 0.2);
        g.clip();
    }

    #drawGround(time) {
        const { width, height, spawn, exit } = this.#room;
        for (let y = 0; y < height; y++) {
            for (let x = 0; x < width; x++) {
                this.#at(x, y, (g) => sprites.floor(g, x, y));
            }
        }
        this.#drawCables(time);
        this.#at(spawn.x, spawn.y, (g) => sprites.start(g, this.#now.step / this.#room.stepsPerCycle));
        this.#at(exit.x, exit.y, (g) => sprites.exit(g, time));
        for (const object of this.#now.objects) {
            const kind = this.#kinds.get(object.number);
            const look = { kind, active: this.#levels.get(object.number), signs: this.#signs.get(object.number) };
            this.#at(object.position.x, object.position.y, (g) => {
                if (kind === "PLATE") sprites.plate(g, look);
                if (kind === "SOCKET") sprites.socket(g, look);
                if (kind === "LEVER") sprites.lever(g, look);
                if (kind === "DOOR" || kind === "GATE") sprites.barrierSlot(g, look);
                if (kind === "ICE") sprites.ice(g, { ...look, loaded: this.#isLoaded(object.position) });
            });
        }
    }

    #isLoaded(cell) {
        return this.#now.heroes.some((hero) => samePlace(hero, cell));
    }

    /** A cable runs from every source to its barrier and carries light while the source is active. */
    #drawCables(time) {
        const g = this.#g;
        const positions = new Map(this.#room.objects.map(({ number, position }) => [number, position]));
        g.lineWidth = 0.07;
        g.lineJoin = "round";
        for (const { source, target } of this.#room.links) {
            const from = positions.get(source);
            const to = positions.get(target);
            const active = this.#now.objects.find(({ number }) => number === source).active;
            g.beginPath();
            g.moveTo(from.x + 0.5, from.y + 0.5);
            g.lineTo(to.x + 0.5, from.y + 0.5);
            g.lineTo(to.x + 0.5, to.y + 0.5);
            g.strokeStyle = "#1c414b";
            g.stroke();
            if (active) {
                g.strokeStyle = COLORS.power;
                g.setLineDash([0.22, 0.16]);
                g.lineDashOffset = -time / 260;
                g.stroke();
                g.setLineDash([]);
            }
        }
    }

    #drawTrails(heroes) {
        heroes.forEach((hero, index) => {
            const { trail } = this.#actors[index];
            trail.push({ x: hero.x, y: hero.y });
            if (trail.length > TRAIL_LENGTH) {
                trail.shift();
            }
            if (hero.isPlayer || calm.matches) {
                return;
            }
            trail.forEach((point, age) => {
                this.#g.globalAlpha = 0.16 * age / TRAIL_LENGTH;
                this.#g.fillStyle = hero.color;
                this.#g.beginPath();
                this.#g.arc(point.x + 0.5, point.y + 0.55, 0.22, 0, Math.PI * 2);
                this.#g.fill();
            });
            this.#g.globalAlpha = 1;
        });
    }

    /** Draws row by row from the back, so that nearer objects cover the ones behind them. */
    #drawTall(heroes) {
        const { width, height } = this.#room;
        const items = [];
        for (let y = -1; y <= height; y++) {
            for (let x = -1; x <= width; x++) {
                if (this.#isWall(x, y)) {
                    const neighbours = { wallAbove: this.#isWall(x, y - 1), wallBelow: this.#isWall(x, y + 1) };
                    items.push({ x, y, draw: (g) => sprites.wall(g, neighbours) });
                }
            }
        }
        this.#now.objects.forEach((object, index) => {
            const kind = this.#kinds.get(object.number);
            if (kind === "DOOR" || kind === "GATE") {
                const lamps = this.#sources.get(object.number).map((source) =>
                    this.#now.objects.find(({ number }) => number === source).active);
                const look = { kind, lamps, active: this.#levels.get(object.number), signs: this.#signs.get(object.number) };
                items.push({ ...object.position, draw: (g) => sprites.barrier(g, look) });
            }
            if (kind === "CRATE") {
                const powered = this.#now.objects.some((other) => this.#kinds.get(other.number) === "SOCKET"
                    && other.active && samePlace(other.position, object.position));
                items.push({
                    ...this.#between(this.#before.objects[index].position, object.position),
                    draw: (g) => sprites.crate(g, { powered }),
                });
            }
        });
        for (const hero of heroes) {
            items.push({
                x: hero.x,
                y: hero.y,
                draw: (g) => {
                    g.globalAlpha = hero.isPlayer ? 1 : 0.78;
                    sprites.hero(g, hero);
                },
            });
        }
        items.sort((a, b) => a.y - b.y).forEach(({ x, y, draw }) => this.#at(x, y, draw));
    }

    #isWall(x, y) {
        const { width, height } = this.#room;
        return x < 0 || y < 0 || x >= width || y >= height || this.#walls.has(`${x},${y}`);
    }

    /** Darkens the room and cuts a hole of light around everyone and everything that is switched on. */
    #drawLight(place, heroes) {
        const g = this.#lights.getContext("2d");
        const { width, height, exit } = this.#room;
        g.setTransform(1, 0, 0, 1, 0, 0);
        g.globalCompositeOperation = "source-over";
        g.clearRect(0, 0, this.#lights.width, this.#lights.height);
        place(g);
        g.fillStyle = `rgb(6 20 27 / ${this.#darkness})`;
        g.fillRect(-1, -2, width + 2, height + 3);
        g.globalCompositeOperation = "destination-out";
        const shine = (x, y, radius) => {
            const light = g.createRadialGradient(x + 0.5, y + 0.4, 0, x + 0.5, y + 0.4, radius);
            light.addColorStop(0, "rgb(0 0 0 / 100%)");
            light.addColorStop(1, "rgb(0 0 0 / 0%)");
            g.fillStyle = light;
            g.fillRect(x - radius, y - radius, radius * 2 + 1, radius * 2 + 1);
        };
        heroes.forEach((hero) => shine(hero.x, hero.y, hero.isPlayer ? 3.4 : 2.4));
        shine(exit.x, exit.y, 2.4);
        this.#now.objects
            .filter((object) => object.active && this.#signs.get(object.number).length > 0)
            .forEach((object) => shine(object.position.x, object.position.y, 1.6));
        this.#g.save();
        this.#g.setTransform(1, 0, 0, 1, 0, 0);
        this.#g.drawImage(this.#lights, 0, 0);
        this.#g.restore();
    }

    #drawParticles() {
        for (const { x, y, color, life, size } of this.#particles) {
            this.#g.globalAlpha = life;
            this.#g.fillStyle = color;
            this.#g.fillRect(x, y, size, size);
        }
        this.#g.globalAlpha = 1;
    }
}
