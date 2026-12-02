Attribute VB_Name = "ExportarAlumnosCSV"
Option Explicit

Public Sub ExportarCSVAlumnos()
    Dim contenido As String, ruta As Variant, stream As Object
    On Error GoTo Fallo
    contenido = CrearCSVAlumnos()
    ruta = Application.GetSaveAsFilename(InitialFileName:="alumnos.csv", _
        FileFilter:="Archivo CSV (*.csv), *.csv", Title:="Guardar alumnos")
    If VarType(ruta) = vbBoolean Then Exit Sub
    Set stream = CreateObject("ADODB.Stream")
    stream.Type = 2
    stream.Charset = "utf-8"
    stream.Open
    stream.WriteText contenido
    stream.SaveToFile CStr(ruta), 2
    stream.Close
    MsgBox "CSV de alumnos generado.", vbInformation, "CAE 2.0"
    Exit Sub
Fallo:
    MsgBox Err.Description, vbExclamation, "CAE 2.0"
End Sub

Public Function CrearCSVAlumnos() As String
    Dim hoja As Worksheet, fila As Long, ultima As Long, j As Long
    Dim csv As String, registro As String, valores(1 To 16) As String
    Set hoja = ThisWorkbook.Worksheets("Alumnos")
    ultima = hoja.Cells(hoja.Rows.Count, 1).End(xlUp).Row
    csv = "idAlumno,nombre,apellidoPaterno,apellidoMaterno,idGrupo,fingerprintId,iniciales,codigoTutorHash,tutor.nombre,tutor.parentesco,tutor.telefono,tutor.telefonoAlternativo,tutor.correo,activo,fechaRegistro,fechaActualizacion" & vbCrLf
    For fila = 5 To ultima
        If Application.CountA(hoja.Range(hoja.Cells(fila, 1), hoja.Cells(fila, 16))) > 0 Then
            For j = 1 To 16
                valores(j) = Trim$(CStr(hoja.Cells(fila, j).Value2))
            Next j
            If valores(14) = "" Then valores(14) = "true"
            registro = ""
            For j = 1 To 16
                If j > 1 Then registro = registro & ","
                registro = registro & CampoCSV(valores(j))
            Next j
            csv = csv & registro & vbCrLf
        End If
    Next fila
    If ultima < 5 Or InStr(csv, vbCrLf) = Len(csv) - 1 Then _
        Err.Raise vbObjectError + 117, , "No hay alumnos para exportar."
    CrearCSVAlumnos = csv
End Function

Private Function CampoCSV(ByVal valor As String) As String
    CampoCSV = """" & Replace(valor, """", """""") & """"
End Function
