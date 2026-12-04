import { useCallback, useEffect, useState } from "react";
import type { Status } from "./api";

const STAMP_LABEL: Record<Status, string> = {
  ACTIVE: "En cours",
  COMPLETED: "Admis",
  FAILED: "Ajourné",
  DROPPED: "Abandon",
  WITHDRAWN: "Retiré",
};

/** Statut d'inscription affiché comme un tampon administratif. */
export function Stamp({ status }: { status: Status }) {
  return <span className={`stamp ${status.toLowerCase()}`} title={status}>{STAMP_LABEL[status]}</span>;
}

/** Chargement d'une ressource + rechargement manuel, avec message d'erreur. */
export function useResource<T>(loader: () => Promise<T>, initial: T) {
  const [data, setData] = useState<T>(initial);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const reload = useCallback(async () => {
    setLoading(true);
    try {
      setData(await loader());
      setError(null);
    } catch (e) {
      setError((e as Error).message);
    } finally {
      setLoading(false);
    }
  }, [loader]);
  useEffect(() => { reload(); }, [reload]);
  return { data, error, loading, reload };
}

export function Notice({ text, ok = false }: { text: string | null; ok?: boolean }) {
  if (!text) return null;
  return <div className={`notice${ok ? " ok" : ""}`} role={ok ? "status" : "alert"}>{text}</div>;
}

export function Field(props: {
  label: string; value: string; onChange: (v: string) => void;
  type?: string; required?: boolean; placeholder?: string; min?: string; max?: string; step?: string;
}) {
  const { label, onChange, ...rest } = props;
  return (
    <label className="field">
      {label}
      <input {...rest} onChange={(e) => onChange(e.target.value)} />
    </label>
  );
}

export function SectionTitle({ title, lede, count }: { title: string; lede: string; count?: number }) {
  return (
    <>
      <div className="section-title">
        <h2>{title}</h2>
        {count !== undefined && <span className="mono muted">{String(count).padStart(3, "0")} inscrit(s) au registre</span>}
      </div>
      <p className="lede">{lede}</p>
    </>
  );
}
