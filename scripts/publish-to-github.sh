#!/usr/bin/env bash
# 一键把本项目发布到 GitHub（创建公开仓库 main 分支 + v2.0.1 标签）。
# 用法：bash scripts/publish-to-github.sh <仓库名> [--private]
# 前提：已安装 GitHub CLI（gh）并登录（脚本在未登录时会提示先执行 gh auth login）。
set -euo pipefail
REPO_NAME="${1:-DroidDesk-RDP}"
VISIBILITY="--public"
[ "${2:-}" = "--private" ] && VISIBILITY="--private"
cd "$(dirname "$0")/.."

if ! command -v gh >/dev/null 2>&1; then
  echo "未找到 gh（GitHub CLI）。请先安装：https://cli.github.com/ ，然后执行 gh auth login"; exit 1
fi
if ! gh auth status >/dev/null 2>&1; then
  echo "gh 尚未登录，请先执行：gh auth login  （选 GitHub.com → HTTPS → 浏览器设备码登录）"; exit 1
fi

if [ ! -d .git ]; then
  git init -b main
  git add -A
  git -c user.name="${GIT_AUTHOR_NAME:-DroidDesk RDP}" -c user.email="${GIT_AUTHOR_EMAIL:-droiddesk-rdp@users.noreply.github.com}" commit -m "chore: import DroidDesk RDP v2.0.1"
fi

# 创建远端仓库并推送 main；已存在则仅推送
if ! gh repo view "$REPO_NAME" >/dev/null 2>&1; then
  gh repo create "$REPO_NAME" $VISIBILITY --source . --remote origin --push --description "Android RDP client for Windows built-in Remote Desktop (FreeRDP engine, no agent on PC)"
else
  git remote get-url origin >/dev/null 2>&1 || git remote add origin "$(gh repo view "$REPO_NAME" --json sshUrl -q .sshUrl)"
  git push -u origin main
fi

# 打标签并推送（触发 Actions 自动构建 + Release 附件）
git tag -f v2.0.1
git push -f origin v2.0.1

URL="$(gh repo view "$REPO_NAME" --json url -q .url)"
echo "已发布：$URL"
echo "记得在仓库 About 里填写描述与 Topics：android rdps freeerdp remote-desktop kotlin"
