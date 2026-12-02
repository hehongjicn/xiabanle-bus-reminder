Option Explicit
Dim fso, shell, appDir, exe, startup, link, q
Set fso = CreateObject("Scripting.FileSystemObject")
appDir = fso.GetParentFolderPath(WScript.ScriptFullName)
exe = appDir & "\下班咯_电脑版_v1.5.exe"
q = Chr(34)
Set shell = CreateObject("WScript.Shell")
startup = shell.SpecialFolders("Startup")
Set link = shell.CreateShortcut(startup & "\下班咯.lnk")
link.TargetPath = exe
link.Arguments = ""
link.WorkingDirectory = appDir
link.WindowStyle = 7
link.Description = "下班咯 · 公交到站提醒"
link.Save
MsgBox "已创建开机自启快捷方式：" & vbCrLf & startup & "\下班咯.lnk", 64, "下班咯"
