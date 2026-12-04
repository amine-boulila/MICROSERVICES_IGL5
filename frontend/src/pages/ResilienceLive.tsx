import { useEffect, useRef, useState } from "react";
import { API, api } from "../api";
import { Notice } from "../ui";

/* =====================================================================
   Retry + Circuit Breaker en direct (circuit « courseService » d'enrollment-service).
   - panne simulée : /api/chaos/** → course-service (réponses corrompues)
   - état et événements Resilience4j : /api/resilience/** → actuator d'enrollment-service
   Routes de démonstration exposées par la gateway (lecture seule pour l'actuator).
   ===================================================================== */

type CbState = "CLOSED" | "OPEN" | "HALF_OPEN" | string;
type Cb = { state: CbState; failureRate: string; bufferedCalls: number; failedCalls: number; notPermittedCalls: number };
type REvent = { type: string; creationTime: string; errorMessage: string | null };
type CbEvent = { type: string; creationTime: string; stateTransition: string | null };
type Row = { n: number; ms: number; attempts: number; partial: boolean; after: CbState; note: string };

/** "2026-12-04T20:58:43.2169257+01:00[Africa/Lagos]" → ms (le suffixe de zone n'est pas lisible par Date). */
const ts = (s: string) => Date.parse(s.replace(/\[.*\]$/, "").replace(/(\.\d{3})\d+/, "$1"));

const STATE_LABEL: Record<string, string> = { CLOSED: "Fermé", OPEN: "Ouvert", HALF_OPEN: "Semi-ouvert" };

export default function ResilienceLive() {
  const [cb, setCb] = useState<Cb | null>(null);
  const [transitions, setTransitions] = useState<CbEvent[]>([]);
  const [chaos, setChaos] = useState<boolean | null>(null);
  const [rows, setRows] = useState<Row[]>([]);
  const [busy, setBusy] = useState(false);
  const [err, setErr] = useState<string | null>(null);
  const enrollmentId = useRef<string | null>(null);

  async function refresh() {
    try {
      const all = await api.get<{ circuitBreakers: Record<string, Cb> }>("/resilience/circuitbreakers");
      setCb(all.circuitBreakers.courseService ?? null);
      const ev = await api.get<{ circuitBreakerEvents: CbEvent[] }>("/resilience/circuitbreakerevents/courseService");
      setTransitions(ev.circuitBreakerEvents.filter((e) => e.type === "STATE_TRANSITION").slice(-6));
      const c = await api.get<{ corruptResponses: boolean; latencyMs: number }>("/chaos");
      setChaos(c.corruptResponses || c.latencyMs > 0);
    } catch (e) {
      setErr((e as Error).message);
    }
  }

  // état du circuit rafraîchi chaque seconde pendant la démo
  useEffect(() => {
    refresh();
    const t = setInterval(refresh, 1000);
    return () => clearInterval(t);
  }, []);

  async function toggleChaos(on: boolean) {
    setErr(null);
    try {
      await api.post(on ? "/chaos/corrupt?enabled=true" : "/chaos/reset");
      await refresh();
    } catch (e) { setErr((e as Error).message); }
  }

  async function sendRequest() {
    setBusy(true);
    setErr(null);
    try {
      if (!enrollmentId.current) {
        const views = await api.get<{ enrollmentId: string }[]>("/enrollments/queries");
        if (views.length === 0) throw new Error("Aucune inscription : créez-en une (scénario IV).");
        enrollmentId.current = views[0].enrollmentId;
      }
      const t0 = Date.now();
      const res = await fetch(`${API}/enrollments/queries/${enrollmentId.current}/details`);
      const ms = Date.now() - t0;
      const body = res.ok ? await res.json() : null;

      // Tentatives réelles déduites des événements Retry émis pendant cette requête
      const ev = await api.get<{ retryEvents: REvent[] }>("/resilience/retryevents/courseService");
      const mine = ev.retryEvents.filter((e) => ts(e.creationTime) >= t0 - 50);
      const retries = mine.filter((e) => e.type === "RETRY").length;
      const last = mine[mine.length - 1];
      const notPermitted = !!last?.errorMessage?.includes("CallNotPermittedException");
      const attempts = retries + (notPermitted ? 0 : 1);

      const all = await api.get<{ circuitBreakers: Record<string, Cb> }>("/resilience/circuitbreakers");
      const after = all.circuitBreakers.courseService?.state ?? "?";
      setCb(all.circuitBreakers.courseService ?? null);

      const note = notPermitted && retries === 0
        ? "circuit ouvert : course-service n'est même pas appelé"
        : notPermitted
        ? `${attempts} appel(s) en échec, puis le circuit s'ouvre : tentative suivante refusée, fallback`
        : retries > 0 && body?.partial ? `${retries} nouvelle(s) tentative(s) puis fallback`
        : retries > 0 ? `réussi après ${retries} nouvelle(s) tentative(s)`
        : body?.partial ? "fallback" : "réponse complète";
      setRows((r) => [...r, { n: r.length + 1, ms, attempts, partial: !!body?.partial, after, note }]);
    } catch (e) {
      setErr((e as Error).message);
    } finally {
      setBusy(false);
    }
  }

  const state = cb?.state ?? "…";
  return (
    <div className="res-live">
      <div className="res-panel">
        <div>
          <span className="filter-label">Circuit courseService</span>
          <div className={`breaker ${String(state).toLowerCase()}`}>{STATE_LABEL[state] ?? state} <span className="mono">{state}</span></div>
          {cb && (
            <div className="mono muted res-stats">
              taux d'échec {cb.failureRate} · appels en mémoire {cb.bufferedCalls}/10 · échecs {cb.failedCalls} · refusés {cb.notPermittedCalls}
            </div>
          )}
        </div>
        <div>
          <span className="filter-label">course-service</span>
          <div className={`svc ${chaos ? "down" : "up"}`}>{chaos === null ? "…" : chaos ? "En panne (réponses corrompues)" : "Normal"}</div>
        </div>
      </div>

      <div className="cqrs-row">
        <button className="quiet" type="button" disabled={chaos === true} onClick={() => toggleChaos(true)}>1 · Provoquer la panne</button>
        <button className="ink" type="button" disabled={busy} onClick={sendRequest}>{busy ? "Requête en cours…" : "2 · Envoyer une requête"}</button>
        <button className="quiet" type="button" disabled={chaos === false} onClick={() => toggleChaos(false)}>3 · Rétablir le service</button>
        {rows.length > 0 && <button className="quiet" type="button" onClick={() => setRows([])}>Effacer le relevé</button>}
      </div>
      <Notice text={err} />

      {rows.length > 0 && (
        <table className="ledger compact res-table">
          <thead><tr><th>N°</th><th>Durée</th><th>Appels à course-service</th><th>Réponse</th><th>Circuit après</th><th>Lecture</th></tr></thead>
          <tbody>
            {rows.map((r) => (
              <tr key={r.n}>
                <td className="mono">{r.n}</td>
                <td className="mono">{r.ms} ms</td>
                <td><span className="attempts">{Array.from({ length: 3 }, (_, i) => <i key={i} className={i < r.attempts ? "on" : ""} />)}</span> <span className="mono">{r.attempts}</span></td>
                <td>{r.partial ? <span className="bad">dégradée</span> : <span className="good">complète</span>}</td>
                <td className="mono">{r.after}</td>
                <td className="muted">{r.note}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}

      {transitions.length > 0 && (
        <p className="mono muted res-transitions">
          Transitions : {transitions.map((t) => `${new Date(ts(t.creationTime)).toLocaleTimeString("fr-FR")} ${t.stateTransition?.replace(/_TO_/, " → ")}`).join("  ·  ")}
        </p>
      )}

      <details className="res-help">
        <summary>Déroulé conseillé</summary>
        <ol className="steps">
          <li>Panne, puis <strong>1re requête</strong> : 3 appels (retry 3 × 500 ms) puis fallback — durée ≈ 1 s.</li>
          <li><strong>2e requête</strong> : le seuil (5 appels, 50 % d'échecs) est atteint, le circuit passe <strong>Ouvert</strong>.</li>
          <li><strong>3e requête</strong> : <strong>0 appel</strong>, réponse immédiate — le circuit protège course-service.</li>
          <li>Rétablir : après 10 s le circuit passe <strong>Semi-ouvert</strong> ; 3 requêtes réussies le referment.</li>
        </ol>
      </details>
    </div>
  );
}
