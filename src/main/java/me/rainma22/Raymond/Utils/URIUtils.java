package me.rainma22.Raymond.Utils;

import java.net.URI;

public class URIUtils {

    public static boolean isURIValid(String s){
        try {
            URI.create(s);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
    
}
