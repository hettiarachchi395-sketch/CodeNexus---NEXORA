// SVG drawings of the five parts. (0, 0) is the same zero point as in circuitParts.js.

const LEG = { stroke: "#8b95aa", strokeWidth: 4 };

function Arduino() {
  return (
    <>
      <rect width="165" height="113" rx="8" fill="#187085" />
      <rect x="-8" y="15" width="32" height="24" rx="3" fill="#b8c3d4" />
      <rect x="-4" y="71" width="24" height="23" rx="3" fill="#1f2a40" />
      <rect x="39" y="65" width="70" height="21" rx="3" fill="#1f2a40" />
      <g fill="white" fontWeight="700" fontSize="14">
        <text x="39" y="37">Arduino</text>
        <text x="39" y="53">UNO</text>
        <g fontSize="12" textAnchor="end">
          <text x="150" y="30">13</text>
          <text x="150" y="60">5V</text>
          <text x="150" y="90">GND</text>
        </g>
      </g>
    </>
  );
}

function Battery() {
  return (
    <>
      <rect x="16" y="0" width="16" height="12" fill="#8b95aa" />
      <rect x="58" y="0" width="16" height="12" fill="#8b95aa" />
      <rect y="10" width="90" height="112" rx="10" fill="#2b3556" />
      <g fill="white" fontWeight="700" textAnchor="middle">
        <text x="24" y="31" fontSize="15">+</text>
        <text x="66" y="31" fontSize="15">-</text>
        <text x="45" y="78" fontSize="24">9V</text>
      </g>
    </>
  );
}

function Resistor() {
  return (
    <>
      <line x1="0" y1="0" x2="101" y2="0" {...LEG} />
      <rect x="21" y="-11" width="60" height="23" rx="9" fill="#dcb882" />
      {[30, 41, 52].map((x) => (
        <rect key={x} x={x} y="-11" width="5" height="23" fill="#a43a2e" />
      ))}
      <rect x="67" y="-11" width="5" height="23" fill="#b8861b" />
      <text x="51" y="30" fontSize="13" fontWeight="700" textAnchor="middle" fill="#1f3065">220Ω</text>
    </>
  );
}

function Led({ lit }) {
  return (
    <>
      {lit && <circle cx="15" cy="-51" r="43" fill="#ff5a6e" opacity="0.3" />}
      <line x1="0" y1="0" x2="0" y2="-28" {...LEG} />
      <line x1="30" y1="0" x2="30" y2="-28" {...LEG} />
      <path d="M-7,-30 V-53 A22,22 0 0 1 37,-53 V-30 Z" fill={lit ? "#ff3d57" : "#d88391"} />
      <rect x="-11" y="-33" width="52" height="8" rx="3" fill="#a82e45" />
      <g fontSize="13" fontWeight="700" textAnchor="middle" fill="#1f3065">
        <text x="-8" y="-5">+</text>
        <text x="39" y="-5">-</text>
      </g>
    </>
  );
}

function PushButton({ pressed }) {
  return (
    <>
      <line x1="0" y1="0" x2="70" y2="0" {...LEG} />
      <rect x="12" y="-32" width="46" height="46" rx="8" fill="#3b4766" />
      <circle cx="35" cy="-9" r={pressed ? 12 : 15} fill={pressed ? "#a82e45" : "#e45767"} />
    </>
  );
}

const SHAPES = { arduino: Arduino, battery: Battery, resistor: Resistor, led: Led, button: PushButton };

export default function PartShape({ type, lit, pressed }) {
  const Shape = SHAPES[type];
  return <Shape lit={lit} pressed={pressed} />;
}
