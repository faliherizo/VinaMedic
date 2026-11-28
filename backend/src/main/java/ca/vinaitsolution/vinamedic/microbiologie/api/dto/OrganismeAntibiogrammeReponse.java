package ca.vinaitsolution.vinamedic.microbiologie.api.dto;

import java.util.Map;
import java.util.UUID;

/** Organisme isolé : valeur du catalogue des organismes ; code null et libellés vides si la valeur n'est plus au catalogue. */
public record OrganismeAntibiogrammeReponse(UUID id, String code, Map<String, String> libelles) {
}
