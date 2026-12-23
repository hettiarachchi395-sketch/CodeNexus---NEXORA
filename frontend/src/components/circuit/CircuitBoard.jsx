// The dotted board: shows parts and wires, and handles dragging and clicking.
import { useRef, useState } from "react";
import { movePart } from "../../lib/circuitEdits.js";
import { BOARD, PARTS, pinId } from "../../lib/circuitParts.js";
import PartShape from "./PartShape.jsx";

// A wire is a curve that hangs a little, like a real wire.
function wirePath(a, b) {
  const dx = b.x - a.x;
  const sag = 30 + Math.abs(dx) * 0.12;
  return `M${a.x},${a.y} C${a.x + dx * 0.3},${a.y + sag} ${b.x - dx * 0.3},${b.y + sag} ${b.x},${b.y}`;
}

const isActivate = (event) => event.key === "Enter" || event.key === " ";

export default function CircuitBoard({
  circuit,
  litIds,
  running,
  pressed,
  selected,
  pendingPin,
  onSelect,
  onPin,
  onMove,
  onPress,
}) {
  const svgRef = useRef(null);
  const dragRef = useRef(null);
  const [preview, setPreview] = useState(null); // Where the dragged part is now.

  const shown = preview ? movePart(circuit, preview.id, preview.x, preview.y) : circuit;

  // Where every pin is on the board.
  const pins = {};
  for (const part of shown.parts) {
    for (const [name, pin] of Object.entries(PARTS[part.type].pins)) {
      pins[pinId(part.id, name)] = { x: part.x + pin.x, y: part.y + pin.y, label: pin.label };
    }
  }

  // Changes a mouse or finger position into board units.
  const toBoard = (event) =>
    new DOMPoint(event.clientX, event.clientY).matrixTransform(svgRef.current.getScreenCTM().inverse());

  const startDrag = (event, part) => {
    if (event.button !== 0) return;
    if (running && part.type === "button") {
      onPress(part.id, true);
      return;
    }
    onSelect(part.id);
    svgRef.current.setPointerCapture(event.pointerId);
    dragRef.current = { id: part.id, x: part.x, y: part.y, start: toBoard(event), moved: null };
  };

  const drag = (event) => {
    const held = dragRef.current;
    if (!held) return;
    const now = toBoard(event);
    const dx = now.x - held.start.x;
    const dy = now.y - held.start.y;
    // A shaky click is not a drag.
    if (!held.moved && Math.hypot(dx, dy) < 4) return;
    held.moved = { id: held.id, x: held.x + dx, y: held.y + dy };
    setPreview(held.moved);
  };

  const endDrag = () => {
    const moved = dragRef.current?.moved;
    if (moved) onMove(moved.id, moved.x, moved.y);
    dragRef.current = null;
    setPreview(null);
  };

  return (
    <svg
      ref={svgRef}
      viewBox={`0 0 ${BOARD.width} ${BOARD.height}`}
      className="block w-full min-w-[560px] select-none"
      aria-label="Circuit board"
      onPointerMove={drag}
      onPointerUp={endDrag}
      onPointerCancel={endDrag}
    >
      <defs>
        <pattern id="circuit-dots" width="19" height="19" patternUnits="userSpaceOnUse">
          <circle cx="2" cy="2" r="1.2" fill="#bfceef" />
        </pattern>
      </defs>
      <rect width={BOARD.width} height={BOARD.height} fill="url(#circuit-dots)" onPointerDown={() => onSelect(null)} />

      {shown.parts.map((part) => {
        const { box, label } = PARTS[part.type];
        const holdable = running && part.type === "button";
        return (
          <g
            key={part.id}
            data-part={part.id}
            data-lit={litIds.includes(part.id) || undefined}
            transform={`translate(${part.x} ${part.y})`}
            tabIndex={0}
            role="button"
            aria-label={holdable ? `${label}, hold to press` : label}
            aria-pressed={holdable ? pressed.includes(part.id) : selected === part.id}
            className={holdable ? "cursor-pointer touch-none" : "cursor-move touch-none"}
            onPointerDown={(event) => startDrag(event, part)}
            onKeyDown={(event) => {
              if (!isActivate(event)) return;
              event.preventDefault();
              if (holdable) onPress(part.id, true);
              else onSelect(part.id);
            }}
            onKeyUp={(event) => holdable && isActivate(event) && onPress(part.id, false)}
            onBlur={() => holdable && onPress(part.id, false)}
          >
            <PartShape type={part.type} lit={litIds.includes(part.id)} pressed={pressed.includes(part.id)} />
            {selected === part.id && (
              <rect
                x={box.left}
                y={box.top}
                width={box.right - box.left}
                height={box.bottom - box.top}
                rx="8"
                fill="none"
                stroke="#5069ef"
                strokeWidth="2"
                strokeDasharray="6 4"
              />
            )}
          </g>
        );
      })}

      {shown.wires.map((wire) => {
        const a = pins[wire.from];
        const b = pins[wire.to];
        const d = wirePath(a, b);
        // Wires to ground or battery - are dark, the others are red.
        const ground = [wire.from, wire.to].some((pin) => pin.endsWith(".gnd") || pin.endsWith(".minus"));
        const chosen = selected === wire.id;
        return (
          <g
            key={wire.id}
            data-wire={wire.id}
            tabIndex={0}
            role="button"
            aria-label={`Wire from ${a.label} to ${b.label}`}
            aria-pressed={chosen}
            className="cursor-pointer"
            onClick={() => onSelect(wire.id)}
            onKeyDown={(event) => {
              if (!isActivate(event)) return;
              event.preventDefault();
              onSelect(wire.id);
            }}
          >
            {chosen && <path d={d} fill="none" stroke="#9fb0ff" strokeWidth="10" strokeLinecap="round" />}
            <path d={d} fill="none" stroke={ground ? "#26345e" : "#d9425a"} strokeWidth="3.5" />
            {/* A wide invisible line, so the wire is easy to click. */}
            <path d={d} fill="none" stroke="transparent" strokeWidth="14" />
          </g>
        );
      })}

      {Object.entries(pins).map(([id, pin]) => (
        <g
          key={id}
          data-pin={id}
          tabIndex={0}
          role="button"
          aria-label={pin.label}
          aria-pressed={pendingPin === id}
          className="cursor-crosshair"
          onClick={() => onPin(id)}
          onKeyDown={(event) => {
            if (!isActivate(event)) return;
            event.preventDefault();
            onPin(id);
          }}
        >
          <title>{pin.label}</title>
          <circle cx={pin.x} cy={pin.y} r="11" fill="transparent" />
          <circle
            cx={pin.x}
            cy={pin.y}
            r={pendingPin === id ? 8 : 6.5}
            fill={pendingPin === id ? "#5069ef" : "white"}
            stroke="#5069ef"
            strokeWidth="3"
          />
        </g>
      ))}
    </svg>
  );
}
