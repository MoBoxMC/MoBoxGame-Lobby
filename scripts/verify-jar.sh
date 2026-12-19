#!/usr/bin/env bash
set -euo pipefail

jar_file="$(find target -maxdepth 1 -type f -name 'MoBoxGame-Lobby-*.jar' ! -name 'original-*' | head -n 1)"
if [[ -z "${jar_file}" ]]; then
  echo "未找到 Lobby 插件 JAR"
  exit 1
fi

echo "检查 JAR：${jar_file}"
entries="$(unzip -Z1 "${jar_file}")"
if grep -q '^org/moboxmc/MoBoxGame/Lib/' <<< "${entries}"; then
  echo "错误：Lobby JAR 仍包含共享 Lib 类"
  exit 1
fi
if grep -q '^org/yaml/snakeyaml/' <<< "${entries}"; then
  echo "错误：Lobby JAR 仍包含 SnakeYAML 类"
  exit 1
fi
if ! grep -qx 'plugin.yml' <<< "${entries}"; then
  echo "错误：Lobby JAR 缺少 plugin.yml"
  exit 1
fi
if ! unzip -p "${jar_file}" plugin.yml | grep -Eq '^depend:[[:space:]]*\[[^]]*MoBoxGame-Lib'; then
  echo "错误：plugin.yml 未声明 MoBoxGame-Lib 依赖"
  exit 1
fi
if grep -q '^org/moboxmc/MoBoxGame/Menu/' <<< "${entries}"; then
  echo "错误：Lobby JAR 仍包含 MoBoxGame-Menu 类"
  exit 1
fi
if ! unzip -p "${jar_file}" plugin.yml | grep -Eq '^softdepend:[[:space:]]*\[[^]]*MoBoxGame-Menu'; then
  echo "错误：plugin.yml 未声明 MoBoxGame-Menu 软依赖"
  exit 1
fi

echo "JAR 内容检查通过：未包含 Lib/Menu/SnakeYAML 类，plugin.yml 依赖正确"
