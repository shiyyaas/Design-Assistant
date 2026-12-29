!macro NSIS_HOOK_PREINSTALL
  ; The default per-user location is the legacy WinUI data directory.
  StrCmp "$INSTDIR" "$LOCALAPPDATA\Fashyy" redirect
  StrCmp "$INSTDIR" "$LOCALAPPDATA\Programs\Fashyy" redirect
  IfFileExists "$INSTDIR\Fashyy.Desktop.exe" redirect safe
  redirect:
    StrCpy $INSTDIR "$LOCALAPPDATA\Programs\Fashyy Desktop"
    SetOutPath "$INSTDIR"
  safe:
!macroend
