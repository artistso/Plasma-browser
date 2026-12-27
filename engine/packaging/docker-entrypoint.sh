#!/bin/sh
# Starts Plasma Browser in a container.
#   no arguments          browser control on port 9222: CDP, WebDriver and WebDriver BiDi
#   api [OPTIONS]         the HTTP rendering API on port 9222
#   anything else         that command: screenshot, markdown, doctor, mcp ...
set -eu
case "${1:-cdp}" in
  cdp|api) mode=${1:-cdp}; [ $# -eq 0 ] || shift;;
  --version|-V) exec plasma-browser "$@";;
  -*) mode=cdp;;
  *) exec plasma-browser "$@";;
esac
if [ -n "${PLASMA_BROWSER_TOKEN_FILE:-}" ]; then PLASMA_BROWSER_TOKEN=$(cat "$PLASMA_BROWSER_TOKEN_FILE"); fi
if [ -z "${PLASMA_BROWSER_TOKEN:-}" ]; then
  # A port that others can reach needs a token. Make one up rather than refuse to start.
  PLASMA_BROWSER_TOKEN=$(tr -d - < /proc/sys/kernel/random/uuid)
  echo "No PLASMA_BROWSER_TOKEN given. Token for this run: $PLASMA_BROWSER_TOKEN" >&2
  if [ "$mode" = cdp ]; then echo "Connect to ws://127.0.0.1:9222/?token=$PLASMA_BROWSER_TOKEN (with the port you published)" >&2; fi
fi
export PLASMA_BROWSER_TOKEN
if [ "$mode" = api ]; then exec plasma-browser serve --host 0.0.0.0 --port 9222 "$@"; fi
exec plasma-browser serve --cdp --webdriver --host=0.0.0.0 --port=9222 "$@"
