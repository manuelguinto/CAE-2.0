[CmdletBinding()]
param(
    [string]$ProjectId = 'demo-cae2',
    [string]$Endpoint = 'http://127.0.0.1:8187'
)

$ErrorActionPreference = 'Stop'

if ($ProjectId -cne 'demo-cae2' -or $Endpoint -cne 'http://127.0.0.1:8187') {
    throw 'La carga solo admite demo-cae2 en http://127.0.0.1:8187.'
}

$curl = (Get-Command curl.exe -CommandType Application).Source
$documentsUrl = "$Endpoint/v1/projects/$ProjectId/databases/(default)/documents"
$now = [DateTimeOffset]::UtcNow
$instant = $now.UtcDateTime.ToString('o')
$previousDay = $now.AddDays(-1).UtcDateTime.ToString('o')

$adminId = 'cae010-demo-admin'
$groupId = '910'
$studentId = '910001'
$syntheticReaderId = '910001'
$suspensionId = 'cae010-demo-suspension'
$tutor = @{
    mapValue = @{ fields = @{
        nombre = @{ stringValue = 'Tutor Ficticio CAE-012' }
        parentesco = @{ stringValue = 'Tutor' }
        telefono = @{ stringValue = '0000000000' }
        correo = @{ stringValue = 'tutor-cae012@example.invalid' }
    } }
}
$tutorCode = @{ stringValue = '910012' }

function New-DemoDocument {
    param(
        [string]$Collection,
        [string]$DocumentId,
        [hashtable]$Fields
    )

    $body = @{ fields = $Fields } | ConvertTo-Json -Depth 8 -Compress
    $url = "$documentsUrl/${Collection}?documentId=$DocumentId"
    $status = $body | & $curl --disable --noproxy '*' --proto '=http' --max-redirs 0 --connect-timeout 3 --max-time 15 `
        --silent --show-error --output NUL --write-out '%{http_code}' --header 'Content-Type: application/json' `
        --header 'Authorization: Bearer owner' --data-binary '@-' --url $url

    if ($LASTEXITCODE -ne 0) {
        throw "No se pudo conectar al emulador al crear $Collection/$DocumentId."
    }

    switch ($status) {
        '200' { Write-Output "Creado $Collection/$DocumentId" }
        '201' { Write-Output "Creado $Collection/$DocumentId" }
        '409' { Write-Output "Ya existe $Collection/$DocumentId. Se conserva." }
        default { throw "Respuesta HTTP $status al crear $Collection/$DocumentId." }
    }
}

function Complete-DemoTutor {
    $url = "$documentsUrl/CAEAlumnos/$studentId"
    $localOptions = @('--disable', '--noproxy', '*', '--proto', '=http', '--max-redirs', '0',
        '--connect-timeout', '3', '--max-time', '15', '--silent', '--show-error',
        '--header', 'Authorization: Bearer owner')
    for ($attempt = 0; $attempt -lt 3; $attempt++) {
        $response = & $curl @localOptions --fail --url $url
        if ($LASTEXITCODE -ne 0) {
            throw 'No se pudo consultar el alumno sintético para verificar el vínculo.'
        }

        $document = ($response -join "`n") | ConvertFrom-Json
        $fields = $document.fields
        if ($fields.idAlumno.stringValue -cne $studentId -or $fields.idGrupo.stringValue -cne $groupId -or
            $fields.nombre.stringValue -cne 'Alumno' -or $fields.apellidoPaterno.stringValue -cne 'Ficticio' -or
            $fields.apellidoMaterno.stringValue -cne 'Demo' -or $fields.iniciales.stringValue -cne 'AFD' -or
            [string]$fields.fingerprintId.integerValue -cne $syntheticReaderId) {
            Write-Warning 'Se conserva el documento existente porque sus campos no coinciden con el alumno sintético de CAE-010.'
            return
        }

        if ($fields.tutor.mapValue.fields -and @($fields.tutor.mapValue.fields.PSObject.Properties).Count -gt 0) {
            Write-Output 'El alumno sintético ya tiene tutor. Se conserva.'
            return
        }
        if ($fields.tutor -and -not $fields.tutor.mapValue -and -not $fields.tutor.PSObject.Properties['nullValue']) {
            Write-Warning 'Se conserva el campo tutor existente por tener un formato distinto.'
            return
        }

        $additions = @{ tutor = $tutor }
        if (-not $fields.codigoTutorHash -or $fields.codigoTutorHash.PSObject.Properties['nullValue'] -or
            $fields.codigoTutorHash.stringValue -ceq '') {
            $additions.codigoTutorHash = $tutorCode
        }
        $body = @{ writes = @(@{
            update = @{
                name = "projects/$ProjectId/databases/(default)/documents/CAEAlumnos/$studentId"
                fields = $additions
            }
            updateMask = @{ fieldPaths = @($additions.Keys) }
            currentDocument = @{ updateTime = $document.updateTime }
        }) } | ConvertTo-Json -Depth 12 -Compress
        $status = $body | & $curl @localOptions --output NUL --write-out '%{http_code}' `
            --header 'Content-Type: application/json' --data-binary '@-' `
            --url "${documentsUrl}:commit"
        if ($LASTEXITCODE -ne 0) {
            throw 'No se pudo conectar al emulador al vincular el tutor.'
        }
        if ($status -eq '200') {
            Write-Output 'Tutor ficticio vinculado al alumno sintético.'
            return
        }
        if ($status -notin '400', '409', '412') {
            throw "Respuesta HTTP $status al vincular el tutor."
        }
    }
    throw 'El alumno sintético cambió concurrentemente. Repite la carga para volver a verificarlo.'
}

New-DemoDocument -Collection CAEUsuariosSistema -DocumentId $adminId -Fields @{
    idUsuario = @{ stringValue = $adminId }
    nombre = @{ stringValue = 'Administracion Ficticia CAE-010' }
    tituloPuesto = @{ stringValue = 'Demo local' }
    rol = @{ stringValue = 'SYSADMIN' }
    codigoHash = @{ stringValue = 'CAE010-DEMO-ADMIN' }
    activo = @{ booleanValue = $true }
}

New-DemoDocument -Collection CAEGrupos -DocumentId $groupId -Fields @{
    idGrupo = @{ stringValue = $groupId }
    nombre = @{ stringValue = 'Grupo ficticio CAE-010' }
    horarioEntrada = @{ stringValue = '08:00' }
    horaSalida = @{ stringValue = '14:00' }
    activo = @{ booleanValue = $true }
}

New-DemoDocument -Collection CAEAlumnos -DocumentId $studentId -Fields @{
    idAlumno = @{ stringValue = $studentId }
    idGrupo = @{ stringValue = $groupId }
    nombre = @{ stringValue = 'Alumno' }
    apellidoPaterno = @{ stringValue = 'Ficticio' }
    apellidoMaterno = @{ stringValue = 'Demo' }
    iniciales = @{ stringValue = 'AFD' }
    fingerprintId = @{ integerValue = $syntheticReaderId }
    activo = @{ booleanValue = $true }
    tutor = $tutor
    codigoTutorHash = $tutorCode
}
Complete-DemoTutor

New-DemoDocument -Collection CAERegistros -DocumentId 'cae010-demo-registro' -Fields @{
    fingerprintId = @{ integerValue = $syntheticReaderId }
    fechaHoraEntrada = @{ timestampValue = $instant }
    fechaHoraSalida = @{ nullValue = $null }
    estado = @{ stringValue = 'EntradaRegistrada' }
    idAutorizacion = @{ nullValue = $null }
    retardo = @{ booleanValue = $false }
}

New-DemoDocument -Collection CAESuspensiones -DocumentId $suspensionId -Fields @{
    idSuspension = @{ stringValue = $suspensionId }
    idAlumno = @{ stringValue = $studentId }
    fechaInicioSuspencion = @{ timestampValue = $previousDay }
    fechaFinSuspencion = @{ nullValue = $null }
    motivoSuspencion = @{ stringValue = 'Ejemplo ficticio para pruebas locales' }
    severidad = @{ stringValue = 'LEVE' }
    suspendidoPor = @{ stringValue = $adminId }
    activo = @{ booleanValue = $true }
    fechaCreacion = @{ timestampValue = $instant }
}
