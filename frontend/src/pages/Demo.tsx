import { useState, type ReactNode } from "react";
import { API, api, type Course, type EventEntry, type Student } from "../api";
import { Notice } from "../ui";
import ResilienceLive from "./ResilienceLive";

/* =====================================================================
   Carnet de démonstration : un scénario par exigence de l'énoncé.
   Ce qui peut être déclenché depuis le navigateur l'est (bouton « Exécuter ») ;
   le reste est donné sous forme de commandes à copier.
   ===================================================================== */

const LINKS = {
  eureka: "http://localhost:8761",
  zipkin: "http://localhost:9411/zipkin/",
  prometheus: "http://localhost:9090/targets",
  grafana: "http://localhost:3000/d/student-management",
  axon: "http://localhost:8024",
};

function Cmd({ children }: { children: string }) {
  const [copied, setCopied] = useState(false);
  return (
    <div className="cmd">
      <code>{children}</code>
      <button className="quiet" type="button" onClick={() => {
        navigator.clipboard?.writeText(children).then(() => { setCopied(true); setTimeout(() => setCopied(false), 1200); });
      }}>{copied ? "Copié" : "Copier"}</button>
    </div>
  );
}

function Scenario(props: { n: string; title: string; goal: string; children: ReactNode }) {
  return (
    <article className="scenario" id={`s-${props.n}`}>
      <header>
        <span className="scenario-n">{props.n}</span>
        <div>
          <h2>{props.title}</h2>
          <p className="lede">{props.goal}</p>
        </div>
      </header>
      {props.children}
    </article>
  );
}

function Run(props: { label: string; run: () => Promise<ReactNode> }) {
  const [out, setOut] = useState<ReactNode>(null);
  const [busy, setBusy] = useState(false);
  return (
    <div className="run">
      <button className="ink" type="button" disabled={busy} onClick={async () => {
        setBusy(true);
        try { setOut(await props.run()); } catch (e) { setOut(<Notice text={(e as Error).message} />); }
        finally { setBusy(false); }
      }}>{busy ? "En cours…" : props.label}</button>
      {out && <div className="run-out">{out}</div>}
    </div>
  );
}

/* --------------------------- 1. Résilience --------------------------- */
async function burst() {
  const codes = await Promise.all(Array.from({ length: 8 }, () =>
    fetch(`${API}/enrollments/queries`).then((r) => r.status).catch(() => 0)));
  const ok = codes.filter((c) => c === 200).length;
  const limited = codes.filter((c) => c === 429).length;
  return (
    <>
      <div className="tiles">{codes.map((c, i) => <span key={i} className={`tile ${c === 200 ? "ok" : "ko"}`}>{c || "—"}</span>)}</div>
      <p><strong>{ok}</strong> acceptées · <strong>{limited}</strong> refusées (429) — limite : 5 requêtes / seconde.</p>
    </>
  );
}

async function degraded() {
  const views = await api.get<{ enrollmentId: string }[]>("/enrollments/queries");
  if (views.length === 0) return <p className="muted">Aucune inscription : créez-en une au scénario 4.</p>;
  const id = views[0].enrollmentId;
  const t0 = performance.now();
  const d = await api.get<{ partial: boolean; course: { code: string }; student: { firstName: string } }>(`/enrollments/queries/${id}/details`);
  const ms = Math.round(performance.now() - t0);
  return (
    <p>
      Dossier <span className="mono">{id}</span> en <strong>{ms} ms</strong> —{" "}
      {d.partial
        ? <span className="bad">réponse <strong>partielle</strong> : {d.course.code === "INDISPONIBLE" ? "course-service" : "student-service"} indisponible, fallback appliqué.</span>
        : <span className="good">réponse <strong>complète</strong> (tous les services répondent).</span>}
    </p>
  );
}

/* ------------------------- 2. Load balancing ------------------------- */
async function balance() {
  const counts: Record<string, number> = {};
  let unreadable = 0;
  for (let i = 0; i < 10; i++) {
    const r = await fetch(`${API}/courses`);
    const inst = r.headers.get("X-Instance-Id");
    if (inst) counts[inst] = (counts[inst] ?? 0) + 1; else unreadable++;
  }
  const entries = Object.entries(counts).sort();
  return (
    <>
      {entries.map(([inst, n]) => (
        <div key={inst} className="bar">
          <span className="mono">{inst}</span>
          <span className="bar-fill" style={{ width: `${n * 10}%` }} />
          <span className="mono">{n}/10</span>
        </div>
      ))}
      {entries.length === 1 && <p className="muted">Une seule instance répond : lancez la 2e instance (commande ci-dessus).</p>}
      {unreadable > 0 && <p className="bad">En-tête X-Instance-Id illisible : la gateway doit l'exposer (CORS exposed-headers).</p>}
    </>
  );
}

/* ------------------------------ 4. CQRS ------------------------------ */
function CqrsLive() {
  const [students, setStudents] = useState<Student[]>([]);
  const [courses, setCourses] = useState<Course[]>([]);
  const [sid, setSid] = useState("");
  const [cid, setCid] = useState("");
  const [log, setLog] = useState<string[]>([]);
  const [events, setEvents] = useState<EventEntry[]>([]);
  const [current, setCurrent] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);

  const say = (line: string) => setLog((l) => [...l, `${new Date().toLocaleTimeString("fr-FR")}  ${line}`]);
  const loadRefs = async () => {
    setStudents(await api.get<Student[]>("/students"));
    setCourses(await api.get<Course[]>("/courses"));
  };
  const refreshEvents = async (id: string) => setEvents(await api.get<EventEntry[]>(`/enrollments/queries/${id}/events`));

  async function step(fn: () => Promise<void>) {
    setErr(null);
    try { await fn(); } catch (e) { setErr((e as Error).message); say(`✗ ${(e as Error).message}`); }
  }

  return (
    <div className="cqrs-live">
      {students.length === 0 ? (
        <button className="ink" type="button" onClick={() => step(loadRefs)}>Charger étudiants et cours</button>
      ) : (
        <div className="cqrs-row">
          <select value={sid} onChange={(e) => setSid(e.target.value)}>
            <option value="">Étudiant…</option>
            {students.map((s) => <option key={s.idStudent} value={s.idStudent}>{s.lastName} {s.firstName}</option>)}
          </select>
          <select value={cid} onChange={(e) => setCid(e.target.value)}>
            <option value="">Cours…</option>
            {courses.map((c) => <option key={c.idCourse} value={c.idCourse}>{c.code}</option>)}
          </select>
          <button className="quiet" type="button" disabled={!sid || !cid} onClick={() => step(async () => {
            const r = await api.post<{ enrollmentId: string }>("/enrollments/commands", { studentId: Number(sid), courseId: Number(cid) });
            setCurrent(r.enrollmentId);
            say(`EnrollStudentCommand → ${r.enrollmentId}`);
            await new Promise((x) => setTimeout(x, 250));
            await refreshEvents(r.enrollmentId);
          })}>1 · Inscrire</button>
          <button className="quiet" type="button" disabled={!current} onClick={() => step(async () => {
            await api.put(`/enrollments/commands/${current}/grade`, { grade: 14 });
            say(`AssignGradeCommand(14) → ${current}`);
            await refreshEvents(current!);
          })}>2 · Noter 14/20</button>
          <button className="quiet" type="button" disabled={!current} onClick={() => step(async () => {
            await api.put(`/enrollments/commands/${current}/grade`, { grade: 18 });
          })}>3 · Re-noter (doit échouer)</button>
          <button className="quiet" type="button" onClick={() => step(async () => {
            await api.post("/enrollments/admin/replay");
            say("Replay : enrollment_view vidée puis reconstruite depuis l'event store");
          })}>4 · Replay</button>
        </div>
      )}
      <Notice text={err} />
      {log.length > 0 && <pre className="log">{log.join("\n")}</pre>}
      {events.length > 0 && (
        <ol className="journal">
          {events.map((e) => (
            <li key={e.sequenceNumber}>
              <div className="evt">{e.type}</div>
              <div className="meta">n°{e.sequenceNumber} · {new Date(e.timestamp).toLocaleTimeString("fr-FR")} · {JSON.stringify(e.payload)}</div>
            </li>
          ))}
        </ol>
      )}
    </div>
  );
}

/* ============================== Page ============================== */
export default function Demo() {
  return (
    <div className="page demo">
      <header className="masthead">
        <h1>Carnet de <em>démonstration</em></h1>
        <div className="folio">
          DS Architecture des composants — GL5<br />
          Scénarios de l'énoncé<br />
          <a href="./">← Retour au registre</a>
        </div>
      </header>

      {/* défilement sans changer le #hash (#demo sert déjà au routage) */}
      <nav className="toc">
        {[["1", "I · Résilience"], ["2", "II · Équilibrage de charge"], ["3", "III · Observabilité"], ["4", "IV · CQRS & Event Sourcing"]].map(([n, label]) => (
          <a key={n} href={`#s-${n}`} onClick={(e) => {
            e.preventDefault();
            document.getElementById(`s-${n}`)?.scrollIntoView({ behavior: "smooth" });
          }}>{label}</a>
        ))}
      </nav>

      <Scenario n="1" title="Résilience — Resilience4j"
        goal="Retry 3 × 500 ms, circuit breaker, rate limiter 5 req/s, fallback. Les 5 défaillances de l'énoncé.">
        <h3>a. Rate limiter</h3>
        <p>8 requêtes simultanées sur l'API d'enrollment-service : au-delà de 5 par seconde, réponse 429.</p>
        <Run label="Exécuter la rafale" run={burst} />

        <h3>b. Retry et Circuit Breaker — en direct</h3>
        <p>On rend course-service défaillant et on observe, requête par requête, les tentatives du Retry puis l'ouverture du circuit.</p>
        <ResilienceLive />

        <h3>c. Les 5 défaillances de l'énoncé</h3>
        <p>
          Pour chaque ligne : <strong>1.</strong> déclencher la panne, <strong>2.</strong> cliquer sur
          « Vérifier la réponse » (lecture du dossier d'une inscription : enrollment-service appelle
          student-service et course-service), <strong>3.</strong> rétablir. Pendant la panne, la réponse
          reste lisible mais <em>dégradée</em> : le cours est remplacé par une valeur de secours (fallback).
        </p>
        <table className="ledger compact fail-table">
          <thead><tr><th>Défaillance</th><th>Déclencher</th><th>Rétablir</th></tr></thead>
          <tbody>
            <tr><td>1. Service arrêté</td><td>Ctrl + C dans le terminal de course-service</td>
              <td><Cmd>{`cd course-service; mvn spring-boot:run`}</Cmd></td></tr>
            <tr><td>2. Latence &gt; 5 s</td><td><Cmd>{`curl.exe -X POST "http://localhost:8083/chaos/latency?ms=6000"`}</Cmd></td>
              <td><Cmd>{`curl.exe -X POST http://localhost:8083/chaos/reset`}</Cmd></td></tr>
            <tr><td>3. Réponse incorrecte</td><td><Cmd>{`curl.exe -X POST "http://localhost:8083/chaos/corrupt?enabled=true"`}</Cmd></td>
              <td><Cmd>{`curl.exe -X POST http://localhost:8083/chaos/reset`}</Cmd></td></tr>
            <tr><td>4. URL mal configurée</td>
              <td>Relancer enrollment-service avec <Cmd>{`mvn spring-boot:run "-Dspring-boot.run.arguments=--spring.cloud.openfeign.client.config.course-service.url=http://localhost:9999"`}</Cmd></td>
              <td>Relancer sans l'option : <Cmd>{`cd enrollment-service; mvn spring-boot:run`}</Cmd></td></tr>
            <tr><td>5. Base inaccessible</td><td><Cmd>{`docker exec mysql mysql -uroot -proot -e "RENAME TABLE course_db.course TO course_db.course_hors_service;"`}</Cmd></td>
              <td><Cmd>{`docker exec mysql mysql -uroot -proot -e "RENAME TABLE course_db.course_hors_service TO course_db.course;"`}</Cmd></td></tr>
          </tbody>
        </table>
        <Run label="Vérifier la réponse" run={degraded} />
        <p className="muted">Après quelques échecs, le circuit passe OPEN : la réponse devient immédiate. Voir l'état sur Grafana (scénario III).</p>
      </Scenario>

      <Scenario n="2" title="Équilibrage de charge — Spring Cloud LoadBalancer"
        goal="Deux instances de course-service derrière le même nom Eureka ; la gateway répartit les appels (round-robin).">
        <p>Lancer la seconde instance :</p>
        <Cmd>{`cd course-service; mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8093"`}</Cmd>
        <p>Vérifier sur <a href={LINKS.eureka} target="_blank" rel="noreferrer">Eureka</a> : COURSE-SERVICE (2). Puis :</p>
        <Run label="Envoyer 10 requêtes" run={balance} />
      </Scenario>

      <Scenario n="3" title="Observabilité — Zipkin, Prometheus, Grafana"
        goal="Suivre une requête à travers les services et surveiller l'état du système dans le temps.">
        <ol className="steps">
          <li>Générer une requête traversant 4 services : <Run label="Appeler /details" run={degraded} /></li>
          <li><a href={LINKS.zipkin} target="_blank" rel="noreferrer">Zipkin</a> : service <span className="mono">api-gateway</span> → « Run query » → gateway → enrollment → student + course.</li>
          <li><a href={LINKS.prometheus} target="_blank" rel="noreferrer">Prometheus</a> : toutes les instances <span className="mono">UP</span>, découvertes via Eureka.</li>
          <li><a href={LINKS.grafana} target="_blank" rel="noreferrer">Grafana</a> (admin / admin) : requêtes/s, latence p95, état des circuit breakers, retries, rate limiter.</li>
        </ol>
      </Scenario>

      <Scenario n="4" title="CQRS & Event Sourcing — Axon"
        goal="Écriture par commandes, lecture par requêtes ; chaque changement est un événement conservé dans Axon Server.">
        <p>Jouer le cycle complet ; le journal ci-dessous est lu dans l'event store, pas dans la table MySQL.</p>
        <CqrsLive />
        <p className="muted">Événements stockés : <a href={LINKS.axon} target="_blank" rel="noreferrer">Axon Server</a>.
          Une réinscription au même cours est refusée (409) : l'identifiant <span className="mono">student-X-course-Y</span> rend l'unicité garantie par l'event store.</p>
      </Scenario>

      <footer className="colophon">Fiches détaillées : docs/demo-resilience.md · demo-load-balancing.md · demo-observability.md · demo-cqrs.md</footer>
    </div>
  );
}
