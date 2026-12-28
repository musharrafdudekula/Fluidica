#!/bin/bash
FILE="app/src/main/java/com/example/ui/LinkDownloaderTab.kt"

sed -i 's/IosColors.groupedBackground(isDark)/MaterialTheme.colorScheme.background/g' $FILE
sed -i 's/IosColors.secondaryGroupedBackground(isDark)/MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)/g' $FILE
sed -i 's/IosColors.label(isDark)/MaterialTheme.colorScheme.onBackground/g' $FILE
sed -i 's/IosColors.secondaryLabel(isDark)/MaterialTheme.colorScheme.onSurfaceVariant/g' $FILE
sed -i 's/IosColors.separator(isDark)/if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f)/g' $FILE
sed -i 's/IosColors.SystemBlue/MaterialTheme.colorScheme.primary/g' $FILE
sed -i 's/IosColors.fill(isDark)/MaterialTheme.colorScheme.surfaceVariant/g' $FILE

# Replace iOS specific background colors for input/buttons
sed -i 's/if (isDark) Color(0xFF1C1C1E) else Color(0xFFF2F2F7)/MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)/g' $FILE
sed -i 's/if (isDark) Color(0xFF2C2C2E) else Color(0xFFE5E5EA)/MaterialTheme.colorScheme.surfaceVariant/g' $FILE
sed -i 's/if (isDark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA)/MaterialTheme.colorScheme.surfaceVariant/g' $FILE
