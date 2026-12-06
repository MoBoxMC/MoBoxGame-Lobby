param(
    [switch]$SkipTests,
    [string]$LocalRepository = ""
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$mvn = Join-Path $root "mvnw.cmd"

Write-Host "==== MoBoxGame-Lobby 构建 ===="

if (-not (Test-Path -LiteralPath $mvn)) {
    Write-Host "找不到 Maven Wrapper：$mvn"
    exit 1
}

if ([string]::IsNullOrWhiteSpace($LocalRepository)) {
    $workspaceRepo = Join-Path (Split-Path -Parent $root) ".m2repo"
    if (Test-Path -LiteralPath $workspaceRepo) {
        $LocalRepository = $workspaceRepo
    }
}

$repoArgument = ""
if (-not [string]::IsNullOrWhiteSpace($LocalRepository)) {
    $repoArgument = "-Dmaven.repo.local=" + ($LocalRepository.Replace("\\", "/"))
}

Push-Location $root
try {
    $arguments = @("-B")
    if (-not [string]::IsNullOrWhiteSpace($repoArgument)) {
        $arguments += $repoArgument
    }
    $arguments += "clean"
    $arguments += "package"
    if ($SkipTests) {
        $arguments += "-DskipTests"
    }
    & $mvn @arguments
    if ($LASTEXITCODE -ne 0) {
        Write-Host "构建失败，退出码：$LASTEXITCODE"
        exit $LASTEXITCODE
    }
    & (Join-Path $root "scripts\verify-jar.ps1")
    if ($LASTEXITCODE -ne 0) {
        Write-Host "JAR 内容检查失败，退出码：$LASTEXITCODE"
        exit $LASTEXITCODE
    }
    Write-Host "构建完成。"
} finally {
    Pop-Location
}
