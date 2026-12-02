param([string]$Image='cae-gemini:0.71.1')
$ErrorActionPreference='Stop'
function Docker {
    & docker.exe @args
    if ($LASTEXITCODE) { throw "Docker falló, código $LASTEXITCODE." }
}
$id = Docker image inspect $Image --format '{{.Id}}'
$network = 'cae013-isolated'
$proxy = 'cae013-egress'
$code = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$PSScriptRoot/egress.cjs"))
if (-not (docker.exe network ls --filter "name=^${network}$" --format '{{.Name}}')) {
    Docker network create --internal --subnet 172.30.213.0/28 --opt com.docker.network.bridge.gateway_mode_ipv4=isolated $network | Out-Null
}
$net = (Docker network inspect $network | Out-String | ConvertFrom-Json)
if (-not $net.Internal -or $net.Options.'com.docker.network.bridge.gateway_mode_ipv4' -ne 'isolated' -or $net.EnableIPv6) {
    throw 'La red existente no cumple el aislamiento requerido.'
}
$existing = Docker ps -a --filter "name=^${proxy}$" --format '{{.Names}}'
if (-not $existing) {
    Docker create --pull=never --name $proxy --network bridge --log-driver none --read-only --cap-drop ALL --security-opt no-new-privileges --pids-limit 32 --memory 128m --entrypoint node $id -e "eval(Buffer.from(process.argv.splice(1,1)[0],'base64').toString())" $code '172.30.213.2' | Out-Null
    Docker network connect --ip 172.30.213.2 $network $proxy
    Docker start $proxy | Out-Null
}
Docker inspect $proxy --format '{{.State.Running}} {{.Image}} {{.HostConfig.ReadonlyRootfs}} {{len .Mounts}}'
Docker network inspect $network --format '{{.Name}} {{.Internal}} {{.IPAM.Config}} {{len .Containers}}'


