<#
构建 lhmr_transmute（javac 直连，不走 Gradle —— 作者本机访问不了 Maven）

用法：
  powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1
  powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1 -McHome "D:\mc\.minecraft" -McInstance "D:\mc\.minecraft\versions\1.20.1"
  powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1 -OutDir ..\02_成品 -OutName my-test.jar

环境变量（都可被同名参数覆盖）：
  MC_HOME      .minecraft 根目录，默认 %APPDATA%\.minecraft
  MC_INSTANCE  装了前置的实例目录，默认 $MC_HOME\versions\1.20.1
  JAVA_HOME    JDK 17 目录
  PYTHON       python 可执行文件

前置（必须装在 MC_INSTANCE\mods 里）：
  Lhmr 3.0+、LH Weapon Strengthen 1.1.0+、Iron's Spells 'n Spellbooks、Spell Reaction、L_Ender's Cataclysm、
  traveloptics、wind_spellbooks、gtbcs_geomancy_plus
#>
param(
    [string]$McHome     = $env:MC_HOME,
    [string]$McInstance = $env:MC_INSTANCE,
    [string]$JavaHome   = $env:JAVA_HOME,
    [string]$Python     = $env:PYTHON,
    [string]$OutDir,
    [string]$OutName
)

$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path

if (-not $McHome) { $McHome = Join-Path $env:APPDATA '.minecraft' }
if (-not (Test-Path $McHome)) { throw "找不到 Minecraft 目录：$McHome（用 -McHome 指定 .minecraft）" }

if (-not $McInstance) {
    $default = Join-Path $McHome 'versions\1.20.1'
    $McInstance = if (Test-Path $default) { $default } else { $McHome }
}

$Lib = Join-Path $McHome 'libraries'
if (-not (Test-Path $Lib)) { throw "找不到 libraries：$Lib（-McHome 要指向 .minecraft 根目录）" }

function Find-Latest([string]$base, [string]$pattern) {
    if (-not (Test-Path $base)) { return $null }
    $f = Get-ChildItem -Path $base -Filter $pattern -Recurse -File -ErrorAction SilentlyContinue |
         Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if ($f) { return $f.FullName } else { return $null }
}

function Need-Lib([string]$rel, [string]$pattern, [string]$what) {
    $p = Find-Latest (Join-Path $Lib $rel) $pattern
    if (-not $p) { throw "找不到 $what：libraries\$rel\$pattern" }
    return $p
}

function Need-Mod([string]$pattern, [string]$what) {
    foreach ($dir in @((Join-Path $McInstance 'mods'), (Join-Path $McHome 'mods'))) {
        $p = Find-Latest $dir $pattern
        if ($p) { return $p }
    }
    throw "mods 里找不到 $what（$pattern）。请把前置装进 $McInstance\mods，或用 -McInstance 指定别的实例。"
}

Write-Host "Minecraft : $McHome"
Write-Host "实例      : $McInstance"
Write-Host ""

$Srg       = Need-Lib 'net\minecraft\client' 'client-1.20.1-*-srg.jar'      '1.20.1 SRG 客户端'
$Forge     = Need-Lib 'net\minecraftforge\forge' 'forge-1.20.1-*-universal.jar' 'Forge universal'
$Fml       = Need-Lib 'net\minecraftforge\javafmllanguage' 'javafmllanguage-1.20.1-*.jar' 'javafmllanguage'
$FmlCore   = Need-Lib 'net\minecraftforge\fmlcore' 'fmlcore-1.20.1-*.jar'  'fmlcore'
$Spi       = Need-Lib 'net\minecraftforge\forgespi' 'forgespi-*.jar'       'forgespi'
$EventBus  = Need-Lib 'net\minecraftforge\eventbus' 'eventbus-*.jar'       'eventbus'
$Mixin     = Need-Lib 'org\spongepowered\mixin' 'mixin-0.8.5.jar'          'Mixin 0.8.5'
$Brig      = Need-Lib 'com\mojang\brigadier' 'brigadier-*.jar'             'brigadier'
$Dfu       = Need-Lib 'com\mojang\datafixerupper' 'datafixerupper-*.jar'   'datafixerupper'
$Guava     = Need-Lib 'com\google\guava\guava' 'guava-*.jar'               'guava'
$Slf4j     = Need-Lib 'org\slf4j\slf4j-api' 'slf4j-api-*.jar'              'slf4j-api'
$Joml      = Need-Lib 'org\joml\joml' 'joml-*.jar'                         'joml'
$NightCore = Need-Lib 'com\electronwill\night-config\core' 'core-*.jar'     'night-config core'
$NightToml = Need-Lib 'com\electronwill\night-config\toml' 'toml-*.jar'     'night-config toml'
$Netty     = Need-Lib 'io\netty\netty-buffer' 'netty-buffer-*.jar'         'netty-buffer'
$NettyCommon = Need-Lib 'io\netty\netty-common' 'netty-common-*.jar'       'netty-common'

$LhmrJar = Need-Mod 'lhmiracleroad-forge-1.20.1-*.jar' 'Lhmr'
$LhwsJar = Need-Mod 'lhweaponstrengthen-forge-*.jar' 'LH Weapon Strengthen'
$IssJar  = Need-Mod 'irons_spellbooks-1.20.1-*.jar'    "Iron's Spells 'n Spellbooks"
$SrJar   = Need-Mod 'spell_reaction-*.jar'             'Spell Reaction'
$CataJar = Need-Mod 'L_Enders_Cataclysm-*.jar'         "L_Ender's Cataclysm"
$TravJar = Need-Mod 'traveloptics-*.jar'               'traveloptics'
$WindJar = Need-Mod 'wind_spellbooks-*.jar'            'wind_spellbooks'
$GeoJar  = Need-Mod 'gtbcs_geomancy_plus-*.jar'        'gtbcs_geomancy_plus'

$Javac = $null
if ($JavaHome -and (Test-Path (Join-Path $JavaHome 'javac.exe'))) { $Javac = Join-Path $JavaHome 'javac.exe' }
if (-not $Javac) {
    foreach ($cand in @((Join-Path $env:ProgramFiles 'Java\jdk-17'),
                        (Join-Path $env:ProgramFiles 'Eclipse Adoptium\jdk-17'),
                        (Join-Path $env:ProgramFiles 'Microsoft\jdk-17'),
                        (Join-Path $env:ProgramFiles 'Zulu\zulu-17'))) {
        if (Test-Path (Join-Path $cand 'javac.exe')) { $Javac = Join-Path $cand 'javac.exe'; break }
    }
}
if (-not $Javac) {
    $javacCmd = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($javacCmd) { $Javac = $javacCmd.Source }
}
if (-not $Javac) { throw "找不到 javac（需要 JDK 17）。用 -JavaHome 指定 JDK 目录，或把 javac 加进 PATH。" }
Write-Host "javac     : $Javac"

function Test-Python([string]$exe) {
    if (-not $exe) { return $false }
    if ($exe -match '\\WindowsApps\\') { return $false }   # 微软商店占位符，跑了会 9009
    try {
        & $exe -c "import sys" 2>$null | Out-Null
        return ($LASTEXITCODE -eq 0)
    } catch { return $false }
}

if (-not (Test-Python $Python)) {
    $Python = $null
    foreach ($cand in @('python', 'python3', 'py')) {
        if (Test-Python $cand) { $Python = (Get-Command $cand).Source; break }
    }
}
if (-not $Python) {
    $base = Join-Path $env:LOCALAPPDATA 'Programs\Python'
    if (Test-Path $base) {
        foreach ($exe in (Get-ChildItem $base -Recurse -Filter python.exe -ErrorAction SilentlyContinue | Sort-Object LastWriteTime -Descending)) {
            if (Test-Python $exe.FullName) { $Python = $exe.FullName; break }
        }
    }
}
if (-not $Python) { throw "找不到可用的 Python 3（用 -Python 指定 python.exe；商店版 python 不能用）" }
Write-Host "python    : $Python"

if (-not $OutName) {
    $toml = Join-Path $Root 'src\main\resources\META-INF\mods.toml'
    $ver = '0.0.0'
    if (Test-Path $toml) {
        $m = Select-String -Path $toml -Pattern '^\s*version\s*=\s*"([^"]+)"' | Select-Object -First 1
        if ($m) { $ver = $m.Matches[0].Groups[1].Value }
    }
    $OutName = "lhmr_transmute-$ver.jar"
}
if (-not $OutDir) { $OutDir = Join-Path $Root 'dist' }

$Classes = Join-Path $Root 'build\classes'
$OutJar  = Join-Path $OutDir $OutName

if (Test-Path $Classes) { Remove-Item $Classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $Classes | Out-Null
New-Item -ItemType Directory -Force -Path $OutDir  | Out-Null

$cp = "$Srg;$Forge;$Fml;$FmlCore;$EventBus;$Mixin;$SrJar;$LhmrJar;$LhwsJar;$IssJar;$CataJar;$TravJar;$WindJar;$GeoJar;$Joml;$NightCore;$NightToml;$Netty;$NettyCommon;$Spi;$Dfu;$Guava;$Slf4j;$Brig"
$srcs = Get-ChildItem -Path (Join-Path $Root 'src\main\java') -Recurse -Filter *.java |
        ForEach-Object { $_.FullName }

Write-Host "编译 $($srcs.Count) 个源文件 ..."
$ErrorActionPreference = 'Continue'
try {
    & $Javac -encoding UTF-8 -proc:none -nowarn -d $Classes -cp $cp $srcs 2>&1 | Out-Host
} catch {
    Write-Host "javac 注记（可忽略）：$($_.Exception.Message)"
}
$ErrorActionPreference = 'Stop'
if ($LASTEXITCODE -ne 0) { throw "javac 失败，exit=$LASTEXITCODE" }

Write-Host "打包 $OutJar ..."
& $Python -X utf8 (Join-Path $Root 'pack_jar.py') $Root $Classes $OutJar
if ($LASTEXITCODE -ne 0) { throw "打包失败，exit=$LASTEXITCODE" }

Write-Host "完成。"
