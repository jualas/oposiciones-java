export type CuerpoCatalogItem = {
  id: string;
  slug: string;
  nombre: string;
  familia: string;
  grupo?: string | null;
  codigo?: string | null;
  organo: string;
  sector: string;
  nivel: string;
  titulacion: string;
  acceso: string;
  enlace: string;
  fuentes?: string[];
  nota?: string | null;
  preparable?: boolean;
  track_id?: number | null;
  track_published?: boolean | null;
};

export const FAMILIA_LABEL: Record<string, string> = {
  general: "General",
  especial: "Especial",
  docente: "Docente",
  justicia: "Justicia",
  habilitacion_local: "Habilitación local",
  policia: "Policía Nacional",
  guardia_civil: "Guardia Civil",
  fuerzas_armadas: "Fuerzas Armadas",
  cgpj: "CGPJ",
  laboral: "Personal laboral",
  estatutario: "Personal estatutario",
  autonomica: "Administración autonómica",
  local: "Administración local",
};

export const NIVEL_LABEL: Record<string, string> = {
  estatal: "Estatal",
  autonomica: "Autonómica",
  local: "Local",
};

export function filterCuerpos(
  cuerpos: CuerpoCatalogItem[],
  query: string,
  familia: string,
  nivel: string,
  grupo: string,
): CuerpoCatalogItem[] {
  const needle = query.trim().toLocaleLowerCase("es");
  return cuerpos.filter((cuerpo) => {
    if (familia && cuerpo.familia !== familia) return false;
    if (nivel && cuerpo.nivel !== nivel) return false;
    if (grupo && (cuerpo.grupo ?? "") !== grupo) return false;
    if (!needle) return true;
    const blob = [cuerpo.nombre, cuerpo.codigo, cuerpo.organo, cuerpo.sector, cuerpo.titulacion, cuerpo.acceso]
      .filter(Boolean)
      .join(" ")
      .toLocaleLowerCase("es");
    return blob.includes(needle);
  });
}

export function uniqueSorted(values: Array<string | null | undefined>): string[] {
  return Array.from(new Set(values.filter((value): value is string => Boolean(value)))).sort();
}
