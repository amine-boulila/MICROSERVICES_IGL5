package tn.esprit.studentmanagement.studentservice.dto;

/**
 * Copie LOCALE des champs d'un département, tels que renvoyés par department-service.
 * On ne partage PAS la classe Department de l'autre service : chaque microservice
 * garde son propre modèle (sinon, modifier Department obligerait à redéployer tout le monde).
 * Jackson ignore les champs inconnus : si department-service ajoute un champ, rien ne casse.
 */
public record DepartmentDTO(
        Long idDepartment,
        String name,
        String location,
        String phone,
        String head
) {
}
