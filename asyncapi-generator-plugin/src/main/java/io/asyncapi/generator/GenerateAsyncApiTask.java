package io.asyncapi.generator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import io.asyncapi.generator.codegen.CodeGenerator;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.CacheableTask;
import org.gradle.api.tasks.Input;
import org.gradle.api.tasks.InputFile;
import org.gradle.api.tasks.OutputDirectory;
import org.gradle.api.tasks.PathSensitive;
import org.gradle.api.tasks.PathSensitivity;
import org.gradle.api.tasks.TaskAction;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;

/**
 * Gradle task that parses an AsyncAPI 3.x specification and generates
 * Spring Kafka consumer and producer Java source files.
 *
 * <p>This task is incremental: it is UP-TO-DATE when neither the spec file
 * nor any input properties have changed since the last build.
 */
@CacheableTask
public abstract class GenerateAsyncApiTask extends DefaultTask {

    /**
     * The AsyncAPI spec file to parse (YAML or JSON).
     *
     * @return file property for the spec
     */
    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getInputFile();

    /**
     * Directory where generated Java source files will be written.
     * Defaults to {@code build/generated/sources/asyncapi/main/java}.
     *
     * @return directory property for generated sources
     */
    @OutputDirectory
    public abstract DirectoryProperty getOutputDir();

    /**
     * Base Java package for all generated types.
     *
     * @return string property for the base package
     */
    @Input
    public abstract Property<String> getBasePackage();

    /**
     * Whether to generate a {@code AsyncApiKafkaConfig} Spring configuration bean.
     *
     * @return boolean property
     */
    @Input
    public abstract Property<Boolean> getGenerateKafkaConfig();

    /**
     * Whether to annotate generated model classes with Lombok annotations.
     *
     * @return boolean property
     */
    @Input
    public abstract Property<Boolean> getUseLombok();

    /**
     * Executes code generation: parses the AsyncAPI spec and writes Java sources.
     *
     * @throws IOException if the spec cannot be read or sources cannot be written
     */
    @TaskAction
    public void generate() throws IOException {
        File specFile  = getInputFile().get().getAsFile();
        File outputDir = getOutputDir().get().getAsFile();
        String basePackage   = getBasePackage().get();
        boolean generateConfig = getGenerateKafkaConfig().get();
        boolean useLombok      = getUseLombok().get();

        getLogger().lifecycle("AsyncAPI Generator: parsing {}", specFile.getName());

        // Parse YAML/JSON → raw Map (pure JVM, no npm/pip)
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        @SuppressWarnings("unchecked")
        Map<String, Object> rawDoc = mapper.readValue(specFile, Map.class);

        // Clean output directory for incremental correctness
        if (outputDir.exists()) {
            deleteRecursively(outputDir.toPath());
        }
        if (!outputDir.mkdirs() && !outputDir.exists()) {
            throw new IOException("Cannot create output directory: " + outputDir);
        }

        // Generate code
        CodeGenerator generator = new CodeGenerator(rawDoc, basePackage, outputDir, generateConfig, useLombok);
        int count = generator.generate();

        getLogger().lifecycle("AsyncAPI Generator: generated {} file(s) into {}", count, outputDir.getPath());
    }

    /**
     * Deletes a directory tree recursively using {@link Files#delete} so that
     * any failure is reported as an {@link IOException} rather than silently ignored.
     */
    private static void deleteRecursively(Path root) throws IOException {
        if (!Files.exists(root)) return;
        try (var stream = Files.walk(root)) {
            // Delete deepest entries first
            stream.sorted(Comparator.reverseOrder())
                  .forEach(path -> {
                      try {
                          Files.delete(path);
                      } catch (IOException e) {
                          throw new RuntimeException("Failed to delete " + path, e);
                      }
                  });
        }
    }
}
