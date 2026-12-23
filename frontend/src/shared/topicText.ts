export type TopicLine = { kind: "h1" | "h2" | "h3" | "item" | "text" | "link"; text: string };

const PREFIXES: [string, TopicLine["kind"]][] = [
  ["### ", "h3"],
  ["## ", "h2"],
  ["# ", "h1"],
  ["- ", "item"],
];
const BOE_SOURCE = /^Fuente: (https:\/\/www\.boe\.es\/\S+)$/;

/** Convierte el texto de un tema en líneas con formato. El texto sin marcas queda como párrafos. */
export function parseTopicText(body: string): TopicLine[] {
  return body
    .split("\n")
    .map((line) => line.trim())
    .filter(Boolean)
    .map((line) => {
      const source = BOE_SOURCE.exec(line);
      if (source?.[1]) return { kind: "link", text: source[1] };
      const found = PREFIXES.find(([prefix]) => line.startsWith(prefix));
      return found ? { kind: found[1], text: line.slice(found[0].length) } : { kind: "text", text: line };
    });
}
