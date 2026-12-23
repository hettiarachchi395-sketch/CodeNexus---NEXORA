// The block menu and the example program for the Blockly tab.
// This file does not import Blockly, so the page can use it without loading Blockly.

// A "shadow" is the value already sitting in a hole. Students can type over it.
const number = (value) => ({ shadow: { type: "math_number", fields: { NUM: value } } });
const text = (value) => ({ shadow: { type: "text", fields: { TEXT: value } } });

const block = (type, inputs) => ({ kind: "block", type, inputs });

const category = (name, style, contents) => ({
  kind: "category",
  name,
  categorystyle: style,
  contents,
});

export const TOOLBOX = {
  kind: "categoryToolbox",
  contents: [
    category("Text", "text_category", [
      block("text_print", { TEXT: text("Hello") }),
      block("text"),
      block("text_join"),
      block("text_prompt_ext", { TEXT: text("Type here") }),
    ]),
    category("Loops", "loop_category", [
      block("controls_repeat_ext", { TIMES: number(5) }),
      block("controls_whileUntil"),
      block("controls_for", { FROM: number(1), TO: number(10), BY: number(1) }),
    ]),
    category("Logic", "logic_category", [
      block("controls_if"),
      block("controls_ifelse"),
      block("logic_compare"),
      block("logic_operation"),
      block("logic_boolean"),
    ]),
    category("Math", "math_category", [
      block("math_number"),
      block("math_arithmetic", { A: number(1), B: number(1) }),
      block("math_modulo", { DIVIDEND: number(10), DIVISOR: number(2) }),
    ]),
    // "custom: VARIABLE" lets Blockly add the "Create variable" button itself.
    { kind: "category", name: "Variables", categorystyle: "variable_category", custom: "VARIABLE" },
  ],
};

// "repeat 5 times: print Hello NEXORA!" in the format Blockly saves.
export const BLOCKLY_EXAMPLE = {
  blocks: {
    languageVersion: 0,
    blocks: [
      {
        type: "controls_repeat_ext",
        x: 34,
        y: 34,
        inputs: {
          TIMES: number(5),
          DO: {
            block: { type: "text_print", inputs: { TEXT: text("Hello NEXORA!") } },
          },
        },
      },
    ],
  },
};
