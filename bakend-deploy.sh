#!/usr/bin/env bash
# 泌阳后端一键发版 —— 打包【当前工作区代码】并发布到生产服务器
#
# 设计原则：不检查、不比较 git 分支；执行时一律打包当前代码发布。
# 流程：打包(Java17) → 字节码校验 → 上传 → md5 比对 → 试启动(18080) →
#       备份 → 切换 → 重启 → 健康检查 → 记录历史。
# 用法：
#   ./deploy.sh                 完整发版（打包当前代码）
#   ./deploy.sh --skip-package  用现有 target jar 发布（已单独打包时用）
#   ./deploy.sh --rollback      回滚到最近一个备份
#   ./deploy.sh --show-history  查看服务器发布历史
#
# 依赖：mvn、python3、ssh、scp、curl；服务器需已授权 ~/.ssh/biyang-deploy 公钥。

set -euo pipefail

# ============ 配置（按需修改） ============
SSH_KEY="${SSH_KEY:-$HOME/.ssh/biyang-deploy}"
SSH_HOST="${SSH_HOST:-8.153.180.201}"
SSH_USER="${SSH_USER:-root}"
SSH_PORT="${SSH_PORT:-22}"
REMOTE_DIR="/opt/rural-areas"
REMOTE_JAR="${REMOTE_DIR}/app.jar"
SERVICE="rural-areas.service"
LOG_FILE="/var/log/rural-areas.log"
VERIFY_PORT=18080
HEALTH_PATH="/api/user/login"
KEEP_BACKUPS=8
DEPLOY_HISTORY="${REMOTE_DIR}/deploy-history.log"

# 脚本所在目录即项目根目录，打包当前工作区代码
PROJECT_DIR="$(cd "$(dirname "$0")" && pwd)"
JAR_PATH="${PROJECT_DIR}/target/rural_areas-0.0.1-SNAPSHOT.jar"
# ==========================================

SKIP_PACKAGE=0
ROLLBACK=0
SHOW_HISTORY=0
for arg in "$@"; do
  case "$arg" in
    --skip-package) SKIP_PACKAGE=1 ;;
    --rollback) ROLLBACK=1 ;;
    --show-history) SHOW_HISTORY=1 ;;
    -h|--help)
      echo "用法: ./deploy.sh [--skip-package] [--rollback] [--show-history]"
      echo "  --skip-package  跳过打包，用现有 target jar 发布"
      echo "  --rollback      回滚到最近一个备份"
      echo "  --show-history  查看服务器发布历史"
      exit 0 ;;
    *) echo "未知参数: $arg"; exit 1 ;;
  esac
done

[ -f "$SSH_KEY" ] || { echo "[fail] SSH 密钥不存在: $SSH_KEY"; exit 1; }
command -v ssh >/dev/null || { echo "[fail] 缺少 ssh"; exit 1; }
command -v scp >/dev/null || { echo "[fail] 缺少 scp"; exit 1; }

# ssh 用小写 -p，scp 用大写 -P，不能共用同一组参数
SSH_OPTS=(-o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null -o ConnectTimeout=15 -o BatchMode=yes -i "$SSH_KEY")
SCP_OPTS=(-o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null -o ConnectTimeout=15 -o BatchMode=yes -i "$SSH_KEY" -P "$SSH_PORT")
SSH_CMD="ssh ${SSH_OPTS[*]} -p $SSH_PORT ${SSH_USER}@${SSH_HOST}"

log()  { printf '\033[1;34m[deploy]\033[0m %s\n' "$*"; }
ok()   { printf '\033[1;32m[  ok  ]\033[0m %s\n' "$*"; }
warn() { printf '\033[1;33m[ warn ]\033[0m %s\n' "$*"; }
err()  { printf '\033[1;31m[ fail ]\033[0m %s\n' "$*" >&2; }

log "测试服务器连接..."
$SSH_CMD "echo CONN_OK" | grep -q CONN_OK || { err "无法连接服务器"; exit 1; }
ok "服务器连接正常"

# ---------- 查看发布历史 ----------
if [ "$SHOW_HISTORY" -eq 1 ]; then
  log "服务器发布历史（${DEPLOY_HISTORY}）..."
  $SSH_CMD "if [ -f ${DEPLOY_HISTORY} ]; then tail -n 20 ${DEPLOY_HISTORY}; else echo '（暂无发布记录）'; fi"
  exit 0
fi

# ---------- 回滚模式 ----------
if [ "$ROLLBACK" -eq 1 ]; then
  log "查找最近备份..."
  BAK=$($SSH_CMD "ls -1dt ${REMOTE_DIR}/app.jar.bak.* 2>/dev/null | head -1" | tr -d '\r')
  [ -n "$BAK" ] || { err "服务器上没有可用备份"; exit 1; }
  log "回滚到: $BAK"
  $SSH_CMD "set -e
    cp -p '$BAK' ${REMOTE_JAR}
    systemctl restart ${SERVICE}
    for i in \$(seq 1 45); do
      code=\$(curl --noproxy '*' -s -o /dev/null -w '%{http_code}' -m 3 http://127.0.0.1:8080${HEALTH_PATH} || true)
      if [ \"\$code\" = '200' ] || [ \"\$code\" = '401' ]; then echo \"READY code=\$code\"; break; fi
      sleep 1
    done
    systemctl is-active ${SERVICE}"
  $SSH_CMD "echo '$(date '+%Y-%m-%d %H:%M:%S') | ROLLBACK -> $(basename "$BAK")' >> ${DEPLOY_HISTORY}" || true
  ok "已回滚，验证: http://${SSH_HOST}:8082${HEALTH_PATH}"
  exit 0
fi

# ---------- 打包当前代码 ----------
if [ "$SKIP_PACKAGE" -eq 0 ]; then
  log "打包当前工作区代码（强制 Java 17 字节码，不检查分支）..."
  mvn -q -f "${PROJECT_DIR}/pom.xml" -DskipTests -Djava.version=17 clean package
  ok "打包完成"
else
  warn "跳过打包，使用现有 target jar（${JAR_PATH}）"
fi
[ -f "$JAR_PATH" ] || { err "jar 不存在: $JAR_PATH"; exit 1; }

# ---------- 字节码校验（服务器 Java 17，major 必须为 61） ----------
log "校验字节码 major（期望 61 = Java 17）..."
MAJOR=$(python3 -c "
import zipfile,struct
z=zipfile.ZipFile('$JAR_PATH')
for n in z.namelist():
    if n.endswith('RuralAreasApplication.class'):
        print(struct.unpack('>H', z.read(n)[6:8])[0]); break
")
[ "$MAJOR" = "61" ] || { err "字节码 major=${MAJOR}，期望 61（Java 17）；检查 -Djava.version=17 是否生效"; exit 1; }
ok "字节码校验通过（major=${MAJOR} / Java 17）"

# ---------- 上传验证包 ----------
log "上传 app.jar.verify..."
scp "${SCP_OPTS[@]}" "$JAR_PATH" "${SSH_USER}@${SSH_HOST}:${REMOTE_DIR}/app.jar.verify" >/dev/null
ok "上传完成"

# ---------- md5 完整性校验 ----------
LOCAL_MD5=$(md5 -q "$JAR_PATH" 2>/dev/null || md5sum "$JAR_PATH" | awk '{print $1}')
REMOTE_MD5=$($SSH_CMD "md5sum ${REMOTE_DIR}/app.jar.verify | awk '{print \$1}'" | tr -d '\r')
[ "$LOCAL_MD5" = "$REMOTE_MD5" ] || { err "md5 不一致！本地=${LOCAL_MD5} 远端=${REMOTE_MD5}，中止发布"; exit 1; }
ok "md5 校验通过（${LOCAL_MD5}）"

# ---------- 检查试启动端口 ----------
PORT_BUSY=$($SSH_CMD "ss -ltn 2>/dev/null | grep -qE '[:.]${VERIFY_PORT}[[:space:]]' && echo BUSY || echo FREE" | tr -d '\r')
[ "$PORT_BUSY" = "FREE" ] || { err "试启动端口 ${VERIFY_PORT} 已被占用，请先清理后再发版"; exit 1; }
ok "试启动端口 ${VERIFY_PORT} 空闲"

# ---------- 试启动验证 ----------
log "临时端口 ${VERIFY_PORT} 试启动..."
$SSH_CMD "set -e
  set -a; . /etc/rural-areas.env; set +a
  rm -f /tmp/verify-boot.log; : > /tmp/verify-boot.log
  nohup java -jar ${REMOTE_DIR}/app.jar.verify --server.port=${VERIFY_PORT} > /tmp/verify-boot.log 2>&1 &
  echo \$! > /tmp/verify-boot.pid
  RESULT=TIMEOUT
  for i in \$(seq 1 60); do
    if grep -q 'Started RuralAreasApplication' /tmp/verify-boot.log; then RESULT=OK; break; fi
    if grep -q 'APPLICATION FAILED TO START' /tmp/verify-boot.log; then RESULT=FAILED; break; fi
    sleep 1
  done
  echo \"VERIFY_RESULT=\$RESULT\"
  if [ \"\$RESULT\" != 'OK' ]; then
    echo '--- 启动日志尾部 ---'; tail -n 30 /tmp/verify-boot.log
    kill \$(cat /tmp/verify-boot.pid) 2>/dev/null || true
    exit 1
  fi
  code=\$(curl --noproxy '*' -s -o /dev/null -w '%{http_code}' -m 5 http://127.0.0.1:${VERIFY_PORT}${HEALTH_PATH} || true)
  echo \"VERIFY_HTTP=\$code\"
  kill \$(cat /tmp/verify-boot.pid) 2>/dev/null || true
  for i in \$(seq 1 10); do kill -0 \$(cat /tmp/verify-boot.pid) 2>/dev/null || break; sleep 1; done
  [ \"\$code\" = '200' ] || [ \"\$code\" = '401' ]" || { err "试启动验证失败，正式包未改动"; exit 1; }
ok "试启动验证通过"

# ---------- 备份 + 切换 + 重启 ----------
TS=$(date +%Y%m%d%H%M%S)
log "备份正式 jar -> app.jar.bak.${TS} 并切换重启..."
$SSH_CMD "set -e
  [ -f ${REMOTE_JAR} ] || { echo '正式 jar 不存在'; exit 1; }
  cp -p ${REMOTE_JAR} ${REMOTE_DIR}/app.jar.bak.${TS}
  mv -f ${REMOTE_DIR}/app.jar.verify ${REMOTE_JAR}
  systemctl restart ${SERVICE}
  echo RESTART_ISSUED"

# ---------- 健康检查 ----------
log "等待服务就绪..."
$SSH_CMD "set -e
  READY=0
  for i in \$(seq 1 60); do
    code=\$(curl --noproxy '*' -s -o /dev/null -w '%{http_code}' -m 3 http://127.0.0.1:8080${HEALTH_PATH} || true)
    if [ \"\$code\" = '200' ] || [ \"\$code\" = '401' ]; then READY=1; echo \"READY after \${i}s code=\$code\"; break; fi
    sleep 1
  done
  [ \"\$READY\" = '1' ] || { echo '健康检查超时'; tail -n 30 ${LOG_FILE}; exit 1; }
  systemctl is-active ${SERVICE}" || {
    err "健康检查失败，请立即回滚: $0 --rollback"
    exit 1
  }
ok "服务已就绪"

# ---------- 清理旧备份 ----------
$SSH_CMD "ls -1dt ${REMOTE_DIR}/app.jar.bak.* 2>/dev/null | tail -n +$((KEEP_BACKUPS+1)) | xargs -r rm -f" || true

# ---------- 记录部署历史（只留 commit 追溯，不记录/不检查分支） ----------
GIT_COMMIT=$(git -C "$PROJECT_DIR" rev-parse --short HEAD 2>/dev/null || echo "unknown")
STAMP=$(date '+%Y-%m-%d %H:%M:%S')
$SSH_CMD "echo '${STAMP} | commit=${GIT_COMMIT} | md5=${LOCAL_MD5} | backup=app.jar.bak.${TS}' >> ${DEPLOY_HISTORY}" || true
ok "已记录部署历史"

echo
ok "后端发布成功！网关: http://${SSH_HOST}:8082"
log "本次备份: app.jar.bak.${TS}（回滚: ./deploy.sh --rollback）"
