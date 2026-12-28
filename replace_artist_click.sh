#!/bin/bash
FILE="app/src/main/java/com/example/MainActivity.kt"

# Remove the line with val onArtistClickMemoized = ...
sed -i '/val onArtistClickMemoized = remember(song) { { viewModel.selectArtistForDetail(song.artist) } }/d' $FILE

# Remove the onArtistClick = onArtistClickMemoized argument
sed -i '/onArtistClick = onArtistClickMemoized/d' $FILE

