Option Explicit
Dim app, book, fs, sh, env, modulePath, dir, schoolA, schoolB, token, viewer
Set fs = CreateObject("Scripting.FileSystemObject")
Set sh = CreateObject("WScript.Shell")
Set env = sh.Environment("PROCESS")
token = env("CAE_V2_EXCEL_TOKEN")
viewer = env("CAE_V2_EXCEL_TUTOR")
If Len(token) = 0 Or Len(viewer) = 0 Or WScript.Arguments.Count <> 4 Then Die "Configuracion sintetica incompleta."
modulePath = WScript.Arguments(0)
dir = WScript.Arguments(1)
schoolA = WScript.Arguments(2)
schoolB = WScript.Arguments(3)
On Error Resume Next
Set app = CreateObject("Excel.Application")
If Err.Number <> 0 Then Die "Excel COM no disponible."
app.Visible = False
app.DisplayAlerts = False
app.AutomationSecurity = 3
Set book = app.Workbooks.Add
book.VBProject.VBComponents.Import modulePath
If Err.Number <> 0 Then Die "Excel no permite importar el modulo en el libro desechable."
On Error GoTo 0

Call CsvFile("valido.csv", "idAlumno,idGrupo,matricula,nombre" & vbCrLf & _
    "alta-a,grp-01,00100,Alta de prueba A" & vbCrLf)
Call CsvFile("mixto.csv", "idAlumno,idGrupo,matricula,nombre" & vbCrLf & _
    "sin-parcial,grp-01,00101,Fila sin escritura" & vbCrLf & _
    "cruzado,exclusivo-b,00102,Fila fuera de alcance" & vbCrLf)

Call Check(Invoke(schoolA, True, "valido.csv", token) = 200, "alta valida de A")
Call Check(Invoke(schoolA, True, "mixto.csv", token) = 422, "lote con referencia exclusiva de B rechazado")
Call Check(Invoke(schoolA, False, "escuela-a.csv", token) = 200, "exportacion A")
Call Check(Invoke(schoolB, False, "escuela-b.csv", token) = 200, "exportacion B")
Call Check(Invoke(schoolA, False, "tutor.csv", viewer) = 403, "tutor sin permiso de exportar")
Call Check(Not fs.FileExists(fs.BuildPath(dir, "tutor.csv")), "respuesta denegada sin archivo")
Dim a, b
a = ReadCsv("escuela-a.csv")
b = ReadCsv("escuela-b.csv")
Call Check(InStr(a, "alta-a") > 0 And InStr(a, "sin-parcial") = 0 And InStr(a, "cruzado") = 0, "atomicidad del lote y alta en la escuela")
Call Check(InStr(b, "alta-a") = 0 And InStr(a, "Alumno ficticio B") = 0 And InStr(b, "Alumno ficticio B") > 0, "separacion de exportaciones")
book.Close False
app.Quit
WScript.Quit 0

Function Invoke(school, upload, name, authorization)
  On Error Resume Next
  Invoke = app.Run("'" & book.Name & "'!CaeV2CsvArchivo", school, "alumnos", upload, fs.BuildPath(dir, name), authorization)
  If Err.Number <> 0 Then Die "Excel no pudo ejecutar la macro v2. Codigo " & Hex(Err.Number)
  On Error GoTo 0
End Function

Sub CsvFile(name, text)
  Dim file
  Set file = fs.CreateTextFile(fs.BuildPath(dir, name), False, False)
  file.Write text
  file.Close
End Sub

Function ReadCsv(name)
  Dim file
  Set file = fs.OpenTextFile(fs.BuildPath(dir, name), 1, False)
  ReadCsv = file.ReadAll
  file.Close
End Function

Sub Check(value, label)
  If Not value Then Die "FALLO: " & label
  WScript.Echo "PASS " & label
End Sub

Sub Die(message)
  WScript.Echo message
  On Error Resume Next
  If IsObject(book) Then book.Close False
  If IsObject(app) Then app.Quit
  WScript.Quit 1
End Sub
