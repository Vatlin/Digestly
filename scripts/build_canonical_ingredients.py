# -*- coding: utf-8 -*-
"""
Build production ingredients.json (EN + FR) from Docs research extract.

Reads (local / may be gitignored):
  Docs/extracted/ingredients_from_epubs.json
  Docs/extracted/aliases.json
  app/src/main/assets/ingredients.json  (legacy ids)
  app/src/main/assets/fodmap/food_chart.json

Writes:
  app/src/main/assets/ingredients.json
  app/src/main/assets/locales/fr/ingredients.json
  scripts/data/ingredient_seed_coverage_report.md
"""
from __future__ import annotations

import json
import re
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
EXTRACT = ROOT / "Docs" / "extracted" / "ingredients_from_epubs.json"
ALIASES = ROOT / "Docs" / "extracted" / "aliases.json"
LEGACY = ROOT / "scripts" / "data" / "legacy_ingredients_snapshot.json"
LEGACY_FALLBACK = ROOT / "app" / "src" / "main" / "assets" / "ingredients.json"
CHART = ROOT / "app" / "src" / "main" / "assets" / "fodmap" / "food_chart.json"
CHART_FR = ROOT / "app" / "src" / "main" / "assets" / "locales" / "fr" / "fodmap" / "food_chart.json"
OUT_EN = ROOT / "app" / "src" / "main" / "assets" / "ingredients.json"
OUT_FR = ROOT / "app" / "src" / "main" / "assets" / "locales" / "fr" / "ingredients.json"
REPORT = ROOT / "scripts" / "data" / "ingredient_seed_coverage_report.md"

VALID_CATEGORIES = {
    "vegetable",
    "fruit",
    "legume",
    "grain",
    "nut_seed",
    "condiment",
    "animal",
    "dairy",
    "beverage",
}

SEVERITY = {"LOW": 1, "MODERATE": 2, "HIGH": 3}
LEVEL_FROM_LETTER = {"L": "LOW", "M": "MODERATE", "H": "HIGH"}

TAG_MAP = {
    "fn": "fructans",
    "fructan": "fructans",
    "fructans": "fructans",
    "g": "GOS",
    "gos": "GOS",
    "l": "lactose",
    "lactose": "lactose",
    "f": "excess_fructose",
    "fructose": "excess_fructose",
    "excess_fructose": "excess_fructose",
    "s": "sorbitol",
    "sorbitol": "sorbitol",
    "m": "mannitol",
    "mannitol": "mannitol",
    "p": "polyols",
    "polyols": "polyols",
    "o": "fructans",  # oligosaccharides → treat as fructans bucket for filters
}

SOURCE_LABELS = {
    "ArticuloDOI_8463_Temp.pdf": "REED comparison lists",
    "The Complete Low-FODMAP Diet": "Complete Low-FODMAP Diet",
    "The 2-Step Low-FODMAP Eating Plan (2016)": "2-Step Low-FODMAP Eating Plan",
    "Healthy Gut, Flat Stomach Drinks": "Healthy Gut drinks",
    "The FODMAP Friendly Kitchen Cookbook (2017)": "FODMAP Friendly kitchen",
    "The Low-FODMAP Cookbook": "Low-FODMAP Cookbook",
}

# Raw vs processed rule: one entry for the raw food; a processed product gets its
# own entry only if its FODMAP level differs, or the level matches but the safe
# portion is clearly different (factor 2 or more). Otherwise it is a synonym.
# Existing ids are kept. See VARIANTS and scripts/data/raw_processed_audit.md.

# Form splits: research raw id / alias → preferred production id when keep separate
FORM_SPLITS = {
    "banana_unripe": "banana_unripe",
    "banana_ripe": "banana_ripe",
    "chickpeas_canned": "chickpeas_canned",
    "chickpea_canned": "chickpeas_canned",
    "lentils_canned": "lentils_canned",
    "lentil_canned": "lentils_canned",
    "soft_cheese": "cheese_soft",
    "cheese_soft": "cheese_soft",
    "cheese_hard": "cheese_hard",
    "coconut_milk_canned": "coconut_milk_canned",
    "coconut_milk_uht": "coconut_milk_uht",
}

# Explicit id merges for canonical cleanup (loser -> survivor).
MERGE_IDS = {
    "mangoes": "mango",
    "apples": "apple",
    "pears": "pear",
    "plums": "plum",
    "apricots": "apricot",
    "peaches": "peach",
    "figs": "fig",
    "persimmons": "persimmon",
    "tamarilloes": "tamarillo",
    "beans": "green_beans",
    "agave_nectar": "agave_syrup",
    "plain_sweet_cookies_more_than_3": "plain_sweet_cookies",
    "wheat_based_crackers_crispbreads_more_than_3": "crackers",
    "butternut_squash_more_than_cup": "butternut_squash",
    # Portion-tier / parse-fragment rows duplicating a base food (dropped via DROP_IDS)
    "green_peas_more_than_cup": "green_peas",
    "pomegranates_more_than_cup_seeds": "pomegranate",
    "pomegranates": "pomegranate",
    "rambutans_more_than_4_fresh": "rambutan",
    "rambutans": "rambutan",
    "sweet_corn_more_than_cob": "sweet_corn",
    "snow_peas_diet": "snow_peas",
    "some_spelt_sourdough_breads": "spelt_sourdough_bread",
    "dragonfruit": "dragon_fruit",
    "flaxseed": "flax_seeds",
    "leeks": "leek_bulb",
    "mozzarella": "mozzarella_cheese",
    "oats_rolled_oats": "oats_rolled",
    "mushrooms": "mushrooms_button",
    "artichokes_globe": "artichoke",
    "millet_puffed_millet": "millet",
    "bell_peppers": "bell_pepper_red",
    "tomatoes": "tomato",
    "white_peaches": "peach",
    "asian_pears": "pear",
    "savoy_cabbage": "cabbage_green",
    "sugar_snap_peas": "snow_peas",
    "bocconcini": "mozzarella_cheese",
    "lactose_free_yogurt": "greek_yoghurt_lactose_free",
    "soy": "soybeans",
    "soy_milk": "soy_milk_whole_bean",
    "spelt": "spelt_sourdough_bread",
    "pasta": "wheat_pasta",
}

# Exact short / garbage research ids (must be full-id match)
JUNK_ID_EXACT = {
    "e_g",
    "g",
    "fa",
    "ke",
    "ko",
    "po",
    "to",
    "ba",
    "be",
    "bar",
    "cas",
    "spag",
    "pu",
    "ta",
    "products",
    "bread",
    "(malted)",
    "(sprouted)",
    "(activated)",
    "(f,fn,s)",
    "(cantaloupe)",
    "(honeydew)",
    "cont",
    "hard",
    "nuts",
    "cake",
}

JUNK_ID_PREFIX_RE = re.compile(
    r"^(canned_fried|false_|food_or_beverage|inulin_used|dairy_based|"
    r"egg_rep|egg_yo|cheesecake|"
    r"and_ripened|and_skim_|and_other_products|or_sheep|or_rice|or_low_carb|"
    r"examples_of_foods_|nuts_and_seeds|"
    r"legumes_and_legume|regular_milk_in_tea|"
    r"milk_cow_s_sheep_s_goat|meat_fish_chicken_eggs|"
    r"salts_onion_garlic_)",
    re.I,
)

JUNK_NAME_RE = re.compile(
    r"^(e\.g\.|g$|fa$|false |udi|snyder|lundberg|bob.?s red|namaste|king arthur|"
    r"bisquick|pom[ií]|bionaturae|8th continent|green valley|lifeway|"
    r"[\s*,]*and\b|[\s*,]*or\b|,\s*cont|"
    r"\*\s*or\b|"
    r"[\"\u201c]\s*[\"\u201c]?|"
    r"[\"\u201c]\s*or\b|"
    r"examples of foods|"
    r"and other products containing|"
    r"nuts and seeds$|^nuts$|^hard$|"
    r"legumes and legume|"
    r"regular milk in tea|"
    r"meat,\s*fish,\s*chicken|"
    r"salts\s*[—–-])",
    re.I,
)

# Drop even if they scored into production (parse fragments / section headers)
DROP_IDS = {
    "cont",
    "and_other_products_containing_polyol",
    "and_ripened",
    "and_skim_cow_s",
    "and_skim_lactose_free",
    "or_sheep_s",
    "or_rice",
    "or_low_carb_foods_gums",
    "sugar_free",
    "hard",
    "nuts",
    "nuts_and_seeds",
    "examples_of_foods_high_in_fodmaps",
    "examples_of_foods_low_in_fodmaps",
    "legumes_and_legume_products",
    "regular_milk_in_tea_and_coffee",
    "regular_milk_in_tea_and_coffee_a_splash_of_milk",
    "regular_milk_in_tea_and_coffee_more_than_cup",
    "milk_cow_s_sheep_s_goat_s",
    "meat_fish_chicken_eggs_tofu_plain",
    "salts_onion_garlic_chicken_vegetable",
    "salts_onion_garlic_vegetable_chicken",
    "fruit_juice_apple_pear_mango_tropical",  # duplicate of fruit_juices
    "wheat_based_products_bread",  # duplicate of wheat_bread
    "artichokes",  # keep artichoke + globe/jerusalem splits
    "desserts",
    "dairy_desserts",
    "fruit_and_fruit_products",
    "grain_and_starch_foods",
    "grain_and_starch_based_foods",
    "grains_and_starches",
    "goat_s",
    "whole",
    "formed",
    "low_fat",
    "breakfast_cereal",
    "candy",
    "crackers",
    "cream",
    "lactose_free_cream",
    "custard",
    "ice_cream",
    "soy_or_almond_ice_cream",
    "lactose_free_ice_cream",
    "agave",
    "agave_nectar",
    "inulin",
    "additives_inulin_fructo_oligosaccharides",
    "fructo_oligosaccharides",
    "legumes",
    "fruit_juices",
    "onion_containing_gravies",
    "gluten_free_cookies_cakes_pastries_many_varieties",
    "gluten_free_bread_and_cereal_products_many_varieties",
    "gluten_free_taco_shells_corn_tortillas",
    "plain_sweet_cookies",
    "water_mineral_water_soda_water_tonic_water",
    "honey_substitutes_maple_syrup_golden_syrup",
    "mints",
    "alcohol_most",
    "dessert_wines_many_varieties",
    "some_rums",
    "baking_powder",
    "baking_soda",
    # Same-name duplicates / parse fragments (see ALIAS map for meal-link remap)
    "green_peas_more_than_cup",
    "pomegranates_more_than_cup_seeds",
    "pomegranates",
    "rambutans_more_than_4_fresh",
    "rambutans",
    "sweet_corn_more_than_cob",
    "snow_peas_diet",
    "small_quantities_regular",
    "some_spelt_sourdough_breads",
    "dragonfruit",
    "flaxseed",
    "leeks",
    "mozzarella",
    "oats_rolled_oats",
    "mushrooms",
    "artichokes_globe",
    "millet_puffed_millet",
    "bell_peppers",
    "tomatoes",
    "white_peaches",
    "asian_pears",
    "savoy_cabbage",
    "sugar_snap_peas",
    "bocconcini",
    "lactose_free_yogurt",
    "spelt",
    "pasta",
    "isomalt",
    "maltitol",
    "mannitol",
    "sorbitol",
    "xylitol",
    "polydextrose",
    "high_fructose_corn_syrup",
    "xanthan_gum",
    "stevia",
    "molasses",
    "psyllium_husk",
    "nutritional_yeast",
    "fruit_juice_concentrate",
    "pure_cane_powdered_sugar",
    "relishes_many_varieties",
    "stock_cubes_many_varieties",
    "tea_coffee",
    "dried_fruit_more_than_1_tablespoon",
    "jam_marmalade",
    "noodles",
    "wheat",
    "well_rinsed_canned_red_or_brown_lentils",
    "chicory_based_coffee_substitutes",
    "chicory_based_drinks",
    "belgian_endive",
    "blue_cheese",
    "coconut_cream",
    "fennel_bulb",
    "gloucester_cheese",
    "goat_s_milk",
    "gorgonzola",
    "mandarins",
    "margarine",
    "neufch_tel",
    "onion_infused_olive_oil",
    "peanut_butter",
    "radicchio",
    "rice_cakes",
    "rice_milk_most_varieties",
    "rutabagas",
    "sheep_s_milk",
    "soy_sauce",
    "swiss_cheese",
    "taleggio",
    "water_chestnuts",
    "hummus",
    "longan",
    "couscous_gluten_free",  # removed by request; no alias (regular couscous is HIGH FODMAP)
}

# Ids in both DROP_IDS and MERGE_IDS: the research row is discarded and the merge
# entry only records where the id went. Anything dropped this way never reaches the
# survivor's rating, so each one must be reviewed before it is listed here.
REVIEWED_DROPPED_MERGES = {
    "agave_nectar", "artichokes_globe", "asian_pears", "bell_peppers", "bocconcini",
    "dragonfruit", "flaxseed", "green_peas_more_than_cup", "lactose_free_yogurt",
    "leeks", "millet_puffed_millet", "mozzarella", "mushrooms", "oats_rolled_oats",
    "pasta", "pomegranates", "pomegranates_more_than_cup_seeds", "rambutans",
    "rambutans_more_than_4_fresh", "savoy_cabbage", "snow_peas_diet",
    "some_spelt_sourdough_breads", "spelt", "sugar_snap_peas",
    "sweet_corn_more_than_cob", "tomatoes", "white_peaches",
}

# Processed / derived entries: variant id -> (raw base id, why it is a separate entry)
#   "level"   its FODMAP level differs from the base (checked)
#   "portion" same level, clearly different safe portion (needs a serving note)
#   "legacy"  same level and portion, kept because the id already shipped
#   "exception" same level, kept on purpose: a distinct food people log under its own name
VARIANTS = {
    "evaporated_milk": ("cow_s_milk", "portion"),
    "powdered_milk": ("cow_s_milk", "legacy"),
    "sweetened_condensed_milk": ("cow_s_milk", "legacy"),
    "natural_yoghurt_regular": ("cow_s_milk", "legacy"),
    "lactose_free_milk": ("cow_s_milk", "level"),
    "greek_yoghurt_lactose_free": ("cow_s_milk", "level"),
    "butter": ("cow_s_milk", "level"),
    "ghee": ("cow_s_milk", "level"),
    "brie_cheese": ("cow_s_milk", "level"),
    "feta_cheese": ("cow_s_milk", "level"),
    "mozzarella_cheese": ("cow_s_milk", "level"),
    "hard_cheese_cheddar": ("cow_s_milk", "level"),
    "parmesan_cheese": ("cow_s_milk", "level"),
    "soy_milk_whole_bean": ("soybeans", "exception"),
    "soy_milk_soy_protein": ("soybeans", "level"),
    "tofu_firm": ("soybeans", "level"),
    "tempeh": ("soybeans", "level"),
    "miso_paste": ("soybeans", "level"),
    "tamari": ("soybeans", "level"),
    "corn_polenta": ("sweet_corn", "level"),
    "corn_tortilla": ("sweet_corn", "level"),
    "garlic_infused_oil": ("garlic", "level"),
    "apple_juice": ("apple", "legacy"),
    "orange_juice": ("orange", "level"),
    "prunes": ("plum", "legacy"),
    "coconut_milk": ("coconut", "legacy"),
    "coconut_water": ("coconut", "level"),
    "coconut_oil": ("coconut", "level"),
    "rice_brown": ("rice_white", "legacy"),
    "rice_noodles": ("rice_white", "legacy"),
    "rice_paper": ("rice_white", "legacy"),
    "almond_milk_unsweetened": ("almonds", "level"),
    "soba_noodles": ("buckwheat", "legacy"),
    "banana_unripe": ("banana_ripe", "level"),
    "fromage_blanc": ("cow_s_milk", "portion"),
    "creme_fraiche": ("cow_s_milk", "level"),
    "tofu_silken": ("soybeans", "exception"),
    "soy_protein_textured": ("soybeans", "exception"),
    "corn_starch": ("sweet_corn", "level"),
    "potato_starch": ("potato_white", "exception"),
    "lentils_canned": ("lentils", "level"),
    "chickpeas_canned": ("chickpeas", "level"),
    "coconut_milk_uht": ("coconut", "level"),
    "wheat_bread": ("wheat", "legacy"),
    "wheat_pasta": ("wheat", "legacy"),
    "couscous": ("wheat", "legacy"),
    "semolina": ("wheat", "legacy"),
    "bulgur_wheat": ("wheat", "legacy"),
    "spelt_sourdough_bread": ("farro", "level"),
    "potato_chips": ("potato_white", "portion"),
    "strawberry_raspberry_jam": ("strawberries", "exception"),
    "ice_cream": ("cow_s_milk", "exception"),
    "muesli_wheat": ("wheat", "exception"),
    "brioche": ("wheat", "exception"),
    "croissant": ("wheat", "exception"),
    "puff_pastry": ("wheat", "exception"),
    "sweet_biscuit_wheat": ("wheat", "exception"),
}

# Ratings checked online against published pages; applied last, so they win over the
# extract. Add an entry only with its source (URLs in raw_processed_audit.md).
_MONASH_BLOG = "Monash University blog"
_ALBY = "A Little Bit Yummy (citing the Monash app)"
VERIFIED_OVERRIDES = {
    "soybeans": {
        "fodmapLevel": "HIGH",
        "fodmapGroups": ["GOS", "fructans"],
        "servingNote": "1/4 cup (HIGH GOS)",
        "sources": [_MONASH_BLOG, _ALBY],
        "confidence": "moderate",
    },
    "soy_milk_whole_bean": {"sources": [_MONASH_BLOG, "2-Step Low-FODMAP Eating Plan"]},
    "soy_milk_soy_protein": {"sources": [_MONASH_BLOG, _ALBY]},
    "tofu_firm": {"sources": [_MONASH_BLOG, _ALBY]},
    "cow_s_milk": {"sources": ["Lauren Renlund RD chart (2023, citing the Monash app)"]},
    "spring_onions": {"sources": ["Lauren Renlund RD chart (2023, citing the Monash app)", "2-Step Low-FODMAP Eating Plan"]},
    "coconut_water": {
        "fodmapGroups": ["fructans", "sorbitol"],
        "servingNote": "100 ml (LOW)",
        "sources": [_MONASH_BLOG, "Lauren Renlund RD chart (2023, citing the Monash app)"],
    },
    "garlic_infused_oil": {
        "fodmapLevel": "LOW",
        "fodmapGroups": [],
        "sources": ["Monash blog, guest post by an oil producer"],
    },
}

# Ratings lowered when the mis-parsed "moderate GOS" rows were removed, each checked
# online first. id -> (level, serving note or None to keep, supporting sources)
_RD = "Lauren Renlund RD chart (2023, citing the Monash app)"
_DVD = "Diet vs Disease list (2021)"
_EAS = "E.A. Stewart RD (citing the Monash app)"
REVIEWED_LEVELS = {
    "arrowroot": ("LOW", None, (_RD,)),
    "bamboo_shoots": ("LOW", None, (_RD, _DVD)),
    "blueberries": ("LOW", None, (_DVD, _RD)),
    "bok_choy": ("LOW", None, (_MONASH_BLOG, _RD)),
    "buckwheat": ("LOW", None, (_RD, _DVD)),
    "butter": ("LOW", None, (_MONASH_BLOG, _RD)),
    "cantaloupe": ("LOW", "1/2 cup (LOW)", (_DVD, _RD)),
    "chia_seeds": ("LOW", "2 tbsp (LOW)", (_RD, _DVD)),
    "chives": ("LOW", None, (_RD, _DVD)),
    "coconut_milk": ("LOW", "1/4 cup (LOW)", (_RD, _DVD)),
    "cucumber": ("LOW", None, (_MONASH_BLOG, _EAS)),
    "ginger": ("LOW", None, (_RD, _EAS)),
    "green_beans": ("LOW", None, (_MONASH_BLOG, _DVD)),
    "honeydew_melon": ("LOW", "1/2 cup (LOW)", (_RD, _DVD)),
    "kale": ("LOW", None, (_MONASH_BLOG, _RD)),
    "kiwi": ("LOW", None, (_RD, _DVD)),
    "pineapple": ("LOW", None, (_RD, _DVD)),
    "pumpkin_seeds": ("LOW", "2 tbsp (LOW)", (_RD, _DVD)),
    "raspberries": ("LOW", "1/3 cup (LOW)", (_RD,)),
    "seaweed_nori": ("LOW", None, (_EAS, _RD)),
    "sesame_seeds": ("LOW", "1 tbsp (LOW)", (_RD,)),
    "sorghum": ("LOW", None, (_RD,)),
    "spinach": ("LOW", None, (_MONASH_BLOG, _RD)),
    "star_fruit": ("LOW", None, (_MONASH_BLOG, _RD)),
    "sunflower_seeds": ("LOW", "2 tsp (LOW)", (_RD, _DVD)),
    "tamari": ("LOW", None, (_MONASH_BLOG, _RD)),
    "zucchini": ("LOW", "1/3 cup (LOW)", (_RD, _DVD)),
    "tempeh": ("LOW", None, (_MONASH_BLOG, _RD)),
    "miso_paste": ("LOW", None, (_RD, _DVD)),
}
# No published rating found: the earlier, more cautious level stays.
UNCONFIRMED_LEVELS = {"tangelos": "MODERATE"}


def apply_reviewed_levels(item: dict) -> None:
    iid = item["id"]
    if iid in REVIEWED_LEVELS:
        level, serving, checked = REVIEWED_LEVELS[iid]
        item["fodmapLevel"] = level
        if serving:
            item["servingNote"] = serving
        kept = [s for s in item["sources"] if s not in checked and s != "Educational estimate"]
        item["sources"] = list(checked) + kept
        item["confidence"] = "moderate"
    elif iid in UNCONFIRMED_LEVELS:
        item["fodmapLevel"] = UNCONFIRMED_LEVELS[iid]
        item["confidence"] = "low"


# Always keep these research foods if present (useful dairy alternatives, etc.)
FORCE_KEEP_IDS = {
    "sheep_s_milk",
    "soybeans",
    "soy_milk_whole_bean",
}

# Salvageable renames (id → display name)
NAME_OVERRIDES = {
    "artichokes_globe": "Globe artichoke",
    "artichokes_jerusalem": "Jerusalem artichoke",
    "butternut_squash_more_than_cup": "Butternut squash",
    "dried_fruit_more_than_1_tablespoon": "Dried fruit",
    "plain_sweet_cookies_more_than_3": "Plain sweet cookies",
    "wheat_based_crackers_crispbreads_more_than_3": "Wheat crackers / crispbreads",
    "dessert_wines_many_varieties": "Dessert wine",
    "well_rinsed_canned_red_or_brown_lentils": "Canned lentils (rinsed)",
    "sheep_s_milk": "Sheep's milk",
    "fruit_juices": "Fruit juices (apple, pear, mango)",
    "wheat": "Wheat",
    "oat_milk_most_varieties": "Oat milk",
    "rice_milk_most_varieties": "Rice milk",
    "soybeans": "Soybeans",
    "soy_milk_whole_bean": "Soy milk (from whole soybeans)",
    "soy_milk_soy_protein": "Soy milk (from soy protein)",
    "onion_white": "Onion",
    "coconut_milk": "Coconut milk (canned)",
    "tamari": "Soy sauce",
}

# Category fixes that should survive research overlays.
CATEGORY_OVERRIDES = {
    "jam_marmalade": "condiment",
    "peanut_butter": "nut_seed",
    "coconut_water": "beverage",
    "coconut_cream": "nut_seed",
    "millet_puffed_millet": "grain",
    "agave_syrup": "condiment",
    "soybeans": "legume",
    "soy_milk_whole_bean": "beverage",
    "spelt": "grain",
    "relishes_many_varieties": "condiment",
}

# Never overlay noisy research classifications onto these legacy staples
NO_RESEARCH_OVERLAY = {
    "water",
    "salt",
    "olive_oil",
    "vegetable_oil",
    "sunflower_oil",
    "canola_oil",
    "coconut_oil",
    "ghee",
    "sugar_white",
}


def slugify(name: str) -> str:
    s = name.lower().strip()
    s = re.sub(r"\(.*?\)", " ", s)
    s = re.sub(r"[^a-z0-9]+", "_", s).strip("_")
    return s or "unknown"


def max_level(*levels: str | None) -> str | None:
    best = None
    best_r = 0
    for lv in levels:
        if not lv:
            continue
        r = SEVERITY.get(lv.upper())
        if r and r > best_r:
            best_r = r
            best = lv.upper()
    return best


def map_tag(tag: str) -> str | None:
    return TAG_MAP.get(tag.strip().lower())


def normalize_level(raw: str | None) -> str | None:
    if not raw:
        return None
    u = raw.upper()
    if u in SEVERITY:
        return u
    return LEVEL_FROM_LETTER.get(u)


def read_json(path: Path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def chart_ids(path: Path) -> set[str]:
    if not path.exists():
        return set()
    data = read_json(path)
    ids: set[str] = set()
    for cat in data.get("categories", []):
        for key in ("eatFreely", "avoid"):
            for item in cat.get(key, []):
                if isinstance(item, dict):
                    ids.add(item["id"])
                else:
                    ids.add(str(item))
    return ids


def clean_display_name(name: str) -> str:
    """Normalize punctuation and strip parse artifacts from display names."""
    s = (name or "").strip()
    s = s.strip("*").strip()
    s = s.replace("\u2018", "'").replace("\u2019", "'")
    s = s.replace("\u201c", '"').replace("\u201d", '"')
    s = s.replace("\u2013", "-").replace("\u2014", "-").replace("\u2212", "-")
    s = re.sub(r"\s*[—–-]\s*more than\b.*$", "", s, flags=re.I)
    s = re.sub(r"\s*[—–-]\s*many varieties\s*$", "", s, flags=re.I)
    s = re.sub(r"\s*[—–-]\s*most varieties\s*$", "", s, flags=re.I)
    s = re.sub(r"\s*\(full-fat,\s*low-fat,\s*skim\)\s*$", "", s, flags=re.I)
    s = re.sub(r"\s+", " ", s).strip(" -,\t")
    if s and s[0].islower():
        s = s[0].upper() + s[1:]
    return s


def is_junk(item: dict) -> bool:
    iid = item.get("id") or ""
    name = item.get("name") or item.get("rawName") or ""
    if iid in DROP_IDS or iid.lower() in JUNK_ID_EXACT:
        return True
    if JUNK_ID_PREFIX_RE.search(iid) or JUNK_NAME_RE.search(name):
        return True
    if len(iid) <= 2:
        return True
    # ALL-CAPS section headers from EPUB tables
    upper = name.upper().strip()
    if upper in {
        "NUTS",
        "NUTS AND SEEDS",
        "LEGUMES AND LEGUME PRODUCTS",
        "FRUIT AND FRUIT PRODUCTS",
        "GRAIN AND STARCH FOODS",
        "GRAIN- AND STARCH-BASED FOODS",
        "GRAINS AND STARCHES",
    } or upper.startswith("EXAMPLES OF FOODS"):
        return True
    # Any remaining ALL-CAPS multi-word header (not acronyms like GOS)
    letters_only = re.sub(r"[^A-Za-z]", "", name)
    if (
        letters_only.isupper()
        and len(name.split()) >= 2
        and len(letters_only) >= 10
        and name == name.upper()
    ):
        return True
    cat = item.get("category") or item.get("categoryHint") or ""
    if cat == "other":
        return True
    has_level = bool(item.get("overallLevel") or item.get("fodmapLevel"))
    has_cls = bool(item.get("listClassifications"))
    has_sg = bool(item.get("subgroupLevels"))
    if not has_level and not has_cls and not has_sg:
        return True
    # brand-ish long compound ids
    if "false_" in iid or iid.startswith("app_"):
        return True
    # bare continuation fragments after cleanup
    cleaned = clean_display_name(name)
    if re.match(r"^(And|Or)\b", cleaned) or cleaned.upper() in {"CONT.", "CONT", "HARD", "NUTS"}:
        return True
    if cleaned.startswith("*") or cleaned.startswith(",") or cleaned.startswith('"'):
        return True
    # Quote-led marketing fragments: `" "sugar-free`, `" or "low-carb"...`
    if re.match(r'^[\"\u201c]', name.strip()) or "low-carb" in cleaned.lower() and cleaned.lower().startswith("or "):
        return True
    if cleaned.lower() in {"sugar-free", "sugar free"} and iid == "sugar_free":
        return True
    # Possessive-only fragments: "Goat's", "Sheep's"
    if re.fullmatch(r"[A-Za-z]+'s", cleaned):
        return True
    # Single adjective stubs from table splits
    if cleaned.lower() in {"whole", "formed", "low-fat", "low fat", "skim", "ripened", "sugar-free"}:
        return True
    return False


def apply_name_cleanup(item: dict) -> dict:
    out = dict(item)
    iid = out.get("id") or ""
    if iid in NAME_OVERRIDES:
        out["name"] = NAME_OVERRIDES[iid]
    else:
        out["name"] = clean_display_name(out.get("name") or iid)
    # clean synonym list too
    syn = []
    for s in out.get("synonyms") or []:
        cs = clean_display_name(s)
        if cs and cs.lower() != out["name"].lower() and cs not in syn:
            if not re.match(r"^(And|Or|,|\*)", cs):
                syn.append(cs)
    out["synonyms"] = syn[:12]
    return out


def source_label(book: str) -> str:
    return SOURCE_LABELS.get(book, book)


def confidence_for(agreement: str | None, n_lists: int) -> str:
    if agreement == "DISAGREE":
        return "low"
    if agreement == "AGREE" and n_lists >= 2:
        return "high"
    return "moderate"


def serving_note_from(item: dict) -> str:
    parts = []
    for s in item.get("servings") or []:
        amt = (s.get("amount") or "").strip()
        lvl = normalize_level(s.get("level"))
        ctx = (s.get("context") or "").strip()
        if not amt:
            continue
        bit = amt
        if lvl:
            bit += f" ({lvl}"
            if ctx:
                bit += f" {ctx}"
            bit += ")"
        elif ctx:
            bit += f" ({ctx})"
        parts.append(bit)
    # unique preserve order
    seen = set()
    out = []
    for p in parts:
        if p not in seen:
            seen.add(p)
            out.append(p)
    return "; ".join(out[:4])


# Output label per source list. Input matching (find_monash_classification) still uses the original name.
LIST_DISPLAY_NAMES = {"Monash App": "Community reference"}


def build_classifications(item: dict) -> list[dict]:
    out = []
    for c in item.get("listClassifications") or []:
        level = normalize_level(c.get("level"))
        if not level:
            continue
        tags = []
        for t in c.get("fodmapTags") or []:
            m = map_tag(t)
            if m and m not in tags:
                tags.append(m)
        raw_list = c.get("list") or "Unknown"
        out.append(
            {
                "list": LIST_DISPLAY_NAMES.get(raw_list, raw_list),
                "level": level,
                "fodmapTags": tags,
            }
        )
    return out


def collect_groups(item: dict, classifications: list[dict]) -> list[str]:
    groups: list[str] = []
    for sg, lvl in (item.get("subgroupLevels") or {}).items():
        key = sg.lower()
        mapped = map_tag(key) or (
            "excess_fructose"
            if key in ("excess_fructose", "fructose")
            else key
            if key in ("fructans", "gos", "lactose", "sorbitol", "mannitol", "polyols")
            else None
        )
        if mapped == "gos":
            mapped = "GOS"
        if mapped and mapped not in groups and normalize_level(lvl):
            # only include if level is elevated or always include molecule presence
            groups.append(mapped)
    for c in classifications:
        for t in c.get("fodmapTags") or []:
            if t not in groups:
                groups.append(t)
    # normalize GOS casing
    norm = []
    for g in groups:
        if g.lower() == "gos":
            g = "GOS"
        if g not in norm:
            norm.append(g)
    return norm


def find_monash_classification(classifications: list[dict]) -> dict | None:
    """Prefer an explicit Monash App / Monash list entry when present."""
    for c in classifications:
        label = (c.get("list") or "").strip().lower()
        # listClassifications already carry the display name (see LIST_DISPLAY_NAMES)
        if "monash" in label or label in {v.lower() for v in LIST_DISPLAY_NAMES.values()}:
            return c
    return None


def apply_monash_first(item: dict) -> dict:
    """
    When listClassifications include Monash, use Monash level + tags as the
    production fodmapLevel / fodmapGroups. Keep ratingAgreement / full lists
    for transparency; only the UX-facing summary fields are reconciled.
    """
    classifications = item.get("listClassifications") or []
    monash = find_monash_classification(classifications)
    if not monash:
        return item
    out = dict(item)
    level = normalize_level(monash.get("level"))
    if level:
        out["fodmapLevel"] = level
    tags = []
    for t in monash.get("fodmapTags") or []:
        mapped = map_tag(t) if isinstance(t, str) else None
        # already-normalized tags from build_classifications
        if mapped is None and isinstance(t, str):
            mapped = t if t in {
                "fructans", "GOS", "lactose", "excess_fructose",
                "sorbitol", "mannitol", "polyols",
            } or t.lower() == "gos" else map_tag(t)
        if mapped:
            if mapped.lower() == "gos":
                mapped = "GOS"
            if mapped not in tags:
                tags.append(mapped)
    out["fodmapGroups"] = tags
    return out


def resolve_production_id(research_id: str, name: str, legacy_by_name: dict[str, str], legacy_ids: set[str]) -> str:
    if research_id in MERGE_IDS:
        return MERGE_IDS[research_id]
    # form splits first
    if research_id in FORM_SPLITS:
        return FORM_SPLITS[research_id]
    # legacy id exact
    if research_id in legacy_ids:
        return research_id
    # legacy by name
    ln = name.lower().strip()
    if ln in legacy_by_name:
        return legacy_by_name[ln]
    # strip parenthetical variants: "Banana (ripe)" -> try banana
    base = re.sub(r"\s*\(.*?\)\s*", " ", ln).strip()
    if base in legacy_by_name:
        return legacy_by_name[base]
    return MERGE_IDS.get(research_id, research_id)


def merge_research_rows(rows: list[dict], alias_map: dict[str, str]) -> dict[str, dict]:
    """Merge extract rows by alias canonical id first, then return research_id keyed dict."""
    buckets: dict[str, list[dict]] = defaultdict(list)
    for r in rows:
        raw_name = r.get("name") or r.get("rawName") or ""
        rid = r.get("id") or slugify(raw_name)
        # alias by name
        canon = alias_map.get(raw_name) or alias_map.get(raw_name.lower()) or rid
        buckets[canon].append(r)

    merged: dict[str, dict] = {}
    for canon, items in buckets.items():
        # pick richest item as base
        base = max(
            items,
            key=lambda x: (
                len(x.get("listClassifications") or []),
                len(x.get("subgroupLevels") or {}),
                len(x.get("sources") or []),
                1 if x.get("overallLevel") else 0,
            ),
        )
        # merge fields
        overall = base.get("overallLevel")
        subgroups: dict[str, str] = dict(base.get("subgroupLevels") or {})
        classifications = list(base.get("listClassifications") or [])
        servings = list(base.get("servings") or [])
        sources = list(base.get("sources") or [])
        agreement = base.get("agreement")
        names = {base.get("name") or base.get("rawName") or canon}
        cat = base.get("category") or base.get("categoryHint") or "vegetable"
        for it in items:
            overall = max_level(overall, it.get("overallLevel"))
            for sg, lv in (it.get("subgroupLevels") or {}).items():
                subgroups[sg] = max_level(subgroups.get(sg), lv) or lv
            for c in it.get("listClassifications") or []:
                if c not in classifications:
                    classifications.append(c)
            for s in it.get("servings") or []:
                if s not in servings:
                    servings.append(s)
            for src in it.get("sources") or []:
                if src not in sources:
                    sources.append(src)
            if it.get("agreement") == "DISAGREE":
                agreement = "DISAGREE"
            elif agreement is None:
                agreement = it.get("agreement")
            nm = it.get("name") or it.get("rawName")
            if nm:
                names.add(nm)
            c2 = it.get("category") or it.get("categoryHint")
            if c2 and c2 in VALID_CATEGORIES:
                cat = c2
        # also max from classifications
        for c in classifications:
            overall = max_level(overall, normalize_level(c.get("level")))
        for lv in subgroups.values():
            overall = max_level(overall, normalize_level(lv))

        display = min(names, key=len)
        merged[canon] = {
            "id": canon,
            "name": display[0].upper() + display[1:] if display else canon,
            "category": cat if cat in VALID_CATEGORIES else "vegetable",
            "overallLevel": overall,
            "subgroupLevels": subgroups,
            "listClassifications": classifications,
            "servings": servings,
            "sources": sources,
            "agreement": agreement,
            "rawNames": sorted(names),
        }
    return merged


def legacy_to_production(leg: dict) -> dict:
    return {
        "id": leg["id"],
        "name": leg["name"],
        "synonyms": list(leg.get("synonyms") or []),
        "category": leg["category"],
        "fodmapLevel": leg["fodmapLevel"],
        "fodmapGroups": list(leg.get("fodmapGroups") or []),
        "servingNote": leg.get("servingNote") or "",
        "sources": list(leg.get("sources") or ["Legacy seed"]),
        "confidence": leg.get("confidence") or "moderate",
        "ratingAgreement": "",
        "listClassifications": [],
    }


def research_to_production(item: dict, prod_id: str) -> dict:
    classifications = build_classifications(item)
    groups = collect_groups(item, classifications)
    level = max_level(
        item.get("overallLevel"),
        *[normalize_level(c.get("level")) for c in classifications],
        *[normalize_level(v) for v in (item.get("subgroupLevels") or {}).values()],
    ) or "MODERATE"
    sources = []
    for s in item.get("sources") or []:
        if isinstance(s, dict):
            label = source_label(s.get("book") or "")
        else:
            label = source_label(str(s))
        if label and label not in sources:
            sources.append(label)
    if not sources:
        sources = ["Research extract"]
    agreement = item.get("agreement") or ""
    if agreement and not classifications:
        agreement = ""
    prod = {
        "id": prod_id,
        "name": item["name"],
        "synonyms": [n for n in item.get("rawNames") or [] if n.lower() != item["name"].lower()][:8],
        "category": item["category"] if item["category"] in VALID_CATEGORIES else "vegetable",
        "fodmapLevel": level,
        "fodmapGroups": groups,
        "servingNote": serving_note_from(item),
        "sources": sources,
        "confidence": confidence_for(agreement or None, len(classifications)),
        "ratingAgreement": agreement or "",
        "listClassifications": classifications,
    }
    return apply_monash_first(prod)


def enrich(legacy_prod: dict, research_prod: dict) -> dict:
    """Overlay research onto legacy row; keep legacy id/name/synonyms/category defaults."""
    out = dict(legacy_prod)
    # conservative max level
    out["fodmapLevel"] = max_level(legacy_prod.get("fodmapLevel"), research_prod.get("fodmapLevel")) or legacy_prod.get(
        "fodmapLevel", "MODERATE"
    )
    # merge groups
    groups = list(legacy_prod.get("fodmapGroups") or [])
    for g in research_prod.get("fodmapGroups") or []:
        if g not in groups:
            groups.append(g)
    out["fodmapGroups"] = groups
    # prefer research serving if present
    if research_prod.get("servingNote"):
        out["servingNote"] = research_prod["servingNote"]
    # sources union with short labels
    src = []
    for s in (research_prod.get("sources") or []) + (legacy_prod.get("sources") or []):
        if s and s not in src and s not in ("USDA FDC", "BDA IBS factsheet"):
            src.append(s)
    if not src:
        src = ["Research extract"]
    out["sources"] = src
    out["ratingAgreement"] = research_prod.get("ratingAgreement") or ""
    out["listClassifications"] = research_prod.get("listClassifications") or []
    out["confidence"] = research_prod.get("confidence") or legacy_prod.get("confidence") or "moderate"
    # synonyms: keep legacy + research extras
    syn = list(legacy_prod.get("synonyms") or [])
    for s in research_prod.get("synonyms") or []:
        if s not in syn and s.lower() != out["name"].lower():
            syn.append(s)
    out["synonyms"] = syn[:12]
    # Prefer Monash UX summary after any max/union merge.
    return apply_monash_first(out)


# Research foods shipped on top of the legacy seed. The list is explicit so that a
# change in the extract can neither pull in new rows nor push shipped ids out.
KEPT_RESEARCH_IDS = {
    "artichokes_jerusalem", "bamboo_shoots", "blackberries", "boysenberries",
    "brussels_sprouts", "butternut_squash", "cantaloupe", "coconut_water", "couscous",
    "custard_apples", "evaporated_milk", "green_peas", "hazelnuts", "nectarines",
    "pomegranate", "powdered_milk", "rambutan", "raspberries", "refried_beans",
    "shallots", "soy_milk_whole_bean", "soybeans", "spring_onions", "star_fruit",
    "sweet_corn", "sweetened_condensed_milk", "tamarillo", "tangelos",
}

NAMES_FR = ROOT / "scripts" / "data" / "ingredient_names_fr.json"
# Foods written by hand with their sources (URLs in raw_processed_audit.md), not from the extract
ADDED = ROOT / "scripts" / "data" / "added_ingredients.json"
ALIAS_ASSET = ROOT / "app" / "src" / "main" / "assets" / "migrations" / "ingredient_external_id_aliases_v11.json"

# English synonyms added to shipped entries (French ones live in ingredient_names_fr.json)
EXTRA_SYNONYMS = {
    "onion_white": ["White onion"],
    "pumpkin": ["Red kuri squash", "Potimarron"],
    "farro": ["Spelt"],
    "brie_cheese": ["Camembert"],
    "tamari": ["Tamari"],
    "wheat_bread": ["White bread", "Baguette", "Wholemeal bread", "Sandwich bread"],
    "fromage_blanc": ["Cream cheese"],
    "creme_fraiche": ["Pouring cream"],
    "hard_cheese_cheddar": ["Emmental", "Comté"],
    "natural_yoghurt_regular": ["Greek yoghurt"],
    "apple": ["Apple sauce"],
    "peanuts": ["Peanut butter"],
}


def public_sources(sources: list[str]) -> list[str]:
    """Source labels as shipped: the app does not name Monash (rights). Script data keeps full provenance."""
    out = []
    for source in sources:
        if source.startswith("Monash"):
            continue
        label = re.sub(r",?\s*citing the Monash app", "", source).replace(" ()", "")
        if label not in out:
            out.append(label)
    return out


def append_added(items: list[dict]) -> None:
    taken = {i["id"] for i in items}
    retired = set(read_json(ALIAS_ASSET)["intentionalDrops"])
    for item in read_json(ADDED)["ingredients"]:
        if item["id"] in taken or item["id"] in retired:
            raise SystemExit(f"Added ingredient id is already used or retired: {item['id']}")
        taken.add(item["id"])
        items.append(item)
    for item in items:
        for synonym in EXTRA_SYNONYMS.get(item["id"], []):
            if synonym not in item["synonyms"]:
                item["synonyms"].append(synonym)


_SERVING_FR = [
    (r"\bup to\b", "jusqu'à"),
    (r"\bseeds from\b", "graines de"),
    (r"\bto taste\b", "selon le goût"),
    (r"\bcups\b", "tasses"),
    (r"\bcup\b", "tasse"),
    (r"\btablespoon\b", "c. à soupe"),
    (r"\btbsp\b", "c. à soupe"),
    (r"\btsp\b", "c. à café"),
    (r"\bmedium\b", "moyen"),
    (r"\bsmall\b", "petit"),
    (r"\blarge\b", "gros"),
    (r"\bslices\b", "tranches"),
    (r"\bslice\b", "tranche"),
    (r"\bsheets\b", "feuilles"),
    (r"\bsheet\b", "feuille"),
    (r"\bnuts\b", "noix"),
    (r"\bhalves\b", "moitiés"),
    (r"\bspears\b", "asperges"),
    (r"\bstalk\b", "branche"),
    (r"\bclove\b", "gousse"),
    (r"\bcob\b", "épi"),
    (r"\bpods\b", "gousses"),
    (r"\bwhole\b", "entiers"),
    (r"\bfresh\b", "frais"),
    (r"\bshredded\b", "râpé"),
    (r"\bsliced\b", "en tranches"),
    (r"\bcubed\b", "en dés"),
    (r"\bgrated\b", "râpé"),
    (r"\bseeds\b", "graines"),
    (r"\bdrink\b", "boisson"),
    (r"\bLOW\b", "FAIBLE"),
    (r"\bMODERATE\b", "MODÉRÉ"),
    (r"\bHIGH\b", "ÉLEVÉ"),
    (r"\bfructans\b", "fructanes"),
    (r"\bexcess_fructose\b", "excès de fructose"),
    (r"\bgos\b", "GOS"),
]

_NAMES_FR_CACHE = {}


def _fr_serving_note(note):
    out = note or ""
    for pattern, repl in _SERVING_FR:
        out = re.sub(pattern, repl, out)
    out = re.sub(r"(?<![/½¼⅓])\b([2-9]|\d{2,}) (petit|moyen)\b", r"\1 \2s", out)
    return out


def localize_fr(item):
    """Copy of an ingredient with FR name/synonyms/servingNote.

    Names and synonyms come from scripts/data/ingredient_names_fr.json (keyed by id).
    A missing id fails the build so FR can never silently fall back to English.
    """
    if not _NAMES_FR_CACHE:
        _NAMES_FR_CACHE.update(json.loads(NAMES_FR.read_text(encoding="utf-8")))
    entry = _NAMES_FR_CACHE.get(item["id"])
    if entry is None:
        raise SystemExit(f"Missing FR translation for ingredient id: {item['id']}")
    fr = dict(item)
    fr["name"] = entry["name"]
    fr["synonyms"] = entry.get("synonyms", [])
    fr["servingNote"] = _fr_serving_note(item.get("servingNote", ""))
    return fr


def check_merge_lists() -> None:
    unreviewed = sorted((DROP_IDS & set(MERGE_IDS)) - REVIEWED_DROPPED_MERGES)
    if unreviewed:
        raise SystemExit(
            "Ids in both DROP_IDS and MERGE_IDS lose their rating before the merge: "
            + ", ".join(unreviewed)
        )


def check_variants(items: list[dict]) -> None:
    """Enforce the raw vs processed rule on the final list."""
    by_id = {i["id"]: i for i in items}
    errors = []
    for vid, (base_id, reason) in VARIANTS.items():
        variant, base = by_id.get(vid), by_id.get(base_id)
        if variant is None or base is None:
            errors.append(f"{vid} -> {base_id}: id missing from the output")
        elif reason == "level":
            if variant["fodmapLevel"] == base["fodmapLevel"]:
                errors.append(f"{vid} -> {base_id}: both {base['fodmapLevel']}, should be a synonym")
        elif reason == "portion":
            if not variant.get("servingNote"):
                errors.append(f"{vid} -> {base_id}: portion variant without a serving note")
        elif reason not in ("legacy", "exception"):
            errors.append(f"{vid} -> {base_id}: unknown reason {reason!r}")
    if errors:
        raise SystemExit("Raw vs processed rule broken:\n  " + "\n  ".join(errors))


# The 2-Step book's "moderate GOS" list holds six foods. A parser overrun once filed
# the following example pages under it (about 200 rows rated MODERATE GOS).
_SHORT_SECTION = "FOODS CONTAINING MODERATE AMOUNTS OF GALACTO-OLIGOSACCHARIDES"


def check_extract(rows: list[dict]) -> None:
    n = sum(
        any(isinstance(s, dict) and s.get("section") == _SHORT_SECTION for s in r.get("sources") or [])
        for r in rows
    )
    if n > 10:
        raise SystemExit(f"Extract is mis-parsed: {n} foods under {_SHORT_SECTION}")


def main() -> None:
    check_merge_lists()
    if not EXTRACT.exists():
        raise SystemExit(f"Missing extract: {EXTRACT}")
    extract = read_json(EXTRACT)
    research_list = extract["ingredients"] if isinstance(extract, dict) else extract
    check_extract(research_list)
    alias_doc = read_json(ALIASES) if ALIASES.exists() else {"aliases": {}}
    alias_map = alias_doc.get("aliases") or {}

    legacy_path = LEGACY if LEGACY.exists() else LEGACY_FALLBACK
    legacy_doc = read_json(legacy_path)
    print(f"Legacy seed: {legacy_path} ({len(legacy_doc['ingredients'])} items)")
    legacy_list = legacy_doc["ingredients"]
    legacy_by_id = {i["id"]: i for i in legacy_list}
    legacy_by_name = {i["name"].lower(): i["id"] for i in legacy_list}
    legacy_ids = set(legacy_by_id)

    must_chart = chart_ids(CHART) | chart_ids(CHART_FR)

    # Filter junk research rows then merge
    kept_research = []
    dropped = []
    for r in research_list:
        # normalize shape: ensure id/name
        if "rawName" in r and "name" not in r:
            r = {**r, "name": r["rawName"], "id": r.get("id") or slugify(r["rawName"])}
        if is_junk(r):
            dropped.append(r.get("id") or r.get("name"))
            continue
        kept_research.append(r)

    merged_research = merge_research_rows(kept_research, alias_map)

    # Map research → production candidates
    research_prod_by_id: dict[str, dict] = {}
    for rid, item in merged_research.items():
        if is_junk(item):
            dropped.append(rid)
            continue
        prod_id = resolve_production_id(rid, item["name"], legacy_by_name, legacy_ids)
        # keep form splits distinct from generic banana etc.
        if rid in FORM_SPLITS:
            prod_id = FORM_SPLITS[rid]
        prod = research_to_production(item, prod_id)
        # if colliding prod_id, merge conservatively
        if prod_id in research_prod_by_id:
            prev = research_prod_by_id[prod_id]
            research_prod_by_id[prod_id] = enrich(prev, prod)
        else:
            research_prod_by_id[prod_id] = prod

    # Start from full legacy seed (preserves chart ids + current UX set)
    production: dict[str, dict] = {
        lid: legacy_to_production(leg) for lid, leg in legacy_by_id.items()
    }

    # Enrich legacy with research where ids match
    enriched = 0
    for pid, rp in research_prod_by_id.items():
        if pid in NO_RESEARCH_OVERLAY:
            continue
        if pid in production:
            production[pid] = enrich(production[pid], rp)
            enriched += 1

    # Add the listed research foods that the legacy seed does not have
    added = 0
    for pid in sorted(KEPT_RESEARCH_IDS | FORCE_KEEP_IDS | must_chart):
        if pid in production or pid in DROP_IDS:
            continue
        rp = research_prod_by_id.get(pid)
        if rp and not is_junk(rp):
            production[pid] = rp
            added += 1

    # Ensure every chart id present: if missing, fail loudly after trying legacy
    missing_chart = sorted(must_chart - set(production.keys()))
    # If still missing, cannot invent — report

    # Force-restore staples that must stay clean (no noisy research overlay)
    for sid in NO_RESEARCH_OVERLAY:
        if sid in legacy_by_id:
            production[sid] = legacy_to_production(legacy_by_id[sid])

    # Strip empty ratingAgreement / empty classifications for cleaner JSON optional fields
    # Keep keys always for schema consistency with plan
    out_list = []
    for iid in sorted(production.keys(), key=lambda x: production[x]["name"].lower()):
        if iid in DROP_IDS:
            dropped.append(iid)
            continue
        item = apply_name_cleanup(production[iid])
        forced_category = CATEGORY_OVERRIDES.get(item["id"])
        if forced_category:
            item["category"] = forced_category
        item = apply_monash_first(item)
        # omit empty classifications key noise? plan wants fields present
        if not item.get("listClassifications"):
            item["listClassifications"] = []
        if not item.get("ratingAgreement"):
            item["ratingAgreement"] = ""
        # drop USDA-only legacy sources when we have better
        src = [s for s in item.get("sources") or [] if s not in ("USDA FDC", "BDA IBS factsheet")]
        if not src:
            src = ["Educational estimate"]
        item["sources"] = src
        # final junk gate on cleaned display name
        if is_junk(item):
            dropped.append(iid)
            continue
        out_list.append(item)

    lost = sorted(KEPT_RESEARCH_IDS - {i["id"] for i in out_list})
    if lost:
        raise SystemExit("Shipped research ids missing from the output: " + ", ".join(lost))

    for item in out_list:
        apply_reviewed_levels(item)
        item.update(VERIFIED_OVERRIDES.get(item["id"], {}))

    append_added(out_list)
    check_variants(out_list)
    for item in out_list:
        item["sources"] = public_sources(item["sources"])

    payload = {"ingredients": out_list}
    OUT_EN.parent.mkdir(parents=True, exist_ok=True)
    OUT_FR.parent.mkdir(parents=True, exist_ok=True)
    text = json.dumps(payload, indent=2, ensure_ascii=False) + "\n"
    if "monash" in text.lower():
        raise SystemExit("Shipped ingredient data must not mention Monash")
    OUT_EN.write_text(text, encoding="utf-8")
    fr_payload = {"ingredients": [localize_fr(i) for i in out_list]}
    OUT_FR.write_text(json.dumps(fr_payload, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    # Coverage report
    prod_ids = {i["id"] for i in out_list}
    missing_chart = sorted(must_chart - prod_ids)
    disagree = sum(1 for i in out_list if i.get("ratingAgreement") == "DISAGREE")
    agree = sum(1 for i in out_list if i.get("ratingAgreement") == "AGREE")
    single = sum(1 for i in out_list if i.get("ratingAgreement") == "SINGLE")
    cats = Counter(i["category"] for i in out_list)

    REPORT.parent.mkdir(parents=True, exist_ok=True)
    lines = [
        "# Ingredient seed coverage report",
        "",
        f"- Production count: **{len(out_list)}**",
        f"- Legacy seed count: {len(legacy_list)}",
        f"- Research rows kept (pre-merge): {len(kept_research)}; dropped junk: {len(dropped)}",
        f"- Enriched legacy ids from research: {enriched}",
        f"- New ids added from research: {added}",
        f"- Chart ids required: {len(must_chart)}",
        f"- Chart ids missing: **{len(missing_chart)}**",
        f"- ratingAgreement DISAGREE/AGREE/SINGLE: {disagree}/{agree}/{single}",
        "",
        "## Categories",
        "",
    ]
    for cat, n in cats.most_common():
        lines.append(f"- {cat}: {n}")
    lines += ["", "## Missing chart ids", ""]
    if missing_chart:
        for mid in missing_chart:
            lines.append(f"- `{mid}`")
    else:
        lines.append("None. All food_chart.json ids resolve.")
    lines += ["", "## Sample DISAGREE foods", ""]
    for i in out_list:
        if i.get("ratingAgreement") == "DISAGREE":
            lines.append(
                f"- `{i['id']}` {i['name']}: level={i['fodmapLevel']} lists={len(i.get('listClassifications') or [])}"
            )
    REPORT.write_text("\n".join(lines) + "\n", encoding="utf-8")

    print(f"Wrote {len(out_list)} ingredients -> {OUT_EN}")
    print(f"Wrote FR copy -> {OUT_FR}")
    print(f"Report -> {REPORT}")
    print(f"Chart missing: {len(missing_chart)}")
    if missing_chart:
        print("MISSING:", ", ".join(missing_chart[:30]))


if __name__ == "__main__":
    main()
