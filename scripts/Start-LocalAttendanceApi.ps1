param(
    [Parameter(Mandatory)][string]$EscuelaId,
    [Parameter(Mandatory)][string]$LectorId,
    [ValidateRange(1, 2147483647)][int]$Version = 1,
    [int]$RestartProcessId
)

$ErrorActionPreference = 'Stop'
$localState = Join-Path $env:LOCALAPPDATA 'CAE2Local'
$lookupFile = Join-Path $localState 'firestore-code-lookup.key'
$readerFile = Join-Path $localState 'attendance-reader.key'
$lookup = (Get-Content -LiteralPath $lookupFile -Raw).Trim() | ConvertTo-SecureString

if (-not (Test-Path -LiteralPath $readerFile)) {
    $bytes = New-Object byte[] 32
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
    $hex = [BitConverter]::ToString($bytes).Replace('-', '').ToLowerInvariant()
    ConvertTo-SecureString $hex -AsPlainText -Force | ConvertFrom-SecureString |
        Set-Content -LiteralPath $readerFile -Encoding ascii
}

function Read-ProtectedValue([Security.SecureString]$Value) {
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($Value)
    try { [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
}

$listener = Get-NetTCPConnection -LocalPort 8383 -State Listen -ErrorAction SilentlyContinue
if ($listener) {
    if (@($listener).Count -ne 1 -or $listener.LocalAddress -ne '127.0.0.1' -or
        $listener.OwningProcess -ne $RestartProcessId) {
        throw 'El puerto 8383 está ocupado por otro proceso.'
    }
    Stop-Process -Id $RestartProcessId
}

$env:CAE_CODE_LOOKUP_KEY = Read-ProtectedValue $lookup
$env:CAE_ATTENDANCE_READER_KEY = Read-ProtectedValue (
    (Get-Content -LiteralPath $readerFile -Raw).Trim() | ConvertTo-SecureString)
$env:CAE_ATTENDANCE_READER_SCHOOL = $EscuelaId
$env:CAE_ATTENDANCE_READER_ID = $LectorId
$env:CAE_ATTENDANCE_READER_VERSION = "$Version"
$env:CAE_FIRESTORE_LOCAL = 'false'
$env:CAE_WEB_LOCAL = 'true'
$env:CAE_PLATFORM_LOCAL_CLOUD_DEMO = 'true'
$env:SERVER_ADDRESS = '127.0.0.1'
$env:SERVER_PORT = '8383'
Remove-Item Env:FIRESTORE_EMULATOR_HOST,Env:CAE_PLATFORM_PASSWORD -ErrorAction SilentlyContinue

$logs = Join-Path $env:TEMP ('cae054-api-' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff'))
New-Item -ItemType Directory -Path $logs -Force | Out-Null
try {
    Start-Process cmd.exe -ArgumentList @('/d', '/c', 'mvn.cmd -o -q spring-boot:run') `
        -WorkingDirectory (Join-Path $PSScriptRoot '../backend') -WindowStyle Hidden `
        -RedirectStandardOutput (Join-Path $logs 'api.out') -RedirectStandardError (Join-Path $logs 'api.err')
} finally {
    Remove-Item Env:CAE_CODE_LOOKUP_KEY,Env:CAE_ATTENDANCE_READER_KEY -ErrorAction SilentlyContinue
}
