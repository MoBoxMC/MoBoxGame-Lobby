$ErrorActionPreference = "Stop"
$root = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)
$target = Join-Path $root "target"
$jar = Get-ChildItem -LiteralPath $target -File -Filter "MoBoxGame-Lobby-*.jar" |
    Where-Object { $_.Name -notlike "original-*" } |
    Select-Object -First 1
if ($null -eq $jar) {
    throw "未找到 Lobby 插件 JAR"
}

Add-Type -AssemblyName System.IO.Compression.FileSystem
$archive = [System.IO.Compression.ZipFile]::OpenRead($jar.FullName)
try {
    $libEntry = $archive.Entries | Where-Object { $_.FullName -like "org/moboxmc/MoBoxGame/Lib/*" } | Select-Object -First 1
    if ($null -ne $libEntry) {
        throw "Lobby JAR 仍包含共享 Lib 类"
    }
    $yamlEntry = $archive.Entries | Where-Object { $_.FullName -like "org/yaml/snakeyaml/*" } | Select-Object -First 1
    if ($null -ne $yamlEntry) {
        throw "Lobby JAR 仍包含 SnakeYAML 类"
    }
    $menuEntry = $archive.Entries | Where-Object { $_.FullName -like "org/moboxmc/MoBoxGame/Menu/*" } | Select-Object -First 1
    if ($null -ne $menuEntry) {
        throw "Lobby JAR 仍包含 MoBoxGame-Menu 类"
    }
    $pluginEntry = $archive.GetEntry("plugin.yml")
    if ($null -eq $pluginEntry) {
        throw "Lobby JAR 缺少 plugin.yml"
    }
    $reader = New-Object System.IO.StreamReader($pluginEntry.Open())
    try {
        $pluginYaml = $reader.ReadToEnd()
    } finally {
        $reader.Dispose()
    }
    if ($pluginYaml -notmatch "(?m)^depend:\s*\[[^\]]*MoBoxGame-Lib") {
        throw "plugin.yml 未声明 MoBoxGame-Lib 依赖"
    }
    if ($pluginYaml -notmatch "(?m)^softdepend:\s*\[[^\]]*MoBoxGame-Menu") {
        throw "plugin.yml 未声明 MoBoxGame-Menu 软依赖"
    }
} finally {
    $archive.Dispose()
}
Write-Output "JAR 内容检查通过：未包含 Lib/Menu/SnakeYAML 类，plugin.yml 依赖正确"
