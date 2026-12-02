[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidatePattern('^CAE-[0-9]{3}$')][string]$Mission,
    [Parameter(Mandatory)][ValidatePattern('^[A-Za-z0-9-]{1,40}$')][string]$ActivityId,
    [Parameter(Mandatory)][ValidateSet('orquestador','architect','ux_ui','frontend','backend','arduino','excel_vba','docs_arduino','docs_react','docs_biometric','docs_api','qa','security','devops','migration')][string]$Agent,
    [Parameter(Mandatory)][string]$ActivityFile,
    [string]$PackageFile,
    [string]$CancelFile,
    [switch]$Execute,
    [switch]$CompleteDirect,
    [switch]$ValidateOnly
)
. "$PSScriptRoot/Multimotor.ps1"
$config = Get-Content -LiteralPath "$PSScriptRoot/engines.json" -Raw -Encoding UTF8 | ConvertFrom-Json
$activity = Get-Content -LiteralPath $ActivityFile -Raw -Encoding UTF8 | ConvertFrom-Json
$model = [string]$config.gemini.model
$modelEntry = $config.gemini.models.PSObject.Properties[$model]
$availability = 'unavailable'
$ready = ($config.gemini.enabled -or $ValidateOnly) -and $model -cmatch '^gemini-[a-z0-9.-]+$' -and
    $modelEntry -and $modelEntry.Value.authorized -eq $true -and
    $config.gemini.approvedImageId -cmatch '^sha256:[a-f0-9]{64}$' -and
    $config.gemini.network -cmatch '^[a-zA-Z0-9][a-zA-Z0-9_.-]{0,63}$' -and
    $config.gemini.network -notin 'default','bridge','host','none' -and
    $config.gemini.concurrency -eq 1 -and $config.gemini.maxRetries -eq 0 -and
    $config.gemini.timeoutSeconds -ge 1 -and $config.gemini.timeoutSeconds -le 300 -and
    $env:GEMINI_API_KEY -and (Get-Command docker.exe -CommandType Application -ErrorAction SilentlyContinue)
if ($ready) { $ready = Test-IsolatedEgress $config.gemini }
if ($ready) { $availability = 'configured_provider_unmeasured' }

$stateDir = Join-Path $PSScriptRoot '../../management/.multimotor'
[void][IO.Directory]::CreateDirectory($stateDir)
$ledger = Join-Path $stateDir 'events.jsonl'
$lockPath = Join-Path $stateDir 'execution.lock'
try {
    $lock = [IO.File]::Open($lockPath, 'OpenOrCreate', 'ReadWrite', 'None')
} catch [IO.IOException] {
    return [pscustomobject]@{ state='busy'; availability='local_lock_busy'; requests=0; retries=0 }
}
try {
    $history = @()
    if (Test-Path -LiteralPath $ledger) {
        $history = @(Get-Content -LiteralPath $ledger -Encoding UTF8 | ForEach-Object { ConvertFrom-Json -InputObject $_ })
    }
    $now = [datetimeoffset]::UtcNow

    $limits = if ($modelEntry -and $modelEntry.Value.authorized) { $modelEntry.Value } else { $null }
    $reserve = if ($limits) { [long]$limits.reserveOverhead + [long]$config.routing.maxContextBytes } else { 0L }
    if ($ready) {
        $availability = Get-ModelBudget $history $model $limits.localLimits $now $reserve
        $ready = $availability -eq 'local_budget_available'
    }
    $route = Get-EngineRoute $activity $config $ready
    $event = [ordered]@{
        id=[guid]::NewGuid().ToString('N'); mission=$Mission; activity=$ActivityId; agent=$Agent
        at=$now.ToString('o'); engine=$route.engine; mode=$route.mode; model=$null; reason=$route.reason
        availability=$availability; state='selected'; diagnostic=$null; durationMs=$null; requests=0; retries=0
        exitCode=$null; inputTokens=$null; outputTokens=$null; reasoningTokens=$null
        providerRequestsReported=$null; toolCalls=$null; observedModels=@(); reserved=0; suspendedUntil=$null
    }
    if ($CompleteDirect -and $route.mode -eq 'directo') { $event.state = 'direct_completed' }
    $proposal = $null
    if ($route.engine -eq 'gemini') { $event.model = $model }
    if ($Execute -and $route.engine -eq 'gemini') {
        $safe = $false
        if ($PackageFile) {
            try {
                $package = Get-Content -LiteralPath $PackageFile -Raw -Encoding UTF8 | ConvertFrom-Json
                if ($package.mode -ne $activity.sensitivity) { throw 'Package classification mismatch.' }
                if ($ValidateOnly -and ($package.mode -ne 'synthetic' -or $package.fixture -ne 'isolation')) {
                    throw 'La validación inicial solo admite el caso sintético de aislamiento.'
                }
                $prompt = Get-SafePrompt $package $config
                $safe = $true
            } catch { $event.state = 'rejected_context' }
        } else { $event.state = 'rejected_context' }

        if ($safe) {
            if ($CancelFile -and (Test-Path -LiteralPath $CancelFile)) {
                $event.state = 'cancelled'
            } else {
                $event.state = 'attempt_started'
                $event.reserved = $reserve
                $event.requests = 1
                Add-Content -LiteralPath $ledger -Encoding UTF8 -Value ($event | ConvertTo-Json -Compress)
                $elapsed = [Diagnostics.Stopwatch]::StartNew()
                try {
                    $run = Invoke-IsolatedGemini $config.gemini @{model=$model; prompt=$prompt; key=$env:GEMINI_API_KEY} $CancelFile
                    $event.state = $run.state
                    $event.exitCode = $run.exitCode
                    if ($run.state -eq 'finished') {
                        $result = Get-ProviderResult $run.output $run.errorText $run.exitCode $model
                        foreach ($field in 'state','observedModels','inputTokens','outputTokens','reasoningTokens','providerRequestsReported','toolCalls','diagnostic') {
                            $event[$field] = $result.$field
                        }
                        if ($event.state -eq 'quota') { $event.suspendedUntil = [datetimeoffset]::UtcNow.AddMinutes($limits.cooldownMinutes).ToString('o') }
                        if ($event.state -eq 'quota') { $event.availability = 'suspended' }
                        if ($result.proposal) { $proposal = $result.proposal.Replace($env:GEMINI_API_KEY, '[REDACTED]') }
                    }
                } catch {
                    $event.state = 'adapter_error'
                    $event.diagnostic = "$($_.FullyQualifiedErrorId.Split(',')[0]) at line $($_.InvocationInfo.ScriptLineNumber)"
                }
                $event.durationMs = $elapsed.ElapsedMilliseconds
                $event.requests = 0
            }
        }
    }
    Add-Content -LiteralPath $ledger -Encoding UTF8 -Value ($event | ConvertTo-Json -Compress)
    [pscustomobject]@{ event=[pscustomobject]$event; proposal=$proposal }
} finally {
    $lock.Dispose()
}



