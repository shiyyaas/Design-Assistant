#define AppVersionText GetEnv("FASHYY_INSTALLER_VERSION")
#define AppVersionNumeric GetEnv("FASHYY_INSTALLER_NUMERIC_VERSION")
#define PayloadDir GetEnv("FASHYY_INSTALLER_PAYLOAD")
#define BuildOutputDir GetEnv("FASHYY_INSTALLER_OUTPUT")
#if AppVersionText == "" || AppVersionNumeric == "" || PayloadDir == "" || BuildOutputDir == ""
  #error Use build-installer.ps1 to set the build inputs.
#endif

[Setup]
AppId={{A3A6C84F-7E46-4C0D-92BD-7385B1C0F02A}
AppName=Fashyy
AppVersion={#AppVersionText}
AppPublisher=Fashyy
AppPublisherURL=https://github.com/shiyyaas/Design-Assistant
AppSupportURL=https://github.com/shiyyaas/Design-Assistant/issues
DefaultDirName={localappdata}\Programs\Fashyy
DefaultGroupName=Fashyy
DisableProgramGroupPage=yes
PrivilegesRequired=lowest
ArchitecturesAllowed=x64compatible and not arm64
ArchitecturesInstallIn64BitMode=x64compatible and not arm64
MinVersion=10.0.17763
OutputDir={#BuildOutputDir}
OutputBaseFilename=Fashyy-Setup-x64
VersionInfoVersion={#AppVersionNumeric}
VersionInfoProductTextVersion={#AppVersionText}
Compression=lzma2
SolidCompression=yes
WizardStyle=modern
SetupIconFile={#PayloadDir}\Assets\Fashyy.ico
UninstallDisplayIcon={app}\Fashyy.Desktop.exe
CloseApplications=yes
RestartApplications=no

[Tasks]
Name: "desktopicon"; Description: "Create a desktop shortcut"; GroupDescription: "Additional shortcuts:"; Flags: unchecked

[Files]
; Keep the complete self-contained publish tree, including resources.pri and DLLs.
Source: "{#PayloadDir}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs

[Icons]
Name: "{group}\Fashyy"; Filename: "{app}\Fashyy.Desktop.exe"; WorkingDir: "{app}"
Name: "{autodesktop}\Fashyy"; Filename: "{app}\Fashyy.Desktop.exe"; WorkingDir: "{app}"; Tasks: desktopicon

[Run]
Filename: "{app}\Fashyy.Desktop.exe"; Description: "Launch Fashyy"; WorkingDir: "{app}"; Flags: nowait postinstall skipifsilent

; No UninstallDelete rule: application data at %LOCALAPPDATA%\Fashyy is not part of the install directory.
