INSERT INTO patient(nom,prenom,date_naissance,cin) VALUES
('Alaoui','Nora','1994-04-01','DEMO02'),
('Bennani','Adam','1987-06-12','DEMO03'),
('Idrissi','Salma','2002-02-23','DEMO04'),
('Mansouri','Yanis','1998-10-09','DEMO05'),
('Saidi','Inès','1986-03-18','DEMO06');
INSERT INTO dossier_medical(patient_id,medecin_id) VALUES (2,2),(3,2),(4,2),(5,2),(6,2);
INSERT INTO rdv(dossier_id,medecin_id,debut,fin,motif,statut,arrivee_at) VALUES
(2,2,CURRENT_DATE + TIME '09:30:00',CURRENT_DATE + TIME '10:00:00','Consultation','EN_COURS',CURRENT_DATE + TIME '09:20:00'),
(3,2,CURRENT_DATE + TIME '10:00:00',CURRENT_DATE + TIME '10:30:00','Contrôle','ARRIVE',CURRENT_DATE + TIME '09:55:00'),
(4,2,CURRENT_DATE + TIME '11:00:00',CURRENT_DATE + TIME '11:30:00','Consultation','CONFIRME',NULL),
(5,2,CURRENT_DATE + TIME '14:00:00',CURRENT_DATE + TIME '14:30:00','Contrôle','PLANIFIE',NULL);
INSERT INTO consultation(dossier_id,medecin_id,rdv_id,date_consultation) SELECT 2,2,id,debut FROM rdv WHERE dossier_id=2;
