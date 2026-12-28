# Chạy test A-Z cho GUARDIAN-WAR-E72.jar với cửa sổ hiển thị trực quan.
#   powershell -ExecutionPolicy Bypass -File _other_projects\guardian-war-e72\tools-guardian-war\test\run_test.ps1            # test A-Z có cửa sổ
#   ... run_test.ps1 -Play      # test xong giữ cửa sổ để chơi tay
#   ... run_test.ps1 -Headless  # không mở cửa sổ
#   thêm -Build để build lại JAR trước khi test
#   -Script skills  -> chạy test\skills_script.txt (ảnh ra docs\test-skills)
param([switch]$Play, [switch]$Headless, [switch]$Build, [string]$Script = 'az')
$ErrorActionPreference = 'Stop'
$here = Split-Path -Parent $MyInvocation.MyCommand.Path        # tools-guardian-war\test
$tools = Resolve-Path (Join-Path $here '..')                   # tools-guardian-war
$proj = Resolve-Path (Join-Path $here '..\..')                 # _other_projects\guardian-war-e72
$jar  = Join-Path $proj 'dist\GUARDIAN-WAR-E72.jar'
$lib  = Join-Path $here 'lib'
$emu  = Join-Path $lib 'microemulator-2.0.4.jar'
$cls  = Join-Path $env:TEMP 'gw_test_classes'
$out  = Join-Path $proj ('docs\test-' + $Script)

if ($Build) {
    python -B (Join-Path $tools 'build_gw_e72.py')
    if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
}
if (-not (Test-Path $emu) -or (Get-Item $emu).Length -lt 100000) {
    New-Item -ItemType Directory -Force $lib | Out-Null
    Invoke-WebRequest -UseBasicParsing -Uri 'https://repo1.maven.org/maven2/org/microemu/microemulator/2.0.4/microemulator-2.0.4.jar' -OutFile $emu
}
if (Test-Path $cls) { Remove-Item -Recurse -Force $cls }
javac --release 8 -encoding UTF-8 -cp "$emu;$jar" -d $cls (Join-Path $here 'GWTest.java')
if ($LASTEXITCODE -ne 0) { throw 'javac failed' }

$home2 = Join-Path $env:TEMP 'gw_test_home'
if (Test-Path $home2) { Remove-Item -Recurse -Force $home2 }
$argsJ = @('-Xmx256m', "-Duser.home=$home2", '-cp', "$cls;$emu;$jar", 'GWTest', $out, (Join-Path $here ($Script + '_script.txt')))
if ($Headless) { $argsJ = @('-Djava.awt.headless=true') + $argsJ + @('--headless') }
if ($Play) { $argsJ += '--interactive' }
& java $argsJ 2>&1 | ForEach-Object { "$_" } | Where-Object { $_ -match '^(==|PASS|FAIL|SHOT|RESULT|INTERACTIVE|ERROR)' -or ($_ -match 'Exception' -and $_ -notmatch 'sound|Midi|Media') }
$code = $LASTEXITCODE
Remove-Item -Recurse -Force $cls, $home2 -ErrorAction SilentlyContinue
Write-Output "REPORT: $out\index.html"
exit $code
