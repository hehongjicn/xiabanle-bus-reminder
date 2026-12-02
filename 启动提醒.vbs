Option Explicit
Dim fso, shell, appDir, exe, q
Set fso = CreateObject("Scripting.FileSystemObject")
appDir = fso.GetParentFolderPath(WScript.ScriptFullName)
exe = appDir & "\下班咯_电脑版_v1.5.exe"
q = Chr(34)
Set shell = CreateObject("WScript.Shell")
shell.CurrentDirectory = appDir
shell.Run q & exe & q, 0, False
