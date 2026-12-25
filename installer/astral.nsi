Unicode true
SetCompressor /SOLID lzma
SetCompressorDictSize 64
!include "MUI2.nsh"
!ifndef VER
!define VER "0.6.6-beta"
!endif
!define NAME "Astral Client"
!define EXE "Astral Client.exe"
!define UNKEY "Software\Microsoft\Windows\CurrentVersion\Uninstall\AstralClient"
Name "${NAME}"
OutFile "${OUTFILE}"
InstallDir "$LOCALAPPDATA\Programs\Astral Client"
RequestExecutionLevel user
BrandingText "Astral Client ${VER}"
!define MUI_ICON "astral.ico"
!define MUI_UNICON "astral.ico"
!define MUI_ABORTWARNING
!define MUI_WELCOMEFINISHPAGE_BITMAP "wizard.bmp"
!define MUI_UNWELCOMEFINISHPAGE_BITMAP "wizard.bmp"
!define MUI_HEADERIMAGE
!define MUI_HEADERIMAGE_RIGHT
!define MUI_HEADERIMAGE_BITMAP "header.bmp"
; finestra di scelta lingua all'avvio (per ora solo italiano)
!define MUI_LANGDLL_WINDOWTITLE "Astral Client"
!define MUI_LANGDLL_INFO "Seleziona la lingua dell'installazione:"
!define MUI_LANGDLL_ALWAYSSHOW
!define MUI_WELCOMEPAGE_TITLE "Benvenuto in Astral Client"
!define MUI_WELCOMEPAGE_TEXT "Questa procedura installerà Astral Client ${VER} sul tuo computer.$\r$\n$\r$\nAstral Client è un client Minecraft gratuito con mod HUD, FPS boost, cosmetici e aggiornamenti automatici.$\r$\n$\r$\nChiudi Minecraft prima di continuare, poi premi Avanti."
!define MUI_FINISHPAGE_TITLE "Installazione completata"
!define MUI_FINISHPAGE_TEXT "Astral Client è installato. Lo trovi sul desktop e nel menu Start.$\r$\n$\r$\nIl client si aggiorna da solo ogni volta che lo apri."
!define MUI_FINISHPAGE_RUN "$INSTDIR\${EXE}"
!define MUI_FINISHPAGE_RUN_TEXT "Avvia Astral Client"
!define MUI_COMPONENTSPAGE_NODESC
!insertmacro MUI_PAGE_WELCOME
!insertmacro MUI_PAGE_LICENSE "license.txt"
!insertmacro MUI_PAGE_COMPONENTS
!insertmacro MUI_PAGE_DIRECTORY
!insertmacro MUI_PAGE_INSTFILES
!insertmacro MUI_PAGE_FINISH
!insertmacro MUI_UNPAGE_WELCOME
!insertmacro MUI_UNPAGE_CONFIRM
!insertmacro MUI_UNPAGE_INSTFILES
!insertmacro MUI_UNPAGE_FINISH
!insertmacro MUI_LANGUAGE "Italian"
!insertmacro MUI_RESERVEFILE_LANGDLL
VIProductVersion "0.7.3.0"
VIAddVersionKey /LANG=${LANG_ITALIAN} "ProductName" "${NAME}"
VIAddVersionKey /LANG=${LANG_ITALIAN} "FileDescription" "Installazione di Astral Client"
VIAddVersionKey /LANG=${LANG_ITALIAN} "ProductVersion" "${VER}"
VIAddVersionKey /LANG=${LANG_ITALIAN} "FileVersion" "${VER}"
VIAddVersionKey /LANG=${LANG_ITALIAN} "CompanyName" "Astral Client Team"
VIAddVersionKey /LANG=${LANG_ITALIAN} "LegalCopyright" "MIT"

Function .onInit
  !insertmacro MUI_LANGDLL_DISPLAY
  ; chiudi il launcher se aperto, cosi i file si possono sostituire
  nsExec::Exec 'taskkill /F /IM "${EXE}"'
FunctionEnd

Section "!Astral Client (obbligatorio)" SecMain
  SectionIn RO
  SetOutPath "$INSTDIR"
  RMDir /r "$INSTDIR\resources"
  File /r "${SRC}\*.*"
  File "astral.ico"
  WriteUninstaller "$INSTDIR\Uninstall Astral Client.exe"
  WriteRegStr HKCU "${UNKEY}" "DisplayName" "${NAME}"
  WriteRegStr HKCU "${UNKEY}" "DisplayVersion" "${VER}"
  WriteRegStr HKCU "${UNKEY}" "Publisher" "Astral Client Team"
  WriteRegStr HKCU "${UNKEY}" "DisplayIcon" "$INSTDIR\astral.ico"
  WriteRegStr HKCU "${UNKEY}" "InstallLocation" "$INSTDIR"
  WriteRegStr HKCU "${UNKEY}" "UninstallString" '"$INSTDIR\Uninstall Astral Client.exe"'
  WriteRegDWORD HKCU "${UNKEY}" "NoModify" 1
  WriteRegDWORD HKCU "${UNKEY}" "NoRepair" 1
SectionEnd

Section "Collegamento sul desktop" SecDesk
  CreateShortCut "$DESKTOP\${NAME}.lnk" "$INSTDIR\${EXE}" "" "$INSTDIR\${EXE}" 0
SectionEnd

Section "Collegamento nel menu Start" SecStart
  CreateDirectory "$SMPROGRAMS\${NAME}"
  CreateShortCut "$SMPROGRAMS\${NAME}\${NAME}.lnk" "$INSTDIR\${EXE}" "" "$INSTDIR\${EXE}" 0
  CreateShortCut "$SMPROGRAMS\${NAME}\Disinstalla ${NAME}.lnk" "$INSTDIR\Uninstall Astral Client.exe"
SectionEnd

Function un.onInit
  !insertmacro MUI_UNGETLANGUAGE
FunctionEnd

Section "Uninstall"
  nsExec::Exec 'taskkill /F /IM "${EXE}"'
  Delete "$DESKTOP\${NAME}.lnk"
  RMDir /r "$SMPROGRAMS\${NAME}"
  RMDir /r "$INSTDIR"
  DeleteRegKey HKCU "${UNKEY}"
  ; dati utente (account, impostazioni, istanze) restano in %APPDATA%
SectionEnd
