#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
for tool in magick resvg python3; do
    command -v "$tool" >/dev/null || { echo "Install $tool" >&2; exit 1; }
done
mkdir -p assets/phone
resvg ../../design/void-launcher-icon.svg -c |
    magick - -background '#f7f7f7' -alpha remove -strip PNG32:assets/app-icon-512.png
resvg source/feature.svg -c |
    magick - -alpha off -strip PNG24:assets/feature-graphic-1024x500.png

refs=../../app/src/screenshotTestDebug/reference/com/tomasrepcik/voidlauncher/ReadmeScreenshotPreviewsKt
shopt -s nullglob
screen() {
    local files=("$refs"/*"_README $1_"*.png)
    if [[ ${#files[@]} -ne 1 ]]; then
        echo "Expected one $1 preview in $refs" >&2
        exit 1
    fi
    magick "${files[0]}" -resize x1920 -gravity center -background black -extent 1080x1920 \
        -alpha off -strip "PNG24:assets/phone/$2.png"
}
screen Home 01-home
screen Schedule 02-schedule
screen Drawer 03-drawer
screen Customize 04-customize
python3 metadata.py
