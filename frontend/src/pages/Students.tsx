import { useCallback, useState, type FormEvent } from "react";
import { api, type Department, type Student } from "../api";
import { Field, Notice, SectionTitle, useResource } from "../ui";

const EMPTY = { firstName: "", lastName: "", email: "", dateOfBirth: "", departmentId: "" };

export default function Students() {
  const load = useCallback(async () => {
    // deux services : les étudiants, et les départements pour afficher leur nom
    const [students, departments] = await Promise.all([
      api.get<Student[]>("/students"),
      api.get<Department[]>("/departments").catch(() => [] as Department[]),
    ]);
    return { students, departments };
  }, []);
  const { data, error, reload } = useResource(load, { students: [] as Student[], departments: [] as Department[] });
  const [form, setForm] = useState(EMPTY);
  const [msg, setMsg] = useState<string | null>(null);
  const deptName = (id: number) => data.departments.find((d) => d.idDepartment === id)?.name ?? `D-${id}`;

  async function submit(e: FormEvent) {
    e.preventDefault();
    try {
      await api.post("/students", {
        ...form,
        dateOfBirth: form.dateOfBirth || null,
        departmentId: Number(form.departmentId),
      });
      setForm(EMPTY);
      setMsg(null);
      reload();
    } catch (err) { setMsg((err as Error).message); }
  }

  async function remove(id: number) {
    try { await api.del(`/students/${id}`); reload(); }
    catch (err) { setMsg((err as Error).message); }
  }

  return (
    <section>
      <SectionTitle title="Étudiants" count={data.students.length}
        lede="À l'inscription, student-service vérifie le département auprès de department-service (OpenFeign)." />
      <form className="slip" onSubmit={submit}>
        <span className="slip-title">Fiche — immatriculation</span>
        <Field label="Prénom" value={form.firstName} required onChange={(v) => setForm({ ...form, firstName: v })} />
        <Field label="Nom" value={form.lastName} required onChange={(v) => setForm({ ...form, lastName: v })} />
        <Field label="Courriel" type="email" value={form.email} required onChange={(v) => setForm({ ...form, email: v })} />
        <Field label="Né(e) le" type="date" value={form.dateOfBirth} onChange={(v) => setForm({ ...form, dateOfBirth: v })} />
        <label className="field">
          Département
          <select required value={form.departmentId} onChange={(e) => setForm({ ...form, departmentId: e.target.value })}>
            <option value="">—</option>
            {data.departments.map((d) => <option key={d.idDepartment} value={d.idDepartment}>{d.name}</option>)}
          </select>
        </label>
        <button className="ink" type="submit">Immatriculer</button>
      </form>
      <Notice text={error ?? msg} />
      <table className="ledger">
        <thead><tr><th>Matricule</th><th>Nom</th><th>Courriel</th><th>Département</th><th /></tr></thead>
        <tbody>
          {data.students.map((s, i) => (
            <tr key={s.idStudent}>
              <td data-line={i + 1} className="mono">E-{String(s.idStudent).padStart(4, "0")}</td>
              <td><strong>{s.lastName.toUpperCase()}</strong> {s.firstName}</td>
              <td className="mono">{s.email}</td>
              <td>{deptName(s.departmentId)}</td>
              <td><button className="quiet" onClick={() => remove(s.idStudent)}>Radier</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      {!error && data.students.length === 0 && <div className="empty">Aucun étudiant immatriculé.</div>}
    </section>
  );
}
