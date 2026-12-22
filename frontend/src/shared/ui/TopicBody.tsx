import { useState } from "react";
import { parseTopicText } from "../topicText";

const COLLAPSE_FROM = 1200;

function TopicLines({ body }: { body: string }) {
  return (
    <div className="topic-body">
      {parseTopicText(body).map((line, i) => {
        if (line.kind === "h1") return <h5 key={i} className="topic-norm">{line.text}</h5>;
        if (line.kind === "h2") return <p key={i} className="topic-section">{line.text}</p>;
        if (line.kind === "h3") return <h6 key={i}>{line.text}</h6>;
        if (line.kind === "item") return <p key={i} className="topic-item">{line.text}</p>;
        if (line.kind === "link") {
          return (
            <p key={i}>
              <a href={line.text} target="_blank" rel="noopener noreferrer">
                Ver la norma en el BOE
              </a>
            </p>
          );
        }
        return <p key={i}>{line.text}</p>;
      })}
    </div>
  );
}

/** Texto de un tema. Los largos van plegados y no se pintan hasta abrirlos. */
export function TopicBody({ body }: { body: string }) {
  const [open, setOpen] = useState(false);
  if (body.length < COLLAPSE_FROM) return <TopicLines body={body} />;
  return (
    <details onToggle={(e) => setOpen(e.currentTarget.open)}>
      <summary>{open ? "Cerrar el tema" : "Leer el tema completo"}</summary>
      {open && <TopicLines body={body} />}
    </details>
  );
}
