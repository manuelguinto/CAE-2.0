[CmdletBinding()]
param([Parameter(Mandatory)][ValidatePattern('^CAE-[0-9]{3}$')][string]$Mission)
. "$PSScriptRoot/Multimotor.ps1"
$management = Join-Path $PSScriptRoot '../../management'
$ledger = Join-Path $management '.multimotor/events.jsonl'
$config = Get-Content "$PSScriptRoot/engines.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$history = @()
if (Test-Path -LiteralPath $ledger) {
    $history = @(Get-Content -LiteralPath $ledger -Encoding UTF8 | ForEach-Object { ConvertFrom-Json -InputObject $_ })
}
function Publish-Page($Name, $Template, $Update) {
    $path = Join-Path $management "status/$Name"
    $html = Get-Content -LiteralPath $path -Encoding UTF8 -Raw
    $dataPattern = '(?s)(<script type="application/json" id="mission-data">)(.*?)(</script>)'
    $match = [regex]::Match($html, $dataPattern)
    if (-not $match.Success) { throw 'Missing mission JSON.' }
    $data = $match.Groups[2].Value | ConvertFrom-Json
    & $Update $data
    $data.updatedAt = [datetimeoffset]::Now.ToString('o')
    $templateText = Get-Content -LiteralPath (Join-Path $management "templates/$Template") -Encoding UTF8 -Raw
    $output = $templateText.Replace('"__CAE_MISSION_JSON__"', (($data | ConvertTo-Json -Depth 30 -Compress).Replace('<','\u003C')))
    $temporary = "$path.$([guid]::NewGuid().ToString('N')).tmp"
    try {
        [IO.File]::WriteAllText($temporary, $output, [Text.UTF8Encoding]::new($false))
        [IO.File]::Replace($temporary, $path, [NullString]::Value)
    } finally {
        if ([IO.File]::Exists($temporary)) { [IO.File]::Delete($temporary) }
    }
}
Publish-Page "$Mission-STATUS.html" 'MISSION_STATUS_TEMPLATE.html' {
    param($data)
    $missionEvents = @($history | Where-Object mission -eq $Mission)
    $data | Add-Member -Force NoteProperty engines @(Get-EngineSummary $missionEvents $config)
    foreach ($activity in $data.activities) {
        $latest = $missionEvents | Where-Object activity -eq $activity.id | Select-Object -Last 1
        if ($latest) { $activity | Add-Member -Force NoteProperty execution $latest }
    }
}
Publish-Page 'index.html' 'MISSION_DASHBOARD_TEMPLATE.html' {
    param($data)
    $data | Add-Member -Force NoteProperty engines @(Get-EngineSummary $history $config)
}
