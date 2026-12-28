#!/bin/bash
FILE="app/src/main/java/com/example/MainActivity.kt"

# Remove onNavigateToArtist: (String) -> Unit,
sed -i '/onNavigateToArtist: (String) -> Unit,/d' $FILE

# Remove onNavigateToArtist = { artistName ->
# viewModel.selectArtistForDetail(artistName)
# },
sed -i '/onNavigateToArtist = { artistName ->/ {
    N
    /viewModel.selectArtistForDetail(artistName)/ {
        N
        d
    }
}' $FILE

