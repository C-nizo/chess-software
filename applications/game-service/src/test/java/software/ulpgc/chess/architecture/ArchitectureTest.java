package software.ulpgc.chess.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class ArchitectureTest {
    private static final Path CORE = Path.of("src/main/java/software/ulpgc/chess/architecture");

    @Test
    void coreOnlyImportsTheJdkAndItself() throws IOException {
        List<String> imports = importsIn(CORE);
        assertFalse(imports.isEmpty());
        assertEquals(List.of(), imports.stream().filter(this::isExternal).toList());
    }

    @Test
    void modelDoesNotDependOnOtherCorePackages() throws IOException {
        List<String> imports = importsIn(CORE.resolve("model"));
        assertEquals(List.of(), imports.stream()
                .filter(line -> line.contains("software.ulpgc.chess"))
                .filter(line -> !line.contains("software.ulpgc.chess.architecture.model"))
                .toList());
    }

    @Test
    void inputAndOutputAdaptersAreIndependent() throws IOException {
        Path adapters = Path.of("src/main/java/software/ulpgc/chess/infrastructure/adapters");
        assertEquals(List.of(), importsIn(adapters.resolve("in")).stream().filter(line -> line.contains(".out.")).toList());
        assertEquals(List.of(), importsIn(adapters.resolve("out")).stream().filter(line -> line.contains(".in.")).toList());
    }

    @Test
    void gamesAreOnlyBuiltByTheFactoryThatValidatesThem() throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            List<String> builders = files.filter(Files::isRegularFile)
                    .filter(file -> linesOf(file).anyMatch(line -> line.contains("Game.builder(")))
                    .map(file -> file.getFileName().toString())
                    .toList();
            assertEquals(List.of("GameFactory.java"), builders);
        }
    }

    private boolean isExternal(String line) {
        return !line.matches("import (static )?(java|software\\.ulpgc\\.chess\\.architecture)\\..*");
    }

    private List<String> importsIn(Path directory) throws IOException {
        try (Stream<Path> files = Files.walk(directory)) {
            return files.filter(Files::isRegularFile)
                    .flatMap(this::linesOf)
                    .filter(line -> line.startsWith("import "))
                    .toList();
        }
    }

    private Stream<String> linesOf(Path file) {
        try {
            return Files.readAllLines(file).stream();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
