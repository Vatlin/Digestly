# Thin wrapper: builds production ingredients from Docs research extract.
# Prefer: python scripts/build_canonical_ingredients.py
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$script = Join-Path $PSScriptRoot "build_canonical_ingredients.py"
python $script
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
