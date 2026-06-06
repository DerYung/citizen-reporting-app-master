package com.example.reportly.utils;

/**
 * Utility class for fuzzy string matching.
 * Uses Levenshtein distance to find approximate matches.
 */
public class FuzzySearch {

    /**
     * Calculate the Levenshtein distance between two strings.
     * Lower distance = more similar strings.
     */
    public static int levenshteinDistance(String s1, String s2) {
        if (s1 == null) s1 = "";
        if (s2 == null) s2 = "";
        
        s1 = s1.toLowerCase();
        s2 = s2.toLowerCase();

        int[] costs = new int[s2.length() + 1];
        for (int i = 0; i <= s1.length(); i++) {
            int lastValue = i;
            for (int j = 0; j <= s2.length(); j++) {
                if (i == 0) {
                    costs[j] = j;
                } else if (j > 0) {
                    int newValue = costs[j - 1];
                    if (s1.charAt(i - 1) != s2.charAt(j - 1)) {
                        newValue = Math.min(Math.min(newValue, lastValue), costs[j]) + 1;
                    }
                    costs[j - 1] = lastValue;
                    lastValue = newValue;
                }
            }
            if (i > 0) costs[s2.length()] = lastValue;
        }
        return costs[s2.length()];
    }

    /**
     * Calculate similarity ratio between 0.0 and 1.0.
     * 1.0 = exact match, 0.0 = completely different.
     */
    public static double similarity(String s1, String s2) {
        if (s1 == null || s2 == null) return 0.0;
        if (s1.isEmpty() && s2.isEmpty()) return 1.0;
        
        int maxLength = Math.max(s1.length(), s2.length());
        if (maxLength == 0) return 1.0;
        
        int distance = levenshteinDistance(s1, s2);
        return 1.0 - ((double) distance / maxLength);
    }

    /**
     * Check if query matches target with fuzzy matching.
     * Returns true if:
     * - Target contains the query (substring match), OR
     * - Any word in target is similar to query (similarity > threshold)
     * 
     * @param query The search query
     * @param target The target string to search in
     * @param threshold Minimum similarity (0.0 to 1.0), recommended: 0.6-0.8
     */
    public static boolean fuzzyMatch(String query, String target, double threshold) {
        if (query == null || query.isEmpty()) return true;
        if (target == null || target.isEmpty()) return false;

        String lowerQuery = query.toLowerCase().trim();
        String lowerTarget = target.toLowerCase();

        // 1. Exact substring match (fastest)
        if (lowerTarget.contains(lowerQuery)) {
            return true;
        }

        // 2. Word-level fuzzy match
        String[] targetWords = lowerTarget.split("\\s+");
        for (String word : targetWords) {
            if (similarity(lowerQuery, word) >= threshold) {
                return true;
            }
        }

        // 3. Check if query words match any target words
        String[] queryWords = lowerQuery.split("\\s+");
        for (String queryWord : queryWords) {
            for (String targetWord : targetWords) {
                if (similarity(queryWord, targetWord) >= threshold) {
                    return true;
                }
            }
        }

        return false;
    }

    /**
     * Check if query matches target with default threshold of 0.7.
     */
    public static boolean fuzzyMatch(String query, String target) {
        return fuzzyMatch(query, target, 0.7);
    }
}
