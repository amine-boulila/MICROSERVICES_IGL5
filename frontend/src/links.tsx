/** Interfaces d'administration et de supervision, regroupées en tête de chaque page. */
export const LINKS = {
  eureka: "http://localhost:8761",
  config: "http://localhost:8888/api-gateway/default",
  gateway: "http://localhost:8080/actuator/gateway/routes",
  swagger: "http://localhost:8081/swagger-ui.html",
  zipkin: "http://localhost:9411/zipkin/",
  prometheus: "http://localhost:9090/targets",
  grafana: "http://localhost:3000/d/student-management",
  axon: "http://localhost:8024",
  sonar: "http://localhost:9000/dashboard?id=department-service",
};

const GROUPS: { title: string; items: [string, string][] }[] = [
  { title: "Infrastructure", items: [["Eureka", LINKS.eureka], ["Config Server", LINKS.config], ["Gateway (routes)", LINKS.gateway], ["Swagger", LINKS.swagger]] },
  { title: "Observabilité", items: [["Zipkin", LINKS.zipkin], ["Prometheus", LINKS.prometheus], ["Grafana", LINKS.grafana]] },
  { title: "CQRS & qualité", items: [["Axon Server", LINKS.axon], ["SonarQube", LINKS.sonar]] },
];

export function ToolsBar() {
  return (
    <nav className="tools-bar" aria-label="Outils de supervision">
      {GROUPS.map((g) => (
        <span key={g.title} className="tools-group">
          <span className="tools-title">{g.title}</span>
          {g.items.map(([label, href]) => (
            <a key={label} href={href} target="_blank" rel="noreferrer">{label} ↗</a>
          ))}
        </span>
      ))}
    </nav>
  );
}
