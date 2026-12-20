#!/usr/bin/env bash
set -uo pipefail

label=${1:?usage: gradle-with-summary.sh LABEL COMMAND [ARGS...]}
shift
log_file="${RUNNER_TEMP:-${TMPDIR:-/tmp}}/gradle-${GITHUB_JOB:-job}-${GITHUB_RUN_ATTEMPT:-1}-${RANDOM}.log"

"$@" 2>&1 | tee "$log_file"
command_status=${PIPESTATUS[0]}
if (( command_status != 0 )); then
  summary=${GITHUB_STEP_SUMMARY:-}
  if [[ -n "$summary" ]]; then
    {
      printf '### Android Gradle failure: %s\n\n' "$label"
      printf 'Command: `%s`\n\n' "$*"
      printf '```text\n'
      tail -n 160 "$log_file"
      printf '\n```\n'
    } >> "$summary"
  fi
fi
exit "$command_status"
