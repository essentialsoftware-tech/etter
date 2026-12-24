/*
 * R Avatars runtime (rogerpaniagua.com/rai/ravatars)
 * Animated AI assistant avatar: one file, no dependencies.
 */

export const AVATAR_STATES = [
    "idle", "listening", "thinking", "working", "success", "error",
    "sleeping", "waking", "celebrating", "confused",
];

function seededRandom(seed) {
    let a = seed >>> 0;
    return () => {
        a |= 0;
        a = (a + 0x6d2b79f5) | 0;
        let t = Math.imul(a ^ (a >>> 15), 1 | a);
        t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
        return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
}
function hexToRgb(hex) {
    const n = parseInt(hex.slice(1), 16);
    return [(n >> 16) & 255, (n >> 8) & 255, n & 255];
}
function mixColors(a, b, t) {
    const [ar, ag, ab] = hexToRgb(a);
    const [br, bg, bb] = hexToRgb(b);
    const c = (x, y) => Math.round(x + (y - x) * t).toString(16).padStart(2, "0");
    return `#${c(ar, br)}${c(ag, bg)}${c(ab, bb)}`;
}
const lighten = (hex, t) => mixColors(hex, "#ffffff", t);
const darken = (hex, t) => mixColors(hex, "#000000", t);
function luminance(hex) {
    const channel = (v) => {
        const s = v / 255;
        return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    };
    const [r, g, b] = hexToRgb(hex);
    return 0.2126 * channel(r) + 0.7152 * channel(g) + 0.0722 * channel(b);
}
export function eyeColor(body) {
    return luminance(body) > 0.2 ? "#0a0a0a" : "#9ff3d6";
}
const clamp01 = (v) => Math.min(1, Math.max(0, v));
const smoothstep = (a, b, v) => {
    const t = clamp01((v - a) / (b - a));
    return t * t * (3 - 2 * t);
};

export const FAMILIES = [
    { id: "orb", name: "Orb", n: 2, a: 70, b: 70, taper: 0, face: [0, 0] },
    { id: "tile", name: "Tile", n: 4.4, a: 68, b: 68, taper: 0, face: [0, 0] },
    { id: "pill", name: "Pill", n: 3, a: 52, b: 74, taper: 0, face: [0, -16] },
    { id: "drop", name: "Drop", n: 2.2, a: 66, b: 70, taper: 0.8, face: [0, 14] },
];
function familyOf(id) {
    return FAMILIES.find((f) => f.id === id) ?? FAMILIES[0];
}
const SAMPLES = 150;
const HARMONICS = [2, 3, 4, 5];
const FIT = 132;
function outline(def) {
    const family = familyOf(def.family);
    const random = seededRandom(def.seed);
    const wild = def.wild / 100;
    const harmonics = HARMONICS.map((k) => ({
        k,
        amp: random() * 0.11 * wild * (2 / k) * 1.6,
        phase: random() * Math.PI * 2,
    }));
    const stretch = 1 + (random() - 0.5) * 0.28 * wild;
    const lean = (random() - 0.5) * 0.1 * wild;
    const points = [];
    for (let i = 0; i < SAMPLES; i++) {
        const th = (i / SAMPLES) * Math.PI * 2;
        const c = Math.cos(th);
        const s = Math.sin(th);
        let x = family.a * Math.sign(c) * Math.pow(Math.abs(c), 2 / family.n);
        const y = family.b * stretch * Math.sign(s) * Math.pow(Math.abs(s), 2 / family.n);
        if (family.taper) {
            const tt = Math.max(0, (family.b - y) / (2 * family.b));
            x *= 1 - family.taper * Math.pow(tt, 1.7);
        }
        let m = 1;
        for (const h of harmonics) m += h.amp * Math.cos(h.k * th + h.phase);
        points.push([x * m + y * lean * 0.4, y * m]);
    }
    let minX = Infinity, maxX = -Infinity, minY = Infinity, maxY = -Infinity;
    for (const [x, y] of points) {
        minX = Math.min(minX, x); maxX = Math.max(maxX, x);
        minY = Math.min(minY, y); maxY = Math.max(maxY, y);
    }
    const k = Math.min(1, FIT / (maxX - minX), FIT / (maxY - minY));
    const cx = (minX + maxX) / 2;
    const cy = (minY + maxY) / 2;
    return points.map(([x, y]) => [100 + (x - cx) * k, 100 + (y - cy) * k]);
}
function toPath(points) {
    return "M" + points.map((p) => `${p[0].toFixed(1)} ${p[1].toFixed(1)}`).join(" L") + "Z";
}
const capsule = (x, y, h, w, rot = 0) => ({ x, y, len: Math.max(0, h - w), ang: 90 + rot, bend: 0, w });
const arc = (x, y, len, bend, w) => ({ x, y, len, ang: 0, bend, w });
const POSES = {
    neutral: { l: capsule(-22, 0, 30, 14), r: capsule(22, 0, 30, 14), open: 1 },
    listening: { l: capsule(-22, -1, 34, 15), r: capsule(22, -1, 34, 15), open: 1 },
    thinking: { l: capsule(-16, -8, 30, 14), r: capsule(28, -12, 20, 12), open: 1 },
    working: { l: capsule(-22, 0, 20, 13), r: capsule(22, 0, 20, 13), open: 1 },
    happy: { l: arc(-22, 6, 24, 0.67, 9), r: arc(22, 6, 24, 0.67, 9), open: 0 },
    error: { l: capsule(-22, 2, 28, 14, -16), r: capsule(22, 2, 28, 14, 16), open: 1 },
    sleeping: { l: arc(-22, 4, 24, 0, 8), r: arc(22, 4, 24, 0, 8), open: 0 },
    confused: { l: capsule(-22, 0, 30, 14, -6), r: capsule(22, -2, 18, 12, 22), open: 1 },
};
const EYE_KEYS = ["x", "y", "len", "ang", "bend", "w"];
function poseToArray(p) {
    return [...EYE_KEYS.map((k) => p.l[k]), ...EYE_KEYS.map((k) => p.r[k]), p.open];
}
function arrayToPose(a) {
    const eye = (o) => ({ x: a[o], y: a[o + 1], len: a[o + 2], ang: a[o + 3], bend: a[o + 4], w: a[o + 5] });
    return { l: eye(0), r: eye(6), open: a[12] };
}
function lerpPose(a, b, t) {
    const x = poseToArray(a);
    const y = poseToArray(b);
    return arrayToPose(x.map((v, i) => v + (y[i] - v) * t));
}
function eyePath(e, dx, dy) {
    const a = (e.ang * Math.PI) / 180;
    const cx = e.x + dx;
    const cy = e.y + dy;
    const ux = Math.cos(a) * (e.len / 2);
    const uy = Math.sin(a) * (e.len / 2);
    const qx = cx + Math.sin(a) * e.bend * e.len;
    const qy = cy - Math.cos(a) * e.bend * e.len;
    const f = (n) => n.toFixed(2);
    return `M${f(cx - ux)} ${f(cy - uy)} Q${f(qx)} ${f(qy)} ${f(cx + ux)} ${f(cy + uy)}`;
}
const STILL_BODY = { x: 0, y: 0, rot: 0, sx: 1, sy: 1 };
function targetOf(state, t) {
    const still = STILL_BODY;
    switch (state) {
        case "idle": {
            const b = Math.sin(t * 1.7);
            return { pose: POSES.neutral, body: { ...still, y: 0.8 * b, sy: 1 + 0.012 * b, sx: 1 - 0.006 * b }, gaze: [0, 0], look: 1 };
        }
        case "listening":
            return { pose: POSES.listening, body: { ...still, x: 2, rot: 3 + Math.sin(t * 1.3), y: 0.6 * Math.sin(t * 2) }, gaze: [0, 0], look: 1 };
        case "thinking":
            return { pose: POSES.thinking, body: { ...still, rot: 3 * Math.sin(t * 0.9), y: 0.8 * Math.sin(t * 1.3) }, gaze: [3 + 3 * Math.sin(t * 0.7), -3 + 1.5 * Math.sin(t * 1.1)], look: 0.25 };
        case "working": {
            const b = Math.sin(t * 4.2);
            return { pose: POSES.working, body: { ...still, y: 1.6 * b, sy: 1 + 0.015 * Math.sin(t * 8.4) }, gaze: [4 * Math.sin(t * 1.8), 0], look: 0.25 };
        }
        case "success": {
            const s = Math.abs(Math.sin(t * 2.6));
            return { pose: POSES.happy, body: { ...still, y: -10 * s, sy: 1 + 0.04 * s - 0.05 * Math.pow(1 - s, 4), sx: 1 - 0.02 * s }, gaze: [0, 0], look: 0.2 };
        }
        case "error": {
            const k = clamp01((Math.sin(t * 2.4) - 0.55) / 0.45);
            return { pose: POSES.error, body: { ...still, x: 3.2 * Math.sin(t * 34) * k, sy: 0.97, rot: -1.5 * k }, gaze: [0, 1], look: 0.1 };
        }
        case "sleeping": {
            const b = Math.sin(t * 1.1);
            return { pose: POSES.sleeping, body: { ...still, y: 1.5 * b, sy: 1 + 0.022 * b }, gaze: [0, 0], look: 0 };
        }
        case "waking": {
            const p = (t % 5) / 5;
            const open = smoothstep(0.08, 0.38, p) * (1 - smoothstep(0.72, 0.95, p));
            const stretch = Math.sin(Math.PI * clamp01((p - 0.1) / 0.3));
            return { pose: lerpPose(POSES.sleeping, POSES.neutral, open), body: { ...still, sy: 1 + 0.04 * stretch, sx: 1 - 0.02 * stretch }, gaze: [0, 0], look: 0.6 * open };
        }
        case "celebrating": {
            const s = Math.abs(Math.sin(t * 3.4));
            return { pose: POSES.happy, body: { ...still, y: -16 * s, rot: 6 * Math.sin(t * 1.7), sy: 1 + 0.05 * s - 0.06 * Math.pow(1 - s, 4) }, gaze: [0, 0], look: 0.2 };
        }
        case "confused":
            return { pose: POSES.confused, body: { ...still, rot: 5 * Math.sin(t * 1.6), x: 1.5 * Math.sin(t * 0.8) }, gaze: [4 * Math.sin(t * 1.1), 0], look: 0.5 };
    }
}
const STILL_TIME = { waking: 2.4, success: 0.6, celebrating: 0.46 };
const BLINK_LENGTH = 0.2;
const LOOK_RANGE = [6, 4];
export class Animator {
    constructor(random = Math.random) {
        this.pose = null;
        this.body = [0, 0, 0, 1, 1];
        this.look = [0, 0];
        this.nextBlink = 2.2;
        this.random = random;
    }
    step(dt, t, state, pointer) {
        const goal = targetOf(state, t);
        const goalPose = poseToArray(goal.pose);
        const goalBody = [goal.body.x, goal.body.y, goal.body.rot, goal.body.sx, goal.body.sy];
        const gx = goal.gaze[0] + (pointer ? pointer.x * LOOK_RANGE[0] * goal.look : 0);
        const gy = goal.gaze[1] + (pointer ? pointer.y * LOOK_RANGE[1] * goal.look : 0);
        if (this.pose === null) {
            this.pose = goalPose;
            this.body = goalBody;
            this.look = [gx, gy];
        } else {
            const kp = 1 - Math.exp(-dt * 10);
            const kb = 1 - Math.exp(-dt * 14);
            const kl = 1 - Math.exp(-dt * 8);
            this.pose = this.pose.map((v, i) => v + (goalPose[i] - v) * kp);
            this.body = this.body.map((v, i) => v + (goalBody[i] - v) * kb);
            this.look = [this.look[0] + (gx - this.look[0]) * kl, this.look[1] + (gy - this.look[1]) * kl];
        }
        let blink = 0;
        if (t >= this.nextBlink) {
            const phase = (t - this.nextBlink) / BLINK_LENGTH;
            if (phase >= 1) this.nextBlink = t + 2.8 + this.random() * 2.2;
            else blink = Math.sin(Math.PI * phase);
        }
        const [x, y, rot, sx, sy] = this.body;
        return { pose: arrayToPose(this.pose), body: { x, y, rot, sx, sy }, blink, look: [this.look[0], this.look[1]] };
    }
}
export function stillFrame(state) {
    const goal = targetOf(state, STILL_TIME[state] ?? 0);
    return { pose: goal.pose, body: STILL_BODY, blink: 0, look: [0, 0] };
}

const SVG_NS = "http://www.w3.org/2000/svg";
function svgElement(tag, attrs = {}, parent) {
    const node = document.createElementNS(SVG_NS, tag);
    for (const key in attrs) node.setAttribute(key, String(attrs[key]));
    if (parent) parent.appendChild(node);
    return node;
}
let sceneCounter = 0;
export function createScene(svg, def) {
    const id = `ravatar${sceneCounter++}`;
    svg.setAttribute("viewBox", "0 0 200 200");
    const points = outline(def);
    const d = toPath(points);
    const base = def.color;
    const defs = svgElement("defs", {}, svg);
    let bottom = 0;
    for (const p of points) bottom = Math.max(bottom, p[1]);
    const body = svgElement("g", {}, svg);
    if (def.material === "flat") {
        svgElement("path", { d, fill: base }, body);
    } else {
        const gradient = svgElement("radialGradient", { id: `${id}-g`, cx: "34%", cy: "26%", r: "95%" }, defs);
        svgElement("stop", { offset: 0, "stop-color": lighten(base, 0.38) }, gradient);
        svgElement("stop", { offset: 0.45, "stop-color": base }, gradient);
        svgElement("stop", { offset: 1, "stop-color": darken(base, 0.32) }, gradient);
        svgElement("path", { d, fill: `url(#${id}-g)` }, body);
        if (def.material === "noise") {
            const clip = svgElement("clipPath", { id: `${id}-c` }, defs);
            svgElement("path", { d }, clip);
            const grain = svgElement("filter", { id: `${id}-n`, x: 0, y: 0, width: "100%", height: "100%" }, defs);
            svgElement("feTurbulence", { type: "fractalNoise", baseFrequency: 0.9, numOctaves: 2, seed: def.seed % 97 }, grain);
            svgElement("feColorMatrix", { type: "matrix", values: "0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 .9 -.28" }, grain);
            svgElement("rect", { x: 0, y: 0, width: 200, height: 200, filter: `url(#${id}-n)`, opacity: 0.22, "clip-path": `url(#${id}-c)` }, body);
        }
    }
    const [fx, fy] = familyOf(def.family).face;
    const face = svgElement("g", { transform: `translate(${100 + fx} ${100 + fy})` }, body);
    const eyeAttrs = { fill: "none", stroke: eyeColor(base), "stroke-linecap": "round", "stroke-linejoin": "round" };
    const left = svgElement("path", eyeAttrs, face);
    const right = svgElement("path", eyeAttrs, face);
    return {
        frame(f) {
            const { x, y, rot, sx, sy } = f.body;
            const b = bottom.toFixed(1);
            body.setAttribute("transform", `translate(${x.toFixed(2)} ${y.toFixed(2)}) translate(100 ${b}) rotate(${rot.toFixed(2)}) scale(${sx.toFixed(4)} ${sy.toFixed(4)}) translate(-100 -${b})`);
            const k = 1 - 0.92 * f.blink * f.pose.open;
            for (const [node, eye] of [[left, f.pose.l], [right, f.pose.r]]) {
                node.setAttribute("d", eyePath(eye, f.look[0], f.look[1]));
                node.setAttribute("stroke-width", eye.w.toFixed(2));
                const cx = eye.x + f.look[0];
                const cy = eye.y + f.look[1];
                node.setAttribute("transform", `translate(${cx.toFixed(2)} ${cy.toFixed(2)}) scale(1 ${k.toFixed(3)}) translate(${(-cx).toFixed(2)} ${(-cy).toFixed(2)})`);
            }
        },
    };
}

const FAMILY_NAMES = Object.fromEntries(FAMILIES.map((f) => [f.id, f.name]));
export function mountAvatar(container, definition, options = {}) {
    let def = definition;
    let state = options.state ?? "idle";
    const follow = options.follow !== false;
    const label = options.label ?? "AI assistant avatar";
    const svg = document.createElementNS(SVG_NS, "svg");
    svg.setAttribute("aria-hidden", "true");
    svg.style.display = "block";
    svg.style.width = "100%";
    svg.style.height = "100%";
    container.appendChild(svg);
    container.setAttribute("role", "img");
    const name = () => container.setAttribute("aria-label", `${label}, ${FAMILY_NAMES[def.family]}, state: ${state}`);
    name();
    const reduced = window.matchMedia("(prefers-reduced-motion: reduce)");
    let scene = createScene(svg, def);
    let animator = new Animator();
    let pointer = null;
    let visible = true;
    let raf = 0;
    let last = performance.now();
    let start = last;
    const drawStill = () => scene.frame(stillFrame(state));
    const loop = (now) => {
        raf = requestAnimationFrame(loop);
        if (!visible) return;
        const dt = Math.min(0.05, (now - last) / 1000);
        last = now;
        scene.frame(animator.step(dt, (now - start) / 1000, state, pointer));
    };
    const run = () => {
        cancelAnimationFrame(raf);
        if (reduced.matches) drawStill();
        else {
            last = performance.now();
            raf = requestAnimationFrame(loop);
        }
    };
    const onMove = (event) => {
        const r = container.getBoundingClientRect();
        pointer = {
            x: Math.max(-1, Math.min(1, ((event.clientX - r.left) / r.width - 0.5) * 2)),
            y: Math.max(-1, Math.min(1, ((event.clientY - r.top) / r.height - 0.5) * 2)),
        };
    };
    const onLeave = () => { pointer = null; };
    const observer = new IntersectionObserver(([entry]) => { visible = entry.isIntersecting; });
    observer.observe(container);
    if (follow) {
        window.addEventListener("pointermove", onMove);
        document.addEventListener("pointerleave", onLeave);
    }
    reduced.addEventListener("change", run);
    run();
    return {
        setState(next) {
            state = next;
            name();
            if (reduced.matches) drawStill();
        },
        setDefinition(next) {
            def = next;
            svg.replaceChildren();
            scene = createScene(svg, def);
            animator = new Animator();
            start = performance.now();
            name();
            if (reduced.matches) drawStill();
        },
        destroy() {
            cancelAnimationFrame(raf);
            observer.disconnect();
            window.removeEventListener("pointermove", onMove);
            document.removeEventListener("pointerleave", onLeave);
            reduced.removeEventListener("change", run);
            svg.remove();
            container.removeAttribute("role");
            container.removeAttribute("aria-label");
        },
    };
}

export const DEFINITION = {
    "family": "orb",
    "seed": 838937,
    "wild": 100,
    "material": "gradient",
    "color": "#400080"
};
