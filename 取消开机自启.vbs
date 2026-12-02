Option Explicit
Dim fso, shell, startup, target
Set fso = CreateObject("Scripting.FileSystemObject")
Set shell = CreateObject("WScript.Shell")
shell.Run "schtasks /Delete /TN ""下班咯"" /F", 0, True
startup = shell.SpecialFolders("Startup")
target = startup & "\下班咯.lnk"
If fso.FileExists(target) Then fso.DeleteFile target, True
MsgBox "已取消每天自动启动。", 64, "下班咯"
