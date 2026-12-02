Attribute VB_Name = "CaeCsvV2"
Option Explicit

Private Const API_V2 As String = "http://127.0.0.1:8383/api/v2/escuelas/"
Private Const MAX_CARGA As Long = 131072

Public Sub CaeV2CargarAlumnos()
    CaeV2Dialogo "alumnos", True
End Sub

Public Sub CaeV2CargarGrupos()
    CaeV2Dialogo "grupos", True
End Sub

Public Sub CaeV2DescargarAlumnos()
    CaeV2Dialogo "alumnos", False
End Sub

Public Sub CaeV2DescargarGrupos()
    CaeV2Dialogo "grupos", False
End Sub

Private Sub CaeV2Dialogo(ByVal v2Catalogo As String, ByVal v2Cargar As Boolean)
    Dim v2Escuela As Variant, v2Ruta As Variant, v2Estado As Long

    v2Escuela = Application.InputBox("ID de la escuela autorizada", "CAE v2", Type:=2)
    If VarType(v2Escuela) = vbBoolean Then Exit Sub
    If v2Cargar Then
        v2Ruta = Application.GetOpenFilename("CSV (*.csv),*.csv", Title:="Selecciona el CSV v2")
    Else
        v2Ruta = Application.GetSaveAsFilename("CAE-v2-" & v2Catalogo & ".csv", "CSV (*.csv),*.csv")
    End If
    If VarType(v2Ruta) = vbBoolean Then Exit Sub

    On Error GoTo v2FalloCsv
    v2Estado = CaeV2CsvArchivo(CStr(v2Escuela), v2Catalogo, v2Cargar, CStr(v2Ruta))
    Select Case v2Estado
        Case 200
            If v2Cargar Then
                MsgBox "Carga completada en " & v2Escuela & ".", vbInformation, "CAE v2"
            Else
                MsgBox "Archivo descargado de " & v2Escuela & ".", vbInformation, "CAE v2"
            End If
        Case 401: MsgBox "La sesion local no es valida o expiro.", vbExclamation, "CAE v2"
        Case 403: MsgBox "La sesion no permite esta operacion.", vbExclamation, "CAE v2"
        Case 404: MsgBox "La escuela o el recurso no esta disponible.", vbExclamation, "CAE v2"
        Case 422: MsgBox "El CSV fue rechazado. Revisa encabezados, filas y escuela.", vbExclamation, "CAE v2"
        Case Else: MsgBox "La API respondio HTTP " & v2Estado & ".", vbExclamation, "CAE v2"
    End Select
    Exit Sub
v2FalloCsv:
    MsgBox "Operacion interrumpida. Verifica la sesion temporal, el ID, el archivo y el laboratorio local.", vbExclamation, "CAE v2"
End Sub

Public Function CaeV2CsvArchivo(ByVal v2Escuela As String, ByVal v2Catalogo As String, _
        ByVal v2Cargar As Boolean, ByVal v2Ruta As String, Optional ByVal v2CredencialEfimera As String = "") As Long
    Dim v2Http As Object, v2Flujo As Object, v2Archivos As Object
    Dim v2Patron As Object, v2Token As String, v2Destino As String, v2TipoContenido As String

    Set v2Patron = CreateObject("VBScript.RegExp")
    v2Patron.Pattern = "^[A-Za-z0-9_-]{1,128}$"
    If Not v2Patron.Test(v2Escuela) Then Err.Raise vbObjectError + 501
    If v2Catalogo <> "alumnos" And v2Catalogo <> "grupos" Then Err.Raise vbObjectError + 501
    If LCase$(Right$(v2Ruta, 4)) <> ".csv" Then Err.Raise vbObjectError + 501

    v2Token = v2CredencialEfimera
    v2CredencialEfimera = vbNullString
    If Len(v2Token) = 0 Then v2Token = Environ$("CAE_V2_EXCEL_TOKEN")
    v2Patron.Pattern = "^[A-Za-z0-9_-]+[.][A-Za-z0-9_-]+[.][A-Za-z0-9_-]+$"
    If Len(v2Token) > 8192 Or Not v2Patron.Test(v2Token) Then Err.Raise vbObjectError + 502

    Set v2Archivos = CreateObject("Scripting.FileSystemObject")
    Set v2Http = CreateObject("WinHttp.WinHttpRequest.5.1")
    v2Http.SetTimeouts 3000, 3000, 5000, 15000
    v2Http.SetProxy 1
    v2Http.Option(6) = False
    v2Destino = API_V2 & v2Escuela & "/" & v2Catalogo
    If v2Cargar Then
        If CDbl(v2Archivos.GetFile(v2Ruta).Size) < 1 Or CDbl(v2Archivos.GetFile(v2Ruta).Size) > MAX_CARGA Then Err.Raise vbObjectError + 503
        Set v2Flujo = CreateObject("ADODB.Stream")
        v2Flujo.Type = 1
        v2Flujo.Open
        v2Flujo.LoadFromFile v2Ruta
        If v2Flujo.Size < 1 Or v2Flujo.Size > MAX_CARGA Then Err.Raise vbObjectError + 503
        v2Http.Open "POST", v2Destino & "/importaciones", False
        v2Http.Option(6) = False
        v2Http.SetRequestHeader "Content-Type", "text/csv; charset=UTF-8"
        v2Http.SetRequestHeader "Accept", "application/json"
        v2Http.SetRequestHeader "Authorization", "Bearer " & v2Token
        v2Token = vbNullString
        v2Http.Send v2Flujo.Read
        v2Flujo.Close
    Else
        If v2Archivos.FileExists(v2Ruta) Then Err.Raise vbObjectError + 504
        v2Http.Open "GET", v2Destino & "/exportacion", False
        v2Http.Option(6) = False
        v2Http.SetRequestHeader "Accept", "text/csv, application/json;q=0.5"
        v2Http.SetRequestHeader "Authorization", "Bearer " & v2Token
        v2Token = vbNullString
        v2Http.Send
    End If

    CaeV2CsvArchivo = v2Http.Status
    If Not v2Cargar And CaeV2CsvArchivo = 200 Then
        v2TipoContenido = LCase$(v2Http.GetResponseHeader("Content-Type"))
        If v2TipoContenido <> "text/csv" And Left$(v2TipoContenido, 9) <> "text/csv;" Then Err.Raise vbObjectError + 505
        Set v2Flujo = CreateObject("ADODB.Stream")
        v2Flujo.Type = 1
        v2Flujo.Open
        v2Flujo.Write v2Http.ResponseBody
        v2Flujo.SaveToFile v2Ruta, 1
        v2Flujo.Close
    End If
End Function



