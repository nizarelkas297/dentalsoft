USE dentalsoftdb;

INSERT INTO cabinet (id, nom, adresse, telephone, email)
VALUES (1, 'YOU SMILE', 'Rabat, Maroc', '0500000000', 'contact@yousmile.test');

INSERT INTO role (code, libelle) VALUES
('ADMIN','Administrateur'),('MEDECIN','Médecin'),('SECRETAIRE','Secrétaire');

-- Comptes de démonstration (données fictives). Mots de passe hachés (PBKDF2) :
-- aucun mot de passe en clair dans le dépôt.
INSERT INTO utilisateur (login, password_hash, nom, prenom, specialite) VALUES
('admin','PBKDF2WithHmacSHA256$210000$j+fSjexJU/R0Bnwr4ZD0BA==$IGAdBeYZeyPYz18Q+A7CsjCTiR6zW4MjAnYX7Lhg4IE=','Admin','Fictif',NULL),
('dr.doe','PBKDF2WithHmacSHA256$210000$QDTqt2dGlstfRsDaZq9AqA==$J1Fm0tHPDrvEEPN0Iv2GrZklKR+Lv1LO1sL+bSIxoW0=','Doe','John','Chirurgien dentiste'),
('secretaire1','PBKDF2WithHmacSHA256$210000$aVNXhgq5Y3m0Cm5Q3hlbbA==$akQEEdmMoph/L8oEqMI98jDCjH5CUcHwfJjU7SNFj6U=','Alami','Sara',NULL);

INSERT INTO utilisateur_role VALUES (1,'ADMIN'),(2,'MEDECIN'),(3,'SECRETAIRE');

INSERT INTO acte (libelle, categorie, prix_base) VALUES
('Soin de carie','Soins',400.00),
('Détartrage','Prévention',300.00),
('Extraction','Chirurgie',450.00),
('Traitement canalaire','Endodontie',650.00),
('Blanchiment','Esthétique',900.00);

INSERT INTO medicament (nom, forme) VALUES
('Paracétamol 500 mg','Comprimé'),
('Amoxicilline 1 g','Comprimé'),
('Ibuprofène 400 mg','Comprimé');

INSERT INTO antecedent (libelle, categorie) VALUES
('Diabète','Maladie chronique'),
('Allergie à la pénicilline','Allergie'),
('Hypertension','Maladie chronique');