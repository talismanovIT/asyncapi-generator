package io.asyncapi.generator;

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.TaskProvider;

public class AsyncApiGeneratorPlugin implements Plugin<Project> {

    @Override
    public void apply(Project project) {
        // 1. Register DSL extension: asyncApi { ... }
        AsyncApiExtension ext = project.getExtensions()
                .create("asyncApi", AsyncApiExtension.class, project);

        // 2. Register the generation task
        TaskProvider<GenerateAsyncApiTask> genTask = project.getTasks()
                .register("generateAsyncApiSources", GenerateAsyncApiTask.class, task -> {
                    task.setGroup("asyncapi");
                    task.setDescription("Generates Spring Kafka sources from AsyncAPI spec");

                    task.getInputFile().convention(ext.getInputFile());
                    task.getOutputDir().convention(
                            project.getLayout().getBuildDirectory()
                                    .dir("generated/sources/asyncapi/main/java")
                    );
                    task.getBasePackage().convention(ext.getBasePackage());
                    task.getGenerateKafkaConfig().convention(ext.getGenerateKafkaConfig());
                    task.getUseLombok().convention(ext.getUseLombok());
                });

        // 3. Wire generated sources into the Java compilation
        project.getPlugins().withId("java", javaPlugin -> {
            JavaPluginExtension javaExt = project.getExtensions()
                    .getByType(JavaPluginExtension.class);
            SourceSet main = javaExt.getSourceSets().getByName(SourceSet.MAIN_SOURCE_SET_NAME);

            // Add generated dir to source set
            main.getJava().srcDir(genTask.map(t -> t.getOutputDir().get().getAsFile()));

            // compileJava depends on our task
            project.getTasks().named("compileJava")
                    .configure(t -> t.dependsOn(genTask));
        });
    }
}
