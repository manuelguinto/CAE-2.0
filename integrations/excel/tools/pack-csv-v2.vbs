Option Explicit

Dim app, book, fs, root, source, destination, modulePath, added, stage, shell, commandLine, status
Set fs = CreateObject("Scripting.FileSystemObject")
root = fs.GetParentFolderName(fs.GetParentFolderName(fs.GetParentFolderName(fs.GetParentFolderName(WScript.ScriptFullName))))
source = fs.BuildPath(root, "frontend\public\plantillas\CAE2-Carga-Masiva.xlsm")
destination = fs.BuildPath(root, "frontend\public\plantillas\CAE2-Carga-Masiva-V2.xlsm")
modulePath = fs.BuildPath(root, "integrations\excel\vba\CaeCsvV2.bas")

If Not fs.FileExists(source) Or Not fs.FileExists(modulePath) Then WScript.Quit 1
If fs.FileExists(destination) Then
    WScript.Echo "Ya existe el XLSM de salida. Se conserva."
    WScript.Quit 2
End If

On Error Resume Next
WScript.Echo "Iniciando Excel COM..."
Set app = CreateObject("Excel.Application")
If Err.Number <> 0 Then Abort 3, "Excel COM no disponible."
app.Visible = False
app.DisplayAlerts = False
app.AutomationSecurity = 3
WScript.Echo "Abriendo el libro en lectura..."
Set book = app.Workbooks.Open(source, 0, True)
If Err.Number <> 0 Then Abort 4, "No se pudo abrir el XLSM fuente en lectura."
WScript.Echo "Importando el modulo..."
Set added = book.VBProject.VBComponents.Import(modulePath)
If Err.Number <> 0 Then Abort 5, "Excel no permite importar en el proyecto VBA con la configuracion actual."
If added.Name <> "CaeCsvV2" Then Abort 6, "El libro ya incluye un modulo del mismo nombre."
stage = fs.BuildPath(fs.GetSpecialFolder(2), fs.GetTempName & ".xlsm")
book.SaveCopyAs stage
If Err.Number <> 0 Then Abort 7, "No se guardo la copia intermedia."
book.Close False
app.Quit
On Error GoTo 0
Set shell = CreateObject("WScript.Shell")
commandLine = "java.exe " & Quoted(fs.BuildPath(root, "integrations\excel\tools\PreserveCsvV2Workbook.java")) _
    & " " & Quoted(source) & " " & Quoted(stage) & " " & Quoted(destination)
status = shell.Run(commandLine, 0, True)
If status <> 0 Then WScript.Quit status
WScript.Echo "XLSM v2 creado. Se conservaron hojas, estilos y formatos. Se agregaron los codeNames requeridos por Excel."

Function Quoted(value)
    Quoted = Chr(34) & value & Chr(34)
End Function
Sub Abort(code, description)
    WScript.Echo description
    If IsObject(book) Then book.Close False
    If IsObject(app) Then app.Quit
    WScript.Quit code
End Sub



