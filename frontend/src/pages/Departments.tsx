import { useCallback, useState, type FormEvent } from "react";
import { api, type Department } from "../api";
import { Field, Notice, SectionTitle, useResource } from "../ui";

export default function Departments() {
  const load = useCallback(() => api.get<Department[]>("/departments"), []);
  const { data, error, reload } = useResource(load, []);
  const [form, setForm] = useState({ name: "", location: "", head: "", phone: "" });
  const [msg, setMsg] = useState<string | null>(null);

  async function submit(e: FormEvent) {
    e.preventDefault();
    try {
      await api.post("/departments", form);
      setForm({ name: "", location: "", head: "", phone: "" });
      setMsg(null);
      reload();
    } catch (err) { setMsg((err as Error).message); }
  }

  async function remove(id: number) {
    try { await api.del(`/departments/${id}`); reload(); }
    catch (err) { setMsg((err as Error).message); }
  }

  return (
    <section>
      <SectionTitle title="Départements" count={data.length}
        lede="Les facultés de l'établissement. Servi par department-service, via la passerelle." />
      <form className="slip" onSubmit={submit}>
        <span className="slip-title">Fiche — nouveau département</span>
        <Field label="Intitulé" value={form.name} required onChange={(v) => setForm({ ...form, name: v })} />
        <Field label="Bâtiment" value={form.location} onChange={(v) => setForm({ ...form, location: v })} />
        <Field label="Chef de département" value={form.head} onChange={(v) => setForm({ ...form, head: v })} />
        <Field label="Téléphone" value={form.phone} onChange={(v) => setForm({ ...form, phone: v })} />
        <button className="ink" type="submit">Enregistrer</button>
      </form>
      <Notice text={error ?? msg} />
      <table className="ledger">
        <thead><tr><th>N°</th><th>Intitulé</th><th>Bâtiment</th><th>Chef</th><th>Téléphone</th><th /></tr></thead>
        <tbody>
          {data.map((d, i) => (
            <tr key={d.idDepartment}>
              <td data-line={i + 1} className="mono">D-{d.idDepartment}</td>
              <td>{d.name}</td>
              <td>{d.location}</td>
              <td>{d.head}</td>
              <td className="mono">{d.phone}</td>
              <td><button className="quiet" onClick={() => remove(d.idDepartment)}>Radier</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      {!error && data.length === 0 && <div className="empty">Le registre est vierge.</div>}
    </section>
  );
}
