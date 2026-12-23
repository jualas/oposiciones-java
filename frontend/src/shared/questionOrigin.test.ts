import assert from "node:assert/strict";
import { test } from "node:test";
import { questionOrigin } from "./questionOrigin.js";

test("una oficial dice de qué examen es", () => {
  assert.equal(questionOrigin("official", "Demo libre 2024"), "Examen oficial · Demo libre 2024");
  assert.equal(questionOrigin("official", null), "Examen oficial");
});

test("una generada se distingue de una oficial", () => {
  assert.equal(questionOrigin("generated", null), "Generada con IA");
  assert.equal(questionOrigin("dify_generated", null), "Generada con IA");
});

test("el resto no lleva etiqueta", () => {
  assert.equal(questionOrigin("seed", null), null);
});
