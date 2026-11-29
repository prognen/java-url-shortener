package ru.urlshortener.infrastructure.generator;

import java.security.SecureRandom;
import java.util.Objects;
import java.util.random.RandomGenerator;
import ru.urlshortener.application.port.ShortCodeGenerator;

public final class RandomCodeGenerator implements ShortCodeGenerator {

  static final String ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz";
  public static final int MIN_LENGTH = 4;
  public static final int MAX_LENGTH = 32;

  private final int length;
  private final RandomGenerator random;

  public RandomCodeGenerator(int length) {
    this(length, new SecureRandom());
  }

  public RandomCodeGenerator(int length, RandomGenerator random) {
    if (length < MIN_LENGTH || length > MAX_LENGTH) {
      throw new IllegalArgumentException(
          "code length must be in [" + MIN_LENGTH + ", " + MAX_LENGTH + "]");
    }
    this.length = length;
    this.random = Objects.requireNonNull(random, "random");
  }

  @Override
  public String generate() {
    char[] code = new char[length];
    for (int i = 0; i < length; i++) {
      code[i] = ALPHABET.charAt(random.nextInt(ALPHABET.length()));
    }
    return new String(code);
  }
}
