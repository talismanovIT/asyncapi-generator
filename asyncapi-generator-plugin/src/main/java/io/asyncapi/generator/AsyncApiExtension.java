package io.asyncapi.generator;

import org.gradle.api.Project;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;

import javax.inject.Inject;

/**
 * DSL extension that configures the AsyncAPI code generator.
 *
 * <pre>
 * asyncApi {
 *     inputFile        = file("src/main/resources/asyncapi.yaml")
 *     basePackage      = "com.example.asyncapi"
 *     generateKafkaConfig = true
 *     useLombok        = true
 * }
 * </pre>
 */
public abstract class AsyncApiExtension {

    /**
     * Constructs the extension with sensible defaults derived from the project.
     *
     * @param project the Gradle project this extension is applied to
     */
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

    /**
     * Path to the AsyncAPI spec file (YAML or JSON, AsyncAPI 3.x format).
     * Defaults to {@code src/main/resources/asyncapi.yaml}.
     *
     * @return file property pointing to the spec
     */
    public abstract RegularFileProperty getInputFile();

    /**
     * Base Java package for all generated sources.
     * Defaults to {@code <project.group>.asyncapi}, or {@code com.example.asyncapi}
     * if the project group is not set.
     *
     * @return string property for the base package
     */
    public abstract Property<String> getBasePackage();

    /**
     * Whether to generate a {@code AsyncApiKafkaConfig} Spring {@code @Configuration} bean
     * with pre-configured producer/consumer factories.
     * Defaults to {@code true}.
     *
     * @return boolean property
     */
    public abstract Property<Boolean> getGenerateKafkaConfig();

    /**
     * Whether to annotate generated model classes with Lombok
     * ({@code @Data}, {@code @Builder}, {@code @NoArgsConstructor}, {@code @AllArgsConstructor}).
     * When {@code false}, plain getters and setters are generated instead.
     * Defaults to {@code true}.
     *
     * @return boolean property
     */
    public abstract Property<Boolean> getUseLombok();
}
