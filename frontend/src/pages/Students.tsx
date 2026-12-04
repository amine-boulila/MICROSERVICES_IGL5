import { useCallback, useMemo, useState, type FormEvent } from "react";
import { api, type Department, type Student } from "../api";
import { Field, Notice, SectionTitle, useResource } from "../ui";
import { Chip, FilterGroup, Mark, matches, NoMatch, SearchBar } from "../search";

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
  const [q, setQ] = useState("");
  const [dept, setDept] = useState<number | null>(null);
  const matricule = (id: number) => `E-${String(id).padStart(4, "0")}`;
  const rows = useMemo(() => data.students.filter((s) =>
    matches(q, s.firstName, s.lastName, s.email, matricule(s.idStudent))
    && (dept === null || s.departmentId === dept)), [data.students, q, dept]);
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
      <SearchBar query={q} onQuery={setQ} placeholder="Rechercher un nom, un courriel, un matricule…"
        shown={rows.length} total={data.students.length} active={q !== "" || dept !== null}
        onClear={() => { setQ(""); setDept(null); }}>
        {data.departments.length > 0 && (
          <FilterGroup label="Département">
            {data.departments.map((d) => (
              <Chip key={d.idDepartment} on={dept === d.idDepartment}
                onToggle={() => setDept(dept === d.idDepartment ? null : d.idDepartment)}>{d.name}</Chip>
            ))}
          </FilterGroup>
        )}
      </SearchBar>
      <table className="ledger">
        <thead><tr><th>Matricule</th><th>Nom</th><th>Courriel</th><th>Département</th><th /></tr></thead>
        <tbody>
          {rows.map((s, i) => (
            <tr key={s.idStudent}>
              <td data-line={i + 1} className="mono"><Mark text={matricule(s.idStudent)} query={q} /></td>
              <td><strong><Mark text={s.lastName.toUpperCase()} query={q} /></strong> <Mark text={s.firstName} query={q} /></td>
              <td className="mono"><Mark text={s.email} query={q} /></td>
              <td>{deptName(s.departmentId)}</td>
              <td><button className="quiet" onClick={() => remove(s.idStudent)}>Radier</button></td>
            </tr>
          ))}
        </tbody>
      </table>
      {!error && data.students.length === 0 && <div className="empty">Aucun étudiant immatriculé.</div>}
      {data.students.length > 0 && rows.length === 0 && <NoMatch />}
    </section>
  );
}
