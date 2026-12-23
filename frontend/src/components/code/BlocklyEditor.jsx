import { useEffect, useRef } from "react";
import * as Blockly from "blockly/core";
import "blockly/blocks"; // The standard blocks: print, loops, if, maths and so on.
import { pythonGenerator } from "blockly/python";
import * as English from "blockly/msg/en";
import { TOOLBOX } from "../../data/blocklySetup.js";
import "./blockly.css";

Blockly.setLocale(English);
pythonGenerator.INDENT = "    "; // 4 spaces, the same as the Python editor.

// Colours of the blocks and of the menu, to match the design.
const THEME = Blockly.Theme.defineTheme("nexora", {
  name: "nexora",
  base: Blockly.Themes.Zelos,
  blockStyles: {
    text_blocks: { colourPrimary: "#ffbf00", colourSecondary: "#e6ac00", colourTertiary: "#cc9900" },
    loop_blocks: { colourPrimary: "#0fbd8c", colourSecondary: "#0da57a", colourTertiary: "#0b8e69" },
    logic_blocks: { colourPrimary: "#2a7fc4" },
    math_blocks: { colourPrimary: "#7a55d0" },
    variable_blocks: { colourPrimary: "#c04c7c" },
  },
  categoryStyles: {
    text_category: { colour: "#2e8b6b" },
    loop_category: { colour: "#4f66e8" },
    logic_category: { colour: "#2a7fc4" },
    math_category: { colour: "#7a55d0" },
    variable_category: { colour: "#c04c7c" },
  },
  componentStyles: {
    workspaceBackgroundColour: "#f4f7fe",
    toolboxBackgroundColour: "#ffffff",
    toolboxForegroundColour: "#1f2a55",
  },
});

// savedBlocks is only read when the editor first appears.
// To load different blocks, the page gives this component a new "key".
export default function BlocklyEditor({ savedBlocks, onChange, readOnly }) {
  const host = useRef(null);
  const latestOnChange = useRef(onChange);
  latestOnChange.current = onChange;

  useEffect(() => {
    const workspace = Blockly.inject(host.current, {
      toolbox: TOOLBOX,
      theme: THEME,
      renderer: "zelos",
      sounds: false,
      trashcan: false, // Delete a block with the Delete key, or drag it onto the menu.
      grid: { spacing: 26, length: 2, colour: "#cfd8ee" },
      move: { scrollbars: true, drag: true, wheel: true },
    });

    let last = "";
    const report = () => {
      const blocks = Blockly.serialization.workspaces.save(workspace);
      const text = JSON.stringify(blocks);
      if (text === last) return; // Nothing really changed, for example only a click.
      const firstTime = last === "";
      last = text;
      latestOnChange.current(blocks, pythonGenerator.workspaceToCode(workspace), !firstTime);
    };

    try {
      Blockly.serialization.workspaces.load(savedBlocks, workspace);
    } catch {
      workspace.clear(); // The saved data is broken, so start empty.
    }
    report();
    workspace.addChangeListener((event) => {
      // Do not save in the middle of a drag.
      if (!event.isUiEvent && !workspace.isDragging()) report();
    });

    // Blockly must be told when its box changes size.
    const watcher = new ResizeObserver(() => Blockly.svgResize(workspace));
    watcher.observe(host.current);

    return () => {
      watcher.disconnect();
      workspace.dispose();
    };
  }, []);

  // "inert" stops clicks and keys while the program is running.
  useEffect(() => {
    host.current.inert = readOnly;
  }, [readOnly]);

  return <div ref={host} className="blockly-host" aria-label="Block editor" />;
}
