$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../..").Path
. "$root/scripts/multimotor/Multimotor.ps1"
$config = Get-Content "$root/scripts/multimotor/engines.json" -Raw -Encoding UTF8 | ConvertFrom-Json
function Assert($Condition, [string]$Message) {
    if (-not $Condition) { throw $Message }
    Write-Output "OK $Message"
}
$activity = @{complexity='baja'; risk='baja'; quality='media'; category='documentacion'; direct=$true; tools=$false; writes=$false; sensitivity='synthetic'; contextBytes=90}
Assert ((Get-EngineRoute $activity $config $true).mode -eq 'directo') 'A: direct'
$activity.direct = $false
Assert ((Get-EngineRoute $activity $config $true).engine -eq 'gemini') 'B: Gemini eligibility (controlled readiness)'
Assert ((Get-EngineRoute $activity $config $false).mode -eq 'directo') 'Fallback when Gemini is unavailable'
$activity.complexity = 'alta'
Assert ((Get-EngineRoute $activity $config $true).mode -eq 'nativo') 'C: native Codex'
$rejected = $false
try { Get-SafePrompt ([pscustomobject]@{mode='authorized'; text='password: FAKE_TEST_VALUE'; approval='fixture'}) $config } catch { $rejected = $true }
Assert $rejected 'Synthetic sensitive indicator rejected before transport'
$rejected = $false
try { Get-SafePrompt ([pscustomobject]@{mode='authorized'; text='Synthetic'; approval=''}) $config } catch { $rejected = $true }
Assert $rejected 'Explicit approval reference required'
$now = [datetimeoffset]::UtcNow
$model = $config.gemini.model
$provider = Get-ProviderResult '{"response":"sample","stats":{"models":{"gemini-3.5-flash-lite":{"api":{"totalRequests":1},"tokens":{"prompt":12,"candidates":4,"thoughts":0}}}}}' '' 0 $model
Assert ($provider.state -eq 'proposal_unvalidated' -and $provider.inputTokens -eq 12 -and $provider.outputTokens -eq 4 -and $provider.reasoningTokens -eq 0 -and $provider.providerRequestsReported -eq 1) 'Simulated JSON model and measured fields'
Assert ((Get-ProviderResult '{}' '429 RESOURCE_EXHAUSTED' 1 $model).state -eq 'quota') 'Simulated quota classification'
Assert ((Get-ProviderResult '{}' 'unavailable' 1 $model).state -eq 'provider_error') 'Simulated provider error'
Assert ((Get-ProviderResult 'invalid' '' 0 $model).state -eq 'invalid_json') 'Simulated invalid JSON'
Assert ((Get-ProviderResult '{"response":"sample"}' '' 0 $model).state -eq 'unverified_model') 'Simulated unverified model'
$event = [pscustomobject]@{model=$model; at=$now.ToString('o'); suspendedUntil=$now.AddMinutes(60).ToString('o'); reserved=0; inputTokens=$null; providerRequestsReported=$null; state='quota'}
$limits = $config.gemini.models.PSObject.Properties[$model].Value.localLimits
Assert ((Get-ModelBudget @($event) $model $limits $now 100) -eq 'suspended') 'Simulated persisted cooldown'
$attempt = [pscustomobject]@{model=$model; at=$now.ToString('o'); suspendedUntil=$null; reserved=10; inputTokens=$null; providerRequestsReported=$null; state='attempt_started'}
Assert ((Get-ModelBudget (@($attempt) * $limits.rpm) $model $limits $now 100) -eq 'local_limit') 'Simulated local request cap'
Assert ($config.gemini.maxRetries -eq 0 -and -not $config.gemini.models.'gemini-3.1-flash-lite'.authorized) 'Zero retries and disabled candidate'
Assert (@(Get-ChildItem "$root/.codex/agents" -Filter '*.toml').Count -eq 14) '14 profiles'
foreach ($file in Get-ChildItem "$root/management/templates" -Filter 'MISSION_*html') {
    $html = [IO.File]::ReadAllText($file.FullName)
    Assert ($html.Contains('id="engine-metrics"') -and $html.Contains('summary.providerRequestsReported')) "Engine panel in $($file.Name)"
}
