package ru.urlshortener.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CommandRegistryTest {

  private static Command command(String name, String... aliases) {
    return new Command() {
      @Override
      public String name() {
        return name;
      }

      @Override
      public List<String> aliases() {
        return List.of(aliases);
      }

      @Override
      public String usage() {
        return name;
      }

      @Override
      public String summary() {
        return name;
      }

      @Override
      public void execute(List<String> args, CliContext context) {}
    };
  }

  private final CommandRegistry registry =
      new CommandRegistry()
          .registerAll(List.of(command("create", "new"), command("delete", "rm"), command("list")));

  @Test
  void findsByNameAndAliasCaseInsensitive() {
    assertThat(registry.find("CREATE")).map(Command::name).contains("create");
    assertThat(registry.find("rm")).map(Command::name).contains("delete");
    assertThat(registry.find("unknown")).isEmpty();
    assertThat(registry.all())
        .extracting(Command::name)
        .containsExactly("create", "delete", "list");
  }

  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource({"crate, create", "craete, create", "delte, delete", "lst, list", "nwe, create"})
  void suggestsClosestCommand(String typo, String expected) {
    assertThat(registry.suggest(typo)).contains(expected);
  }

  @Test
  void doesNotSuggestUnrelatedWords() {
    assertThat(registry.suggest("weather")).isEmpty();
  }

  @Test
  void rejectsDuplicateNames() {
    assertThatThrownBy(() -> registry.register(command("ls", "list")))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void computesEditDistance() {
    assertThat(CommandRegistry.distance("kitten", "sitting")).isEqualTo(3);
    assertThat(CommandRegistry.distance("", "abc")).isEqualTo(3);
    assertThat(CommandRegistry.distance("same", "same")).isZero();
  }
}
