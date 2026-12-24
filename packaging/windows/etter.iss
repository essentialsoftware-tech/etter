#define MyAppName "Etter"
#ifndef MyAppVersion
#define MyAppVersion "0.1.0"
#endif
#ifndef MyAppBinary
#define MyAppBinary "etter_desktop.exe"
#endif
#ifndef MyAppOutput
#define MyAppOutput "dist/windows"
#endif

[Setup]
AppId={{7D3E6A52-2E4D-4D5A-9E3D-7A4F00000001}}
AppName={#MyAppName}
AppVersion={#MyAppVersion}
DefaultDirName={autopf}\Etter
DefaultGroupName={#MyAppName}
OutputDir={#MyAppOutput}
OutputBaseFilename=etter-{#MyAppVersion}-windows-x64
PrivilegesRequired=lowest
PrivilegesRequiredOverridesAllowed=dialog
ArchitecturesAllowed=x64
ArchitecturesInstallIn64BitMode=x64

[Files]
Source: "{#MyAppBinary}"; DestDir: "{app}"; Flags: ignoreversion

[Icons]
Name: "{autoprograms}\Etter"; Filename: "{app}\etter_desktop.exe"; WorkingDir: "{app}"
