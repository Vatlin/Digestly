# Generates app/src/main/assets/ingredients.json (canonical ~150-200 raw ingredients)
# Fields per item: n=name, l=fodmapLevel, fg=fodmapGroups, sy=synonyms, s=servingNote
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$output = Join-Path $root "app\src\main\assets\ingredients.json"

$categories = @{
    vegetable = @(
        @{ n = "Spinach"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Carrot"; l = "LOW"; fg = @(); sy = @(); s = "1 medium" }
        @{ n = "Zucchini"; l = "LOW"; fg = @(); sy = @(); s = "1 cup sliced" }
        @{ n = "Eggplant"; l = "LOW"; fg = @(); sy = @("aubergine"); s = "1 cup cubed" }
        @{ n = "Tomato"; l = "LOW"; fg = @(); sy = @(); s = "1 medium" }
        @{ n = "Cucumber"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup sliced" }
        @{ n = "Bell pepper (red)"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Broccoli"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Green beans"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Lettuce (romaine)"; l = "LOW"; fg = @(); sy = @(); s = "2 cups" }
        @{ n = "Onion (white)"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Garlic"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1 clove" }
        @{ n = "Cauliflower"; l = "HIGH"; fg = @("mannitol"); sy = @(); s = "1 cup" }
        @{ n = "Mushrooms (button)"; l = "HIGH"; fg = @("mannitol"); sy = @(); s = "1/2 cup" }
        @{ n = "Asparagus"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "5 spears" }
        @{ n = "Artichoke"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Leek (bulb)"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Snow peas"; l = "MODERATE"; fg = @("GOS"); sy = @(); s = "5 pods" }
        @{ n = "Beetroot"; l = "HIGH"; fg = @("GOS"); sy = @("beet"); s = "2 slices" }
        @{ n = "Sweet potato"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Celery"; l = "LOW"; fg = @(); sy = @(); s = "1 stalk" }
        @{ n = "Avocado"; l = "MODERATE"; fg = @("sorbitol"); sy = @(); s = "1/8 fruit" }
        @{ n = "Pumpkin"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Potato (white)"; l = "LOW"; fg = @(); sy = @(); s = "1 medium" }
        @{ n = "Kale"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Bok choy"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Cabbage (green)"; l = "LOW"; fg = @(); sy = @(); s = "1 cup shredded" }
        @{ n = "Radish"; l = "LOW"; fg = @(); sy = @(); s = "4 slices" }
        @{ n = "Turnip"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Swede"; l = "LOW"; fg = @(); sy = @("rutabaga"); s = "1/2 cup" }
        @{ n = "Okra"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Bitter melon"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Water spinach"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Napa cabbage"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Daikon radish"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Lotus root"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Amaranth leaves"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Taro root"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Yuca"; l = "LOW"; fg = @(); sy = @("cassava"); s = "1/2 cup" }
        @{ n = "Enoki mushroom"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Shiitake mushroom"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Oyster mushroom"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Seaweed (nori)"; l = "LOW"; fg = @(); sy = @(); s = "1 sheet" }
        @{ n = "Wakame"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
    )
    fruit = @(
        @{ n = "Banana (unripe)"; l = "LOW"; fg = @(); sy = @(); s = "1 medium" }
        @{ n = "Banana (ripe)"; l = "MODERATE"; fg = @("fructans"); sy = @(); s = "1 medium" }
        @{ n = "Blueberries"; l = "LOW"; fg = @(); sy = @(); s = "1/4 cup" }
        @{ n = "Strawberries"; l = "LOW"; fg = @(); sy = @(); s = "5 medium" }
        @{ n = "Orange"; l = "LOW"; fg = @(); sy = @(); s = "1 medium" }
        @{ n = "Grapes"; l = "LOW"; fg = @(); sy = @(); s = "6 fruits" }
        @{ n = "Kiwi"; l = "LOW"; fg = @(); sy = @(); s = "2 small" }
        @{ n = "Pineapple"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Honeydew melon"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Apple"; l = "HIGH"; fg = @("fructose","sorbitol"); sy = @(); s = "1 medium" }
        @{ n = "Pear"; l = "HIGH"; fg = @("fructose","sorbitol"); sy = @(); s = "1 medium" }
        @{ n = "Mango"; l = "HIGH"; fg = @("fructose"); sy = @(); s = "1/2 cup" }
        @{ n = "Watermelon"; l = "MODERATE"; fg = @("fructose"); sy = @(); s = "1 cup" }
        @{ n = "Cherries"; l = "MODERATE"; fg = @("fructose","sorbitol"); sy = @(); s = "10 fruits" }
        @{ n = "Peach"; l = "MODERATE"; fg = @("sorbitol"); sy = @(); s = "1 medium" }
        @{ n = "Plum"; l = "MODERATE"; fg = @("sorbitol"); sy = @(); s = "2 small" }
        @{ n = "Apricot"; l = "MODERATE"; fg = @("sorbitol"); sy = @(); s = "2 fruits" }
        @{ n = "Dates"; l = "MODERATE"; fg = @("fructose"); sy = @(); s = "3 fruits" }
        @{ n = "Prunes"; l = "HIGH"; fg = @("sorbitol"); sy = @(); s = "3 fruits" }
        @{ n = "Coconut"; l = "LOW"; fg = @(); sy = @(); s = "1/4 cup" }
        @{ n = "Plantain"; l = "LOW"; fg = @(); sy = @(); s = "1 medium" }
        @{ n = "Breadfruit"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Jackfruit (ripe)"; l = "MODERATE"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Lychee"; l = "MODERATE"; fg = @(); sy = @(); s = "5 fruits" }
        @{ n = "Passion fruit"; l = "LOW"; fg = @(); sy = @(); s = "2 fruits" }
        @{ n = "Papaya"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Guava"; l = "LOW"; fg = @(); sy = @(); s = "1 fruit" }
        @{ n = "Dragon fruit"; l = "LOW"; fg = @(); sy = @("pitaya"); s = "1 cup" }
        @{ n = "Persimmon"; l = "MODERATE"; fg = @(); sy = @(); s = "1 fruit" }
        @{ n = "Fig"; l = "MODERATE"; fg = @(); sy = @(); s = "2 fruits" }
    )
    grain = @(
        @{ n = "Rice (white)"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Rice (brown)"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Quinoa"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Oats (rolled)"; l = "LOW"; fg = @(); sy = @(); s = "1/2 cup" }
        @{ n = "Corn (polenta)"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Millet"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Buckwheat"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Sorghum"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Wheat bread"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1 slice" }
        @{ n = "Wheat pasta"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1 cup" }
        @{ n = "Rye bread"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1 slice" }
        @{ n = "Barley"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Spelt sourdough bread"; l = "MODERATE"; fg = @("fructans"); sy = @(); s = "1 slice" }
        @{ n = "Gluten-free bread"; l = "LOW"; fg = @(); sy = @(); s = "1 slice" }
        @{ n = "Gluten-free pasta"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Rice noodles"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Udon noodles"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Soba noodles"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Corn tortilla"; l = "LOW"; fg = @(); sy = @(); s = "1 tortilla" }
        @{ n = "Rice paper"; l = "LOW"; fg = @(); sy = @(); s = "2 sheets" }
        @{ n = "Couscous (gluten-free)"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Teff"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Farro"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Freekeh"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Bulgur wheat"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Semolina"; l = "HIGH"; fg = @("fructans"); sy = @(); s = "1/2 cup" }
        @{ n = "Tapioca"; l = "LOW"; fg = @(); sy = @(); s = "1/4 cup" }
        @{ n = "Arrowroot"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
    )
    animal = @(
        @{ n = "Chicken breast"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Beef steak (lean)"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Pork chop (lean)"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Turkey breast"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Lamb leg"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Salmon"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Tuna"; l = "LOW"; fg = @(); sy = @(); s = "95 g" }
        @{ n = "Cod"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Shrimp"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Egg"; l = "LOW"; fg = @(); sy = @(); s = "1 large" }
    )
    legume = @(
        @{ n = "Chickpeas"; l = "HIGH"; fg = @("GOS"); sy = @("garbanzo"); s = "1/4 cup" }
        @{ n = "Lentils"; l = "HIGH"; fg = @("GOS"); sy = @(); s = "1/4 cup" }
        @{ n = "Black beans"; l = "HIGH"; fg = @("GOS"); sy = @(); s = "1/4 cup" }
        @{ n = "Kidney beans"; l = "HIGH"; fg = @("GOS"); sy = @(); s = "1/4 cup" }
        @{ n = "Butter beans"; l = "HIGH"; fg = @("GOS"); sy = @(); s = "1/4 cup" }
        @{ n = "Tofu (firm)"; l = "LOW"; fg = @(); sy = @(); s = "170 g" }
        @{ n = "Tempeh"; l = "LOW"; fg = @(); sy = @(); s = "100 g" }
        @{ n = "Peanuts"; l = "LOW"; fg = @(); sy = @(); s = "32 nuts" }
    )
    dairy = @(
        @{ n = "Hard cheese (cheddar)"; l = "LOW"; fg = @(); sy = @(); s = "40 g" }
        @{ n = "Brie cheese"; l = "LOW"; fg = @(); sy = @(); s = "40 g" }
        @{ n = "Feta cheese"; l = "LOW"; fg = @(); sy = @(); s = "40 g" }
        @{ n = "Mozzarella cheese"; l = "LOW"; fg = @(); sy = @(); s = "40 g" }
        @{ n = "Parmesan cheese"; l = "LOW"; fg = @(); sy = @(); s = "20 g" }
        @{ n = "Greek yoghurt (lactose-free)"; l = "LOW"; fg = @(); sy = @(); s = "170 g" }
        @{ n = "Natural yoghurt (regular)"; l = "HIGH"; fg = @("lactose"); sy = @(); s = "170 g" }
        @{ n = "Cream"; l = "HIGH"; fg = @("lactose"); sy = @(); s = "2 tbsp" }
        @{ n = "Butter"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
    )
    nut_seed = @(
        @{ n = "Almonds"; l = "MODERATE"; fg = @("GOS"); sy = @(); s = "10 nuts" }
        @{ n = "Walnuts"; l = "LOW"; fg = @(); sy = @(); s = "10 halves" }
        @{ n = "Macadamias"; l = "LOW"; fg = @(); sy = @(); s = "10 nuts" }
        @{ n = "Pecans"; l = "LOW"; fg = @(); sy = @(); s = "10 halves" }
        @{ n = "Cashews"; l = "MODERATE"; fg = @("GOS"); sy = @(); s = "10 nuts" }
        @{ n = "Pistachios"; l = "MODERATE"; fg = @("GOS","fructans"); sy = @(); s = "15 nuts" }
        @{ n = "Pine nuts"; l = "MODERATE"; fg = @("GOS"); sy = @(); s = "1 tbsp" }
        @{ n = "Chia seeds"; l = "LOW"; fg = @(); sy = @(); s = "2 tbsp" }
        @{ n = "Flax seeds"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Pumpkin seeds"; l = "LOW"; fg = @(); sy = @(); s = "2 tbsp" }
        @{ n = "Sunflower seeds"; l = "LOW"; fg = @(); sy = @(); s = "2 tbsp" }
        @{ n = "Sesame seeds"; l = "LOW"; fg = @(); sy = @(); s = "2 tbsp" }
        @{ n = "Psyllium husk"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
    )
    condiment = @(
        @{ n = "Salt"; l = "LOW"; fg = @(); sy = @(); s = "to taste" }
        @{ n = "Black pepper"; l = "LOW"; fg = @(); sy = @(); s = "to taste" }
        @{ n = "Basil"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Parsley"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Coriander"; l = "LOW"; fg = @(); sy = @("cilantro"); s = "1 tbsp" }
        @{ n = "Mint"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Oregano"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp" }
        @{ n = "Thyme"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp" }
        @{ n = "Rosemary"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp" }
        @{ n = "Cumin"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp" }
        @{ n = "Paprika"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp" }
        @{ n = "Turmeric"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp" }
        @{ n = "Ginger"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp grated" }
        @{ n = "Chives"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Garlic-infused oil"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Olive oil"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Coconut oil"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Vegetable oil"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Sunflower oil"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Canola oil"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Ghee"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Miso paste"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Tamari"; l = "LOW"; fg = @(); sy = @("gluten-free soy sauce"); s = "1 tbsp" }
        @{ n = "Nutritional yeast"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Sugar (white)"; l = "LOW"; fg = @(); sy = @(); s = "1 tsp" }
        @{ n = "Maple syrup"; l = "LOW"; fg = @(); sy = @(); s = "1 tbsp" }
        @{ n = "Honey"; l = "HIGH"; fg = @("fructose"); sy = @(); s = "1 tsp" }
        @{ n = "Agave syrup"; l = "HIGH"; fg = @("fructose"); sy = @(); s = "1 tsp" }
        @{ n = "Stevia"; l = "LOW"; fg = @(); sy = @(); s = "to taste" }
    )
    beverage = @(
        @{ n = "Water"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Black tea"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Green tea"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Peppermint tea"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Coffee"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Orange juice"; l = "HIGH"; fg = @("fructose"); sy = @(); s = "125 ml" }
        @{ n = "Apple juice"; l = "HIGH"; fg = @("fructose"); sy = @(); s = "125 ml" }
        @{ n = "Cow's milk"; l = "HIGH"; fg = @("lactose"); sy = @(); s = "1 cup" }
        @{ n = "Lactose-free milk"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Coconut milk"; l = "LOW"; fg = @(); sy = @(); s = "1/4 cup" }
        @{ n = "Almond milk (unsweetened)"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
        @{ n = "Soy milk (soy protein)"; l = "LOW"; fg = @(); sy = @(); s = "1 cup" }
    )
}

$items = New-Object System.Collections.Generic.List[object]
$seen = @{}

function Add-Ingredient($name, $category, $level, $groups, $synonyms, $serving) {
    $id = ($name.ToLower() -replace '[^a-z0-9]+', '_').Trim('_')
    if ($seen.ContainsKey($id)) { return }
    $seen[$id] = $true
    $items.Add([ordered]@{
        id = $id
        name = $name
        synonyms = $synonyms
        category = $category
        fodmapLevel = $level
        fodmapGroups = $groups
        servingNote = $serving
        sources = @("USDA FDC", "BDA IBS factsheet")
        confidence = "moderate"
    })
}

foreach ($cat in $categories.Keys) {
    foreach ($item in $categories[$cat]) {
        $groups = @()
        if ($item.fg) { $groups = @($item.fg) }
        $syns = @()
        if ($item.sy) { $syns = @($item.sy) }
        Add-Ingredient $item.n $cat $item.l $groups $syns $item.s
    }
}

$json = @{ ingredients = $items } | ConvertTo-Json -Depth 6
New-Item -ItemType Directory -Force -Path (Split-Path $output) | Out-Null
[System.IO.File]::WriteAllText($output, $json)
Write-Host "Generated $($items.Count) ingredients -> $output"
