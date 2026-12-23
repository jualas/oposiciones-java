import assert from "node:assert/strict";
import { test } from "node:test";
import { topicLabel } from "./topicLabel.js";

test("el tema lleva su código y se recorta por palabras", () => {
  assert.equal(topicLabel({ block: "II", number: 3, title: "Ficheros" }), "II.3 Ficheros");
  assert.equal(topicLabel({ block: null, number: null, title: "Ficheros" }), "Ficheros");
  assert.equal(
    topicLabel({ block: "I", number: 1, title: "Tipos de datos. Organización de ficheros" }, 20),
    "I.1 Tipos de datos…",
  );
});
