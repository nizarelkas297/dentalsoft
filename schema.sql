-- DentalSoft : modele unifie d'apres le PDF, pages 20-24, avec arbitrages documentes.
-- Cible : MySQL 8.0.16+ (CHECK appliques), InnoDB, utf8mb4.
-- CREATION DE REFERENCE, PAS UNE MIGRATION DES SIX TABLES EXISTANTES.
-- Toutes les tables sont qualifiees : aucune ecriture dans dentalsoft.
-- Executer sans option --force et arreter a la premiere erreur.
-- Pas de IF NOT EXISTS : une base deja presente doit provoquer un arret.
-- Ne pas reexecuter sur une installation partielle sans inspection.
CREATE DATABASE `dentalsoft_equipe4` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE dentalsoft_equipe4;

-- cabinet : Proposition : id=1 impose au plus un cabinet ; initialiser la ligne dans le service.
CREATE TABLE `dentalsoft_equipe4`.`cabinet` (
  id BIGINT NOT NULL PRIMARY KEY,
  nom VARCHAR(120) NOT NULL,
  adresse VARCHAR(255),
  telephone VARCHAR(30),
  email VARCHAR(150),
  logo_path VARCHAR(255),
  CONSTRAINT ck_cabinet_unique CHECK (id = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- utilisateur
CREATE TABLE `dentalsoft_equipe4`.`utilisateur` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  login VARCHAR(80) NOT NULL UNIQUE,
  password_hash VARCHAR(512) NOT NULL,
  nom VARCHAR(100) NOT NULL,
  prenom VARCHAR(100) NOT NULL,
  email VARCHAR(150),
  telephone VARCHAR(30),
  adresse VARCHAR(255),
  specialite VARCHAR(100),
  actif BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- role : ADMINISTRATEUR ajoute pour couvrir BF-04 a BF-07 ; omission du dictionnaire p.21.
CREATE TABLE `dentalsoft_equipe4`.`role` (
  code VARCHAR(20) NOT NULL PRIMARY KEY,
  libelle VARCHAR(50) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- utilisateur_role
CREATE TABLE `dentalsoft_equipe4`.`utilisateur_role` (
  utilisateur_id BIGINT NOT NULL,
  role_code VARCHAR(20) NOT NULL,
  CONSTRAINT fk_utilisateur_role_utilisateur_id FOREIGN KEY (`utilisateur_id`) REFERENCES `dentalsoft_equipe4`.`utilisateur` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_utilisateur_role_role_code FOREIGN KEY (`role_code`) REFERENCES `dentalsoft_equipe4`.`role` (`code`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  PRIMARY KEY (utilisateur_id, role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- patient
CREATE TABLE `dentalsoft_equipe4`.`patient` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(100) NOT NULL,
  prenom VARCHAR(100) NOT NULL,
  date_naissance DATE NOT NULL,
  sexe VARCHAR(20),
  cin VARCHAR(30) UNIQUE,
  passeport VARCHAR(30) UNIQUE,
  email VARCHAR(150),
  telephone VARCHAR(30),
  adresse VARCHAR(255),
  assurance VARCHAR(80),
  archive BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_patient_nom (nom, prenom),
  INDEX idx_patient_telephone (telephone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- dossier_medical : Correction proposee : pas de UNIQUE sur medecin_id, contrairement a p.22 ; un medecin suit plusieurs dossiers.
CREATE TABLE `dentalsoft_equipe4`.`dossier_medical` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  patient_id BIGINT NOT NULL UNIQUE,
  date_creation DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  medecin_id BIGINT NOT NULL,
  CONSTRAINT fk_dossier_medical_patient_id FOREIGN KEY (`patient_id`) REFERENCES `dentalsoft_equipe4`.`patient` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_dossier_medical_medecin_id FOREIGN KEY (`medecin_id`) REFERENCES `dentalsoft_equipe4`.`utilisateur` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- antecedent
CREATE TABLE `dentalsoft_equipe4`.`antecedent` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  libelle VARCHAR(150) NOT NULL,
  categorie VARCHAR(60) NOT NULL,
  actif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- dossier_antecedent
CREATE TABLE `dentalsoft_equipe4`.`dossier_antecedent` (
  dossier_id BIGINT NOT NULL,
  antecedent_id BIGINT NOT NULL,
  niveau_risque VARCHAR(20),
  commentaire TEXT,
  actif BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT fk_dossier_antecedent_dossier_id FOREIGN KEY (`dossier_id`) REFERENCES `dentalsoft_equipe4`.`dossier_medical` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_dossier_antecedent_antecedent_id FOREIGN KEY (`antecedent_id`) REFERENCES `dentalsoft_equipe4`.`antecedent` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  PRIMARY KEY (dossier_id, antecedent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- acte
CREATE TABLE `dentalsoft_equipe4`.`acte` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  libelle VARCHAR(150) NOT NULL,
  categorie VARCHAR(60),
  prix_base DECIMAL(12,2) NOT NULL,
  actif BOOLEAN NOT NULL DEFAULT TRUE,
  CONSTRAINT ck_acte_prix CHECK (prix_base >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- rdv : Liste complete des statuts proposee ; ARRIVE et EN_COURS sont explicites dans CA-19. Chevauchements controles par service transactionnel.
CREATE TABLE `dentalsoft_equipe4`.`rdv` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  dossier_id BIGINT NOT NULL,
  medecin_id BIGINT NOT NULL,
  debut DATETIME NOT NULL,
  fin DATETIME NOT NULL,
  motif VARCHAR(255),
  statut VARCHAR(20) NOT NULL DEFAULT 'PLANIFIE',
  arrivee_at DATETIME,
  CONSTRAINT fk_rdv_dossier_id FOREIGN KEY (`dossier_id`) REFERENCES `dentalsoft_equipe4`.`dossier_medical` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_rdv_medecin_id FOREIGN KEY (`medecin_id`) REFERENCES `dentalsoft_equipe4`.`utilisateur` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_rdv_statut CHECK (statut IN ('PLANIFIE','CONFIRME','ARRIVE','EN_COURS','RECU','ABSENT','ANNULE')),
  CONSTRAINT ck_rdv_dates CHECK (fin > debut),
  INDEX idx_rdv_agenda (medecin_id, debut, fin),
  INDEX idx_rdv_attente (statut, arrivee_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- indisponibilite
CREATE TABLE `dentalsoft_equipe4`.`indisponibilite` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  medecin_id BIGINT NOT NULL,
  debut DATETIME NOT NULL,
  fin DATETIME NOT NULL,
  motif VARCHAR(150),
  CONSTRAINT fk_indisponibilite_medecin_id FOREIGN KEY (`medecin_id`) REFERENCES `dentalsoft_equipe4`.`utilisateur` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_indisponibilite_dates CHECK (fin > debut),
  INDEX idx_indisponibilite_agenda (medecin_id, debut, fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- consultation : Service : si rdv_id renseigne, verifier meme dossier et meme medecin que le RDV.
CREATE TABLE `dentalsoft_equipe4`.`consultation` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  dossier_id BIGINT NOT NULL,
  medecin_id BIGINT NOT NULL,
  rdv_id BIGINT UNIQUE,
  date_consultation DATETIME NOT NULL,
  observation TEXT,
  statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
  CONSTRAINT fk_consultation_dossier_id FOREIGN KEY (`dossier_id`) REFERENCES `dentalsoft_equipe4`.`dossier_medical` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_consultation_medecin_id FOREIGN KEY (`medecin_id`) REFERENCES `dentalsoft_equipe4`.`utilisateur` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_consultation_rdv_id FOREIGN KEY (`rdv_id`) REFERENCES `dentalsoft_equipe4`.`rdv` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_consultation_statut CHECK (statut IN ('BROUILLON','VALIDEE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- intervention
CREATE TABLE `dentalsoft_equipe4`.`intervention` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  consultation_id BIGINT NOT NULL,
  acte_id BIGINT NOT NULL,
  libelle_acte_snapshot VARCHAR(150) NOT NULL,
  dent VARCHAR(10),
  quantite INT NOT NULL,
  prix_unitaire DECIMAL(12,2) NOT NULL,
  CONSTRAINT fk_intervention_consultation_id FOREIGN KEY (`consultation_id`) REFERENCES `dentalsoft_equipe4`.`consultation` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_intervention_acte_id FOREIGN KEY (`acte_id`) REFERENCES `dentalsoft_equipe4`.`acte` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_intervention_quantite CHECK (quantite > 0),
  CONSTRAINT ck_intervention_prix CHECK (prix_unitaire >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- medicament
CREATE TABLE `dentalsoft_equipe4`.`medicament` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  nom VARCHAR(150) NOT NULL,
  forme VARCHAR(80),
  actif BOOLEAN NOT NULL DEFAULT TRUE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ordonnance : Renforcement propose : date emission aussi controlee par CHECK ; au moins une prescription a verifier dans le service.
CREATE TABLE `dentalsoft_equipe4`.`ordonnance` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  consultation_id BIGINT NOT NULL,
  date_emission DATETIME,
  statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
  CONSTRAINT fk_ordonnance_consultation_id FOREIGN KEY (`consultation_id`) REFERENCES `dentalsoft_equipe4`.`consultation` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_ordonnance_statut CHECK (statut IN ('BROUILLON','EMISE')),
  CONSTRAINT ck_ordonnance_emission CHECK (statut <> 'EMISE' OR date_emission IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- prescription
CREATE TABLE `dentalsoft_equipe4`.`prescription` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  ordonnance_id BIGINT NOT NULL,
  medicament_id BIGINT NOT NULL,
  nom_medicament_snapshot VARCHAR(150) NOT NULL,
  quantite INT NOT NULL,
  frequence VARCHAR(150) NOT NULL,
  duree_jours INT NOT NULL,
  CONSTRAINT fk_prescription_ordonnance_id FOREIGN KEY (`ordonnance_id`) REFERENCES `dentalsoft_equipe4`.`ordonnance` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_prescription_medicament_id FOREIGN KEY (`medicament_id`) REFERENCES `dentalsoft_equipe4`.`medicament` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_prescription_quantite CHECK (quantite > 0),
  CONSTRAINT ck_prescription_duree CHECK (duree_jours > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- certificat : Renforcement propose : date emission aussi controlee par CHECK.
CREATE TABLE `dentalsoft_equipe4`.`certificat` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  consultation_id BIGINT NOT NULL,
  date_debut DATE NOT NULL,
  date_fin DATE NOT NULL,
  motif TEXT,
  date_emission DATETIME,
  statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
  CONSTRAINT fk_certificat_consultation_id FOREIGN KEY (`consultation_id`) REFERENCES `dentalsoft_equipe4`.`consultation` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_certificat_dates CHECK (date_fin >= date_debut),
  CONSTRAINT ck_certificat_statut CHECK (statut IN ('BROUILLON','EMIS')),
  CONSTRAINT ck_certificat_emission CHECK (statut <> 'EMIS' OR date_emission IS NOT NULL)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- facture : Unicite consultation conforme RG-09 ; renforcement CHECK validation et motif. Service : figer total et interventions, interdire annulation si paiement.
CREATE TABLE `dentalsoft_equipe4`.`facture` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  consultation_id BIGINT NOT NULL UNIQUE,
  numero VARCHAR(40) NOT NULL UNIQUE,
  date_facture DATETIME NOT NULL,
  total DECIMAL(12,2) NOT NULL,
  statut VARCHAR(20) NOT NULL DEFAULT 'BROUILLON',
  motif_annulation VARCHAR(255),
  CONSTRAINT fk_facture_consultation_id FOREIGN KEY (`consultation_id`) REFERENCES `dentalsoft_equipe4`.`consultation` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_facture_total CHECK (total >= 0),
  CONSTRAINT ck_facture_statut CHECK (statut IN ('BROUILLON','VALIDEE','ANNULEE')),
  CONSTRAINT ck_facture_validation CHECK (statut <> 'VALIDEE' OR total > 0),
  CONSTRAINT ck_facture_annulation CHECK (statut <> 'ANNULEE' OR (motif_annulation IS NOT NULL AND CHAR_LENGTH(TRIM(motif_annulation)) > 0))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- paiement : Modes proposes dans p.24 a valider ; NOT NULL ajoute sur mode. Reference fournie par client et reutilisee lors des retries.
CREATE TABLE `dentalsoft_equipe4`.`paiement` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  facture_id BIGINT NOT NULL,
  auteur_id BIGINT NOT NULL,
  reference CHAR(36) NOT NULL UNIQUE,
  date_paiement DATETIME NOT NULL,
  montant DECIMAL(12,2) NOT NULL,
  mode VARCHAR(20) NOT NULL,
  CONSTRAINT fk_paiement_facture_id FOREIGN KEY (`facture_id`) REFERENCES `dentalsoft_equipe4`.`facture` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT fk_paiement_auteur_id FOREIGN KEY (`auteur_id`) REFERENCES `dentalsoft_equipe4`.`utilisateur` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_paiement_montant CHECK (montant > 0),
  CONSTRAINT ck_paiement_mode CHECK (mode IN ('ESPECES','CARTE','CHEQUE','VIREMENT','AUTRE')),
  INDEX idx_paiement_date (date_paiement)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- charge
CREATE TABLE `dentalsoft_equipe4`.`charge` (
  id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
  auteur_id BIGINT NOT NULL,
  titre VARCHAR(150) NOT NULL,
  description VARCHAR(255),
  montant DECIMAL(12,2) NOT NULL,
  date_charge DATETIME NOT NULL,
  CONSTRAINT fk_charge_auteur_id FOREIGN KEY (`auteur_id`) REFERENCES `dentalsoft_equipe4`.`utilisateur` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT ck_charge_montant CHECK (montant > 0),
  INDEX idx_charge_date (date_charge)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Referentiel uniquement ; les comptes fictifs sont ajoutes en fin de script.
INSERT INTO `dentalsoft_equipe4`.`role` (code, libelle) VALUES
('ADMINISTRATEUR', 'Administrateur'), ('MEDECIN', 'Medecin'), ('SECRETAIRE', 'Secretaire');

-- Vues proposees : calculs, sans nouvelle table metier.
CREATE VIEW `dentalsoft_equipe4`.`v_situation_facture` AS
SELECT f.id AS facture_id, f.numero, c.dossier_id, f.statut, f.total,
       COALESCE(p.paye,0) AS total_paye,
       CASE WHEN f.statut='VALIDEE' THEN f.total-COALESCE(p.paye,0) ELSE 0 END AS reste_exigible,
       CASE WHEN f.statut<>'VALIDEE' THEN f.statut
            WHEN COALESCE(p.paye,0)=0 THEN 'IMPAYEE'
            WHEN COALESCE(p.paye,0)<f.total THEN 'PARTIELLE'
            ELSE 'PAYEE' END AS etat_paiement
FROM `dentalsoft_equipe4`.`facture` f
JOIN `dentalsoft_equipe4`.`consultation` c ON c.id=f.consultation_id
LEFT JOIN (SELECT facture_id, SUM(montant) AS paye
           FROM `dentalsoft_equipe4`.`paiement` GROUP BY facture_id) p ON p.facture_id=f.id;

CREATE VIEW `dentalsoft_equipe4`.`v_situation_patient` AS
SELECT p.id AS patient_id, d.id AS dossier_id,
       COALESCE(SUM(CASE WHEN s.statut='VALIDEE' THEN s.total ELSE 0 END),0) AS total_facture,
       COALESCE(SUM(s.total_paye),0) AS total_paye,
       COALESCE(SUM(s.reste_exigible),0) AS reste_exigible
FROM `dentalsoft_equipe4`.`patient` p
LEFT JOIN `dentalsoft_equipe4`.`dossier_medical` d ON d.patient_id=p.id
LEFT JOIN `dentalsoft_equipe4`.`v_situation_facture` s ON s.dossier_id=d.id
GROUP BY p.id, d.id;

INSERT INTO cabinet(id,nom) VALUES (1,'Cabinet Démo');
INSERT INTO utilisateur(login,password_hash,nom,prenom) VALUES
('admin','0wHUQx8lO4p3BRDIaIE9ow==:hbQFkDivN1CHiCNI07rn0HQabuaxHVHNhFhWpCYcIl0=','Test','admin'),
('medecin','1N8MHXUX7dsBGL+vIYD0Dg==:yezkUr7vk/PFq7xNt3/shqNWA58hX+6CnNJZilaMw/U=','Test','medecin'),
('accueil','TS/VgcLQlSR3H/ocy9Rbnw==:hYuOxf85fQBBSPVxgrAtwGXvPKS4dGVz/SrLqxH4lRE=','Test','accueil');
INSERT INTO utilisateur_role VALUES (1,'ADMINISTRATEUR'),(2,'MEDECIN'),(3,'SECRETAIRE');
INSERT INTO patient(nom,prenom,date_naissance,cin) VALUES ('Exemple','Lina','2001-05-06','TEST001');
INSERT INTO dossier_medical(patient_id,medecin_id) VALUES (1,2);
INSERT INTO antecedent(libelle,categorie) VALUES ('Exemple A','Démonstration');
INSERT INTO acte(libelle,categorie,prix_base) VALUES ('Consultation','Examen',200.00),('Détartrage','Soins',350.00);
INSERT INTO medicament(nom,forme) VALUES ('Produit fictif A','Démo');
INSERT INTO consultation(dossier_id,medecin_id,date_consultation,observation,statut) VALUES (1,2,CURRENT_TIMESTAMP,'Exemple fictif','VALIDEE');
INSERT INTO intervention(consultation_id,acte_id,libelle_acte_snapshot,quantite,prix_unitaire) VALUES (1,1,'Consultation',1,200);
