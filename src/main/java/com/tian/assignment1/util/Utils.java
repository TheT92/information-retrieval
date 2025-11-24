package com.tian.assignment1.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class Utils {
    public final static String DIVIDER = "********************************************";
    public final static Set<String> STOP_WORDS = new HashSet<>(
            Arrays.asList("i", "you", "they", "we", "it", "is", "are", "am", "was", "were", "in", "on", "and", "or",
                    "not", "at", "of", "to", "by", "for", "with", "the", "this", "that", "these", "those", "a", "can",
                    ",", ".", "!", "?", ";", "[", "]", "(", ")", "'", "/", "-", "*", ":", "'s", "e.g.", "be"));
}