package ca.vinaitsolution.vinamedic.referentiel.api.dto;

import java.util.Map;

public record ModificationValeurCatalogueDemande(Map<String, String> libelles, Integer ordre) {
}
