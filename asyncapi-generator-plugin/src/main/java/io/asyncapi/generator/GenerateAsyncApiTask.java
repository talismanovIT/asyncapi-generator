package io.asyncapi.generator;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import io.asyncapi.generator.codegen.CodeGenerator;
import org.gradle.api.DefaultTask;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.*;

import java.io.File;
import java.util.Map;

@CacheableTask
public abstract class GenerateAsyncApiTask extends DefaultTask {

    @InputFile
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract RegularFileProperty getInputFile();

    @OutputDirectory
    public abstract DirectoryProperty getOutputDir();

    @Input
    public abstract Property<String> getBasePackage();

    @Input
    public abstract Property<Boolean> getGenerateKafkaConfig();

    @Input
    public abstract Property<Boolean> getUseLombok();

    @TaskAction
    public void generate() throws Exception {
        File specFile = getInputFile().get().getAsFile();
        File outputDir = getOutputDir().get().getAsFile();
        String basePackage = getBasePackage().get();
        boolean generateConfig = getGenerateKafkaConfig().get();
        boolean useLombok = getUseLombok().get();

        getLogger().lifecycle("AsyncAPI Generator: parsing {}", specFile.getName());

        // Parse YAML/JSON → raw Map (pure JVM, no npm/pip)
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        @SuppressWarnings("unchecked")
        Map<String, Object> rawDoc = mapper.readValue(specFile, Map.class);

        // Clean output directory for incremental correctness
        if (outputDir.exists()) {
            deleteRecursively(outputDir);
        }
        outputDir.mkdirs();

        // Generate code
        CodeGenerator generator = new CodeGenerator(rawDoc, basePackage, outputDir, generateConfig, useLombok);
        int count = generator.generate();

        getLogger().lifecycle("AsyncAPI Generator: generated {} files into {}",
                count, getProject().relativePath(outputDir));
    }

    private void deleteRecursively(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) deleteRecursively(f);
                else f.delete();
            }
        }
        dir.delete();
    }
}
