// The five parts, where their pins are, and the example circuit. No React here.
// All numbers are board units. A part's (x, y) is its own zero point.

export const BOARD = { width: 714, height: 441 };

export const PARTS = {
  arduino: {
    label: "Arduino UNO",
    max: 1,
    // box = how far the drawing reaches from (x, y). It keeps parts on the board.
    box: { left: -8, top: 0, right: 174, bottom: 113 },
    pins: {
      "13": { x: 166, y: 26, label: "pin 13" },
      "5v": { x: 166, y: 56, label: "5V pin" },
      gnd: { x: 166, y: 86, label: "GND pin" },
    },
  },
  battery: {
    label: "Battery 9V",
    max: 1,
    box: { left: 0, top: -9, right: 90, bottom: 122 },
    pins: {
      plus: { x: 24, y: 0, label: "battery + pin" },
      minus: { x: 66, y: 0, label: "battery - pin" },
    },
  },
  resistor: {
    label: "Resistor 220Ω",
    box: { left: -9, top: -13, right: 110, bottom: 33 },
    pins: {
      a: { x: 0, y: 0, label: "resistor left pin" },
      b: { x: 101, y: 0, label: "resistor right pin" },
    },
  },
  led: {
    label: "LED",
    box: { left: -12, top: -78, right: 42, bottom: 9 },
    pins: {
      anode: { x: 0, y: 0, label: "LED + leg" },
      cathode: { x: 30, y: 0, label: "LED - leg" },
    },
  },
  button: {
    label: "Push button",
    box: { left: -9, top: -34, right: 79, bottom: 18 },
    pins: {
      a: { x: 0, y: 0, label: "button left pin" },
      b: { x: 70, y: 0, label: "button right pin" },
    },
  },
};

// A pin is named "partId.pinName", for example "led1.anode".
export const pinId = (partId, pin) => `${partId}.${pin}`;

export const PROGRAMS = [
  { id: "blink", label: "Blink every second" },
  { id: "on", label: "Always on" },
];

export const EXAMPLE_CIRCUIT = {
  parts: [
    { id: "arduino1", type: "arduino", x: 37, y: 160 },
    { id: "resistor1", type: "resistor", x: 310, y: 84 },
    { id: "led1", type: "led", x: 540, y: 201 },
  ],
  wires: [
    { id: "wire1", from: "arduino1.13", to: "resistor1.a" },
    { id: "wire2", from: "resistor1.b", to: "led1.anode" },
    { id: "wire3", from: "led1.cathode", to: "arduino1.gnd" },
  ],
};
