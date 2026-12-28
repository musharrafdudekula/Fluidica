#!/bin/bash
FILE="app/src/main/java/com/example/MainActivity.kt"

# Delete lines 6302 to 6310
sed -i '6302,6310d' $FILE

# Insert the clean code at line 6302
sed -i '6301a \
                        BottomSheetActionItem(\
                            icon = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,\
                            title = if (isLiked) "Remove from Liked Songs" else "Add to Liked Songs",\
                            tint = if (isLiked) Color(0xFF1DB954) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),\
                            onClick = {\
                                viewModel.toggleFavorite(song.id)\
                                onDismiss()\
                            }\
                        )
' $FILE

