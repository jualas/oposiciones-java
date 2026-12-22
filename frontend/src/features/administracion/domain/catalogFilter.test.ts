import assert from "node:assert/strict";
import test from "node:test";
import { filterCuerpos, type CuerpoCatalogItem } from "./catalogFilter.js";

const cuerpos: CuerpoCatalogItem[] = [
  {
    id: "cuerpo-demo",
    slug: "cuerpo-demo",
    nombre: "Cuerpo de prueba",
    familia: "general",
    grupo: "C1",
    codigo: "1234",
    organo: "Órgano demo",
    sector: "Administración",
    nivel: "estatal",
    titulacion: "Bachiller",
    acceso: "Oposición",
    enlace: "https://example.com/cuerpo",
    fuentes: [],
    nota: null,
    preparable: true,
    track_id: null,
    track_published: null,
  },
];

test("el filtro por código encuentra el cuerpo", () => {
  assert.equal(filterCuerpos(cuerpos, "1234", "", "", "").length, 1);
});

test("el filtro por familia deja fuera el resto", () => {
  assert.equal(filterCuerpos(cuerpos, "", "especial", "", "").length, 0);
});
