param(
    [Parameter(Mandatory = $true)][string]$BundlePath,
    [string]$JavaHome = 'C:/Program Files/Eclipse Adoptium/jdk-21.0.8.9-hotspot',
    [string]$PluginsDirectory,
    [switch]$WidthOnly
)
$ErrorActionPreference = 'Stop'
$repository = [IO.Path]::GetFullPath("$PSScriptRoot/../../..")
if (-not $PluginsDirectory) {
    $PluginsDirectory = "$repository/is-designer/releng/org.obeonetwork.is.designer.product/target/products/org.obeonetwork.is.designer.branding.product/win32/win32/x86_64/ISDesigner/plugins"
}
$BundlePath = (Resolve-Path -LiteralPath $BundlePath).Path
$sourceRoot = "$PSScriptRoot/src"
$classes = "$PSScriptRoot/target/test-classes"
New-Item -ItemType Directory -Force -Path $classes | Out-Null
$models = "$PSScriptRoot/models"
if (Test-Path -LiteralPath $models) {
    New-Item -ItemType Directory -Force -Path "$classes/models" | Out-Null
    Get-ChildItem -LiteralPath $models -File | ForEach-Object {
        Copy-Item -LiteralPath $_.FullName -Destination "$classes/models" -Force
    }
}
$sources = @(Get-ChildItem -LiteralPath $sourceRoot -Recurse -Filter '*Test.java' -File | Sort-Object FullName)
if ($WidthOnly) { $sources = @($sources | Where-Object Name -eq 'CompoundNodeMinimumSizeTest.java') }
$testNames = @($sources | ForEach-Object {
    $_.FullName.Substring($sourceRoot.Length + 1).Replace('\', '.').Replace('/', '.') -replace '\.java$', ''
})
if (-not $sources.Count) { throw 'No regression test sources found.' }
$classPath = "$BundlePath;$PluginsDirectory/*"
& "$JavaHome/bin/javac.exe" --release 11 -cp $classPath -d $classes @($sources.FullName)
if ($LASTEXITCODE -ne 0) { throw 'Regression test compilation failed.' }
& "$JavaHome/bin/java.exe" -ea -cp "$classes;$classPath" org.junit.runner.JUnitCore @testNames
if ($LASTEXITCODE -ne 0) { throw 'Layered regression tests failed.' }
