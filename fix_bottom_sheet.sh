#!/bin/bash
FILE="app/src/main/java/com/example/MainActivity.kt"

sed -i 's/                            title = if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs",/                        BottomSheetActionItem(\n                            icon = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,\n                            title = if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs",/g' $FILE

