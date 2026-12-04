import { useCallback, useMemo, useState, type FormEvent } from "react";
import { api, type Course, type EnrollmentDetails, type EnrollmentView, type EventEntry, type Status, type Student } from "../api";
import { Notice, SectionTitle, Stamp, useResource } from "../ui";
import { Chip, FilterGroup, Mark, matches, NoMatch, SearchBar } from "../search";

const STATUSES: { id: Status; label: string }[] = [
  { id: "ACTIVE", label: "En cours" }, { id: "COMPLETED", label: "Admis" }, { id: "FAILED", label: "Ajourné" },
  { id: "DROPPED", label: "Abandon" }, { id: "WITHDRAWN", label: "Retiré" },
];

const C = "/enrollments/commands";   // côté écriture (CQRS)
const Q = "/enrollments/queries";    // côté lecture (CQRS)

const EVENT_LABEL: Record<string, string> = {
  EnrollmentCreatedEvent: "Inscription créée",
  GradeAssignedEvent: "Note attribuée",
  EnrollmentDroppedEvent: "Abandon déclaré",
  EnrollmentWithdrawnEvent: "Inscription retirée",
};

export default function Enrollments() {
  // Filtre de statut traité CÔTÉ SERVEUR : FindAllEnrollmentsQuery(status) → @QueryHandler
  const [status, setStatus] = useState<Status | null>(null);
  const load = useCallback(async () => {
    const [views, students, courses] = await Promise.all([
      api.get<EnrollmentView[]>(status ? `${Q}?status=${status}` : Q),
      api.get<Student[]>("/students").catch(() => [] as Student[]),
      api.get<Course[]>("/courses").catch(() => [] as Course[]),
    ]);
    return { views, students, courses };
  }, [status]);
  const { data, error, reload } = useResource(load, {
    views: [] as EnrollmentView[], students: [] as Student[], courses: [] as Course[],
  });
  const [form, setForm] = useState({ studentId: "", courseId: "" });
  const [msg, setMsg] = useState<{ text: string; ok: boolean } | null>(null);
  const [busy, setBusy] = useState(false);
  const [open, setOpen] = useState<{ details: EnrollmentDetails | null; events: EventEntry[]; id: string } | null>(null);

  const studentName = (id: number) => {
    const s = data.students.find((x) => x.idStudent === id);
    return s ? `${s.lastName.toUpperCase()} ${s.firstName}` : `E-${id}`;
  };
  const courseCode = (id: number) => data.courses.find((x) => x.idCourse === id)?.code ?? `C-${id}`;

  // Recherche et filtre de cours : CÔTÉ NAVIGATEUR, sur la page déjà reçue
  const [q, setQ] = useState("");
  const [course, setCourse] = useState<number | null>(null);
  const rows = useMemo(() => data.views.filter((v) =>
    matches(q, v.enrollmentId, studentName(v.studentId), courseCode(v.courseId))
    && (course === null || v.courseId === course)),
  // eslint-disable-next-line react-hooks/exhaustive-deps
  [data, q, course]);
  const usedCourses = data.courses.filter((c) => data.views.some((v) => v.courseId === c.idCourse) || course === c.idCourse);

  /** Envoie une commande puis relit la vue : la projection est mise à jour juste après (cohérence à terme). */
  async function command(run: () => Promise<unknown>, okText: string) {
    setBusy(true);
    try {
      await run();
      setMsg({ text: okText, ok: true });
      await new Promise((r) => setTimeout(r, 250));
      await reload();
      if (open) await inspect(open.id);
    } catch (err) {
      setMsg({ text: (err as Error).message, ok: false });
    } finally {
      setBusy(false);
    }
  }

  function enroll(e: FormEvent) {
    e.preventDefault();
    command(
      () => api.post(C, { studentId: Number(form.studentId), courseId: Number(form.courseId) }),
      "EnrollStudentCommand acceptée — événement EnrollmentCreatedEvent enregistré.",
    );
  }

  function grade(id: string) {
    const raw = window.prompt("Note sur 20 :");
    if (raw === null || raw.trim() === "") return;
    command(() => api.put(`${C}/${id}/grade`, { grade: Number(raw.replace(",", ".")) }),
      "AssignGradeCommand acceptée.");
  }

  async function inspect(id: string) {
    try {
      const [details, events] = await Promise.all([
        api.get<EnrollmentDetails>(`${Q}/${id}/details`).catch(() => null),
        api.get<EventEntry[]>(`${Q}/${id}/events`).catch(() => [] as EventEntry[]),
      ]);
      setOpen({ id, details, events });
    } catch (err) {
      setMsg({ text: (err as Error).message, ok: false });
    }
  }

  return (
    <section>
      <SectionTitle title="Inscriptions" count={data.views.length}
        lede="Écriture par commandes, lecture par requêtes : chaque changement est un événement conservé dans Axon Server." />
      <form className="slip" onSubmit={enroll}>
        <span className="slip-title">Commande — EnrollStudentCommand</span>
        <label className="field">
          Étudiant
          <select required value={form.studentId} onChange={(e) => setForm({ ...form, studentId: e.target.value })}>
            <option value="">—</option>
            {data.students.map((s) => <option key={s.idStudent} value={s.idStudent}>{s.lastName.toUpperCase()} {s.firstName}</option>)}
          </select>
        </label>
        <label className="field">
          Cours
          <select required value={form.courseId} onChange={(e) => setForm({ ...form, courseId: e.target.value })}>
            <option value="">—</option>
            {data.courses.map((c) => <option key={c.idCourse} value={c.idCourse}>{c.code} · {c.name}</option>)}
          </select>
        </label>
        <button className="ink" type="submit" disabled={busy}>Inscrire</button>
      </form>
      <Notice text={error} />
      {msg && <Notice text={msg.text} ok={msg.ok} />}

      <SearchBar query={q} onQuery={setQ} placeholder="Rechercher un étudiant, un cours, un dossier…"
        shown={rows.length} total={data.views.length} active={q !== "" || course !== null || status !== null}
        onClear={() => { setQ(""); setCourse(null); setStatus(null); }}>
        <FilterGroup label="Statut">
          {STATUSES.map((s) => (
            <Chip key={s.id} on={status === s.id} title={`GET /enrollments/queries?status=${s.id}`}
              onToggle={() => setStatus(status === s.id ? null : s.id)}>{s.label}</Chip>
          ))}
        </FilterGroup>
        {usedCourses.length > 0 && (
          <FilterGroup label="Cours">
            {usedCourses.map((c) => (
              <Chip key={c.idCourse} on={course === c.idCourse}
                onToggle={() => setCourse(course === c.idCourse ? null : c.idCourse)}>{c.code}</Chip>
            ))}
          </FilterGroup>
        )}
      </SearchBar>
      {status && (
        <p className="mono muted" style={{ fontSize: "0.72rem", margin: "-0.4rem 0 0.8rem" }}>
          Requête CQRS : FindAllEnrollmentsQuery(status = {status}) — filtrée par le @QueryHandler
        </p>
      )}

      <table className="ledger">
        <thead><tr><th>Dossier</th><th>Étudiant</th><th>Cours</th><th>Date</th><th>Note</th><th>Statut</th><th>Actions</th></tr></thead>
        <tbody>
          {rows.map((v, i) => (
            <tr key={v.enrollmentId}>
              <td data-line={i + 1} className="mono">
                <button className="quiet" onClick={() => inspect(v.enrollmentId)} title="Ouvrir le dossier"><Mark text={v.enrollmentId} query={q} /></button>
              </td>
              <td><Mark text={studentName(v.studentId)} query={q} /></td>
              <td className="mono"><Mark text={courseCode(v.courseId)} query={q} /></td>
              <td className="mono">{v.enrollmentDate}</td>
              <td className="mono">{v.grade === null ? "—" : `${v.grade}/20`}</td>
              <td><Stamp status={v.status} /></td>
              <td>
                {v.status === "ACTIVE" ? (
                  <div className="actions">
                    <button className="quiet" disabled={busy} onClick={() => grade(v.enrollmentId)}>Noter</button>
                    <button className="quiet" disabled={busy} onClick={() => command(() => api.put(`${C}/${v.enrollmentId}/drop`), "DropEnrollmentCommand acceptée.")}>Abandon</button>
                    <button className="quiet" disabled={busy} onClick={() => command(() => api.put(`${C}/${v.enrollmentId}/withdraw`), "WithdrawEnrollmentCommand acceptée.")}>Retirer</button>
                  </div>
                ) : <span className="muted mono">clos</span>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {!error && data.views.length === 0 && <div className="empty">{status ? "Aucune inscription avec ce statut." : "Aucune inscription dans la projection."}</div>}
      {data.views.length > 0 && rows.length === 0 && <NoMatch />}

      {open && (
        <div className="dossier">
          <div>
            <h3>Dossier {open.id}</h3>
            {open.details ? (
              <dl>
                <dt>Étudiant</dt>
                <dd>{open.details.student.firstName === "INDISPONIBLE"
                  ? <div className="torn">student-service momentanément indisponible — réponse dégradée (fallback).</div>
                  : `${open.details.student.lastName} ${open.details.student.firstName} · ${open.details.student.email}`}</dd>
                <dt>Cours</dt>
                <dd>{open.details.course.code === "INDISPONIBLE"
                  ? <div className="torn">course-service momentanément indisponible — réponse dégradée (fallback).</div>
                  : `${open.details.course.code} · ${open.details.course.name} (${open.details.course.credit} ECTS)`}</dd>
                <dt>Statut</dt>
                <dd><Stamp status={open.details.status} /></dd>
                <dt>Réponse</dt>
                <dd className="mono">{open.details.partial ? "partielle (Resilience4j)" : "complète"}</dd>
              </dl>
            ) : <p className="muted">Détails indisponibles.</p>}
            <p><button className="quiet" onClick={() => setOpen(null)}>Refermer le dossier</button></p>
          </div>
          <div>
            <h3>Journal des événements</h3>
            <ol className="journal">
              {open.events.map((e) => (
                <li key={e.sequenceNumber}>
                  <div className="evt">{EVENT_LABEL[e.type] ?? e.type}</div>
                  <div className="meta">
                    n°{e.sequenceNumber} · {new Date(e.timestamp).toLocaleString("fr-FR")} · {e.type}
                    {"grade" in e.payload ? ` · note ${e.payload.grade}` : ""}
                  </div>
                </li>
              ))}
            </ol>
            <p className="muted" style={{ fontSize: "0.85rem" }}>
              Lu directement dans l'event store : c'est la source de vérité, la table ci-dessus n'en est qu'une projection.
            </p>
          </div>
        </div>
      )}
    </section>
  );
}
