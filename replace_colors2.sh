#!/bin/bash
FILE="app/src/main/java/com/example/ui/LinkDownloaderTab.kt"

sed -i 's/Color(0xFFFF3B30)/MaterialTheme.colorScheme.error/g' $FILE
sed -i 's/Color(0xFF34C759)/MaterialTheme.colorScheme.tertiary/g' $FILE

