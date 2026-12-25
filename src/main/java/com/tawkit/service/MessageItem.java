package com.tawkit.service;

/** Message affiché dans le bandeau (provisoire, avant le vrai modèle Message). */
public record MessageItem(String type, String text, String source) {
}