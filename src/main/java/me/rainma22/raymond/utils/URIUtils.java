package me.rainma22.raymond.utils;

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

    public static boolean isAbsoluteURI(String s) {
        try {
            return URI.create(s).isAbsolute();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
    
}
