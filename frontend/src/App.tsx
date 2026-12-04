import { useEffect, useState } from "react";
import { API } from "./api";
import Courses from "./pages/Courses";
import Demo from "./pages/Demo";
import Departments from "./pages/Departments";
import Enrollments from "./pages/Enrollments";
import Students from "./pages/Students";
import { ToolsBar } from "./links";

const TABS = [
  { id: "students", label: "Étudiants", el: <Students /> },
  { id: "courses", label: "Cours", el: <Courses /> },
  { id: "departments", label: "Départements", el: <Departments /> },
  { id: "enrollments", label: "Inscriptions", el: <Enrollments /> },
] as const;

// Une route par microservice, interrogée via la passerelle pour l'indicateur d'état.
const SERVICES = [
  { name: "department-service", path: "/departments" },
  { name: "student-service", path: "/students" },
  { name: "course-service", path: "/courses" },
  { name: "enrollment-service", path: "/enrollments/queries" },
];

type Health = "up" | "down" | "pending";

function useServiceHealth() {
  const [health, setHealth] = useState<Record<string, Health>>({});
  useEffect(() => {
    let alive = true;
    const check = () =>
      SERVICES.forEach(async (s) => {
        let state: Health = "down";
        try { state = (await fetch(`${API}${s.path}`)).ok ? "up" : "down"; } catch { /* injoignable */ }
        if (alive) setHealth((h) => ({ ...h, [s.name]: state }));
      });
    check();
    const t = setInterval(check, 15000);
    return () => { alive = false; clearInterval(t); };
  }, []);
  return health;
}

/** La page de démo s'ouvre dans un nouvel onglet, à l'adresse #demo. */
export default function App() {
  const [hash, setHash] = useState(() => window.location.hash);
  useEffect(() => {
    const on = () => setHash(window.location.hash);
    window.addEventListener("hashchange", on);
    return () => window.removeEventListener("hashchange", on);
  }, []);
  return (
    <>
      <ToolsBar />
      {hash === "#demo" ? <Demo /> : <Registry />}
    </>
  );
}

function Registry() {
  const [tab, setTab] = useState<(typeof TABS)[number]["id"]>(
    () => (localStorage.getItem("tab") as never) ?? "students",
  );
  const health = useServiceHealth();
  const current = TABS.find((t) => t.id === tab) ?? TABS[0];

  useEffect(() => {
    try { localStorage.setItem("tab", tab); } catch { /* stockage indisponible */ }
  }, [tab]);

  return (
    <div className="page">
      <header className="masthead">
        <h1>Registre<br />de <em>scolarité</em></h1>
        <div className="folio">
          Faculté des sciences — GL5<br />
          Architecture microservices<br />
          Passerelle : {API.replace(/^https?:\/\//, "")}<br />
          <a className="demo-link" href="#demo" target="_blank" rel="noreferrer">Démo ↗</a>
        </div>
      </header>

      <div className="services" aria-label="État des services">
        {SERVICES.map((s) => (
          <span key={s.name} className={health[s.name] ?? "pending"}>
            {s.name} {health[s.name] === "down" ? "— hors service" : ""}
          </span>
        ))}
      </div>

      <nav className="tabs" role="tablist">
        {TABS.map((t, i) => (
          <button key={t.id} role="tab" aria-selected={t.id === tab} onClick={() => setTab(t.id)}>
            <span className="num">{["I", "II", "III", "IV"][i]}</span>{t.label}
          </button>
        ))}
      </nav>

      <main>{current.el}</main>

      <footer className="colophon">
        React · Vite — API Gateway · Eureka · Config Server · OpenFeign · Resilience4j · Axon (CQRS)
      </footer>
    </div>
  );
}
