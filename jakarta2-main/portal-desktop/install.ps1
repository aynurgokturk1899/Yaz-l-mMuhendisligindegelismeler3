param(
    [string]$GlassFish = 'C:\glassfish6\glassfish',
    [string]$Domain = 'domain_new',
    [string]$Java = "$HOME\.jdks\ms-17.0.21.0.2\bin\java.exe"
)
$ErrorActionPreference = 'Stop'
$project = Split-Path $PSScriptRoot -Parent
$zip = Join-Path $project 'target\portal-runtime.zip'
$hash = '995589212d0daceb6e37e828dcc565765c343aba9bf2b7acbc4f912c8b1be3b3'
$url = 'https://github.com/electron/electron/releases/download/v45.8.2/electron-v45.8.2-win32-x64.zip'
$dest = Join-Path $env:LOCALAPPDATA 'Programs\SaglikPortali'
$exe = Join-Path $dest 'SaglikPortali.exe'
if (Get-Process -Name SaglikPortali -ErrorAction SilentlyContinue) {
    throw 'Kurulumdan once Saglik Portali penceresini kapatin.'
}
if (!(Test-Path $zip) -or (Get-FileHash $zip).Hash -ne $hash) {
    New-Item -ItemType Directory -Force (Split-Path $zip) | Out-Null
    curl.exe --fail --location --retry 2 $url --output $zip
    if ($LASTEXITCODE) { throw 'Electron indirilemedi.' }
}
if ((Get-FileHash $zip).Hash -ne $hash) { throw 'SHA-256 dogrulanamadi.' }
New-Item -ItemType Directory -Force $dest | Out-Null
tar.exe -xf $zip -C $dest
if ($LASTEXITCODE) { throw 'Electron arsivi acilamadi.' }
Move-Item -LiteralPath (Join-Path $dest 'electron.exe') -Destination $exe -Force
$app = Join-Path $dest 'resources\app'
New-Item -ItemType Directory -Force $app | Out-Null
foreach ($name in 'main.js','preload.js','package.json','loading.html') {
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot $name) -Destination $app -Force
}
Copy-Item -LiteralPath (Join-Path $project 'desktop\Asistan.ico') -Destination $app -Force
if (!(Test-Path $Java)) { $Java = (Get-Command java.exe).Source }
$python = Join-Path $project '.venv\Scripts\pythonw.exe'
if (!(Test-Path $python)) { $python = (Get-Command pythonw.exe).Source }
$config = @{
    java = $Java
    cli = Join-Path $GlassFish 'lib\client\appserver-cli.jar'
    domain = $Domain
    python = $python
    server = Join-Path $project 'local_ai\server.py'
} | ConvertTo-Json
[IO.File]::WriteAllText((Join-Path $app 'config.json'), $config)
$env:ELECTRON_RUN_AS_NODE = $null
$test = Start-Process -FilePath $exe -ArgumentList '--portal-test' -WindowStyle Hidden -PassThru -Wait
if ($test.ExitCode -ne 0) { throw "Portal login test failed ($($test.ExitCode))." }
$title = "Sa$([char]0x011f)l$([char]0x0131)k Portal$([char]0x0131)"
$shell = New-Object -ComObject WScript.Shell
foreach ($folder in 'DesktopDirectory','Programs') {
    $path = Join-Path ([Environment]::GetFolderPath($folder)) "$title.lnk"
    $shortcut = $shell.CreateShortcut($path)
    $shortcut.TargetPath = $exe
    $shortcut.WorkingDirectory = $dest
    $shortcut.IconLocation = (Join-Path $app 'Asistan.ico') + ',0'
    $shortcut.Save()
    if ($shell.CreateShortcut($path).TargetPath -ne $exe) { throw 'Shortcut failed' }
    Write-Output $path
}
Write-Output 'Portal login OK'
