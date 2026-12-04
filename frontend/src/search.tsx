import type { ReactNode } from "react";

/** Normalise pour une recherche insensible à la casse et aux accents ("Génie" ≈ "genie"). */
export const norm = (s: unknown) =>
  String(s ?? "").normalize("NFD").replace(/[̀-ͯ]/g, "").toLowerCase();

/** Vrai si tous les mots de la requête apparaissent dans au moins un des champs. */
export function matches(query: string, ...fields: unknown[]) {
  const words = norm(query).split(/\s+/).filter(Boolean);
  if (words.length === 0) return true;
  const hay = fields.map(norm).join(" ");
  return words.every((w) => hay.includes(w));
}

/** Surligne les mots recherchés, comme un coup de surligneur sur le registre. */
export function Mark({ text, query }: { text: string | number | null | undefined; query: string }) {
  const value = String(text ?? "");
  const words = norm(query).split(/\s+/).filter(Boolean);
  if (words.length === 0 || value === "") return <>{value}</>;
  const lower = norm(value);
  const marks = new Array(value.length).fill(false);
  for (const w of words) {
    let i = lower.indexOf(w);
    while (i !== -1) {
      for (let k = i; k < i + w.length; k++) marks[k] = true;
      i = lower.indexOf(w, i + w.length);
    }
  }
  const out: ReactNode[] = [];
  let start = 0;
  for (let i = 1; i <= value.length; i++) {
    if (i === value.length || marks[i] !== marks[start]) {
      const chunk = value.slice(start, i);
      out.push(marks[start] ? <mark key={start}>{chunk}</mark> : chunk);
      start = i;
    }
  }
  return <>{out}</>;
}

/** Barre de recherche + emplacement pour les filtres + compteur d'entrées. */
export function SearchBar(props: {
  query: string;
  onQuery: (q: string) => void;
  placeholder: string;
  shown: number;
  total: number;
  active: boolean;
  onClear: () => void;
  children?: ReactNode;
}) {
  return (
    <div className="finder">
      <label className="search">
        <span className="lens" aria-hidden="true" />
        <input
          type="search"
          value={props.query}
          placeholder={props.placeholder}
          onChange={(e) => props.onQuery(e.target.value)}
          aria-label={props.placeholder}
        />
      </label>
      {props.children && <div className="filters">{props.children}</div>}
      <div className="tally">
        <span className="mono">
          {props.active ? `${props.shown} sur ${props.total} entrées` : `${props.total} entrées`}
        </span>
        {props.active && <button className="quiet" type="button" onClick={props.onClear}>Effacer</button>}
      </div>
    </div>
  );
}

/** Étiquette de filtre : s'« encre » quand elle est sélectionnée. */
export function Chip(props: { on: boolean; onToggle: () => void; children: ReactNode; title?: string }) {
  return (
    <button type="button" className={`chip${props.on ? " on" : ""}`} aria-pressed={props.on}
      onClick={props.onToggle} title={props.title}>
      {props.children}
    </button>
  );
}

/** Groupe de filtres avec son intitulé. */
export function FilterGroup({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div className="filter-group">
      <span className="filter-label">{label}</span>
      {children}
    </div>
  );
}

export function NoMatch() {
  return <div className="empty">Aucune entrée ne correspond à la recherche.</div>;
}
