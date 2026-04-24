#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/../../.." && pwd)"
MARKET_DIR="$ROOT_DIR/apps/market"
MYSQL_CONTAINER="tds-market-mysql-contract"
MYSQL_PORT="${MARKET_MYSQL_TEST_PORT:-33306}"
MYSQL_PASSWORD="${MARKET_MYSQL_TEST_PASSWORD:-tds-market-test}"
MYSQL_DATABASE="${MARKET_MYSQL_TEST_DATABASE:-tds_market_test}"

cleanup_mysql() {
  if [ "${MARKET_KEEP_MYSQL_DOCKER:-0}" != "1" ] && command -v docker >/dev/null 2>&1; then
    docker rm -f "$MYSQL_CONTAINER" || true
  fi
}

run_mysql_contract_if_available() {
  if [ "${MARKET_SKIP_MYSQL_CONTRACT:-0}" = "1" ]; then
    echo "[market-demo] MySQL docker contract skipped by MARKET_SKIP_MYSQL_CONTRACT=1"
    return 0
  fi
  if [ "${MARKET_SKIP_MYSQL_DOCKER:-0}" = "1" ]; then
    echo "[market-demo] skipping Docker MySQL contract by MARKET_SKIP_MYSQL_DOCKER=1"
    return 0
  fi
  if ! command -v docker >/dev/null 2>&1; then
    echo "[market-demo] docker unavailable; MySQL contract skipped"
    return 0
  fi
  if [ "$(docker images mysql:8.4 --format '{{.Repository}}:{{.Tag}}')" != "mysql:8.4" ]; then
    if [ "${MARKET_REQUIRE_MYSQL_DOCKER:-0}" = "1" ]; then
      echo "[market-demo] mysql:8.4 image is required but not present" >&2
      return 1
    fi
    echo "[market-demo] mysql:8.4 image not present; MySQL contract skipped"
    return 0
  fi

  echo "[market-demo] running MySQL-backed repository contract on localhost:${MYSQL_PORT}"
  cleanup_mysql
  docker run --name "$MYSQL_CONTAINER" \
    -e MYSQL_ROOT_PASSWORD="$MYSQL_PASSWORD" \
    -e MYSQL_DATABASE="$MYSQL_DATABASE" \
    -p "${MYSQL_PORT}:3306" \
    -d mysql:8.4
  trap cleanup_mysql EXIT

  for _ in $(seq 1 60); do
    if docker exec "$MYSQL_CONTAINER" mysqladmin ping -uroot -p"$MYSQL_PASSWORD" --silent; then
      break
    fi
    sleep 2
  done
  docker exec "$MYSQL_CONTAINER" mysqladmin ping -uroot -p"$MYSQL_PASSWORD" --silent

  mvn -q -Dtest=MarketMysqlPersistenceContractTest \
    -Dmarket.mysql.test.url="jdbc:mysql://127.0.0.1:${MYSQL_PORT}/${MYSQL_DATABASE}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" \
    -Dmarket.mysql.test.user=root \
    -Dmarket.mysql.test.password="$MYSQL_PASSWORD" test
}

echo "[market-demo] checking MySQL schema/init artifacts"
test -f "$MARKET_DIR/backend/src/main/resources/sql/schema.sql"
test -f "$MARKET_DIR/backend/src/main/resources/sql/init.sql"
grep -q "CREATE TABLE IF NOT EXISTS market_account" "$MARKET_DIR/backend/src/main/resources/sql/schema.sql"
grep -q "CREATE TABLE IF NOT EXISTS market_outbox_event" "$MARKET_DIR/backend/src/main/resources/sql/schema.sql"
grep -q "CREATE TABLE IF NOT EXISTS market_listing_sync_record" "$MARKET_DIR/backend/src/main/resources/sql/schema.sql"
grep -q "COMMENT '市场账号ID'" "$MARKET_DIR/backend/src/main/resources/sql/schema.sql"
grep -q "COMMENT '市场资产ID'" "$MARKET_DIR/backend/src/main/resources/sql/schema.sql"
grep -q "COMMENT '市场订单ID'" "$MARKET_DIR/backend/src/main/resources/sql/schema.sql"

echo "[market-demo] running production closed-loop test"
cd "$MARKET_DIR/backend"
mvn -q -Dtest=MarketProductionFlowTest test
run_mysql_contract_if_available

echo "[market-demo] verifying frontend/admin-port split contracts"
grep -q -- "--port 3001" "$MARKET_DIR/frontend/package.json"
grep -q -- "--port 3002" "$MARKET_DIR/portal-frontend/package.json"

echo "[market-demo] production flow completed: enterprise publish -> market listing -> personal consume -> STS/exchange -> delivery/audit/billing"
