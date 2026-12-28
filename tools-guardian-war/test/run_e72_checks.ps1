param(
    [string]$Emulator = (Join-Path $PSScriptRoot '..\..\..\..\E72i_Emulator'),
    [ValidateSet(24,32)] [int]$MemoryMB = 32,
    [string]$Output = (Join-Path $env:TEMP ("guardian-check-" + [guid]::NewGuid().ToString('N')))
)
$ErrorActionPreference = 'Stop'
$here = $PSScriptRoot
$emu = (Resolve-Path (Join-Path $Emulator 'java')).Path
$jar = (Resolve-Path (Join-Path $here '..\..\dist\GUARDIAN-WAR-E72.jar')).Path
$cls = Join-Path $Output 'classes'
$save = Join-Path $Output ('home-' + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force -Path $cls,$save | Out-Null
New-Item -ItemType File -Path (Join-Path $save '.guardian-test-only') | Out-Null
$cp = "$cls;$emu\classes;$emu\device;$emu\lib\microemulator-2.0.4.jar;$emu\lib\*"
& javac --release 8 -encoding UTF-8 -cp $cp -d $cls (Join-Path $here 'GWTest.java') (Join-Path $here 'E72Checks.java')
if ($LASTEXITCODE -ne 0) { throw 'Không biên dịch được kiểm thử' }
$log = Join-Path $Output 'checks.log'
$prevEap = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
& java "-Xmx$($MemoryMB)m" -Xms8m "-Duser.home=$save" "-Dfile.encoding=UTF-8" "-Dsun.reflect.inflationThreshold=2147483647" -cp $cp E72Checks $jar (Join-Path $Output 'shots') 2>&1 | ForEach-Object { "$_" } | Set-Content -Path $log -Encoding UTF8
$exitCode = $LASTEXITCODE
$ErrorActionPreference = $prevEap
Get-Content $log -Tail 6
Write-Output $Output
if ($exitCode -ne 0 -or (Select-String -Path $log -Pattern 'OutOfMemoryError|Exception in thread|AssertionError|NoClassDefFoundError' -Quiet)) {
    throw "Kiểm thử chưa đạt. Xem $log"
}