# Run the installed extension without a NetworkTables client.
param(
    [string]$WpilibRoot = 'C:\Users\Public\wpilib\2026',
    [string]$Destination = (Join-Path $env:USERPROFILE 'SmartDashboard\extensions')
)
& "$WpilibRoot\jdk\bin\java.exe" -cp "$WpilibRoot\tools\SmartDashboard.jar;$Destination\Team999StaticCamera.jar" team999.dashboard.StaticCameraWidget
