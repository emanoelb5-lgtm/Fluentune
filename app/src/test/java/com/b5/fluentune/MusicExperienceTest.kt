package com.b5.fluentune

import org.junit.Assert.*
import org.junit.Test

class MusicExperienceTest{
    @Test fun sharedLinksAreValidated(){
        assertEquals("6k8cpUkKK4c",YouTubeIntegration.sharedId("Count on Me\nhttps://youtu.be/6k8cpUkKK4c?si=example"))
        assertEquals("6k8cpUkKK4c",YouTubeIntegration.sharedId("https://www.youtube.com/watch?v=6k8cpUkKK4c"))
        assertEquals("6k8cpUkKK4c",YouTubeIntegration.sharedId("https://music.youtube.com/watch?v=6k8cpUkKK4c"))
        assertNull(YouTubeIntegration.sharedId("https://youtube.com.evil.example/watch?v=6k8cpUkKK4c"))
        assertNull(YouTubeIntegration.sharedId("https://example.com/6k8cpUkKK4c"))
    }
    @Test fun metadataIsOnlyASuggestion(){
        val info=YouTubeIntegration.songHint("Example Artist - Example Song (Official Music Video)","A channel")
        assertEquals("Example Song",info.songTitle)
        assertEquals("Example Artist",info.artistHint)
        assertEquals("",YouTubeIntegration.songHint("Example Song","Unknown channel").artistHint)
        assertTrue(YouTubeIntegration.searchUrl("rock & roll").endsWith("rock+%26+roll"))
    }
    @Test fun preferenceChangesRanking(){
        val starting=SongCatalog.songs
        val target=starting.first{it.artist=="Adele"}
        val taste=MusicTaste(artists=setOf("adele"),completed=true)
        assertEquals(target,MusicPreferences.order(starting,taste,"A0").first())
        val reggae=MusicPreferences.order(starting,MusicTaste(genres=setOf("Reggae")),"B1").first()
        assertEquals("Reggae",reggae.genre)
        assertEquals(reggae,MusicPreferences.order(starting,taste.copy(favoriteVideoIds=setOf(reggae.videoId)),"A0").first())
        assertTrue(MusicPreferences.matchesGenre("Folk / acústico","Rock acústico"))
        assertTrue(MusicPreferences.matchesGenre("Soul / R&B","Soul / balada"))
    }
    @Test fun errorsGiveAccurateActions(){
        assertFalse(PlayerDiagnostics.shouldRetry(101))
        assertFalse(PlayerDiagnostics.shouldRetry(150))
        assertTrue(PlayerDiagnostics.shouldRetry(153))
        assertTrue(PlayerDiagnostics.shouldRetry(-1))
        assertTrue(PlayerDiagnostics.message(101).contains("outra versão"))
    }
}
