package me.rainma22.raymond.helper;


import me.rainma22.raymond.extraction.Playlist;
import net.dv8tion.jda.api.entities.Member;

public record MemberPlaylist(Member member, Playlist playlist) {
    
}
