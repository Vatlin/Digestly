# Audit « brut / transformé »

Fait le 2026-12-06 sur les 206 ingrédients. Règle : un produit brut ; un produit transformé n'a sa propre entrée que si son niveau FODMAP diffère, ou si le niveau est identique mais la portion nettement différente (facteur 2 ou plus). Sinon c'est un synonyme. Les identifiants déjà publiés sont conservés (« hérité »). La liste vit dans `VARIANTS` (`scripts/build_canonical_ingredients.py`) et le build échoue si elle n'est pas respectée.

## Groupes

| Base (niveau) | Transformés au niveau différent | Portion | Hérités (même niveau) | Remarque |
|---|---|---|---|---|
| Lait de vache (H) | sans lactose L, yaourt grec sans lactose L, beurre L, ghee L, brie / feta / mozzarella / cheddar / parmesan L | lait évaporé (½ tasse contre 1) | lait en poudre, lait concentré sucré, yaourt nature | lait en poudre et concentré sans portion |
| Soja (H) | lait (protéines) L, tofu ferme L, tempeh L, miso L, tamari L | | | lait aux graines entières H : exception, voir « Soja » |
| Maïs doux (M) | polenta L, tortilla L | | | fécule de maïs absente |
| Ail (H) | huile à l'ail L | | | voir « Vérification en ligne » |
| Pomme (H) | | | jus de pomme | |
| Orange (L) | jus d'orange H | | | |
| Prune (H) | | | pruneaux | |
| Noix de coco (M) | eau H, huile L, lait L | | | |
| Riz blanc (L) | | | riz complet, nouilles de riz, galettes de riz | |
| Amandes (M) | lait d'amande L | | | |
| Sarrasin (L) | | | nouilles soba | |
| Blé (H) | | | pain, pâtes, couscous, semoule, boulgour | |
| Lentilles, pois chiches (H) | en conserve L | | | |
| Banane mûre (M) | banane pas mûre L | | | |

## Soja

- `soy_milk` (graines entières, H, GOS) était supprimé avant la fusion avec `soy_milk_soy_protein` : le niveau élevé n'arrivait jamais dans l'appli. Il a maintenant son entrée, `soy_milk_whole_bean`.
- `soybeans` est ajouté, **H** (GOS, fructanes) après vérification en ligne. L'extrait donnait M pour la référence prioritaire, H pour une liste et L pour trois autres.
- `soy_milk_whole_bean` a le même niveau que la base. Entrée conservée en exception : c'est une boisson saisie sous son propre nom.
- Non ajoutés : sauce soja (M, GOS, un seul livre), yaourt de soja et crème de soja (lignes tronquées `soy_yog`, `soy_c` : à vérifier), tofu soyeux, protéines de soja.

## Erreur d'analyse du livre (corrigée)

Dans *The 2-Step Low-FODMAP Eating Plan*, la liste « quantités modérées de GOS » compte 6 aliments. L'extracteur avait aussi absorbé les pages d'exemples qui suivent : environ 200 lignes classées M (GOS) à tort. Corrigé dans `Docs/extracted/` (local, non versionné ; copies `*.before-gos-fix.json`), avec un garde-fou dans le script de build. La plupart des « niveaux masqués » du premier audit venaient de là.

## Niveaux baissés de M à L (vérifiés en ligne le 2026-12-06)

R = [tableau L. Renlund, diététicienne, 2023](https://laurenrenlund.com/wp-content/uploads/2023/08/Aug-2023-FODMAP-foods-chart-Lauren-Renlund-with-gram-amounts.pdf) ; D = [liste Diet vs Disease, 2021](https://www.dietvsdisease.org/wp-content/uploads/2021/12/Ultimate-Low-FODMAP-food-list-2022.pdf) ; E = [E.A. Stewart](https://www.eastewart.com/nutrition-tips/low-fodmap-vegetables/) ; M = blog Monash ([liste de courses](http://www.monashfodmap.com/blog/low-fodmap-shopping-list/), [aliments](https://www.monashfodmap.com/about-fodmap-and-ibs/high-and-low-fodmap-foods/)). R, D et E s'appuient sur l'appli Monash ou la résument ; l'appli n'a pas été consultée.

| Aliment | Appui | Portion retenue / réserve |
|---|---|---|
| arrow-root | R | |
| pousses de bambou | R, D | |
| myrtilles | D, R | ¼ tasse (d'autres pages disent 1 tasse) |
| pak choï | M, R | |
| sarrasin | R, D | |
| beurre | M, R | |
| melon cantaloup | D, R | ½ tasse (¾ selon R) |
| graines de chia | R, D | 2 c. à soupe |
| ciboulette | R, D | |
| lait de coco | R, D | ¼ tasse |
| concombre | M, E | |
| gingembre | R, E | |
| haricots verts | M, D | |
| melon miel | R, D | ½ tasse |
| chou kale | M, R | |
| kiwi, ananas | R, D | |
| graines de courge | R, D | 2 c. à soupe |
| framboises | R | ⅓ tasse |
| nori | E, R | |
| sésame | R | 1 c. à soupe |
| sorgho | R | D ne cite que la farine |
| épinards | M, R | jeunes pousses : environ 1½ tasse |
| carambole | M, R | |
| graines de tournesol | R, D | 2 c. à café |
| tamari | M, R | par la sauce soja |
| courgette | R, D | ⅓ tasse |

**Non confirmé** : `tangelos` reste M (aucune source trouvée). Tempeh et miso confirmés L. Eau de coco : H, avec 100 ml en petite portion.

## Niveaux encore à surveiller

- Chou de Milan : portion faible plus petite (½ tasse, R) que le chou vert ; pas d'entrée distincte.
- Pois mange-tout (M) : R donne 5 gousses en portion faible ; pois « snap » 4 gousses. Pas d'entrée distincte.
- Épeautre brut : élevé (R), couvert par « Épeautre » (`farro`).
- Tableau des aliments : céleri, patate douce, noix de coco, quinoa et amandes sont rangés dans « à volonté » dans `food_chart.json`, mais notés M. Rien à changer : l'écran les affiche déjà à part, dans la section « portion à surveiller » (`FodmapFoodChartScreen`).

## Bases ou transformés manquants

- Ajoutés depuis : blé, lentilles et pois chiches en conserve, lait de coco en brique, fécules, fromage blanc.
- Toujours absents, faute de source fiable : skyr, crème de soja, levure de bière.
- `pumpkin` (L) et `butternut_squash` (M) : deux aliments distincts, rien à fusionner.

## Ingrédients demandés (2026-12-06)

R, D, M : voir plus haut. FG = [FODMAP Guide](https://www.fodmapguide.fr/aliment-riche-et-faible-fodmap) ; FP = [Fodmapedia](https://blog.fodmapedia.com/guide-fromage-intolerant-lactose-fodmap/) ; A = [A Little Bit Yummy, soja](https://alittlebityummy.com/confused-about-soy-the-low-fodmap-diet/).

| Entrée | Niveau | Appui | Réserve |
|---|---|---|---|
| fromage blanc | H, 2 c. à soupe en L | liste Monash (fromages frais riches en lactose), FP, R | FG dit M avec 40 g maximum |
| crème fraîche | M, 2 c. à soupe en L | FG (M, 40 g), R (L à 2 c. à soupe) | désaccord, niveau prudent |
| tofu soyeux | H | [blog Monash](https://monashfodmap.com/blog/talking-tofu/), A, R | |
| protéines de soja texturées | H (GOS) | R | une seule source ; R donne aussi 41 g de « soy mince » en L ; groupe déduit du soja ; l'isolat de protéine est un autre produit |
| fécules de maïs et de pomme de terre | L | R, D, FG | |
| piment | L, 20 g | D (un piment de 11 cm), FG | FG le range en « riche » au-delà de 20 g |
| blé | H (fructanes) | R, FG, 2-Step | |
| lentilles, pois chiches en conserve | L, ¼ tasse | D, R | groupe GOS déduit de la version sèche ; R admet ½ tasse de lentilles |
| lait de coco en brique | L, ½ tasse | R, Healthy Gut drinks | l'entrée existante devient « conserve » (¼ tasse) |
| potimarron, citrouille (synonymes de courge) | L | [Les-Calories](https://www.les-calories.com/blog/potimarron-et-fodmaps-ce-quil-faut-savoir-pour-mieux-digerer) (environ 75 g), FG (citrouille 70 g maximum) | sources faibles et partagées |

## Vérification en ligne (2026-12-06)

| Entrée | Niveau retenu | Appui | Limites |
|---|---|---|---|
| `soybeans` | H | [A Little Bit Yummy](https://alittlebityummy.com/confused-about-soy-the-low-fodmap-diet/) citant l'appli Monash : graines mûres bouillies riches en GOS dès ¼ tasse, GOS et fructanes à ½ tasse ; [blog Monash](https://monashfodmap.com/blog/food-processing-and-fodmaps-what-you/) : le soja est riche en GOS | portion connue seulement par un tiers ; edamame (jeunes graines) différent, non ajouté |
| `soy_milk_whole_bean` | H | [blog Monash, laits végétaux (2016)](https://monashfodmap.com/blog/milk-alternatives) | petite portion peut-être tolérée (30 à 60 ml, tiers) ; lait de graines décortiquées : sources contradictoires |
| `soy_milk_soy_protein` | L | même page Monash ; 250 ml selon A Little Bit Yummy | |
| `tofu_firm` | L | [blog Monash, tofu (2015)](https://monashfodmap.com/blog/talking-tofu/) ; 170 g selon A Little Bit Yummy | le tofu soyeux est H : à ajouter |
| `garlic_infused_oil` | L (était M) | [article sur le blog Monash](https://monashfodmap.com/blog/all-about-onion-garlic-and-infused-oils-on-the-low-fodmap-diet) : les fructanes ne passent pas dans l'huile | écrit par un producteur d'huile ; aucune portion chiffrée |

Les valeurs à jour sont dans l'appli Monash, non consultée directement. 

## Tri au-delà de la limite (corrigé)

Le tri qui limitait le nombre d'ingrédients écartait d'abord les lignes bien notées. Il est remplacé par une liste explicite (`KEPT_RESEARCH_IDS`).
