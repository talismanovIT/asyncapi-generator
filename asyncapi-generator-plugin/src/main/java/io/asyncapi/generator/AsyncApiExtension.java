package io.asyncapi.generator;

import org.gradle.api.Project;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

import javax.inject.Inject;

/**
 * DSL extension:
 *
 * asyncApi {
 *     inputFile = file("src/main/resources/asyncapi.yaml")
 *     basePackage = "com.example.asyncapi"
 *     generateKafkaConfig = true
 *     useLombok = true
 * }
 */
public abstract class AsyncApiExtension {

    @Inject
    public AsyncApiExtension(Project project) {
        getInputFile().convention(
            project.getLayout().getProjectDirectory().file("src/main/resources/asyncapi.yaml")
        );
        getBasePackage().convention(
            project.getGroup().toString().isEmpty()
                ? "com.example.asyncapi"
                : project.getGroup() + ".asyncapi"
        );
        getGenerateKafkaConfig().convention(true);
        getUseLombok().convention(true);
    }

    /** Path to the AsyncAPI spec file (YAML or JSON). */
    public abstract RegularFileProperty getInputFile();

    /** Base Java package for generated sources. */
    public abstract Property<String> getBasePackage();

    /** Whether to generate a KafkaConfig bean class. */
    public abstract Property<Boolean> getGenerateKafkaConfig();

    /** Whether to annotate models with Lombok (@Data, @Builder, etc.). */
    public abstract Property<Boolean> getUseLombok();
}
