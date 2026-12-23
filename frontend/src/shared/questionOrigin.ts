/** Etiqueta de procedencia de una pregunta. `null` cuando no aporta nada al lector. */
export function questionOrigin(source: string, examLabel: string | null): string | null {
  if (source === "official") {
    return examLabel ? `Examen oficial · ${examLabel}` : "Examen oficial";
  }
  if (source === "generated" || source === "dify_generated") {
    return "Generada con IA";
  }
  return null;
}
