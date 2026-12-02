param([string]$Image='cae-gemini:0.71.1')
$ErrorActionPreference='Stop'
$id = docker image inspect $Image --format '{{.Id}}'
if ($LASTEXITCODE -or $id -notmatch '^sha256:[a-f0-9]{64}$') { throw 'Imagen no disponible.' }
$code = [Convert]::ToBase64String([IO.File]::ReadAllBytes("$PSScriptRoot/probe-egress.cjs"))
docker run --pull=never --rm --network cae013-isolated --dns 127.0.0.1 --log-driver none --read-only --cap-drop ALL --security-opt no-new-privileges --entrypoint node $id -e "eval(Buffer.from(process.argv[1],'base64').toString())" $code
if ($LASTEXITCODE) { throw 'Falló la prueba de aislamiento.' }
