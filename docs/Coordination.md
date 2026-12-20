# Coordination proposée

| Membre | Périmètre | Poids proposé | Dépendance et preuve attendue |
|---|---|---:|---|
| Yassine Elouadrassi | M1, comptes, patients et coordination du socle | 25 % | Création transactionnelle de la fiche et du dossier, contrôle des rôles |
| El Kas Mohammed Nizar | M2, agenda et intégration | 25 % | Deux réservations concurrentes, ordre d’arrivée et simulation globale |
| Mehdi EL MOUDDEN | M3, soins et documents | 30 % | Clôture, prix figé et émission de documents conformes |
| Walid Rguibi | M4, facturation et pilotage | 20 % | Paiement partiel, reçu, reste et charges |

Les poids servent à planifier. Pour calculer l’avancement, attribuer à chaque tâche un poids et une fraction validée sur preuve, puis additionner les produits. Les résultats de tests ne mesurent pas la contribution personnelle. Chacun relit, teste, adapte et présente ce qu’il maîtrise. Consigner les contributions et l’assistance effectivement utilisées selon les consignes du cours.

## Ordre d’intégration

1. Sauvegarder les travaux locaux. Vérifier la branche distante de départ. L’archive fournie repose sur fix/patient-modifier-selection, commit f4f5e75, avec des fichiers modifiés et non suivis. Vérifier les différences avec la branche commune actuelle.
2. Le coordinateur propose le socle commun une seule fois sur br-test. Si elle n’existe pas, la créer depuis la base convenue. Ne pas remplacer une branche existante. Le socle seul permet l’authentification et le profil.
3. Chaque membre part du même commit du socle sur br-test et ajoute uniquement son dossier A_COPIER. Il lance les tests puis ouvre sa demande de fusion vers br-test.
4. L’intégrateur contrôle les changements et lance le parcours complet. Après validation, ouvrir une demande de fusion de br-test vers master ou vers la branche principale réellement configurée.

## Journal à compléter après les échanges réels

| Module | Branche proposée | Commit / PR | Relecteur | Décision, conflit et correction |
|---|---|---|---|---|
| M1 | feature/m1-patients | À renseigner | — | — |
| M2 | feature/m2-agenda | À renseigner | — | — |
| M3 | feature/m3-soins | À renseigner | — | — |
| M4 | feature/m4-caisse | À renseigner | — | — |

Priorités pour la séance • confirmer les droits de caisse avec le professeur, valider MySQL et la version de Java de la salle, imprimer une pièce fictive et vérifier une fusion réelle sur une branche de test.
