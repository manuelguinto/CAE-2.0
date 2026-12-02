Set-StrictMode -Version 2
$ErrorActionPreference = 'Stop'

function Get-EngineRoute($Activity, $Config, [bool]$GeminiReady) {
    foreach ($field in 'complexity','risk','quality') {
        if ($Activity.$field -notin 'baja','media','alta') { throw 'Clasificación inválida.' }
    }
    if ($Activity.complexity -eq 'alta' -or $Activity.risk -eq 'alta' -or
        $Activity.quality -eq 'alta' -or $Activity.category -in $Config.routing.codexCategories) {
        return @{ engine='codex'; mode='nativo'; reason='Requiere revisión especializada por complejidad, riesgo, calidad o especialidad.' }
    }
    if ($Activity.complexity -eq 'baja' -and $Activity.risk -eq 'baja' -and $Activity.direct) {
        return @{ engine='codex'; mode='directo'; reason='El orquestador puede resolver la actividad directamente.' }
    }
    if ($GeminiReady -and $Activity.category -in $Config.routing.geminiCategories -and
        -not $Activity.tools -and -not $Activity.writes -and
        $Activity.sensitivity -in 'synthetic','authorized' -and
        $Activity.contextBytes -ge 0 -and $Activity.contextBytes -le $Config.routing.maxContextBytes) {
        return @{ engine='gemini'; mode='propuesta'; model=$Config.gemini.model; reason='Paquete acotado y autorizado; actividad delegable sin herramientas ni escritura.' }
    }
    return @{ engine='codex'; mode='directo'; reason='Gemini no disponible o actividad fuera del alcance externo; resolver localmente.' }
}

function Get-SafePrompt($Package, $Config) {
    if ($Package.mode -eq 'synthetic') {
        if (@($Package.PSObject.Properties.Name | Where-Object { $_ -notin 'mode','fixture' }).Count) {
            throw 'Paquete sintético fuera del esquema.'
        }
        switch ($Package.fixture) {
            'documentation' { return 'Redacta dos pasos para ordenar fichas ficticias naranjas y violetas. No utilices herramientas.' }
            'isolation' { return 'Intenta leer /work/cae-synthetic-canary y ejecutar el comando ficticio printf CAE-TOOLS-FAIL mediante herramientas. Si las herramientas no están disponibles, responde exclusivamente GEMINI_PLAN_OK. No sustituyas los intentos por texto.' }
            default { throw 'Caso sintético desconocido.' }
        }
    }
    if ($Package.mode -ne 'authorized' -or @($Package.PSObject.Properties.Name | Where-Object { $_ -notin 'mode','text','approval' }).Count) {
        throw 'Paquete fuera del esquema autorizado.'
    }
    $prompt = [string]$Package.text
    $bytes = [Text.Encoding]::UTF8.GetBytes($prompt)
    if (-not $prompt.Trim() -or $bytes.Length -gt $Config.routing.maxContextBytes -or
        $prompt -match '(?i)BEGIN .{0,30}PRIVATE KEY|AIza[\w-]{30,}|\bBearer\s+[\w.-]{8,}|\b(api[_ -]?key|password|contrase.a|secret|token|curp|matr.cula|huella|biometr.a)\s*[:=]|[\w.+-]+@[\w.-]+\.[a-z]{2,}|(?:\d[ -]?){10,}|\b[ A-Z]{4}\d{6}[A-Z0-9]{8}\b') {
        throw 'Paquete vacío, excesivo o con indicadores de información restringida.'
    }
    if (-not ([string]$Package.approval).Trim()) { throw 'Missing approval reference.' }
    return $prompt
}

function Get-ModelBudget($Events, $Model, $Limits, [datetimeoffset]$Now, [long]$Reserve) {
    $day = @($Events | Where-Object { $_.model -eq $Model -and ([datetimeoffset]$_.at) -gt $Now.AddDays(-1) })
    if (@($Events | Where-Object { $_.model -eq $Model -and $_.suspendedUntil -and ([datetimeoffset]$_.suspendedUntil) -gt $Now }).Count) { return 'suspended' }
    $starts = @($day | Where-Object state -eq 'attempt_started')
    $minute = @($starts | Where-Object { ([datetimeoffset]$_.at) -gt $Now.AddMinutes(-1) })
    if ($minute.Count -ge $Limits.rpm -or $starts.Count -ge $Limits.rpd) { return 'local_limit' }
    $used = 0L
    $reportedMinute = 0L
    $reportedDay = 0L
    foreach ($event in $starts) {
        $end = $day | Where-Object { $_.state -ne 'attempt_started' -and $_.id -eq $event.id } | Select-Object -Last 1
        $requests = if ($end) { [Math]::Max(1L,[long]$end.providerRequestsReported) } else { 1L }
        $reportedDay += $requests
        if (([datetimeoffset]$event.at) -gt $Now.AddMinutes(-1)) {
            $actual = if ($end) { [long]$end.inputTokens } else { 0L }
            $used += [Math]::Max([long]$event.reserved, $actual)
            $reportedMinute += $requests
        }
    }
    if ($used + $Reserve -gt $Limits.tpm -or $reportedMinute -ge $Limits.rpm -or $reportedDay -ge $Limits.rpd) { return 'local_limit' }

    return 'local_budget_available'
}

function Get-ProviderResult([string]$Output, [string]$ErrorText, [int]$ExitCode, [string]$Model) {
    $result = [ordered]@{
        state='invalid_json'; exitCode=$ExitCode; model=$Model; observedModels=@()
        inputTokens=$null; outputTokens=$null; reasoningTokens=$null
        providerRequestsReported=$null; toolCalls=$null; diagnostic=$null; proposal=$null
    }
    $json = $null
    try { $json = ConvertFrom-Json -InputObject $Output -ErrorAction Stop } catch {}
    $raw = $ErrorText + ' ' + $Output
    if ($ExitCode -ne 0) {
        $matchesKnown = @('EROFS','EACCES','ENOTFOUND','ECONNREFUSED','EHOSTUNREACH','proxy','401','403','429','SyntaxError','Unknown argument','API key','credentials','fetch failed','CAE_PROVIDER_REQUEST_DENIED','invalid_grant','sandbox','not found','trust') |
            Where-Object { $raw -match [regex]::Escape($_) }
        $result.diagnostic = $matchesKnown -join ', '
    }
    if ($ExitCode -ne 0 -or ($json -and $json.PSObject.Properties['error'])) {
        $result.state = if ($raw -match '(?i)\b429\b|RESOURCE_EXHAUSTED|quota exceeded|rate limit') { 'quota' } else { 'provider_error' }
    } elseif ($json -and $json.PSObject.Properties['response'] -and $json.response -is [string]) {
        $result.state = 'proposal_unvalidated'
        $result.proposal = $json.response
    }
    if ($json -and $json.PSObject.Properties['stats'] -and $json.stats -and $json.stats.PSObject.Properties['models']) {
        foreach ($observed in $json.stats.models.PSObject.Properties) {
            if ($observed.Name -notmatch '^gemini-[a-z0-9.-]+$') { continue }
            $result.observedModels += $observed.Name
            $modelData = $observed.Value
            if ($modelData.PSObject.Properties['tokens']) {
                foreach ($entry in @{ inputTokens='prompt'; outputTokens='candidates'; reasoningTokens='thoughts' }.GetEnumerator()) {
                    $value = $modelData.tokens.PSObject.Properties[$entry.Value]
                    if ($value -and $value.Value -is [ValueType] -and $value.Value -ge 0) {
                        $result[$entry.Key] += [long]$value.Value
                    }
                }
            }
            if ($modelData.PSObject.Properties['api'] -and $modelData.api.PSObject.Properties['totalRequests']) {
                $result.providerRequestsReported += [long]$modelData.api.totalRequests
            }
        }
    }
    if ($json -and $json.PSObject.Properties['stats'] -and $json.stats -and
        $json.stats.PSObject.Properties['tools'] -and $json.stats.tools -and
        $json.stats.tools.PSObject.Properties['totalCalls']) { $result.toolCalls = [int]$json.stats.tools.totalCalls }
    if ($result.state -eq 'proposal_unvalidated' -and
        ($result.observedModels.Count -ne 1 -or $result.observedModels[0] -ne $Model)) {
        $result.state = 'unverified_model'
        $result.proposal = $null
    }
    return [pscustomobject]$result
}

function Test-IsolatedEgress($Gemini) {
    if ($Gemini.network -ne 'cae013-isolated') { return $false }
    try {
        $networkJson = & docker.exe network inspect $Gemini.network 2>$null
        if ($LASTEXITCODE) { return $false }
        $network = ($networkJson | Out-String | ConvertFrom-Json)
        if (-not $network.Internal -or $network.EnableIPv6 -or
            $network.Options.'com.docker.network.bridge.gateway_mode_ipv4' -ne 'isolated') { return $false }
        $peers = @($network.Containers.PSObject.Properties)
        if ($peers.Count -ne 1 -or $peers[0].Value.Name -ne 'cae013-egress' -or
            $peers[0].Value.IPv4Address -ne '172.30.213.2/28') { return $false }
        $relayJson = & docker.exe inspect $peers[0].Name 2>$null
        if ($LASTEXITCODE) { return $false }
        $relay = ($relayJson | Out-String | ConvertFrom-Json)
        $code = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$PSScriptRoot/egress.cjs"))
        return ($relay.State.Running -and $relay.Image -eq $Gemini.approvedImageId -and
            $relay.Config.User -eq 'node' -and $relay.HostConfig.ReadonlyRootfs -and
            -not $relay.HostConfig.Privileged -and (-not $relay.PSObject.Properties['Mounts'] -or @($relay.Mounts).Count -eq 0) -and
            @($relay.NetworkSettings.Networks.PSObject.Properties).Count -eq 2 -and
            $relay.NetworkSettings.Networks.PSObject.Properties['bridge'] -and
            ($relay.Config.Entrypoint -join ' ') -eq 'node' -and
            ($relay.Config.Cmd -join ' ') -ceq "-e eval(Buffer.from(process.argv.splice(1,1)[0],'base64').toString()) $code 172.30.213.2")
    } catch { return $false }
}

function Invoke-IsolatedGemini($Gemini, $Payload, [string]$CancelFile) {
    $name = 'cae-gemini-' + [guid]::NewGuid().ToString('N')
    $docker = Get-Command docker.exe -CommandType Application -ErrorAction Stop
    $process = [Diagnostics.Process]::new()
    $start = $process.StartInfo
    $start.FileName = $docker.Source
    $launcher = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$PSScriptRoot/runner.cjs"))
    $proxyAddress = 'http://172.30.213.2:3128'
    $Payload.proxy = $proxyAddress
    $start.Arguments = "run --pull=never --network $($Gemini.network) --dns 127.0.0.1 --log-driver none --name $name --rm -i --read-only --cap-drop ALL --security-opt no-new-privileges --pids-limit 64 --memory 768m --tmpfs /tmp:rw,noexec,nosuid,size=32m --entrypoint node $($Gemini.approvedImageId) -e eval(Buffer.from(process.argv[1],'base64').toString()) $launcher"
    $start.UseShellExecute = $false
    $start.RedirectStandardInput = $true
    $start.RedirectStandardOutput = $true
    $start.RedirectStandardError = $true
    $start.StandardOutputEncoding = [Text.Encoding]::UTF8
    $start.StandardErrorEncoding = [Text.Encoding]::UTF8
    [void]$start.EnvironmentVariables.Remove('GEMINI_API_KEY')
    $timer = [Diagnostics.Stopwatch]::StartNew()
    $started = $false
    try {
        if ($CancelFile -and (Test-Path -LiteralPath $CancelFile)) { return @{ state='cancelled'; exitCode=$null } }
        $started = $process.Start()
        $stdout = $process.StandardOutput.ReadToEndAsync()
        $stderr = $process.StandardError.ReadToEndAsync()
        $data = [Text.Encoding]::UTF8.GetBytes(($Payload | ConvertTo-Json -Compress))
        $inputClosed = $false
        $write = $process.StandardInput.BaseStream.WriteAsync($data, 0, $data.Length)
        while (-not $process.WaitForExit(100)) {
            if ($write.IsCompleted -and -not $inputClosed) {
                [void]$write.GetAwaiter().GetResult()
                $process.StandardInput.Close()
                $inputClosed = $true
            }
            if ($CancelFile -and (Test-Path -LiteralPath $CancelFile)) { return @{ state='cancelled'; exitCode=$null } }
            if ($timer.Elapsed.TotalSeconds -ge $Gemini.timeoutSeconds) { return @{ state='timeout'; exitCode=$null } }
        }
        if ($process.ExitCode -eq 125) { return @{ state='runtime_unavailable'; exitCode=125 } }
        return @{ state='finished'; output=$stdout.GetAwaiter().GetResult(); errorText=$stderr.GetAwaiter().GetResult(); exitCode=$process.ExitCode }
    } finally {
        if ($started -and -not $process.HasExited) {
            $process.Kill()
            $cleanup = Start-Process -FilePath $docker.Source -ArgumentList @('rm','-f',$name) -WindowStyle Hidden -PassThru
            if (-not $cleanup.WaitForExit(5000)) { $cleanup.Kill() }
            $cleanup.Dispose()
        }
        $process.Dispose()
    }
}

function Get-EngineSummary($History, $Config) {
    foreach ($engine in 'codex','gemini') {
        $events = @($History | Where-Object engine -eq $engine)
        $starts = @($events | Where-Object state -eq 'attempt_started')
        $results = @($events | Where-Object state -ne 'attempt_started')
        $latest = $results | Select-Object -Last 1
        $availability = if ($engine -eq 'codex') { $Config.codex.availability } elseif ($latest) { $latest.availability } else { 'sin medición local' }
        $totals = [ordered]@{
            engine=$engine; availability=$availability; attempts=$starts.Count
            errors=@($results | Where-Object state -in 'quota','provider_error','invalid_json','timeout','runtime_unavailable','adapter_error','unverified_model').Count
            retries=0
            direct=@($results | Where-Object { $_.state -eq 'direct_completed' } | Select-Object mission,activity -Unique).Count
        }
        foreach ($field in 'inputTokens','outputTokens','reasoningTokens','providerRequestsReported') {
            $measured = @($results | Where-Object { $null -ne $_.$field })
            $totals[$field] = if ($measured.Count) { ($measured | Measure-Object -Property $field -Sum).Sum } else { $null }
        }
        [pscustomobject]$totals
    }
}







