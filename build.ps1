# 构建 lhmr_transmute（炽焰 PoC）
# 用法：powershell -NoProfile -ExecutionPolicy Bypass -File build.ps1
# 说明：本机无法访问 Maven，故不走 Gradle，直接用 javac 对着实例内的
#       SRG 命名 Minecraft jar + Forge universal jar 编译，再用 Python 打包。

$ErrorActionPreference = 'Stop'
$Root    = Split-Path -Parent $MyInvocation.MyCommand.Path
$Lib     = 'G:\mc\.minecraft\libraries'
$Srg     = Join-Path $Lib 'net\minecraft\client\1.20.1-20230612.114412\client-1.20.1-20230612.114412-srg.jar'
$Forge   = Join-Path $Lib 'net\minecraftforge\forge\1.20.1-47.4.28\forge-1.20.1-47.4.28-universal.jar'
$Fml     = Join-Path $Lib 'net\minecraftforge\javafmllanguage\1.20.1-47.4.9\javafmllanguage-1.20.1-47.4.9.jar'
$FmlCore = Join-Path $Lib 'net\minecraftforge\fmlcore\1.20.1-47.4.28\fmlcore-1.20.1-47.4.28.jar'
$Brig    = Join-Path $Lib 'com\mojang\brigadier\1.1.8\brigadier-1.1.8.jar'
$EventBus= Join-Path $Lib 'net\minecraftforge\eventbus\6.2.33\eventbus-6.2.33.jar'
$Mixin   = Join-Path $Lib 'org\spongepowered\mixin\0.8.5\mixin-0.8.5.jar'
$Dfu     = Join-Path $Lib 'com\mojang\datafixerupper\8.0.16\datafixerupper-8.0.16.jar'
$Guava   = Join-Path $Lib 'com\google\guava\guava\33.3.1-jre\guava-33.3.1-jre.jar'
$Slf4j   = Join-Path $Lib 'org\slf4j\slf4j-api\2.0.9\slf4j-api-2.0.9.jar'
$LhmrJar = 'G:\mc\.minecraft\versions\EF1.20.1\mods\lhmiracleroad-forge-1.20.1-2.4.jar'
$IssJar  = 'G:\mc\.minecraft\versions\EF1.20.1\mods\irons_spellbooks-1.20.1-3.16.4.jar'
$CataJar = 'G:\mc\.minecraft\versions\EF1.20.1\mods\L_Enders_Cataclysm-3.31.jar'
$TravJar = 'G:\mc\.minecraft\versions\EF1.20.1\mods\traveloptics-7.2.0-1.20.1.jar'
$WindJar = 'G:\mc\.minecraft\versions\EF1.20.1\mods\wind_spellbooks-1.20.1-1.0.3.jar'
$GeoJar  = 'G:\mc\.minecraft\versions\EF1.20.1\mods\gtbcs_geomancy_plus-2.0.0-1.20.1.jar'
$SrJar   = 'G:\mc\.minecraft\versions\EF1.20.1\mods\spell_reaction-1.1.1.jar'
$Joml    = Join-Path $Lib 'org\joml\joml\1.10.5\joml-1.10.5.jar'
$NightCore = Join-Path $Lib 'com\electronwill\night-config\core\3.6.4\core-3.6.4.jar'
$NightToml = Join-Path $Lib 'com\electronwill\night-config\toml\3.6.4\toml-3.6.4.jar'
$Netty = Join-Path $Lib 'io\netty\netty-buffer\4.1.82.Final\netty-buffer-4.1.82.Final.jar'

$JavaHome = 'C:\Program Files\Java\jdk-17\bin'
$Python   = 'C:\Users\苏衍\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe'

$Classes = Join-Path $Root 'build\classes'
$OutDir  = Join-Path $Root '..\02_成品'
$OutJar  = Join-Path $OutDir 'lhmr_transmute-3.2.6-schools.jar'

if (Test-Path $Classes) { Remove-Item $Classes -Recurse -Force }
New-Item -ItemType Directory -Force -Path $Classes | Out-Null
New-Item -ItemType Directory -Force -Path $OutDir  | Out-Null

$NettyCommon = Join-Path $Lib 'io\netty\netty-common\4.1.82.Final\netty-common-4.1.82.Final.jar'
$Spi      = Join-Path $Lib 'net\minecraftforge\forgespi\4.0.15-4.x\forgespi-4.0.15-4.x.jar'
$cp = "$Srg;$Forge;$Fml;$FmlCore;$EventBus;$Mixin;$SrJar;$LhmrJar;$IssJar;$CataJar;$TravJar;$WindJar;$GeoJar;$Joml;$NightCore;$NightToml;$Netty;$NettyCommon;$Spi;$Dfu;$Guava;$Slf4j;$Brig"
$srcs = Get-ChildItem -Path (Join-Path $Root 'src\main\java') -Recurse -Filter *.java |
        ForEach-Object { $_.FullName }

Write-Host "编译 $($srcs.Count) 个源文件 ..."
$ErrorActionPreference = 'Continue'
try {
    & "$JavaHome\javac.exe" -encoding UTF-8 -proc:none -nowarn -d $Classes -cp $cp $srcs 2>&1 | Out-Host
} catch {
    Write-Host "javac 注记（可忽略）：$($_.Exception.Message)"
}
$ErrorActionPreference = 'Stop'
if ($LASTEXITCODE -ne 0) { throw "javac 失败，exit=$LASTEXITCODE" }

Write-Host "打包 $OutJar ..."
& $Python -X utf8 (Join-Path $Root 'pack_jar.py') $Root $Classes $OutJar
if ($LASTEXITCODE -ne 0) { throw "打包失败，exit=$LASTEXITCODE" }

Write-Host "完成。"
