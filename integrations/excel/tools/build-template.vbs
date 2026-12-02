Option Explicit
Dim fs, root, excel, book, destination, modules, item, ws
Set fs = CreateObject("Scripting.FileSystemObject")
root = fs.GetParentFolderName(fs.GetParentFolderName(WScript.ScriptFullName))
If WScript.Arguments.Count <> 1 Then
    WScript.Echo "Usage: build-template.vbs path-to-new-file.xlsm"
    WScript.Quit 2
End If
destination = fs.GetAbsolutePathName(WScript.Arguments(0))
If LCase(fs.GetExtensionName(destination)) <> "xlsm" Or fs.FileExists(destination) Then
    WScript.Echo "Se requiere una ruta XLSM nueva."
    WScript.Quit 2
End If
Set excel = CreateObject("Excel.Application")
excel.DisplayAlerts = False
excel.AutomationSecurity = 3
Set book = excel.Workbooks.Add(-4167)
On Error Resume Next
Dim project
Set project = book.VBProject
If Err.Number <> 0 Then
    WScript.Echo "VBProject: " & Err.Description
    book.Close False
    excel.Quit
    WScript.Quit 3
End If
On Error GoTo 0
Set ws = book.Worksheets(1)
ws.Name = "Control"
ws.Columns("A:A").ColumnWidth = 78
ws.Cells(1, 1).Value2 = "CAE 2.0 | Carga masiva"
ws.Cells(2, 1).Value2 = "1. Captura o importa grupos. 2. Captura alumnos y horarios."
ws.Cells(3, 1).Value2 = "3. Exporta los CSV y carga primero grupos y luego alumnos en el portal."
ws.Cells(4, 1).Value2 = "Conserva los identificadores y codigos como texto. Horas: HH:mm."
AddTable "Grupos", "tblGrupos", "Clave Grupo,Nombre,Hora Entrada,Hora Salida,Activo,Fecha de Registro"
AddTable "Alumnos", "tblAlumnos", "idAlumno,nombre,apellidoPaterno,apellidoMaterno,idGrupo,fingerprintId,iniciales,codigoTutorHash,tutor.nombre,tutor.parentesco,tutor.telefono,tutor.telefonoAlternativo,tutor.correo,activo,fechaRegistro,fechaActualizacion"
AddTable "Grupos-Horarios", "tblHorarios", "Grupo,Tipo Horario,Lunes,Martes,Miercoles,Jueves,Viernes,Activo,Fecha de Registro"
modules = Array("HorariosGruposCSV", "ImportarGruposCSV", "ImportarAlumnosCSV", "ExportarAlumnosCSV")
For Each item In modules
    project.VBComponents.Import fs.BuildPath(root, "vba\" & item & ".bas")
Next
AddButton ws, 88, "Importar grupos y horarios", "ImportarCSVGruposYHorarios"
AddButton ws, 127, "Importar alumnos", "ImportarCSVAlumnos"
AddButton ws, 166, "Exportar grupos y horarios", "ExportarCSVGruposConHorarios"
AddButton ws, 205, "Exportar alumnos", "ExportarCSVAlumnos"
ws.Activate
book.SaveAs destination, 52
book.Close False
excel.Quit
WScript.Echo "XLSM creado: " & destination

Sub AddTable(name, tableName, headers)
    Dim sheet, columns, i, table
    Set sheet = book.Worksheets.Add(, book.Worksheets(book.Worksheets.Count))
    sheet.Name = name
    sheet.Cells(1, 1).Value2 = name
    sheet.Cells(2, 1).Value2 = "Captura datos a partir de la fila 5."
    columns = Split(headers, ",")
    For i = 0 To UBound(columns)
        sheet.Cells(4, i + 1).Value2 = columns(i)
        sheet.Columns(i + 1).ColumnWidth = 20
        sheet.Columns(i + 1).NumberFormat = "@"
    Next
    Set table = sheet.ListObjects.Add(1, sheet.Range(sheet.Cells(4, 1), sheet.Cells(5, UBound(columns) + 1)), , 1)
    table.Name = tableName
    table.TableStyle = "TableStyleMedium2"
End Sub

Sub AddButton(sheet, top, label, procedure)
    Dim button
    Set button = sheet.Buttons.Add(12, top, 210, 28)
    button.Caption = label
    button.OnAction = procedure
End Sub
