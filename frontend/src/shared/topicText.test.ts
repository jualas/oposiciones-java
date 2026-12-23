import assert from "node:assert/strict";
import test from "node:test";
import { parseTopicText } from "./topicText.js";

test("da formato a títulos, artículos y listas", () => {
  assert.deepEqual(parseTopicText("# Norma\n## TÍTULO I\n### Artículo 1\n1. Texto.\n\n- Falta"), [
    { kind: "h1", text: "Norma" },
    { kind: "h2", text: "TÍTULO I" },
    { kind: "h3", text: "Artículo 1" },
    { kind: "text", text: "1. Texto." },
    { kind: "item", text: "Falta" },
  ]);
});

test("solo enlaza al BOE", () => {
  assert.equal(parseTopicText("Fuente: https://www.boe.es/buscar/act.php?id=X")[0]?.kind, "link");
  assert.equal(parseTopicText("Fuente: https://example.com/x")[0]?.kind, "text");
  assert.equal(parseTopicText("Fuente: javascript:alert(1)")[0]?.kind, "text");
});
