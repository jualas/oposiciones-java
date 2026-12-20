import assert from "node:assert/strict";
import test from "node:test";
import {
  TRAINER_FILTER_NONE,
  collectConvocatoriaIdsFromTrainerDash,
  filterTrainerGroupsByConvocatoria,
} from "./convocatoriaFilter.js";

const dash = [
  {
    group_id: 1,
    group_name: "A",
    weak_articles: [],
    members: [
      { user_id: 1, email: "a@example.com", attempts_total: 1, accuracy: 1, convocatoria_id: "TAI-2" },
      { user_id: 2, email: "b@example.com", attempts_total: 0, accuracy: 0, convocatoria_id: null },
    ],
  },
];

test("recoge convocatorias declaradas y ordenadas", () => {
  assert.deepEqual(collectConvocatoriaIdsFromTrainerDash(dash), ["TAI-2"]);
});

test("el filtro sin declarar deja solo alumnos sin convocatoria", () => {
  const filtered = filterTrainerGroupsByConvocatoria(dash, TRAINER_FILTER_NONE);
  assert.equal(filtered.length, 1);
  assert.equal(filtered[0].members.length, 1);
  assert.equal(filtered[0].members[0].email, "b@example.com");
});
