#!/bin/bash
FILE="app/src/main/java/com/example/MainActivity.kt"

# Remove the line with .clip(RoundedCornerShape(4.dp))
sed -i '/\.clip(RoundedCornerShape(4\.dp))/d' $FILE

# Remove the clickable for viewModel.selectArtistForDetail(activeSong.artist)
sed -i '/\.clickable {/ {
    N
    /viewModel\.selectArtistForDetail(activeSong\.artist)/ {
        N
        d
    }
}' $FILE

