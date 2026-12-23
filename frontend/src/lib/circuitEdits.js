// Changes to the circuit: add, move, wire, delete and undo. No React here.
// Every function returns a new circuit, or the same one if nothing changed.

import { BOARD, PARTS, pinId } from "./circuitParts.js";

const HISTORY_LIMIT = 50;

export const EMPTY_CIRCUIT = { parts: [], wires: [] };

const nextId = (items, prefix) => {
  const used = items
    .filter((item) => item.id.startsWith(prefix))
    .map((item) => Number(item.id.slice(prefix.length)) || 0);
  return prefix + (Math.max(0, ...used) + 1);
};

// Keeps the whole drawing of a part inside the board.
export function keepInside(type, x, y) {
  const { box } = PARTS[type];
  const clamp = (value, low, high) => Math.round(Math.min(Math.max(value, low), high));
  return {
    x: clamp(x, -box.left, BOARD.width - box.right),
    y: clamp(y, -box.top, BOARD.height - box.bottom),
  };
}

export function canAdd(circuit, type) {
  const max = PARTS[type].max ?? Infinity;
  return circuit.parts.filter((p) => p.type === type).length < max;
}

const area = (type, x, y) => {
  const { box } = PARTS[type];
  return { left: x + box.left, right: x + box.right, top: y + box.top, bottom: y + box.bottom };
};

const overlaps = (a, b) => a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top;

// Empty space left around a new part, so wires are easy to see.
const GAP = 24;

// The first place, row by row, where the new part covers no other part.
function freeSpot(circuit, type) {
  const taken = circuit.parts.map((p) => {
    const a = area(p.type, p.x, p.y);
    return { left: a.left - GAP, right: a.right + GAP, top: a.top - GAP, bottom: a.bottom + GAP };
  });
  for (let top = 20; top < BOARD.height; top += 20) {
    for (let left = 20; left < BOARD.width; left += 20) {
      const { box } = PARTS[type];
      const spot = keepInside(type, left - box.left, top - box.top);
      if (!taken.some((other) => overlaps(area(type, spot.x, spot.y), other))) return spot;
    }
  }
  return keepInside(type, BOARD.width / 2, BOARD.height / 2); // The board is full.
}

export function addPart(circuit, type) {
  if (!canAdd(circuit, type)) return circuit;
  const part = { id: nextId(circuit.parts, type), type, ...freeSpot(circuit, type) };
  return { ...circuit, parts: [...circuit.parts, part] };
}

export function movePart(circuit, id, x, y) {
  const part = circuit.parts.find((p) => p.id === id);
  if (!part) return circuit;
  const spot = keepInside(part.type, x, y);
  if (spot.x === part.x && spot.y === part.y) return circuit;
  return { ...circuit, parts: circuit.parts.map((p) => (p === part ? { ...p, ...spot } : p)) };
}

export function addWire(circuit, from, to) {
  const joined = circuit.wires.some(
    (w) => (w.from === from && w.to === to) || (w.from === to && w.to === from),
  );
  if (from === to || joined) return circuit;
  return { ...circuit, wires: [...circuit.wires, { id: nextId(circuit.wires, "wire"), from, to }] };
}

// Removes a wire, or a part together with its wires.
export function removeItem(circuit, id) {
  const parts = circuit.parts.filter((p) => p.id !== id);
  const onPart = (pin) => pin.startsWith(`${id}.`);
  const wires = circuit.wires.filter((w) => w.id !== id && !onPart(w.from) && !onPart(w.to));
  if (parts.length === circuit.parts.length && wires.length === circuit.wires.length) return circuit;
  return { parts, wires };
}

// Saved data from the browser may be old or damaged, so check it before use.
export function isValidCircuit(circuit) {
  if (!Array.isArray(circuit?.parts) || !Array.isArray(circuit?.wires)) return false;
  const partsOk = circuit.parts.every(
    (p) => typeof p?.id === "string" && PARTS[p.type] && Number.isFinite(p.x) && Number.isFinite(p.y),
  );
  if (!partsOk) return false;
  const pins = new Set(
    circuit.parts.flatMap((p) => Object.keys(PARTS[p.type].pins).map((pin) => pinId(p.id, pin))),
  );
  return circuit.wires.every((w) => typeof w?.id === "string" && pins.has(w.from) && pins.has(w.to));
}

// Undo works by remembering earlier circuits.
export const startHistory = (circuit) => ({ past: [], present: circuit });

export function commit(history, next) {
  if (next === history.present) return history;
  return { past: [...history.past, history.present].slice(-HISTORY_LIMIT), present: next };
}

export function undo(history) {
  if (!history.past.length) return history;
  return { past: history.past.slice(0, -1), present: history.past.at(-1) };
}
