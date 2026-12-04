import { useCallback, useMemo, useState, type FormEvent } from "react";
import { api, type Course } from "../api";
import { Field, Notice, SectionTitle, useResource } from "../ui";
import { Chip, FilterGroup, Mark, matches, NoMatch, SearchBar } from "../search";

const CREDIT_BANDS = [
  { id: "1-2", label: "1–2", test: (c: number) => c <= 2 },
  { id: "3-4", label: "3–4", test: (c: number) => c >= 3 && c <= 4 },
  { id: "5+", label: "5 et plus", test: (c: number) => c >= 5 },
];

export default function Courses() {
  const load = useCallback(() => api.get<Course[]>("/courses"), []);
  const { data, error, reload } = useResource(load, []);
  const [form, setForm] = useState({ code: "", name: "", credit: "3", description: "" });
  const [msg, setMsg] = useState<string | null>(null);
  const [q, setQ] = useState("");
  const [band, setBand] = useState<string | null>(null);
  const rows = useMemo(() => data.filter((c) =>
    matches(q, c.code, c.name, c.description)
    && (band === null || CREDIT_BANDS.find((b) => b.id === band)!.test(c.credit))), [data, q, band]);

  async function submit(e: FormEvent) {
    e.preventDefault();
    try {
      await api.post("/courses", { ...form, credit: Number(form.credit) });
      setForm({ code: "", name: "", credit: "3", description: "" });
      setMsg(null);
      reload();
    } catch (err) { setMsg((err as Error).message); }
  }

  async function remove(id: number) {
    try { await api.del(`/courses/${id}`); reload(); }
    catch (err) { setMsg((err as Error).message); }
  }

  return (
    <section>
      <SectionTitle title="Catalogue des cours" count={data.length}
        lede="Chaque code est unique : un doublon est refusé par course-service (409)." />
      <form className="slip" onSubmit={submit}>
        <span className="slip-title">Fiche — nouveau cours</span>
        <Field label="Code" value={form.code} required placeholder="GL500" onChange={(v) => setForm({ ...form, code: v.toUpperCase() })} />
        <Field label="Intitulé" value={form.name} required onChange={(v) => setForm({ ...form, name: v })} />
        <Field label="Crédits" type="number" min="1" value={form.credit} required onChange={(v) => setForm({ ...form, credit: v })} />
        <Field label="Description" value={form.description} onChange={(v) => setForm({ ...form, description: v })} />
        <button className="ink" type="submit">Enregistrer</button>
      </form>
      <Notice text={error ?? msg} />
      <SearchBar query={q} onQuery={setQ} placeholder="Rechercher un code ou un intitulé…"
        shown={rows.length} total={data.length} active={q !== "" || band !== null}
        onClear={() => { setQ(""); setBand(null); }}>
        <FilterGroup label="Crédits">
          {CREDIT_BANDS.map((b) => (
            <Chip key={b.id} on={band === b.id} onToggle={() => setBand(band === b.id ? null : b.id)}>{b.label}</Chip>
          ))}
        </FilterGroup>
      </SearchBar>
      <table className="ledger">
        <thead><tr><th>Code</th><th>Intitulé</th><th>Crédits</th><th>Description</th><th /></tr></thead>
        <tbody>
          {rows.map((c, i) => (
            <tr key={c.idCourse}>
              <td data-line={i + 1} className="mono"><Mark text={c.code} query={q} /></td>
              <td><Mark text={c.name} query={q} /></td>
              <td className="mono">{c.credit} ECTS</td>
              <td className="muted"><Mark text={c.description} query={q} /></td>
              <td><button className="quiet" onClick={() => remove(c.idCourse)}>Radier</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      {!error && data.length === 0 && <div className="empty">Aucun cours au catalogue.</div>}
      {data.length > 0 && rows.length === 0 && <NoMatch />}
    </section>
  );
}
