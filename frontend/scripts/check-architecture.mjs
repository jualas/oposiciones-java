#!/usr/bin/env node
// Comprueba la regla de dependencias del frontend. Falla si una capa importa lo que no debe.
import { readdirSync, readFileSync, statSync } from "node:fs";
import { dirname, join, relative, resolve } from "node:path";

const root = resolve(import.meta.dirname, "..");
const src = join(root, "src");
const files = [];

function walk(dir) {
  for (const name of readdirSync(dir)) {
    const path = join(dir, name);
    if (statSync(path).isDirectory()) walk(path);
    else if (/\.(ts|tsx)$/.test(name) && !name.endsWith(".d.ts")) files.push(path);
  }
}
walk(src);

const importRe = /(?:import|export)\s+(?:type\s+)?(?:[^'"\n]+from\s+)?["']([^"']+)["']/g;

function resolveImport(fromFile, spec) {
  if (!spec.startsWith(".")) return null;
  const base = resolve(dirname(fromFile), spec);
  const candidates = [base, `${base}.ts`, `${base}.tsx`, join(base, "index.ts"), join(base, "index.tsx")];
  for (const candidate of candidates) {
    try {
      if (statSync(candidate).isFile()) return candidate;
    } catch {
      /* siguiente */
    }
  }
  return base;
}

function layerOf(file) {
  const rel = relative(src, file).replaceAll("\\", "/");
  const feature = rel.match(/^features\/([^/]+)\/(domain|data|application|ui)\//);
  if (feature) return { kind: feature[2], feature: feature[1], rel };
  if (rel.startsWith("features/") && rel.endsWith("/index.ts")) {
    return { kind: "index", feature: rel.split("/")[1], rel };
  }
  if (rel.startsWith("shared/")) return { kind: "shared", rel };
  if (rel.startsWith("app/")) return { kind: "app", rel };
  return { kind: "root", rel };
}

const errors = [];
const graph = new Map();

for (const file of files) {
  const text = readFileSync(file, "utf8");
  const from = layerOf(file);
  const edges = [];
  for (const match of text.matchAll(importRe)) {
    const spec = match[1];
    if (from.kind === "domain" && (spec === "react" || spec === "react-dom" || spec.startsWith("react/"))) {
      errors.push(`${from.rel}: domain no importa React`);
    }
    if (from.kind === "domain" && /\bfetch\s*\(/.test(text)) {
      errors.push(`${from.rel}: domain no llama a fetch`);
    }
    const target = resolveImport(file, spec);
    if (!target || !target.startsWith(src)) continue;
    edges.push(target);
    const to = layerOf(target);
    if (from.kind === "domain" && ["data", "application", "ui", "index", "app"].includes(to.kind)) {
      errors.push(`${from.rel}: domain no importa ${to.rel}`);
    }
    if (from.kind === "ui" && to.kind === "data") {
      errors.push(`${from.rel}: ui no importa data (${to.rel})`);
    }
    if (from.kind === "application" && to.kind === "ui") {
      errors.push(`${from.rel}: application no importa ui`);
    }
    if (from.feature && to.feature && from.feature !== to.feature) {
      const allowed = to.rel === `features/${to.feature}/index.ts`;
      if (!allowed) errors.push(`${from.rel}: solo puede importar features/${to.feature}/index.ts`);
    }
    if ((from.kind === "shared" || from.kind === "domain") && (to.kind === "app" || to.feature)) {
      if (from.kind === "shared") errors.push(`${from.rel}: shared no importa ${to.rel}`);
    }
    if (from.feature && to.kind === "app") {
      errors.push(`${from.rel}: una feature no importa app`);
    }
  }
  graph.set(file, edges);
}

const visiting = new Set();
const visited = new Set();
function visit(file, stack) {
  if (visiting.has(file)) {
    errors.push(`ciclo: ${[...stack, file].map((item) => relative(src, item)).join(" -> ")}`);
    return;
  }
  if (visited.has(file)) return;
  visiting.add(file);
  for (const next of graph.get(file) ?? []) visit(next, [...stack, file]);
  visiting.delete(file);
  visited.add(file);
}
for (const file of files) visit(file, []);

if (errors.length) {
  console.error(errors.join("\n"));
  process.exit(1);
}
console.log(`arquitectura frontend: ${files.length} ficheros`);
