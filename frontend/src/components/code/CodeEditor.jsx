import CodeMirror, { EditorView } from "@uiw/react-codemirror";
import { python } from "@codemirror/lang-python";

const extensions = [
  python(),
  EditorView.contentAttributes.of({ "aria-label": "Python code" }),
  EditorView.theme({
    "&": { backgroundColor: "#17233f !important", fontSize: "15px" },
    ".cm-gutters": { backgroundColor: "#17233f !important" },
    ".cm-content, .cm-gutters": { lineHeight: "1.65" },
  }),
];

export default function CodeEditor({ value, onChange, readOnly }) {
  return (
    <CodeMirror
      value={value}
      onChange={onChange}
      readOnly={readOnly}
      theme="dark"
      height="440px"
      basicSetup={{ tabSize: 4 }}
      extensions={extensions}
    />
  );
}
