#!/bin/bash
FILE="app/src/main/java/com/example/MainActivity.kt"

sed -i '/icon = Icons.Default.Person,/,/}/d' $FILE

# Also we should probably remove the parameter from the function signature and invocation, but it might not be strictly necessary if we don't use it.
# Let's remove the invocation just in case.
sed -i '/BottomSheetActionItem(/ {
    N
    /title = "Go to Artist",/ {
        d
    }
}' $FILE

