/**
 * Draws single objects. One unit is one cell and (0, 0) is the top left corner of the cell.
 * Tall objects show their front side, so the room looks like a model seen from above.
 */

export const COLORS = {
    player: "#ff7a3d",
    echoes: ["#5fd3c8", "#c79bff"],
    power: "#ffd24a",
    cream: "#f4ead2",
    dark: "#0b1a20",
};

/** How much of the front of a wall is visible, in cells. */
export const HEIGHT = 0.28;
const HERO_DIRECTIONS = { UP: [0, -1], DOWN: [0, 1], LEFT: [-1, 0], RIGHT: [1, 0] };

function box(g, x, y, width, height, radius, color) {
    g.fillStyle = color;
    g.beginPath();
    g.roundRect(x, y, width, height, radius);
    g.fill();
}

function disc(g, x, y, radius, color) {
    g.fillStyle = color;
    g.beginPath();
    g.arc(x, y, radius, 0, Math.PI * 2);
    g.fill();
}

function shadow(g, width, alpha = 0.35) {
    g.fillStyle = `rgb(4 14 18 / ${alpha})`;
    g.beginPath();
    g.ellipse(0.5, 0.8, width, width * 0.45, 0, 0, Math.PI * 2);
    g.fill();
}

const MARKS = [
    (g) => g.arc(0, 0, 0.5, 0, Math.PI * 2),
    (g) => polygon(g, [[0, -0.55], [0.55, 0.45], [-0.55, 0.45]]),
    (g) => g.rect(-0.45, -0.45, 0.9, 0.9),
    (g) => polygon(g, [[0, -0.62], [0.62, 0], [0, 0.62], [-0.62, 0]]),
    (g) => polygon(g, [[-0.5, -0.5], [0.5, -0.5], [0, 0], [0.5, 0.5], [-0.5, 0.5], [0, 0]]),
];

function polygon(g, points) {
    points.forEach(([x, y], index) => (index === 0 ? g.moveTo(x, y) : g.lineTo(x, y)));
    g.closePath();
}

/** The same sign on a barrier and on everything that controls it. */
function marks(g, signs, x, y, size, color) {
    signs.forEach((sign, index) => {
        g.save();
        g.translate(x + (index - (signs.length - 1) / 2) * size * 1.35, y);
        g.scale(size, size);
        g.fillStyle = color;
        g.beginPath();
        MARKS[sign % MARKS.length](g);
        g.fill();
        g.restore();
    });
}

export function floor(g, x, y) {
    box(g, 0, 0, 1, 1, 0, (x + y) % 2 === 0 ? "#335f69" : "#2f5963");
    g.fillStyle = "rgb(255 255 255 / 6%)";
    g.fillRect(0.03, 0.03, 0.94, 0.03);
    g.fillStyle = "rgb(0 0 0 / 14%)";
    g.fillRect(0, 0.97, 1, 0.03);
}

/** The top of a wall and, when there is floor below it, its front. Both stay inside the cell and never hide the floor. */
export function wall(g, { wallAbove, wallBelow }) {
    g.fillStyle = "#d9cca8";
    g.fillRect(0, 0, 1.005, 1.005);
    if (!wallAbove) {
        g.fillStyle = "#f4ead2";
        g.fillRect(0, 0, 1.005, 0.06);
    }
    if (!wallBelow) {
        g.fillStyle = "#8f8260";
        g.fillRect(0, 1 - HEIGHT, 1.005, HEIGHT);
        g.fillStyle = "#2f7f83";
        g.fillRect(0, 1 - HEIGHT * 0.62, 1.005, HEIGHT * 0.24);
        g.fillStyle = "rgb(4 14 18 / 35%)";
        g.fillRect(0, 1, 1, 0.12);
    }
}

export function plate(g, { active, signs }) {
    box(g, 0.1, 0.1, 0.8, 0.8, 0.14, "#1a3a43");
    const lift = 0.07 * (1 - active);
    box(g, 0.16, 0.17, 0.68, 0.68, 0.1, "#0f262d");
    box(g, 0.16, 0.16 - lift, 0.68, 0.66, 0.1, active > 0.5 ? COLORS.power : "#86a8a2");
    marks(g, signs, 0.5, 0.49 - lift, 0.26, active > 0.5 ? "#5c4300" : "#17323b");
}

export function socket(g, { active, signs }) {
    box(g, 0.05, 0.05, 0.9, 0.9, 0.06, "#0f262d");
    g.strokeStyle = active > 0.5 ? COLORS.power : "#c98d4b";
    g.lineWidth = 0.06;
    for (const [x, y] of [[0.14, 0.14], [0.86, 0.14], [0.86, 0.86], [0.14, 0.86]]) {
        g.beginPath();
        g.moveTo(x, y + Math.sign(0.5 - y) * 0.2);
        g.lineTo(x, y);
        g.lineTo(x + Math.sign(0.5 - x) * 0.2, y);
        g.stroke();
    }
    marks(g, signs, 0.5, 0.5, 0.24, active > 0.5 ? COLORS.power : "#c98d4b");
}

export function lever(g, { active, signs }) {
    box(g, 0.14, 0.42, 0.72, 0.46, 0.12, "#1a3a43");
    marks(g, signs, 0.5, 0.74, 0.17, active > 0.5 ? COLORS.power : "#86a8a2");
    const tilt = -0.24 + 0.48 * active;
    g.strokeStyle = "#cfd8d4";
    g.lineWidth = 0.09;
    g.lineCap = "round";
    g.beginPath();
    g.moveTo(0.5, 0.55);
    g.lineTo(0.5 + tilt, 0.2);
    g.stroke();
    disc(g, 0.5 + tilt, 0.18, 0.12, active > 0.5 ? COLORS.power : "#d1543f");
}

export function ice(g, { active, loaded }) {
    if (active < 0.5) {
        box(g, 0.02, 0.02, 0.96, 0.96, 0.05, "#06141a");
        g.fillStyle = "#a8d9e4";
        for (const points of [[[0, 0], [0.32, 0], [0.1, 0.24]], [[1, 0.1], [1, 0.5], [0.8, 0.26]],
            [[0.2, 1], [0.6, 1], [0.38, 0.82]], [[0, 0.6], [0.16, 0.8], [0, 0.95]]]) {
            g.beginPath();
            polygon(g, points);
            g.fill();
        }
        return;
    }
    box(g, 0.02, 0.02, 0.96, 0.96, 0.05, "#b4e0ea");
    g.fillStyle = "rgb(255 255 255 / 55%)";
    g.beginPath();
    polygon(g, [[0.12, 0.42], [0.42, 0.1], [0.56, 0.1], [0.12, 0.58]]);
    g.fill();
    g.strokeStyle = loaded ? "#2c6f82" : "#86c3d1";
    g.lineWidth = loaded ? 0.045 : 0.025;
    g.beginPath();
    for (const [x, y] of [[0.9, 0.2], [0.86, 0.8], [0.4, 0.92], [0.14, 0.74]]) {
        g.moveTo(0.56, 0.54);
        g.lineTo((0.56 + x) / 2 + 0.05, (0.54 + y) / 2);
        g.lineTo(x, y);
    }
    g.stroke();
}

/** The place in the floor from which a barrier rises. It stays visible while the barrier is open. */
export function barrierSlot(g, { kind, signs }) {
    const color = kind === "DOOR" ? "#d1543f" : "#7fb2d9";
    box(g, 0.04, 0.04, 0.92, 0.92, 0.08, "#0f262d");
    g.strokeStyle = color;
    g.lineWidth = 0.05;
    g.setLineDash([0.14, 0.1]);
    g.strokeRect(0.1, 0.1, 0.8, 0.8);
    g.setLineDash([]);
    marks(g, signs, 0.5, 0.5, 0.26, color);
}

/** A door is a solid block, a gate is a row of bars. */
export function barrier(g, { kind, active, signs, lamps }) {
    const height = HEIGHT * 1.25 * (1 - active);
    if (height < 0.02) {
        return;
    }
    if (kind === "DOOR") {
        box(g, 0.04, 0.96 - height, 0.92, height, 0.04, "#7c2c20");
        box(g, 0.04, 0.04 - height, 0.92, 0.94, 0.08, "#c94f3b");
        box(g, 0.13, 0.13 - height, 0.74, 0.76, 0.05, "#a93e2d");
    } else {
        for (const x of [0.08, 0.3, 0.52, 0.74]) {
            box(g, x, 0.96 - height, 0.16, height, 0.03, "#3f6c93");
            box(g, x, 0.04 - height, 0.16, 0.92, 0.05, "#8fc0e4");
        }
        box(g, 0.02, 0.34 - height, 0.96, 0.32, 0.06, "#4d7fa8");
    }
    marks(g, signs, 0.5, 0.5 - height, 0.3, COLORS.cream);
    lamps.forEach((lit, index) => {
        disc(g, 0.5 + (index - (lamps.length - 1) / 2) * 0.2, 0.8 - height, 0.06, lit ? COLORS.power : COLORS.dark);
    });
}

export function crate(g, { powered }) {
    const height = 0.34;
    shadow(g, 0.46);
    box(g, 0.09, 0.92 - height, 0.82, height, 0.05, "#8a5a2a");
    g.fillStyle = "#6d4520";
    g.fillRect(0.45, 0.92 - height, 0.1, height);
    box(g, 0.09, 0.1 - height + 0.04, 0.82, 0.8, 0.05, "#d99c56");
    box(g, 0.19, 0.2 - height + 0.04, 0.62, 0.6, 0.03, powered ? COLORS.power : "#b97a38");
    g.strokeStyle = "#d99c56";
    g.lineWidth = 0.1;
    g.beginPath();
    g.moveTo(0.2, 0.21 - height + 0.04);
    g.lineTo(0.8, 0.79 - height + 0.04);
    g.stroke();
}

export function exit(g, time) {
    box(g, 0.04, 0.04, 0.92, 0.92, 0.08, COLORS.power);
    box(g, 0.1, 0.1, 0.8, 0.8, 0.05, "#2a1d00");
    g.fillStyle = COLORS.power;
    g.font = "800 0.32px 'Sofia Sans Extra Condensed'";
    g.textAlign = "center";
    g.fillText("ИЗХОД", 0.5, 0.42);
    const bounce = Math.sin(time / 260) * 0.04;
    g.beginPath();
    polygon(g, [[0.3, 0.54 + bounce], [0.7, 0.54 + bounce], [0.5, 0.78 + bounce]]);
    g.fill();
}

/** The start is a clock that fills up during the cycle. */
export function start(g, progress) {
    g.lineWidth = 0.08;
    g.strokeStyle = "#1a3a43";
    g.beginPath();
    g.arc(0.5, 0.5, 0.38, 0, Math.PI * 2);
    g.stroke();
    g.strokeStyle = COLORS.cream;
    g.beginPath();
    g.arc(0.5, 0.5, 0.38, -Math.PI / 2, -Math.PI / 2 + progress * Math.PI * 2);
    g.stroke();
}

/** A small traveller in a suit. {@code stride} runs from 0 to 1 during a step. */
export function hero(g, { color, facing, stride, label }) {
    const [dx, dy] = HERO_DIRECTIONS[facing];
    const swing = Math.sin(stride * Math.PI * 2);
    const bob = Math.abs(swing) * 0.05;
    shadow(g, 0.26);
    const side = dx !== 0;
    for (const foot of [-1, 1]) {
        const x = 0.5 + (side ? foot * swing * 0.13 : foot * 0.1);
        disc(g, x, 0.8 - (side ? 0 : foot * swing * 0.05), 0.075, "#17252a");
    }
    box(g, 0.29, 0.38 - bob, 0.42, 0.4, 0.17, color);
    g.fillStyle = "rgb(0 0 0 / 22%)";
    g.fillRect(0.31, 0.63 - bob, 0.38, 0.06);
    if (dy < 0) {
        box(g, 0.36, 0.42 - bob, 0.28, 0.24, 0.06, "#e6d8b4");
    }
    disc(g, 0.5, 0.29 - bob, 0.225, COLORS.cream);
    if (dy >= 0) {
        box(g, 0.36 + dx * 0.12, 0.2 - bob, 0.28, 0.17, 0.08, "#17323b");
        box(g, 0.4 + dx * 0.12, 0.22 - bob, 0.08, 0.05, 0.025, "#bfe6ee");
    }
    if (label) {
        g.fillStyle = "#10242b";
        g.font = "800 0.24px 'Sofia Sans Extra Condensed'";
        g.textAlign = "center";
        g.fillText(label, 0.5, 0.62 - bob);
    }
}
