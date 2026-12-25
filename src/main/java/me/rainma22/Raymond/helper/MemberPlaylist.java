package me.rainma22.Raymond.helper;


import me.rainma22.Raymond.extraction.Playlist;
import net.dv8tion.jda.api.entities.Member;

public record MemberPlaylist(Member member, Playlist playlist) {
    
}
