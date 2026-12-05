$ErrorActionPreference = 'Stop'
$path = Join-Path $env:LOCALAPPDATA 'CAE2Local/attendance-reader.key'
$secure = (Get-Content -LiteralPath $path -Raw).Trim() | ConvertTo-SecureString
$pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try {
    Set-Clipboard -Value ([Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer))
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer)
}
