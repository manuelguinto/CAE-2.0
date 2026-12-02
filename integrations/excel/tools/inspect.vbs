Option Explicit
Dim app, book, sheet, component, fs, out, i, p
Set fs = CreateObject("Scripting.FileSystemObject")
Dim lab, inputBook, outputFile
lab = fs.BuildPath(fs.GetParentFolderName(fs.GetParentFolderName(WScript.ScriptFullName)), "lab")
inputBook = LabFile(fs, lab, 0, "xlsm", True)
outputFile = LabFile(fs, lab, 1, "txt", False)
Set app = CreateObject("Excel.Application")
app.Visible = False
app.DisplayAlerts = False
app.AutomationSecurity = 3
On Error Resume Next
Set book = app.Workbooks.Open(inputBook, 0, True)
If Err.Number <> 0 Then
  WScript.Echo "OPEN_ERROR: " & Err.Description
  app.Quit
  WScript.Quit 1
End If
On Error GoTo 0
For Each sheet In book.Worksheets
  WScript.Echo "SHEET " & sheet.Name & " " & sheet.UsedRange.Address
Next
On Error Resume Next
i = book.VBProject.VBComponents.Count
If Err.Number <> 0 Then
  WScript.Echo "VBA_ACCESS_ERROR: " & Err.Description
Else
  Set fs = CreateObject("Scripting.FileSystemObject")
  Set out = fs.CreateTextFile(outputFile, False, True)
  For Each component In book.VBProject.VBComponents
    WScript.Echo "MODULE " & component.Name
    If component.CodeModule.CountOfLines > 0 Then
      out.WriteLine "MODULE: " & component.Name
      out.WriteLine component.CodeModule.Lines(1, component.CodeModule.CountOfLines)
    End If
  Next
  out.Close
End If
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
