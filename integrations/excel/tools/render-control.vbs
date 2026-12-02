Option Explicit
Dim app, book, sheet, chart, nombreBoton, fs
Set fs = CreateObject("Scripting.FileSystemObject")
Dim lab, inputBook, outputFile
lab = fs.BuildPath(fs.GetParentFolderName(fs.GetParentFolderName(WScript.ScriptFullName)), "lab")
inputBook = LabFile(fs, lab, 0, "xlsm", True)
outputFile = LabFile(fs, lab, 1, "png", False)
Set app = CreateObject("Excel.Application")
app.Visible = False
app.DisplayAlerts = False
app.AutomationSecurity = 3
Set book = app.Workbooks.Open(inputBook, 0, True)
Set sheet = book.Worksheets("Control")
nombreBoton = "btnImportarCSVAlumnos"
If WScript.Arguments.Count > 2 Then nombreBoton = WScript.Arguments(2)
WScript.Echo "PASS: boton " & sheet.Buttons(nombreBoton).Caption & " enlazado: " & sheet.Buttons(nombreBoton).OnAction
sheet.Activate
sheet.Range("A1:K13").CopyPicture 1, -4147
Set chart = sheet.ChartObjects.Add(0, 0, sheet.Range("A1:K13").Width, sheet.Range("A1:K13").Height)
chart.Activate
chart.Chart.Paste
chart.Chart.Export outputFile, "PNG"
book.Close False
app.Quit


Function LabFile(fs, lab, index, extension, required)
  Dim argument, expression, resolved
  If WScript.Arguments.Count <= index Then RejectLab "Falta el nombre de archivo de laboratorio."
  If Not fs.FolderExists(lab) Then RejectLab "Crea primero la carpeta lab de Excel."
  If (fs.GetFolder(lab).Attributes And 1024) <> 0 Then RejectLab "La carpeta lab no puede ser un enlace."
  argument = WScript.Arguments(index)
  Set expression = New RegExp
  expression.IgnoreCase = True
  expression.Pattern = "^[a-z0-9][a-z0-9_-]*[.]" & extension & "$"
  If Not expression.Test(argument) Then RejectLab "Indica solo un nombre de archivo de laboratorio."
  resolved = fs.BuildPath(lab, argument)
  If fs.FileExists(resolved) Then
    If (fs.GetFile(resolved).Attributes And 1024) <> 0 Then RejectLab "El archivo no puede ser un enlace."
    If Not required Then RejectLab "El archivo de salida ya existe."
  ElseIf required Then
    RejectLab "El archivo de laboratorio no existe."
  End If
  LabFile = resolved
End Function

Sub RejectLab(message)
  WScript.Echo message
  WScript.Quit 2
End Sub
