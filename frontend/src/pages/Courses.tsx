import { useCallback, useState, type FormEvent } from "react";
import { api, type Course } from "../api";
import { Field, Notice, SectionTitle, useResource } from "../ui";

export default function Courses() {
  const load = useCallback(() => api.get<Course[]>("/courses"), []);
  const { data, error, reload } = useResource(load, []);
  const [form, setForm] = useState({ code: "", name: "", credit: "3", description: "" });
  const [msg, setMsg] = useState<string | null>(null);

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
      <table className="ledger">
        <thead><tr><th>Code</th><th>Intitulé</th><th>Crédits</th><th>Description</th><th /></tr></thead>
        <tbody>
          {data.map((c, i) => (
            <tr key={c.idCourse}>
              <td data-line={i + 1} className="mono">{c.code}</td>
              <td>{c.name}</td>
              <td className="mono">{c.credit} ECTS</td>
              <td className="muted">{c.description}</td>
              <td><button className="quiet" onClick={() => remove(c.idCourse)}>Radier</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      {!error && data.length === 0 && <div className="empty">Aucun cours au catalogue.</div>}
    </section>
  );
}
