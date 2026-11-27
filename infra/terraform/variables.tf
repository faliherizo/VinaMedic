variable "region" {
  type    = string
  default = "ca-central-1"
  validation {
    condition     = var.region == "ca-central-1"
    error_message = "Les renseignements de santé restent au Québec (DV-4.2) : seule ca-central-1 est admise."
  }
}

variable "organisme" {
  type        = string
  description = "Organisme desservi (ex. cisss-cote-nord)"
  validation {
    condition     = can(regex("^[a-z0-9-]{3,30}$", var.organisme))
    error_message = "Minuscules, chiffres et tirets, 3 à 30 caractères."
  }
}

variable "environnement" {
  type = string
  validation {
    condition     = contains(["recette", "production"], var.environnement)
    error_message = "recette ou production."
  }
}

variable "cidr_vpc" {
  type    = string
  default = "10.40.0.0/16"
}

variable "nombre_zones" {
  type    = number
  default = 2
  validation {
    condition     = var.nombre_zones >= 2 && var.nombre_zones <= 3
    error_message = "Deux zones au moins : la disponibilité visée (99,5 %) ne survit pas à la perte d'une zone unique."
  }
}

variable "domaine" {
  type        = string
  description = "Nom d'hôte servi (ex. vinamedic.cisss-cote-nord.example)"
}

variable "certificat_arn" {
  type        = string
  description = "Certificat ACM nominatif du domaine (jamais générique)"
}

variable "image_api" {
  type = string
}

variable "image_web" {
  type = string
}

variable "api" {
  type    = object({ instances = number, vcpu = number, memoire = number })
  default = { instances = 2, vcpu = 2048, memoire = 4096 }
}

variable "web" {
  type    = object({ instances = number, vcpu = number, memoire = number })
  default = { instances = 2, vcpu = 256, memoire = 512 }
}

variable "base" {
  type    = object({ classe = string, stockage_go = number, stockage_max_go = number })
  default = { classe = "db.m7g.large", stockage_go = 50, stockage_max_go = 200 }
}

variable "retention_sauvegardes_jours" {
  type    = number
  default = 35
}

variable "cidr_etablissement" {
  type        = list(string)
  description = "Plages des systèmes sources ou du moteur d'interface autorisées sur le port MLLP (flux F2)"
  default     = []
}

variable "oidc_emetteur" {
  type        = string
  description = "Émetteur des jetons (fournisseur d'identité de l'établissement)"
}

variable "oidc_cles" {
  type        = string
  description = "URL des clés publiques (JWKS) de l'émetteur"
}

variable "limite_connexion_locale" {
  type = number
  # Changement de quart derrière un NAT non déclaré : environ 200 personnes ouvrent une session en 15 minutes, soit ~3 requêtes chacune
  # (politique, session, une erreur de saisie) sur trois fenêtres de 5 min : ~200 requêtes par fenêtre au pic, ~600 si tout le quart
  # se connecte en 5 min. 1000 garde une marge du simple au double tout en restant moitié moins que la limite générale.
  description = "Requêtes permises par adresse et par 5 minutes sur /api/v1/connexion/locale/* (pare-feu applicatif, VM-02b)"
  default     = 1000
  validation {
    condition     = var.limite_connexion_locale >= 10 && var.limite_connexion_locale < 2000
    error_message = "La limite de la connexion locale doit être d'au moins 10 et plus stricte que la limite générale (2000)."
  }
}

variable "cidr_sorties_etablissement" {
  type        = list(string)
  description = "Adresses de sortie (NAT) du personnel de l'établissement, exemptées de la limite propre à la connexion locale"
  default     = []
}
