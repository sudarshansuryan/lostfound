package com.lostfound.model;

/** Result of AI matching: the item and how well it matches (0-100). */
public record MatchResult(Item item, int score, String reason) {
}
