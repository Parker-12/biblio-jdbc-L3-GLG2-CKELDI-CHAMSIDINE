package sn.isi.biblio.service;

import sn.isi.biblio.exception.BusinessRuleException;

/** Contrôles de saisie communs aux services : les messages sont affichés tels quels à l'utilisateur. */
final class Validation {

    private Validation() {
    }

    static String required(String value, String label, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new BusinessRuleException(label + " est obligatoire.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new BusinessRuleException(label + " ne doit pas dépasser " + maxLength + " caractères.");
        }
        return trimmed;
    }

    static String optional(String value, String label, int maxLength) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return required(value, label, maxLength);
    }
}
