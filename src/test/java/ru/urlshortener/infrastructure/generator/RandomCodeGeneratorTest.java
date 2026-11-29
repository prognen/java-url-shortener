package ru.urlshortener.infrastructure.generator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RandomCodeGeneratorTest {

  @ParameterizedTest
  @ValueSource(ints = {4, 7, 32})
  void generatesBase62CodesOfConfiguredLength(int length) {
    RandomCodeGenerator generator = new RandomCodeGenerator(length);

    for (int i = 0; i < 100; i++) {
      assertThat(generator.generate()).hasSize(length).matches("[0-9A-Za-z]+");
    }
  }

  @Test
  void producesPracticallyUniqueCodes() {
    RandomCodeGenerator generator = new RandomCodeGenerator(7);
    Set<String> codes = new HashSet<>();

    for (int i = 0; i < 100_000; i++) {
      codes.add(generator.generate());
    }

    assertThat(codes).hasSizeGreaterThan(99_990);
  }

  @Test
  void usesWholeAlphabet() {
    RandomCodeGenerator generator = new RandomCodeGenerator(32, new Random(42));
    Set<Character> seen = new HashSet<>();

    for (int i = 0; i < 200; i++) {
      generator.generate().chars().forEach(c -> seen.add((char) c));
    }

    assertThat(seen).hasSize(RandomCodeGenerator.ALPHABET.length());
  }

  @Test
  void isDeterministicWithSeededRandom() {
    String first = new RandomCodeGenerator(10, new Random(7)).generate();
    String second = new RandomCodeGenerator(10, new Random(7)).generate();

    assertThat(first).isEqualTo(second);
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 3, 33})
  void rejectsUnsupportedLength(int length) {
    assertThatThrownBy(() -> new RandomCodeGenerator(length))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
