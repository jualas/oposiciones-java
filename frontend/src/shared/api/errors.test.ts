import assert from "node:assert/strict";
import test from "node:test";
import { catchToMessage, formatApiError } from "./errors.js";

test("formatApiError lee detail de texto y de validación", () => {
  assert.equal(formatApiError({ detail: "No autorizado" }, "fallo"), "No autorizado");
  assert.equal(
    formatApiError({ detail: [{ msg: "email obligatorio" }, { msg: "clave corta" }] }, "fallo"),
    "email obligatorio; clave corta",
  );
  assert.equal(formatApiError("texto", "fallo"), "texto");
  assert.equal(formatApiError(null, "fallo"), "fallo");
});

test("catchToMessage usa el mensaje del Error", () => {
  assert.equal(catchToMessage(new Error("red")), "red");
});
