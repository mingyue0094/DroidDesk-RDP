# 一键把本项目发布到 GitHub（Windows PowerShell）
# 用法：powershell -ExecutionPolicy Bypass -File scripts\publish-to-github.ps1 [-RepoName DroidDesk-RDP] [-Private]
param(
    [string]$RepoName = "DroidDesk-RDP",
    [switch]$Private
)
$ErrorActionPreference = "Stop"
Set-Location (Join-Path $PSScriptRoot "..")

if (-not (Get-Command gh -ErrorAction SilentlyContinue)) {
    Write-Host "未找到 GitHub CLI（gh）。请先安装：winget install --id GitHub.cli  然后执行 gh auth login"; exit 1
}
gh auth status *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host "gh 尚未登录，正在启动浏览器设备码登录…"
    gh auth login --hostname github.com --git-protocol https --web
}

if (-not (Test-Path .git)) {
    git init -b main
    git add -A
    git -c user.name="DroidDesk RDP" -c user.email="droiddesk-rdp@users.noreply.github.com" commit -m "chore: import DroidDesk RDP v2.0.1"
}

$vis = if ($Private) { "--private" } else { "--public" }
gh repo view $RepoName *> $null
if ($LASTEXITCODE -ne 0) {
    gh repo create $RepoName $vis --source . --remote origin --push --description "Android RDP client for Windows built-in Remote Desktop (FreeRDP engine, no agent on PC)"
} else {
    git push -u origin main
}

git tag -f v2.0.1
git push -f origin v2.0.1
$url = gh repo view $RepoName --json url -q .url
Write-Host "已发布：$url"
