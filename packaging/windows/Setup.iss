[Setup]
AppId=PersianLearning.{#Role}
AppName=Persian Learning {#Role}
AppVersion={#ProductVersion}
AppPublisher=Persian Learning Project
AppPublisherURL=https://github.com/Muhammad-Ahmed-Naeem/persian-learning-for-urdu-speakers
DefaultDirName={localappdata}\Programs\Persian Learning\{#Role}
DefaultGroupName=Persian Learning
DisableProgramGroupPage=yes
DisableWelcomePage=no
DisableDirPage=no
PrivilegesRequired=lowest
MinVersion=10.0
ArchitecturesAllowed=x64compatible
ArchitecturesInstallIn64BitMode=x64compatible
WizardStyle=modern light windows11
WizardSizePercent=112,108
SetupIconFile=art\persian-learning.ico
WizardImageFile=art\wizard-side.png
WizardSmallImageFile=art\wizard-mark.png
UninstallDisplayIcon={app}\Persian Learning {#Role}.exe
OutputDir={#OutputPath}
OutputBaseFilename=Persian-Learning-{#Role}-{#ProductVersion}-Setup
Compression=lzma2/fast
SolidCompression=yes

[Messages]
WizardSelectDir=Installation folder
SelectDirDesc=Choose where to install Persian Learning {#Role}.
SelectDirLabel3=Setup installs the application and its Java runtime in this folder.
SelectDirBrowseLabel=Enter a full path or browse for a parent folder.

[Files]
Source: "{#ImagePath}\*"; DestDir: "{app}"; Flags: ignoreversion recursesubdirs createallsubdirs
Source: "{#PickerPath}"; Flags: dontcopy

[Icons]
Name: "{group}\Persian Learning {#Role}"; Filename: "{app}\Persian Learning {#Role}.exe"; WorkingDir: "{app}"
#if Role == "Student"
Name: "{group}\Configure Student Connection"; Filename: "{app}\Configure Student Connection.exe"; WorkingDir: "{app}"
#else
Name: "{group}\Persian Learning Teacher"; Filename: "{app}\Persian Learning Teacher.exe"; WorkingDir: "{app}"
Name: "{group}\Configure Persian Learning Server"; Filename: "{app}\Configure Persian Learning Server.exe"; WorkingDir: "{app}"
#endif

[UninstallDelete]
Type: files; Name: "{userdesktop}\Persian Learning {#Role}.lnk"
#if Role == "Server"
Type: files; Name: "{userdesktop}\Persian Learning Teacher.lnk"
#endif

[Code]
var
  DesktopShortcut: TNewCheckBox;
  LaunchAfterSetup: TNewCheckBox;
  LaunchSelected: Boolean;

function QuotedArgument(const Value: String): String;
begin
  Result := Value;
  if (Length(Result) > 0) and (Result[Length(Result)] = '\') then
    Result := Result + '\';
  Result := '"' + Result + '"';
end;

procedure BrowseForInstallFolder(Sender: TObject);
var
  SelectionFile: String;
  Parameters: String;
  Code: Integer;
  Folders: TArrayOfString;
  Folder: String;
begin
  ExtractTemporaryFile('FolderPicker.exe');
  SelectionFile := ExpandConstant('{tmp}\persian-folder.txt');
  Parameters := IntToStr(WizardForm.Handle) + ' ' +
    QuotedArgument(WizardForm.DirEdit.Text) + ' ' + QuotedArgument(SelectionFile);
  if not Exec(ExpandConstant('{tmp}\FolderPicker.exe'), Parameters, '',
      SW_SHOWNORMAL, ewWaitUntilTerminated, Code) then
    Code := 2;
  if Code = 0 then
  begin
    if LoadStringsFromFile(SelectionFile, Folders) and (GetArrayLength(Folders) > 0) then
    begin
      Folder := RemoveBackslashUnlessRoot(Folders[0]);
      if CompareText(ExtractFileName(Folder), 'Persian Learning {#Role}') <> 0 then
        Folder := AddBackslash(Folder) + 'Persian Learning {#Role}';
      WizardForm.DirEdit.Text := Folder;
    end;
  end
  else if Code <> 1 then
    MsgBox('The folder picker could not open. You can enter the installation path in the field.', mbInformation, MB_OK);
end;

procedure InitializeWizard;
begin
  WizardForm.DirBrowseButton.OnClick := @BrowseForInstallFolder;
  DesktopShortcut := TNewCheckBox.Create(WizardForm);
  DesktopShortcut.Parent := WizardForm.FinishedPage;
#if Role == "Server"
  DesktopShortcut.Caption := 'Create desktop shortcuts (Server and Teacher)';
#else
  DesktopShortcut.Caption := 'Create a desktop shortcut';
#endif
  DesktopShortcut.Visible := False;
  LaunchAfterSetup := TNewCheckBox.Create(WizardForm);
  LaunchAfterSetup.Parent := WizardForm.FinishedPage;
  LaunchAfterSetup.Caption := 'Open Persian Learning {#Role} after setup';
  LaunchAfterSetup.Checked := True;
  LaunchAfterSetup.Visible := False;
end;

procedure CurPageChanged(CurPageID: Integer);
begin
  if (CurPageID = wpFinished) and not WizardSilent then
  begin
    DesktopShortcut.SetBounds(WizardForm.FinishedLabel.Left,
      WizardForm.FinishedLabel.Top + WizardForm.FinishedLabel.Height + ScaleY(14),
      WizardForm.FinishedLabel.Width, ScaleY(24));
    LaunchAfterSetup.SetBounds(DesktopShortcut.Left, DesktopShortcut.Top + ScaleY(29),
      DesktopShortcut.Width, ScaleY(24));
    DesktopShortcut.Visible := True;
    LaunchAfterSetup.Visible := True;
  end;
end;

function NextButtonClick(CurPageID: Integer): Boolean;
#if Role == "Server"
var
  PathStatus: Integer;
#endif
begin
  Result := True;
#if Role == "Server"
  if CurPageID = wpSelectDir then
  begin
    ExtractTemporaryFile('FolderPicker.exe');
    if not Exec(ExpandConstant('{tmp}\FolderPicker.exe'),
        '--validate-mysql-path ' + QuotedArgument(WizardForm.DirEdit.Text), '',
        SW_HIDE, ewWaitUntilTerminated, PathStatus) then
      PathStatus := 2;
    if PathStatus <> 0 then
    begin
      SuppressibleMsgBox('Bundled MySQL cannot use this installation path with the current Windows language settings. Choose a folder with a name Windows can represent, such as a name using English letters.', mbError, MB_OK, IDOK);
      Result := False;
      Exit;
    end;
  end;
#endif
  if (CurPageID = wpFinished) and not WizardSilent then
  begin
    if DesktopShortcut.Checked then
    begin
      try
        CreateShellLink(ExpandConstant('{userdesktop}\Persian Learning {#Role}.lnk'),
          'Persian Learning {#Role}', ExpandConstant('{app}\Persian Learning {#Role}.exe'),
          '', ExpandConstant('{app}'), '', 0, SW_SHOWNORMAL);
#if Role == "Server"
        CreateShellLink(ExpandConstant('{userdesktop}\Persian Learning Teacher.lnk'),
          'Persian Learning Teacher', ExpandConstant('{app}\Persian Learning Teacher.exe'),
          '', ExpandConstant('{app}'), '', 0, SW_SHOWNORMAL);
#endif
      except
        MsgBox('Setup could not create the desktop shortcut. The app is available in the Start menu.', mbInformation, MB_OK);
      end;
    end;
    LaunchSelected := LaunchAfterSetup.Checked;
  end;
end;

procedure CurStepChanged(CurStep: TSetupStep);
var
  Code: Integer;
begin
  if (CurStep = ssDone) and LaunchSelected then
  begin
    Log('Opening Persian Learning {#Role} after setup.');
    if not Exec(ExpandConstant('{app}\Persian Learning {#Role}.exe'), '', ExpandConstant('{app}'),
        SW_SHOWNORMAL, ewNoWait, Code) then
      MsgBox('Setup finished. Open Persian Learning {#Role} from the Start menu.', mbInformation, MB_OK);
  end;
end;
