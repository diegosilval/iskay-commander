<#
.SYNOPSIS
  Extrae del CHANGELOG la sección de una versión (sin el encabezado).

.DESCRIPTION
  Busca el encabezado "## [X.Y.Z]" (con o sin fecha) y devuelve las líneas hasta el
  siguiente "## [" o hasta las definiciones de enlaces del final ("[x]: url").
  Si la sección no existe o está vacía, no escribe nada y termina con código 0:
  quien la llama decide qué hacer (el workflow usa entonces --generate-notes).

.EXAMPLE
  ./.github/scripts/release-notes.ps1 -Version 0.2.0 -Path CHANGELOG.md
#>
param(
    [Parameter(Mandatory)] [string] $Version,
    [string] $Path = 'CHANGELOG.md'
)

$header = '^##\s+\[' + [regex]::Escape($Version) + '\](\s|$)'
$inside = $false
$lines = [System.Collections.Generic.List[string]]::new()

foreach ($line in Get-Content -LiteralPath $Path -Encoding utf8) {
    if (-not $inside) {
        if ($line -match $header) { $inside = $true }
        continue
    }
    if ($line -match '^##\s+\[' -or $line -match '^\[[^\]]+\]:\s') { break }
    $lines.Add($line)
}

# Quita las líneas en blanco del principio y del final.
while ($lines.Count -gt 0 -and [string]::IsNullOrWhiteSpace($lines[0])) { $lines.RemoveAt(0) }
while ($lines.Count -gt 0 -and [string]::IsNullOrWhiteSpace($lines[$lines.Count - 1])) { $lines.RemoveAt($lines.Count - 1) }

$lines
