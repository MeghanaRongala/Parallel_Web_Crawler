package com.udacity.webcrawler;

import java.util.*;
import java.util.stream.Collectors;

public class WordCounts {

    public static Map<String, Integer> sort(Map<String, Integer> wordCounts, int popularWordCount) {
        return wordCounts.entrySet()
                .stream()
                .sorted(Comparator
                        .comparingInt(Map.Entry<String, Integer>::getValue) // Sort by frequency
                        .reversed()  // Sort in descending order of frequency
                        .thenComparing((entry1, entry2) -> Integer.compare(entry2.getKey().length(), entry1.getKey().length())) // Sort by length (descending)
                        .thenComparing(Map.Entry::getKey)) // Sort alphabetically (ascending)
                .limit(popularWordCount) // Limit to the top N words
                .collect(Collectors.toMap(
                        Map.Entry::getKey, // Key is the word
                        Map.Entry::getValue, // Value is the frequency
                        (e1, e2) -> e1, // In case of duplicates (not necessary in this context)
                        LinkedHashMap::new)); // Use LinkedHashMap to preserve the order
    }
}
