package com.polspeak.content.search.domain;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

/**
 * Shortens a set to a signature of fixed size. The share of equal places in two signatures is an
 * estimate of the similarity of the two sets.
 */
final class MinHash {

  /** One hash function {@code (a * x + b) mod p}. */
  record Function(long a, long b) {}

  /** The smallest prime above 2^32. With factors below 2^31, no product exceeds a long. */
  static final long PRIME = 4_294_967_311L;

  private static final int LARGEST_FACTOR = Integer.MAX_VALUE;

  private final List<Function> functions;
  private final long prime;

  MinHash(List<Function> functions, long prime) {
    this.functions = List.copyOf(functions);
    this.prime = prime;
  }

  /** The same seed gives the same functions, so that all copies of the service agree. */
  static MinHash of(int size, long seed) {
    var random = new Random(seed);
    return new MinHash(
        Stream.generate(() ->
                new Function(random.nextInt(1, LARGEST_FACTOR), random.nextInt(0, LARGEST_FACTOR)))
            .limit(size)
            .toList(),
        PRIME);
  }

  long[] signature(Collection<String> shingles) {
    return signature(
        shingles.stream().mapToLong(s -> Integer.toUnsignedLong(s.hashCode())).toArray());
  }

  /** The smallest value of each function over all members. */
  long[] signature(long[] members) {
    long[] signature = new long[functions.size()];
    Arrays.fill(signature, Long.MAX_VALUE);
    for (long member : members) {
      for (int i = 0; i < signature.length; i++) {
        Function f = functions.get(i);
        signature[i] = Math.min(signature[i], (f.a() * member + f.b()) % prime);
      }
    }
    return signature;
  }

  static double estimate(long[] one, long[] other) {
    int equal = 0;
    for (int i = 0; i < one.length; i++) {
      if (one[i] == other[i]) {
        equal++;
      }
    }
    return (double) equal / one.length;
  }
}
