# Audit « brut / transformé »

Fait le 2026-12-06 sur les 206 ingrédients. Règle : un produit brut ; un produit transformé n'a sa propre entrée que si son niveau FODMAP diffère, ou si le niveau est identique mais la portion nettement différente (facteur 2 ou plus). Sinon c'est un synonyme. Les identifiants déjà publiés sont conservés (« hérité »). La liste vit dans `VARIANTS` (`scripts/build_canonical_ingredients.py`) et le build échoue si elle n'est pas respectée.

## Groupes

| Base (niveau) | Transformés au niveau différent | Portion | Hérités (même niveau) | Remarque |
|---|---|---|---|---|
| Lait de vache (H) | sans lactose L, yaourt grec sans lactose L, beurre M, ghee L, brie / feta / mozzarella / cheddar / parmesan L | lait évaporé (½ tasse contre 1) | lait en poudre, lait concentré sucré, yaourt nature | lait en poudre et concentré sans portion |
| Soja (M) | lait (graines entières) H, lait (protéines) L, tofu ferme L, tempeh L, miso L | | tamari | voir « Soja » |
| Maïs doux (M) | polenta L, tortilla L | | | fécule de maïs absente |
| Ail (H) | huile à l'ail M | | | voir « À sourcer » |
| Pomme (H) | | | jus de pomme | |
| Orange (L) | jus d'orange H | | | |
| Prune (H) | | | pruneaux | |
| Noix de coco (M) | eau H, huile L | | lait de coco | |
| Riz blanc (L) | | | riz complet, nouilles de riz, galettes de riz | |
| Amandes (M) | lait d'amande L | | | |
| Sarrasin (M) | nouilles soba L | | | |
| Banane mûre (M) | banane pas mûre L | | | |

## Soja

- `soy_milk` (graines entières, H, GOS) était supprimé avant la fusion avec `soy_milk_soy_protein` : le niveau élevé n'arrivait jamais dans l'appli. Il a maintenant son entrée, `soy_milk_whole_bean`.
- `soybeans` est ajouté : M selon la référence prioritaire, H pour Casellas, L pour trois autres listes. Confiance faible. Aucun groupe FODMAP : la référence prioritaire n'en donne pas, et le « lactose » de l'extrait est une erreur d'analyse.
- `soy_milk_soy_protein` reste L sans source (« Educational estimate ») : **à sourcer**.
- Non ajoutés : sauce soja (M, GOS, un seul livre), yaourt de soja et crème de soja (lignes tronquées `soy_yog`, `soy_c` : à vérifier), tofu soyeux, protéines de soja.

## Niveaux masqués par une suppression

Ces lignes de l'extrait sont écartées avant la fusion, et leur niveau est plus élevé que celui de l'entrée conservée. Rien n'a été changé : la source est le plus souvent un seul livre, contredit ailleurs. **À vérifier une par une.**

| Ligne écartée | Niveau | Entrée dans l'appli | Niveau |
|---|---|---|---|
| `bell_peppers` | M | `bell_pepper_red` | L |
| `bocconcini`, `mozzarella` | M | `mozzarella_cheese` | L |
| `dragonfruit` | M | `dragon_fruit` | L |
| `flaxseed` | M | `flax_seeds` | L |
| `lactose_free_yogurt` | M | `greek_yoghurt_lactose_free` | L |
| `millet_puffed_millet` | M | `millet` | L |
| `oats_rolled_oats` | M | `oats_rolled` | L |
| `savoy_cabbage` | M | `cabbage_green` | L |
| `tomatoes` | M | `tomato` | L |
| `snow_peas_diet`, `sugar_snap_peas` | H | `snow_peas` | M |
| `spelt` (épeautre brut) | H | `spelt_sourdough_bread` | M |

## Bases ou transformés manquants

- **Blé** et farine de blé : pain, pâtes, couscous, semoule, boulgour existent sans base.
- **Épeautre** brut (H) : seul le pain au levain (M) existe.
- **Lentilles et pois chiches en conserve** : prévus dans `FORM_SPLITS`, absents ; les versions sèches sont H.
- **Lait de coco** en conserve / UHT et **fromages à pâte molle / dure** : prévus dans `FORM_SPLITS`, absents.
- Fécules de maïs et de pomme de terre (déjà dans les ingrédients demandés).
- `pumpkin` (L) et `butternut_squash` (M) : deux aliments distincts, rien à fusionner.

## À sourcer

- `garlic_infused_oil` : M (GOS) d'après deux livres, sans liste de référence. Les huiles infusées sont généralement données comme faibles.
- `soy_milk_soy_protein` (ci-dessus).

## Défaut repéré dans le script, non corrigé

Au-delà de `MAX_INGREDIENTS`, le tri retire **en premier** les nouvelles lignes qui ont des classements de listes : l'ordre paraît inversé. Environ 130 lignes sont écartées, dont des noms tronqués (`brocco`, `zucc`) mais aussi des aliments bien notés (`grapefruit`, `raisin`, `fava_beans`, `rye`). À traiter avant la liste des 200.
