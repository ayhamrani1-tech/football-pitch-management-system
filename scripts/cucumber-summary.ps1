# Prints a per-feature summary of target/cucumber-reports/cucumber.json and the first error of every failed scenario.
$ErrorActionPreference = 'Stop'
$path = Join-Path $PSScriptRoot '..\target\cucumber-reports\cucumber.json'
if (-not (Test-Path $path)) { Write-Error "No Cucumber report at $path - run the tests first." }
$features = Get-Content $path -Raw -Encoding UTF8 | ConvertFrom-Json
$total = 0; $failed = 0
foreach ($f in $features) {
    $scenarios = @($f.elements | Where-Object { $_.type -eq 'scenario' })
    $bad = @($scenarios | Where-Object { @($_.steps | Where-Object { $_.result.status -ne 'passed' }).Count -gt 0 })
    $total += $scenarios.Count; $failed += $bad.Count
    '{0,-60} scenarios={1,2} failed={2}' -f $f.name, $scenarios.Count, $bad.Count
    foreach ($s in $bad) {
        $step = @($s.steps | Where-Object { $_.result.status -ne 'passed' })[0]
        $msg = if ($step.result.error_message) { ($step.result.error_message -split "`n")[0] } else { '' }
        '    FAILED: {0}' -f $s.name
        '      step: {0}{1} [{2}] {3}' -f $step.keyword, $step.name, $step.result.status, $msg
    }
}
"TOTAL scenarios=$total failed=$failed"
