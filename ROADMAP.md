# Roadmap Digestly

Créée le 2026-12-05. Taille : **S** (petit), **M** (moyen), **L** (gros chantier).
Les constats viennent d'une lecture du code ; rien n'a été testé sur appareil.

## Lot 1 : bugs et corrections rapides

- [ ] **Écran de lancement sombre en mode clair** (S, problème récurrent)
  - **Correctif et test de garde** (`SplashThemeGuardTest`) commités le 2026-12-05 ; vérification sur appareil à faire.
  - Le correctif est dans `ui/theme/ThemeHost.kt` : `applyThemeMode` transmet le thème à `AppCompatDelegate` et à `UiModeManager`.
  - À faire : tester (téléphone en sombre, appli en clair, deux lancements à froid).
  - Ne pas changer les couleurs de `values/` ou `values-night/` pour ce bug.
  - Limite à vérifier : avant Android 12, le système dessine l'écran de lancement selon le thème du téléphone.
- [ ] **Recherche sans accents ni ligature** (S/M) : « oeuf » doit trouver « Œuf », « cafe » « Café », « pates » « Pâtes »
  - **Codé le 2026-12-05** et commité sur `roadmap-lots-1-2` ; build confirmé, vérification sur appareil à faire.
  - Cause : la recherche utilise `LIKE` en SQL (`IngredientDao`), sensible aux accents et à « œ ».
  - Piste : normaliser la requête, le nom et les synonymes (accents retirés, œ → oe, æ → ae). Vaut aussi pour les ingrédients personnalisés. Ajouter des tests.
- [ ] **Écrans coupés sur petits téléphones** (S) : recommandation extérieure, aucun problème sur Pixel 7
  - Vu dans le code : ces écrans ne défilent pas, le bas peut donc être inaccessible sur un petit écran ou avec une grande police.
    - « Plus » (`ui/more/MoreScreen.kt`) : c'est le cas signalé de « Effacer tout le journal ».
    - Questionnaire d'éligibilité FODMAP (`ui/fodmap/FodmapOnboardingScreen.kt`) : les boutons sont tout en bas.
    - Export (`ui/export/ExportScreen.kt`).
  - **Codé le 2026-12-05** (`verticalScroll` sur ces trois colonnes) et commité ; build confirmé, vérification sur petit écran à faire.
  - À surveiller : « Enregistrer un repas », où la liste de résultats n'a que la place restante (voir lot 2, vue compacte).
- [ ] **Libellé « Ingrédients » : le « s » passe à la ligne** (S) : recommandation extérieure
  - Cause probable : cinq onglets dans la barre du bas (`ui/common/AppBottomBar.kt`). Sur un écran de 360 dp ou moins, ou avec une grande police, « Ingrédients » ne tient plus ; sur Pixel 7 (plus large) il tient.
  - **Codé le 2026-12-05** et commité : libellés d'onglet sur une ligne, texte réduit si besoin. Vérification sur petit écran à faire.
- [ ] **Vérifier sur petit écran** après correctifs : émulateur de 320 à 360 dp de large, police à 130 % et 200 %, en français.
- [ ] **Menu + : inverser les boutons** (S) : « Enregistrer un repas » en 1, « Gaz / Bristol » en 2
  - **Codé le 2026-12-05** et commité sur `roadmap-lots-1-2` ; build confirmé, vérification sur appareil à faire.
  - `ui/diary/DiaryParts.kt` : aujourd'hui Gaz/Bristol est au-dessus. `AddChooserScreen` a déjà le bon ordre.

## Lot 2 : ergonomie

- [ ] **Bouton « Ajouter un ingrédient » fixe sous les catégories** (S)
  - **Codé le 2026-12-05** et commité sur `roadmap-lots-1-2` ; build confirmé, vérification sur appareil à faire.
  - Aujourd'hui c'est la dernière puce d'une ligne à défilement horizontal (`ui/organizer/IngredientFilters.kt`), souvent hors écran, et la ligne défile aussi avec la liste.
- [ ] **« + Ajouter un ingrédient » à droite de « + Ajouter une note »** (M) dans la saisie d'un repas
  - **Codé le 2026-12-05** et commité sur `roadmap-lots-1-2` ; build confirmé, vérification sur appareil à faire.
  - Au retour : mêmes sélections qu'avant, brouillon enregistré automatiquement.
  - Déjà en partie là : l'ajout d'ingrédient s'ouvre par-dessus la saisie (via « aucun résultat ») et un brouillon est conservé (`LogMealViewModel`).
  - Reste : le bouton permanent, la sélection automatique du nouvel ingrédient, le rafraîchissement de la recherche, et le test du retour (nouveau repas, modification, copie).
- [ ] **Compacter « Enregistrer un repas »** (M) pour voir plus de résultats pendant la recherche
  - **Codé le 2026-12-05** et commité sur `roadmap-lots-1-2` ; build confirmé, vérification sur appareil à faire.
  - Pistes : masquer ou réduire date et type de repas quand le clavier est ouvert, sélection sur une seule ligne défilante, note et bouton ajout sur la même ligne.
  - À faire avec le point précédent (même écran).
- [ ] **Choix de la langue à la première ouverture** (S/M)
  - **Codé le 2026-12-05** et commité sur `roadmap-lots-1-2` ; build confirmé, vérification sur appareil à faire.
  - Le réglage existe dans « Plus » ; il manque la fenêtre au premier lancement.
  - Prévoir de ne pas l'afficher aux utilisateurs existants après mise à jour.

## Lot 3 : données ingrédients

Modifier `scripts/build_canonical_ingredients.py`, pas le JSON. Chaque lot de données demande : nom français dans `scripts/data/ingredient_names_fr.json`, hausse de `INGREDIENT_SEED_VERSION` (25 aujourd'hui), et ajout à `added_ingredients.json` (ou `KEPT_RESEARCH_IDS`).

- [x] **Décider la règle « brut / transformé »** (S, à faire en premier)
  - **Règle (2026-12-06)** : un produit brut ; un produit transformé n'a sa propre entrée que si son niveau FODMAP diffère, ou si la portion est nettement différente (facteur 2 ou plus). Sinon c'est un synonyme. Les identifiants existants sont conservés.
  - Appliquée dans le script (`VARIANTS`) ; audit dans `scripts/data/raw_processed_audit.md`.
  - Soja traité : « Soja » et « Lait de soja (graines entières) » ajoutés ; build et vérification sur appareil à faire.
  - Tout identifiant supprimé doit être ajouté aux alias (script et `migrations/ingredient_external_id_aliases_v11.json`) pour ne pas casser les repas enregistrés.
- [x] **Traiter les constats de l'audit** (M)
  - Erreur d'analyse d'un livre corrigée : 27 aliments passés de M à L après vérification en ligne ; `tangelos` non confirmé. Build et vérification sur appareil à faire.
  - Tri au-delà de la limite remplacé par une liste explicite.
- [ ] **Ajouter les ingrédients demandés** (M)
  - **Ajoutés le 2026-12-06** (11 entrées dans `scripts/data/added_ingredients.json`, sources dans l'audit) ; build et vérification sur appareil à faire : fromage blanc, crème fraîche, tofu soyeux, protéines de soja texturées, fécule de maïs, fécule de pomme de terre, piment, blé (et farine), lentilles et pois chiches en conserve, lait de coco en brique.
  - **Synonymes ou renommages** : « Oignon blanc » renommé « Oignon » ; potimarron et citrouille sur « Courge » ; grand épeautre sur « Épeautre » ; camembert sur « Brie » ; ricotta, quark et faisselle sur « Fromage blanc ».
  - **Laissés de côté, faute de source fiable** : skyr, crème de soja, levure de bière. À ajouter si une source apparaît ; en attendant, ingrédient personnalisé.

- [ ] **Liste des 200 ingrédients les plus courants** (L)
  1. Établir la liste (usage français en priorité). Liste approuvée : `scripts/data/common_ingredients_fr.md` (2026-12-06).
  2. La comparer aux 217 ingrédients actuels : fait (126 présents, 9 synonymes, 65 absents).
  3. Rechercher chaque manquant individuellement. Priorité aux sources de référence (université Monash, FODMAP Friendly, publications), et pas au premier résultat Google : les listes se contredisent souvent.
  4. Noter pour chacun : niveau, groupes FODMAP, portion, sources, accord ou désaccord. Fait : `scripts/data/common_ingredients_ratings.md` (56 nouvelles entrées, 12 synonymes, pâté et surimi écartés).
  5. Relu le 2026-12-06 : **seules les notes bien étayées sont intégrées** (37 entrées et 8 lignes de synonymes ; 254 ingrédients, seed 25). Restent en attente 19 entrées et 4 synonymes faibles ou contestés. À compiler et vérifier dans Android Studio. Sans source fiable, ne pas attribuer de niveau.

## Publication sur le Play Store

Liste établie le 2026-12-06. Le contrôle de l'origine des notes alimentaires (droits d'auteur, nom Monash) est déjà fait.

### Dans le projet

- [x] **Fusionner `roadmap-lot-3` dans `main`** (S) : fait, version 1.1.0 (`push-release.ps1` ne publie que depuis `main`).
- [x] **Tester sur appareil réel** (M) : la plupart des points ci-dessus sont codés mais pas encore vérifiés. Fait le 2026-12-06 par l'utilisateur : tout est bon.
  - Écran de lancement en mode clair (démarrage à froid, téléphone en sombre).
  - Petits écrans (320 à 360 dp), police à 130 % et 200 %, en français.
  - Recherche sans accents (« oeuf » trouve « Œuf »).
  - Nouveaux ingrédients après la hausse de la version du seed.
- [x] **Tester une mise à jour, pas seulement une installation neuve** (S) : fait le 2026-12-06 sur l'émulateur, de 1.0.4 vers 1.1.0 sans désinstaller. Journal identique (6 repas, 4 symptômes, notes), ingrédient personnalisé, favori, langue et thème conservés, aucun plantage, pas de fenêtre de langue pour un utilisateur existant ; nouveaux ingrédients et recherche sans accents présents.
  - La 1.0.0 (`FODMAP-Guide-1.0.0.apk`) est signée avec une autre clé que la clé d'envoi actuelle (`digestly-upload.jks`) : ses utilisateurs ne peuvent pas passer à 1.1.0 sans désinstaller. Leur faire exporter un CSV avant, puis importer. Sans effet sur le Play Store : l'appli y existe déjà (test interne, 1.0.4 envoyée le 30 oct. avec la même clé d'envoi), la 1.1.0 s'y installe comme une mise à jour.
  - Le build 1.1.0 de l'émulateur a été re-signé avec la clé de debug pour correspondre au 1.0.4 lancé depuis Android Studio ; le code est identique au build de publication.
- [x] **Générer un AAB, pas un APK** (S) : fait le 2026-12-06, `app/release/app-release.aab` (1.1.0, versionCode 6, signé avec la clé d'envoi).
- [x] **Sauvegarder le keystore et ses mots de passe** hors de ce PC (S) : fait le 2026-12-06.

### Dans la Play Console

- [x] **Héberger la politique de confidentialité** à une URL publique (S) : https://vatlin.github.io/digestly-privacy/ (dépôt public `digestly-privacy`, à garder synchronisé avec `store/privacy-policy/index.html`).
- [x] **Créer les visuels** (M) : icône, image de présentation et captures EN/FR faites le 2026-12-06 dans `store/graphics/` et `store/screenshots/`.
- [x] **Remplir les formulaires** (S) : faits le 2026-12-06/07 (fiche EN/FR, tags, contenu de l'appli, santé, identifiant publicitaire : non).
  - Fiche Play Store : titre, descriptions, icône, image de présentation, captures.
  - Règles de confidentialité : https://vatlin.github.io/digestly-privacy/
  - Sécurité des données : aucune donnée collectée.
  - Classification du contenu.
  - Public cible : 18 ans et plus.
  - Déclaration « applications de santé » : pas un dispositif médical.
  - Publicités : aucune.
- [ ] **Test fermé** (L en délai) : obligatoire, le compte développeur est personnel et date d'après le 13 novembre 2023. Il faut au moins 12 testeurs inscrits pendant 14 jours d'affilée avant de pouvoir demander la production. À lancer tôt.
  - 2026-12-07 : release 1.1.0 (code 6) envoyée pour examen sur le canal de test fermé, avec 15 modifications (fiche, formulaires).
  - 2026-12-07 : envoi 1 (8 h 20) refusé, « Exigences de Play Console : compte organisation requis » ; avec un compte personnel, ne cocher aucune case de la partie Médecine de la déclaration « applis de santé » (seulement « Nutrition et gestion du poids ») et garder la catégorie Santé et remise en forme. Envoi 2 (8 h 54) publié à 9 h 03 : canal Alpha actif, 1.1.0 « disponible pour certains testeurs », 8 pays, testeurs via le groupe Google testers-community. Reste : recruter les testeurs et leur envoyer le lien d'inscription (onglet Testeurs).
  1. Recruter les testeurs dès maintenant (famille, amis, groupes en ligne sur l'alimentation ou le FODMAP). En viser 15 à 20 pour garder de la marge : une désinscription en cours de route peut faire repartir le délai.
  2. Facultatif, conseillé : test interne d'abord (Tester et publier → Tests → Tests internes). Il est possible avant la fin de la configuration, la version arrive en quelques secondes et permet de vérifier l'AAB sur son propre téléphone.
  3. Configurer le canal de test fermé (Tableau de bord → Tests fermés → Afficher les tâches) : pays et régions, puis testeurs (liste d'adresses e-mail ou groupe Google).
  4. Créer la release : importer l'AAB signé, rédiger les notes de version, prévisualiser et confirmer, puis envoyer la version à Google pour examen.
  5. Une fois la version acceptée, envoyer le lien d'inscription aux testeurs. Chacun accepte l'invitation, installe l'appli depuis le Play Store et reste inscrit 14 jours sans interruption. Le nombre d'inscrits s'affiche sur le tableau de bord, dans la partie Production.
  6. Pendant les 14 jours : lire les retours (Surveiller et améliorer → Notes et avis → Commentaires des testeurs), corriger, publier des mises à jour sur le canal fermé. Garder une trace des retours et des correctifs : le formulaire de production demande de les résumer.
- [ ] **Demander l'accès en production** (S, puis environ une semaine d'examen) : Tableau de bord → « Demander à publier en production ». Le formulaire a trois parties : le test fermé, l'appli, sa capacité à passer en production. Si Google juge le test insuffisant (moins de 12 inscrits, testeurs peu actifs), il faut le prolonger.
- [ ] **Publication progressive** (S) : démarrer la production à 10–20 % des utilisateurs et surveiller les plantages (Android vitals) avant de passer à 100 %.

## Ordre conseillé

1. Lot 1 (commencer par l'écran de lancement, déjà codé).
2. Lot 2.
3. Lot 3 : règle brut/transformé, puis ingrédients demandés, puis liste des 200.

## Idées en réserve

Voir `Docs/IDEAS_FROM_EPUBS.md`. Le point le plus lié à cette liste : plusieurs niveaux selon la portion pour un même aliment.
