package com.polspeak.ai.quality.domain;

import com.polspeak.ai.module.domain.CefrLevel;

/**
 * The estimated level of a text and the numbers it comes from.
 *
 * @param score 1 stands for A1 and 6 for C2
 * @param meanLevel mean level of the listed words
 * @param sentenceLength natural logarithm of the mean number of words in a sentence
 * @param unlistedShare share of the words, names aside, that are in no list
 */
public record LevelEstimate(
    double score, double meanLevel, double sentenceLength, double unlistedShare, CefrLevel level) {}
