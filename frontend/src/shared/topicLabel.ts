type Topic = { block: string | null; number: number | null; title: string };

/** Nombre corto de un tema para un desplegable: «II.3 Tipos abstractos…». */
export function topicLabel(topic: Topic, max = 80): string {
  const code = topic.block !== null && topic.number !== null ? `${topic.block}.${topic.number} ` : "";
  const title =
    topic.title.length > max ? `${topic.title.slice(0, max).replace(/[\s.,;:]+\S*$/, "")}…` : topic.title;
  return code + title;
}
