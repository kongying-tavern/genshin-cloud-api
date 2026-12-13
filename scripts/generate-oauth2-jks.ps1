#!/usr/bin/env pwsh

param(
  [string] $Output = "./oauth2.jks",
  [string] $Password = "",
  [string] $Alias = "oauth2",
  [int] $Validity = 3650,
  [int] $KeySize = 2048,
  [string] $DName = "CN=genshin-map-oauth2, O=kongying-tavern, C=CN",
  [switch] $Help
)

function Show-Help {
  @"
用法: generate-oauth2-jks.ps1 [选项]

按 docs/oauth2-jwt-key-rotation.md 的约定生成 OAuth2 JWT 密钥库。
不传任何参数时显示本帮助。

选项:
  -Output <path>     输出文件，默认 ./oauth2.jks
  -Password <pass>   密钥库口令，必填
  -Alias <alias>     密钥别名，默认 oauth2
  -Validity <days>   有效期天数，默认 3650
  -KeySize <bits>    RSA 位数，默认 2048
  -DName <dn>        DN，默认 CN=genshin-map-oauth2, O=kongying-tavern, C=CN
  -Help              显示本帮助

示例:
  .\generate-oauth2-jks.ps1 -Password <pass>
  .\generate-oauth2-jks.ps1 -Password <pass> -Output .\oauth2.jks

说明:
  密钥库类型为 PKCS12，文件名沿用 .jks。密钥口令复用库口令。
  生成后请把口令写入部署仓库 genshin-cloud-env 根目录 .env 的 OAUTH2_JKS_PASSWORD，不要提交到仓库。
"@
}

if ($Help -or $PSBoundParameters.Count -eq 0) {
  Show-Help
  exit 0
}

if (-not (Get-Command keytool -ErrorAction SilentlyContinue)) {
  Write-Error "找不到 keytool，请先安装 JDK 或把它加入 PATH"
  exit 1
}

if (Test-Path $Output) {
  Write-Error "输出文件已存在: $Output。为避免覆盖正在使用的密钥库，请换一个路径或手动删除后再运行"
  exit 1
}

if ([string]::IsNullOrEmpty($Password)) {
  Write-Error "必须提供口令: -Password <pass>"
  Show-Help
  exit 1
}

& keytool -genkeypair `
  -alias $Alias `
  -keyalg RSA -keysize $KeySize -validity $Validity `
  -storetype PKCS12 `
  -keystore $Output `
  -storepass $Password `
  -keypass $Password `
  -dname $DName

if ($LASTEXITCODE -ne 0) {
  exit $LASTEXITCODE
}

Write-Output "密钥库已生成: $Output"
Write-Output "请把口令写入部署仓库 genshin-cloud-env 根目录 .env 的 OAUTH2_JKS_PASSWORD，不要提交到仓库。"
