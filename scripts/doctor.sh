#!/usr/bin/env bash
# Read-only preflight for a frnk checkout: verifies the machine-local files and tools the build,
# test and demo flows need. Run standalone (`scripts/doctor.sh`) or via `make doctor`. Exits
# non-zero listing everything required that is missing; optional items only print a note.
# Changes nothing.

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LOCAL_PROPERTIES="$REPO_ROOT/local.properties"
GRADLE_USER_PROPERTIES="${GRADLE_USER_HOME:-${HOME:-}/.gradle}/gradle.properties"
IOS_SECRETS="$REPO_ROOT/demo/ios-app/Configuration/Secrets.xcconfig"

failures=0
check() {
    local label="$1"
    shift
    if "$@" >/dev/null 2>&1; then
        echo "ok    $label"
    else
        echo "MISSING $label" >&2
        failures=$((failures + 1))
    fi
}
note() {
    local label="$1"
    shift
    if "$@" >/dev/null 2>&1; then
        echo "ok    $label"
    else
        echo "note  $label (optional, not configured)"
    fi
}

# Prints a value from a properties file (default: local.properties), read the way java.util.Properties
# does: "#" and "!" start a comment line, and the last duplicate wins. Backslash line continuations and
# escapes are not handled. Fails when the property is absent; a blank one is present. Use it to test a
# value. Never echo the result.
property_value() {
    local file="${2:-$LOCAL_PROPERTIES}"
    [[ -f "$file" ]] || return 1
    LC_ALL=C awk -v name="$1" '
        { sub(/\r$/, ""); sub(/^[ \t]+/, "") }
        /^[#!]/ || index($0, name) != 1 { next }
        {
            rest = substr($0, length(name) + 1)
            if (rest !~ /^([ \t=:]|$)/) next
            sub(/^[ \t]*[=:]?[ \t]*/, "", rest)
            value = rest
            found = 1
        }
        END { print value; exit !found }
    ' "$file"
}

has_property() {
    [[ "$(property_value "$1")" == *[![:space:]]* ]]
}

# The same test for Secrets.xcconfig, where "//" starts a comment anywhere on a line and "$()" is empty.
has_ios_secret() {
    [[ -f "$IOS_SECRETS" ]] || return 1
    local value
    value="$(LC_ALL=C awk -v name="$1" '
        { sub(/\/\/.*/, ""); sub(/^[ \t]+/, "") }
        index($0, name) != 1 { next }
        {
            rest = substr($0, length(name) + 1)
            if (rest !~ /^[ \t]*=/) next
            sub(/^[ \t]*=/, "", rest)
            gsub(/\$\(\)/, "", rest)
            value = rest
        }
        END { print value }
    ' "$IOS_SECRETS")"
    [[ "$value" == *[![:space:]]* ]]
}

sdk_dir() {
    [[ -f "$LOCAL_PROPERTIES" ]] && sed -nE 's/^sdk\.dir=(.+)$/\1/p' "$LOCAL_PROPERTIES" | head -1
}

# --- required -------------------------------------------------------------------------------------
check "java" java -version
check "local.properties (cp local.properties.example local.properties)" test -f "$LOCAL_PROPERTIES"

sdk="$(sdk_dir || true)"
if [[ -n "$sdk" ]]; then
    check "Android SDK at sdk.dir ($sdk)" test -d "$sdk"
else
    check "Android SDK via ANDROID_HOME (${ANDROID_HOME:-unset}) — or set sdk.dir in local.properties" \
        test -d "${ANDROID_HOME:-/nonexistent}"
fi

# Same order as :analytics-posthog's build script: a Gradle property, then the environment variable, then
# local.properties. Gradle itself looks for the property in ORG_GRADLE_PROJECT_*, then gradle.properties in
# the Gradle user home, then the one in the repo root. The first source that sets the key wins even when it
# is blank, and the value is trimmed. Properties given on the Gradle command line (-P, -D) win over all of
# these but are not visible from here. Rarer sources are not checked either: a systemProp.org.gradle.project.*
# line, or the gradle.properties of the Gradle installation.
if [[ -n "${ORG_GRADLE_PROJECT_POSTHOG_API_KEY+set}" ]]; then
    posthog_source="ORG_GRADLE_PROJECT_POSTHOG_API_KEY"
    posthog_key="$ORG_GRADLE_PROJECT_POSTHOG_API_KEY"
elif posthog_key="$(property_value POSTHOG_API_KEY "$GRADLE_USER_PROPERTIES")"; then
    posthog_source="gradle.properties in the Gradle user home"
elif posthog_key="$(property_value POSTHOG_API_KEY "$REPO_ROOT/gradle.properties")"; then
    posthog_source="the repo's gradle.properties"
elif [[ -n "${POSTHOG_API_KEY+set}" ]]; then
    posthog_source="the environment (overrides local.properties)"
    posthog_key="$POSTHOG_API_KEY"
else
    posthog_source="local.properties"
    posthog_key="$(property_value POSTHOG_API_KEY || true)"
fi
posthog_key="${posthog_key#"${posthog_key%%[![:space:]]*}"}"
has_posthog_key() {
    [[ "$posthog_key" == phc_* ]]
}
if [[ -z "$posthog_key" ]]; then
    posthog_label="POSTHOG_API_KEY (missing or blank in $posthog_source; the build fails without it, unless you pass -PPOSTHOG_API_KEY)"
elif has_posthog_key; then
    posthog_label="POSTHOG_API_KEY (from $posthog_source)"
else
    posthog_label="POSTHOG_API_KEY (the value in $posthog_source does not start with phc_; the build fails, unless you pass -PPOSTHOG_API_KEY)"
fi
check "$posthog_label" has_posthog_key

check "git hooks (core.hooksPath=.githooks; fix: ./gradlew installGitHooks)" \
    bash -c "[[ \"\$(git -C '$REPO_ROOT' config core.hooksPath)\" == '.githooks' ]]"

# --- optional: demo harnesses and iOS --------------------------------------------------------------
note "xcodebuild (needed for iosSimulatorArm64Test, the DemoKit XCFramework and demo/ios-app)" xcodebuild -version
note "local.properties: REVENUECAT_ANDROID_API_KEY (demo-android real purchase path)" has_property REVENUECAT_ANDROID_API_KEY
note "local.properties: SENTRY_DSN (demo-android does not start without it)" has_property SENTRY_DSN
note "demo/ios-app/Configuration/Secrets.xcconfig (for iosDemoApp; copy Secrets.xcconfig.template)" \
    test -f "$IOS_SECRETS"
note "Secrets.xcconfig: SENTRY_DSN (iosDemoApp does not start without it)" has_ios_secret SENTRY_DSN

if [[ $failures -gt 0 ]]; then
    echo >&2
    echo "error: $failures required check(s) failed — see README.md 'Setup'" >&2
    exit 1
fi
echo "all required checks passed"
