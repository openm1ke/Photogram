#!/usr/bin/env bash

set -u
export LC_ALL=C
export LANG=C

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOG_DIR="${ROOT_DIR}/build/resilience-check-logs"
mkdir -p "${LOG_DIR}"
LOCAL_ENV_FILE="${ROOT_DIR}/env/local.env"
H2_DIR="${ROOT_DIR}/build/resilience-check-h2"
mkdir -p "${H2_DIR}"
PRESERVE_ARTIFACTS="${PRESERVE_ARTIFACTS:-false}"

property_from_local_env() {
  local key="$1"
  local default_value="$2"
  if [[ -f "${LOCAL_ENV_FILE}" ]]; then
    local value
    value="$(awk -F= -v k="${key}" '$1 == k {print substr($0, index($0, "=") + 1)}' "${LOCAL_ENV_FILE}" | tail -n1)"
    if [[ -n "${value}" ]]; then
      printf '%s\n' "${value}"
      return 0
    fi
  fi
  printf '%s\n' "${default_value}"
}

DEFAULT_USERS_PORT="$(property_from_local_env "users.server.port" "8081")"
DEFAULT_COMMENTS_PORT="$(property_from_local_env "comments.server.port" "8082")"
DEFAULT_IMAGES_PORT="$(property_from_local_env "images.server.port" "8083")"
DEFAULT_GATEWAY_PORT="$(property_from_local_env "gateway.server.port" "8080")"
DEFAULT_AUTH_COOKIE_NAME="$(property_from_local_env "users.auth.cookie-name" "auth-token")"
DEFAULT_USER_ID_COOKIE_NAME="$(property_from_local_env "gateway.user-id-cookie-name" "user-id")"
DEFAULT_USERS_DB_USERNAME="$(property_from_local_env "users.datasource.username" "sa")"
DEFAULT_USERS_DB_PASSWORD="$(property_from_local_env "users.datasource.password" "")"
DEFAULT_COMMENTS_DB_USERNAME="$(property_from_local_env "comments.datasource.username" "sa")"
DEFAULT_COMMENTS_DB_PASSWORD="$(property_from_local_env "comments.datasource.password" "")"
DEFAULT_IMAGES_DB_USERNAME="$(property_from_local_env "images.datasource.username" "sa")"
DEFAULT_IMAGES_DB_PASSWORD="$(property_from_local_env "images.datasource.password" "")"

USERS_PORT="${USERS_PORT:-${DEFAULT_USERS_PORT}}"
COMMENTS_PORT="${COMMENTS_PORT:-${DEFAULT_COMMENTS_PORT}}"
IMAGES_PORT="${IMAGES_PORT:-${DEFAULT_IMAGES_PORT}}"
GATEWAY_PORT="${GATEWAY_PORT:-${DEFAULT_GATEWAY_PORT}}"
AUTH_COOKIE_NAME="${AUTH_COOKIE_NAME:-${DEFAULT_AUTH_COOKIE_NAME}}"
USER_ID_COOKIE_NAME="${USER_ID_COOKIE_NAME:-${DEFAULT_USER_ID_COOKIE_NAME}}"
USERS_DB_USERNAME="${USERS_DB_USERNAME:-${DEFAULT_USERS_DB_USERNAME}}"
USERS_DB_PASSWORD="${USERS_DB_PASSWORD:-${DEFAULT_USERS_DB_PASSWORD}}"
COMMENTS_DB_USERNAME="${COMMENTS_DB_USERNAME:-${DEFAULT_COMMENTS_DB_USERNAME}}"
COMMENTS_DB_PASSWORD="${COMMENTS_DB_PASSWORD:-${DEFAULT_COMMENTS_DB_PASSWORD}}"
IMAGES_DB_USERNAME="${IMAGES_DB_USERNAME:-${DEFAULT_IMAGES_DB_USERNAME}}"
IMAGES_DB_PASSWORD="${IMAGES_DB_PASSWORD:-${DEFAULT_IMAGES_DB_PASSWORD}}"

USERS_DB_URL="${USERS_DB_URL:-jdbc:h2:file:${H2_DIR}/usersdb;DB_CLOSE_ON_EXIT=FALSE;AUTO_SERVER=TRUE}"
COMMENTS_DB_URL="${COMMENTS_DB_URL:-jdbc:h2:file:${H2_DIR}/commentsdb;DB_CLOSE_ON_EXIT=FALSE;AUTO_SERVER=TRUE}"
IMAGES_DB_URL="${IMAGES_DB_URL:-jdbc:h2:file:${H2_DIR}/imagesdb;DB_CLOSE_ON_EXIT=FALSE;AUTO_SERVER=TRUE}"

CB_THRESHOLD="${CB_THRESHOLD:-3}"
OPEN_TIMEOUT_MS="${OPEN_TIMEOUT_MS:-5000}"
RETRY_ATTEMPTS="${RETRY_ATTEMPTS:-3}"
RETRY_DELAY_MS="${RETRY_DELAY_MS:-150}"

USERS_PID=""
COMMENTS_PID=""
IMAGES_PID=""
GATEWAY_PID=""

PASS_COUNT=0
FAIL_COUNT=0

require_binary() {
  local name="$1"
  if ! command -v "${name}" >/dev/null 2>&1; then
    echo "ERROR: required binary '${name}' is not installed."
    exit 1
  fi
}

port_for_module() {
  case "$1" in
    users) echo "${USERS_PORT}" ;;
    comments) echo "${COMMENTS_PORT}" ;;
    images) echo "${IMAGES_PORT}" ;;
    gateway) echo "${GATEWAY_PORT}" ;;
    *) echo "" ;;
  esac
}

log() {
  printf '%s\n' "$1"
}

record_pass() {
  PASS_COUNT=$((PASS_COUNT + 1))
  printf '[PASS] %s\n' "$1"
}

record_fail() {
  FAIL_COUNT=$((FAIL_COUNT + 1))
  printf '[FAIL] %s\n' "$1"
}

float_lt() {
  awk "BEGIN{exit !($1 < $2)}"
}

float_mul() {
  awk "BEGIN{printf \"%.6f\", ($1 * $2)}"
}

start_module() {
  local module_name="$1"
  local gradle_task="$2"
  local app_args="$3"
  local log_file="${LOG_DIR}/${module_name}.log"

  (
    cd "${ROOT_DIR}" || exit 1
    GRADLE_OPTS="-Xms64m -Xmx256m" ./gradlew --no-daemon "${gradle_task}" --args="${app_args}" \
      >"${log_file}" 2>&1
  ) &

  local pid="$!"
  case "${module_name}" in
    users) USERS_PID="${pid}" ;;
    comments) COMMENTS_PID="${pid}" ;;
    images) IMAGES_PID="${pid}" ;;
    gateway) GATEWAY_PID="${pid}" ;;
  esac
  log "Started ${module_name} (pid=${pid}), logs: ${log_file}"
}

stop_pid() {
  local pid="$1"
  if [[ -n "${pid}" ]] && kill -0 "${pid}" >/dev/null 2>&1; then
    kill "${pid}" >/dev/null 2>&1 || true
    wait "${pid}" 2>/dev/null || true
  fi
}

kill_port() {
  local port="$1"
  local pids
  pids="$(lsof -tiTCP:"${port}" -sTCP:LISTEN 2>/dev/null || true)"
  if [[ -n "${pids}" ]]; then
    # shellcheck disable=SC2086
    kill ${pids} >/dev/null 2>&1 || true
    sleep 0.5
    pids="$(lsof -tiTCP:"${port}" -sTCP:LISTEN 2>/dev/null || true)"
    if [[ -n "${pids}" ]]; then
      # shellcheck disable=SC2086
      kill -9 ${pids} >/dev/null 2>&1 || true
    fi
  fi
}

wait_port_down() {
  local port="$1"
  local attempts="${2:-20}"
  local i=1
  while [[ "${i}" -le "${attempts}" ]]; do
    if ! lsof -iTCP:"${port}" -sTCP:LISTEN >/dev/null 2>&1; then
      return 0
    fi
    sleep 0.3
    i=$((i + 1))
  done
  return 1
}

stop_module() {
  local module_name="$1"
  local port
  port="$(port_for_module "${module_name}")"
  case "${module_name}" in
    users)
      stop_pid "${USERS_PID}"
      USERS_PID=""
      ;;
    comments)
      stop_pid "${COMMENTS_PID}"
      COMMENTS_PID=""
      ;;
    images)
      stop_pid "${IMAGES_PID}"
      IMAGES_PID=""
      ;;
    gateway)
      stop_pid "${GATEWAY_PID}"
      GATEWAY_PID=""
      ;;
  esac
  if [[ -n "${port}" ]]; then
    kill_port "${port}"
    wait_port_down "${port}" || true
  fi
  log "Stopped ${module_name}"
}

cleanup() {
  stop_module gateway
  stop_module images
  stop_module comments
  stop_module users
  (
    cd "${ROOT_DIR}" || exit 1
    ./gradlew --stop >/dev/null 2>&1 || true
  )
  if [[ "${PRESERVE_ARTIFACTS}" != "true" ]]; then
    rm -rf "${H2_DIR}" >/dev/null 2>&1 || true
    rm -f "${LOG_DIR}/tmp_body.json" >/dev/null 2>&1 || true
  fi
}

wait_healthcheck() {
  local url="$1"
  local name="$2"
  local attempts="${3:-90}"
  local i=1
  while [[ "${i}" -le "${attempts}" ]]; do
    local code
    code="$(curl -s -o /dev/null -w "%{http_code}" "${url}" || true)"
    if [[ "${code}" == "200" ]]; then
      record_pass "${name} healthcheck (${url})"
      return 0
    fi
    sleep 1
    i=$((i + 1))
  done
  record_fail "${name} healthcheck (${url})"
  return 1
}

request_with_metrics() {
  local method="$1"
  local url="$2"
  local body_file="$3"
  local data="${4:-}"
  local bearer="${5:-}"

  local response
  if [[ -n "${data}" && -n "${bearer}" ]]; then
    response="$(
      curl -s -o "${body_file}" -w "%{http_code} %{time_total}" \
        -X "${method}" \
        -H "Content-Type: application/json" \
        -H "Authorization: Bearer ${bearer}" \
        -d "${data}" \
        "${url}"
    )"
  elif [[ -n "${data}" ]]; then
    response="$(
      curl -s -o "${body_file}" -w "%{http_code} %{time_total}" \
        -X "${method}" \
        -H "Content-Type: application/json" \
        -d "${data}" \
        "${url}"
    )"
  elif [[ -n "${bearer}" ]]; then
    response="$(
      curl -s -o "${body_file}" -w "%{http_code} %{time_total}" \
        -X "${method}" \
        -H "Authorization: Bearer ${bearer}" \
        "${url}"
    )"
  else
    response="$(
      curl -s -o "${body_file}" -w "%{http_code} %{time_total}" \
        -X "${method}" \
        "${url}"
    )"
  fi

  printf '%s\n' "${response}"
}

print_metric_line() {
  local label="$1"
  local code="$2"
  local seconds="$3"
  printf '  %-34s status=%-3s time=%ss\n' "${label}" "${code}" "${seconds}"
}

main() {
  require_binary curl
  require_binary jq
  require_binary lsof

  trap cleanup EXIT

  # Ensure clean ports before starting.
  kill_port "${USERS_PORT}"
  kill_port "${COMMENTS_PORT}"
  kill_port "${IMAGES_PORT}"
  kill_port "${GATEWAY_PORT}"

  log "== Starting modules by Gradle bootRun (local profile) =="
  start_module users ":users:bootRun" \
    "--spring.profiles.active=local \
--users.server.port=${USERS_PORT} \
--users.auth.cookie-name=${AUTH_COOKIE_NAME} \
--users.datasource.url=${USERS_DB_URL} \
--users.datasource.username=${USERS_DB_USERNAME} \
--users.datasource.password=${USERS_DB_PASSWORD} \
--spring.jpa.hibernate.ddl-auto=update"
  start_module comments ":comments:bootRun" \
    "--spring.profiles.active=local \
--comments.server.port=${COMMENTS_PORT} \
--comments.datasource.url=${COMMENTS_DB_URL} \
--comments.datasource.username=${COMMENTS_DB_USERNAME} \
--comments.datasource.password=${COMMENTS_DB_PASSWORD} \
--spring.jpa.hibernate.ddl-auto=update"
  start_module images ":images:bootRun" \
    "--spring.profiles.active=local \
--images.server.port=${IMAGES_PORT} \
--images.datasource.url=${IMAGES_DB_URL} \
--images.datasource.username=${IMAGES_DB_USERNAME} \
--images.datasource.password=${IMAGES_DB_PASSWORD} \
--spring.jpa.hibernate.ddl-auto=update"
  start_module gateway \
    ":gateway:bootRun" \
    "--spring.profiles.active=local --gateway.server.port=${GATEWAY_PORT} \
--gateway.user-id-cookie-name=${USER_ID_COOKIE_NAME} \
--users.service.url=http://localhost:${USERS_PORT} \
--comments.service.url=http://localhost:${COMMENTS_PORT} \
--images.service.url=http://localhost:${IMAGES_PORT} \
--gateway.cb.failure-threshold=${CB_THRESHOLD} \
--gateway.cb.open-timeout-ms=${OPEN_TIMEOUT_MS} \
--gateway.retry.max-attempts=${RETRY_ATTEMPTS} \
--gateway.retry.delay-ms=${RETRY_DELAY_MS}"

  local users_h="http://localhost:${USERS_PORT}/healthcheck"
  local comments_h="http://localhost:${COMMENTS_PORT}/healthcheck"
  local images_h="http://localhost:${IMAGES_PORT}/healthcheck"
  local gateway_h="http://localhost:${GATEWAY_PORT}/healthcheck"

  wait_healthcheck "${users_h}" "users" || true
  wait_healthcheck "${comments_h}" "comments" || true
  wait_healthcheck "${images_h}" "images" || true
  wait_healthcheck "${gateway_h}" "gateway" || true

  local gateway_base="http://localhost:${GATEWAY_PORT}"
  local body_file="${LOG_DIR}/tmp_body.json"

  local test_user="res_demo_$(date +%s)"
  local pass="secret"

  log "== Baseline scenario =="
  local r code secs

  r="$(request_with_metrics POST "${gateway_base}/registration" "${body_file}" "{\"username\":\"${test_user}\",\"password\":\"${pass}\"}")"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "POST /registration" "${code}" "${secs}"
  if [[ "${code}" == "201" ]]; then
    record_pass "registration"
  else
    record_fail "registration"
  fi

  r="$(request_with_metrics POST "${gateway_base}/authorization" "${body_file}" "{\"username\":\"${test_user}\",\"password\":\"${pass}\"}")"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "POST /authorization" "${code}" "${secs}"
  local token user_id
  token="$(jq -r '.token // empty' "${body_file}")"
  user_id="$(jq -r '.userId // empty' "${body_file}")"
  if [[ "${code}" == "200" && -n "${token}" && -n "${user_id}" ]]; then
    record_pass "authorization"
  else
    record_fail "authorization"
  fi

  r="$(request_with_metrics GET "${gateway_base}/users?limit=1&skip=0" "${body_file}")"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "GET /users baseline" "${code}" "${secs}"
  if [[ "${code}" == "200" ]]; then
    record_pass "baseline users read"
  else
    record_fail "baseline users read"
  fi

  r="$(
    request_with_metrics \
      POST \
      "${gateway_base}/users/me/collections" \
      "${body_file}" \
      '{"image_base64":"cmVzaWxpZW5jZS1kZW1v"}' \
      "${token}"
  )"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "POST /users/me/collections" "${code}" "${secs}"
  local image_id
  image_id="$(jq -r '.imageIds[-1] // empty' "${body_file}")"
  if [[ "${code}" == "200" && -n "${image_id}" ]]; then
    record_pass "create image in own collection"
  else
    record_fail "create image in own collection"
  fi

  log "== Circuit breaker + retry demo =="
  stop_module users
  sleep 1

  local idx=1
  local total_attempts=$((CB_THRESHOLD + 1))
  local first_time=""
  local open_time=""
  local users_down_all_503=true
  while [[ "${idx}" -le "${total_attempts}" ]]; do
    r="$(request_with_metrics GET "${gateway_base}/users?limit=1&skip=0" "${body_file}")"
    code="${r%% *}"; secs="${r##* }"
    print_metric_line "GET /users (users down) #${idx}" "${code}" "${secs}"
    if [[ "${idx}" -eq 1 ]]; then
      first_time="${secs}"
    fi
    if [[ "${idx}" -eq "${total_attempts}" ]]; then
      open_time="${secs}"
    fi
    if [[ "${code}" == "503" ]]; then
      :
    else
      users_down_all_503=false
      record_fail "expected 503 for users down request #${idx}"
    fi
    idx=$((idx + 1))
    sleep 0.2
  done
  if [[ "${users_down_all_503}" == "true" ]]; then
    record_pass "users-down requests returned 503"
  fi

  local half_first
  half_first="$(float_mul "${first_time}" "0.5")"
  if float_lt "${open_time}" "${half_first}"; then
    record_pass "circuit open fast-fail detected (request ${total_attempts})"
  else
    record_fail "circuit open fast-fail not detected"
  fi

  start_module users ":users:bootRun" \
    "--spring.profiles.active=local \
--users.server.port=${USERS_PORT} \
--users.auth.cookie-name=${AUTH_COOKIE_NAME} \
--users.datasource.url=${USERS_DB_URL} \
--users.datasource.username=${USERS_DB_USERNAME} \
--users.datasource.password=${USERS_DB_PASSWORD} \
--spring.jpa.hibernate.ddl-auto=update"
  wait_healthcheck "${users_h}" "users (restart)" || true
  sleep "$((OPEN_TIMEOUT_MS / 1000 + 1))"

  r="$(request_with_metrics GET "${gateway_base}/users?limit=1&skip=0" "${body_file}")"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "GET /users after users restart" "${code}" "${secs}"
  if [[ "${code}" == "200" ]]; then
    record_pass "circuit recovery after timeout"
  else
    record_fail "circuit recovery after timeout"
  fi

  log "== Prepare rollback data after users restart =="
  local rb_user="res_rollback_$(date +%s)"
  r="$(request_with_metrics POST "${gateway_base}/registration" "${body_file}" "{\"username\":\"${rb_user}\",\"password\":\"${pass}\"}")"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "POST /registration (rollback)" "${code}" "${secs}"
  if [[ "${code}" == "201" ]]; then
    record_pass "rollback registration"
  else
    record_fail "rollback registration"
  fi

  r="$(request_with_metrics POST "${gateway_base}/authorization" "${body_file}" "{\"username\":\"${rb_user}\",\"password\":\"${pass}\"}")"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "POST /authorization (rollback)" "${code}" "${secs}"
  token="$(jq -r '.token // empty' "${body_file}")"
  user_id="$(jq -r '.userId // empty' "${body_file}")"
  if [[ "${code}" == "200" && -n "${token}" && -n "${user_id}" ]]; then
    record_pass "rollback authorization"
  else
    record_fail "rollback authorization"
  fi

  r="$(
    request_with_metrics \
      POST \
      "${gateway_base}/users/me/collections" \
      "${body_file}" \
      '{"image_base64":"cm9sbGJhY2stZGVtby1hZnRlci1yZXN0YXJ0"}' \
      "${token}"
  )"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "POST /users/me/collections (rollback)" "${code}" "${secs}"
  image_id="$(jq -r '.imageIds[-1] // empty' "${body_file}")"
  if [[ "${code}" == "200" && -n "${image_id}" ]]; then
    record_pass "rollback image setup"
  else
    record_fail "rollback image setup"
  fi

  log "== Rollback demo for DELETE /users/me/collections =="
  stop_module images
  sleep 1

  r="$(
    request_with_metrics \
      DELETE \
      "${gateway_base}/users/me/collections" \
      "${body_file}" \
      "{\"image_id\":\"${image_id}\"}" \
      "${token}"
  )"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "DELETE /users/me/collections" "${code}" "${secs}"
  if [[ "${code}" == "503" ]]; then
    record_pass "delete failed while images down"
  else
    record_fail "delete should fail while images down"
  fi

  r="$(request_with_metrics GET "${gateway_base}/users/${user_id}/collections" "${body_file}")"
  code="${r%% *}"; secs="${r##* }"
  print_metric_line "GET /users/{id}/collections" "${code}" "${secs}"
  local present
  present="$(jq -r --arg id "${image_id}" '.imageIds | index($id) != null' "${body_file}")"
  if [[ "${code}" == "200" && "${present}" == "true" ]]; then
    record_pass "rollback kept image id in collection"
  else
    record_fail "rollback check failed"
  fi

  log "== Summary =="
  printf 'Passed: %d\n' "${PASS_COUNT}"
  printf 'Failed: %d\n' "${FAIL_COUNT}"
  printf 'Logs:   %s\n' "${LOG_DIR}"

  if [[ "${FAIL_COUNT}" -gt 0 ]]; then
    exit 1
  fi
}

main "$@"
