package com.polspeak.ai.quality.domain;

/** Why a draft did not pass, in words for a teacher. */
public record Rejection(CheckKind check, String reason) {}
