$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$version=if($env:BUILD_NUMBER){$env:BUILD_NUMBER}else{'1'}
$out=New-Item -ItemType Directory -Force ../out
$tmp=New-Item -ItemType Directory -Path (Join-Path $env:TEMP ([guid]::NewGuid().ToString()))
try {
 $zip=Join-Path $tmp.FullName 'mf.zip'
 Invoke-WebRequest -Uri 'https://api.nuget.org/v3-flatcontainer/mediafoundation/3.1.0/mediafoundation.3.1.0.nupkg' -OutFile $zip
 if ((Get-FileHash $zip -Algorithm SHA256).Hash -ne '95c36e2e20def0ad325cfa65d7589e68068774453c51299db5b71e6ed40d150e'){throw 'MediaFoundation package mismatch'}
 Expand-Archive $zip -DestinationPath $tmp.FullName
 $dll=Join-Path $tmp.FullName 'lib/MediaFoundation.dll'
 $framework="${env:ProgramFiles(x86)}\Reference Assemblies\Microsoft\Framework\.NETFramework\v4.8"
 $csc=Join-Path $env:WINDIR 'Microsoft.NET\Framework64\v4.0.30319\csc.exe'
 $exe=Join-Path $out.FullName "Lukris-Flow-Native-2.0.$version-x64.exe"
 $refs=@('mscorlib','System','System.Core','System.Xml','WindowsBase','PresentationFramework','PresentationCore','System.Xaml') | ForEach-Object {"/reference:$framework\$_.dll"}
 & $csc /nologo /noconfig /nostdlib+ /target:winexe /platform:x64 /optimize+ /codepage:65001 @refs "/reference:$dll" "/resource:$dll,MediaFoundation.dll" "/out:$exe" Studio.cs Native.cs
 if ($LASTEXITCODE -ne 0){throw 'C# build failed'}
 if ([Text.Encoding]::ASCII.GetString([IO.File]::ReadAllBytes($exe)) -match 'WebView2|CefSharp|mshtml'){throw 'Browser dependency'}
 if ($env:FLOW_SMOKE -eq '1') {
  $test=Join-Path $tmp.FullName 'Smoke.exe'
  & $csc /nologo /noconfig /nostdlib+ /target:exe /main:Smoke "/resource:$dll,MediaFoundation.dll" /platform:x64 /codepage:65001 @refs "/reference:$dll" "/out:$test" Studio.cs Native.cs "$PSScriptRoot\..\tests\Smoke.cs"
  if ($LASTEXITCODE -ne 0){throw 'Smoke compile failed'}
  $proc=Start-Process -FilePath $test -NoNewWindow -PassThru
  if (!$proc.WaitForExit(60000)) { $proc.Kill(); throw 'Smoke timeout after 60s' }
  if ($proc.ExitCode -ne 0){throw 'Smoke test failed'}
 }
} finally {Remove-Item -Recurse -Force $tmp.FullName}
