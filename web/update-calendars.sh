#!/usr/bin/env bash
# Copies the two calendars of Google next to the app, because Google does not allow browsers to load them.
# The app shows the events of the last run. If a download fails, the old copy stays.
set -euo pipefail

calendars=(
    "berlin.vegan@googlemail.com"
    "ep1jalcise1hi3bqses9hk23npgfcuce@import.calendar.google.com"
)

# The web server must be able to read the files.
umask 022
cd "$(dirname "${BASH_SOURCE[0]}")"
mkdir -p calendars
download="$(mktemp)"
trap 'rm "$download"' EXIT

# One day more than needed, so the time zone does not matter.
since="$(date -d yesterday +%Y%m%d)"

for calendar in "${calendars[@]}"; do
    file="calendars/$calendar.ics"
    curl --fail --silent --show-error --location --retry 3 --max-time 120 --output "$download" \
        "https://calendar.google.com/calendar/ical/${calendar/@/%40}/public/basic.ics"
    if ! tail -n 1 "$download" | grep -q '^END:VCALENDAR'; then
        echo "The download of $calendar is not complete." >&2
        exit 1
    fi

    # Most events are over, and leaving them out makes the file much smaller. Recurring events and their changed
    # dates stay. This also works with mawk, the awk of Ubuntu.
    awk -v since="$since" '
        /^BEGIN:VEVENT/ { event = $0; keep = 0; last = ""; next }
        event == "" { print; next }
        { event = event "\n" $0 }
        /^(RRULE|RECURRENCE-ID)/ { keep = 1 }
        /^DT(START|END)/ { sub(/^.*:/, ""); last = substr($0, 1, 8) }
        /^END:VEVENT/ { if (keep || last >= since) print event; event = "" }
    ' "$download" > "$file.new"

    # Replaces the old file in a single step.
    mv "$file.new" "$file"
    echo "$calendar: $(grep -c '^BEGIN:VEVENT' "$file") of $(grep -c '^BEGIN:VEVENT' "$download") events"
done
