-- Exécuté automatiquement au PREMIER démarrage du conteneur (volume vide).
-- Une base par microservice : aucune jointure entre elles,
-- les services communiquent uniquement via leurs API REST.
CREATE DATABASE IF NOT EXISTS department_db;
CREATE DATABASE IF NOT EXISTS student_db;
CREATE DATABASE IF NOT EXISTS course_db;
CREATE DATABASE IF NOT EXISTS enrollment_db;
