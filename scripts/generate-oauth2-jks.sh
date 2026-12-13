#!/usr/bin/env bash
set -euo pipefail

OUTPUT="./oauth2.jks"
PASSWORD=""
ALIAS="oauth2"
VALIDITY="3650"
KEYSIZE="2048"
DNAME="CN=genshin-map-oauth2, O=kongying-tavern, C=CN"

show_help() {
  cat <<'EOF'
用法: generate-oauth2-jks.sh [选项]

按 docs/oauth2-jwt-key-rotation.md 的约定生成 OAuth2 JWT 密钥库。
不传任何参数时显示本帮助。

选项:
  -o, --output <path>     输出文件，默认 ./oauth2.jks
  -p, --password <pass>   密钥库口令，必填
  -a, --alias <alias>     密钥别名，默认 oauth2
  -v, --validity <days>   有效期天数，默认 3650
  -k, --keysize <bits>    RSA 位数，默认 2048
  -d, --dname <dn>        DN，默认 CN=genshin-map-oauth2, O=kongying-tavern, C=CN
  -h, --help              显示本帮助

说明:
  密钥库类型为 PKCS12，文件名沿用 .jks。密钥口令复用库口令。
  生成后请把口令写入部署仓库 genshin-cloud-env 根目录 .env 的 OAUTH2_JKS_PASSWORD，不要提交到仓库。
EOF
}

need_value() {
  if [ "$#" -lt 2 ] || [ -z "$2" ]; then
    echo "参数 $1 缺少取值" >&2
    show_help
    exit 1
  fi
}

if [ "$#" -eq 0 ]; then
  show_help
  exit 0
fi

while [ "$#" -gt 0 ]; do
  case "$1" in
    -o|--output)   need_value "$@"; OUTPUT="$2";     shift 2 ;;
    -p|--password) need_value "$@"; PASSWORD="$2";   shift 2 ;;
    -a|--alias)    need_value "$@"; ALIAS="$2";      shift 2 ;;
    -v|--validity) need_value "$@"; VALIDITY="$2";   shift 2 ;;
    -k|--keysize)  need_value "$@"; KEYSIZE="$2";    shift 2 ;;
    -d|--dname)    need_value "$@"; DNAME="$2";      shift 2 ;;
    -h|--help)     show_help; exit 0 ;;
    *) echo "未知参数: $1" >&2; show_help; exit 1 ;;
  esac
done

if ! command -v keytool >/dev/null 2>&1; then
  echo "找不到 keytool，请先安装 JDK 或把它加入 PATH" >&2
  exit 1
fi

if [ -e "$OUTPUT" ]; then
  echo "输出文件已存在: $OUTPUT" >&2
  echo "为避免覆盖正在使用的密钥库，请换一个路径或手动删除后再运行" >&2
  exit 1
fi

if [ -z "$PASSWORD" ]; then
  echo "必须提供口令: -p <pass> 或 --password <pass>" >&2
  show_help
  exit 1
fi

keytool -genkeypair \
  -alias "$ALIAS" \
  -keyalg RSA -keysize "$KEYSIZE" -validity "$VALIDITY" \
  -storetype PKCS12 \
  -keystore "$OUTPUT" \
  -storepass "$PASSWORD" \
  -keypass "$PASSWORD" \
  -dname "$DNAME"

chmod 600 "$OUTPUT"

echo "密钥库已生成: $OUTPUT"
echo "请把口令写入部署仓库 genshin-cloud-env 根目录 .env 的 OAUTH2_JKS_PASSWORD，不要提交到仓库。"
