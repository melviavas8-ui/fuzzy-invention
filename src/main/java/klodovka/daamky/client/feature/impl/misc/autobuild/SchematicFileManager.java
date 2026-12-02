package klodovka.daamky.client.feature.impl.misc.autobuild;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import klodovka.daamky.client.lang.Language;
import klodovka.daamky.client.util.IMinecraft;

public final class SchematicFileManager implements IMinecraft {
    private static final Logger LOGGER = LoggerFactory.getLogger(SchematicFileManager.class);
    private final Path schematicsDir = mc.gameDirectory.toPath().resolve("schematics");
    private Path cachedPath;
    private long cachedModified;
    private ISchematic cachedSchematic;

    public Path getSchematicsDir() {
        try {
            Files.createDirectories(this.schematicsDir);
        } catch (IOException ioException) {
            LOGGER.warn("Failed to create schematics folder {}", this.schematicsDir, ioException);
        }

        return this.schematicsDir;
    }

    public List<String> listSchematics() {
        List<String> strings = new ArrayList<>();

        try (Stream<Path> stream = Files.list(this.getSchematicsDir())) {
            stream.filter(path -> Files.isRegularFile(path) && isSupportedFile(path)).forEach(path2 -> strings.add(path2.getFileName().toString()));
        } catch (IOException ioException) {
            LOGGER.warn("Failed to list schematics in {}", this.schematicsDir, ioException);
        }

        strings.sort(String.CASE_INSENSITIVE_ORDER);
        return strings;
    }

    public CompletableFuture<ISchematic> loadSchematic(Path path) {
        CompletableFuture<ISchematic> completableFuture = new CompletableFuture<>();
        if (!Files.isRegularFile(path)) {
            completableFuture.completeExceptionally(new IOException(String.format(Language.translate("autobuild.error.notFound"), path.getFileName())));
        } else {
            completableFuture.completeExceptionally(new IOException(String.format(Language.translate("autobuild.error.format"), path.getFileName())));
        }
        return completableFuture;
    }

    public List<String> importSchematics(List<Path> paths) {
        List<String> imported = new ArrayList<>();
        Path targetDir = this.getSchematicsDir();
        for (Path path : paths) {
            if (Files.isRegularFile(path) && isSupportedFile(path)) {
                String fileName = path.getFileName().toString();
                Path destination = targetDir.resolve(fileName);
                try {
                    Files.copy(path, destination, StandardCopyOption.REPLACE_EXISTING);
                    imported.add(fileName);
                } catch (IOException e) {
                    LOGGER.warn("Failed to import schematic {}", path, e);
                }
            }
        }
        return imported;
    }

    private static boolean isSupportedFile(Path path) {
        String string = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return string.endsWith(".schematic") || string.endsWith(".schem") || string.endsWith(".nbt") || string.endsWith(".litematic");
    }
}
