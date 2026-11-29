package ca.vinaitsolution.vinamedic.decision.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Surveillance qualitative de l'antibioprophylaxie (EF-28) : période, nombre de chirurgies non annulées, conformité par règle. */
public record ConformiteProphylaxieReponse(LocalDate du, LocalDate au, int chirurgies, List<ConformiteRegleReponse> regles) {
}
