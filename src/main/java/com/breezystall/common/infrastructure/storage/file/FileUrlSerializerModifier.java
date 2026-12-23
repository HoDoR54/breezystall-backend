package com.breezystall.common.infrastructure.storage.file;

import com.fasterxml.jackson.databind.BeanDescription;
import com.fasterxml.jackson.databind.SerializationConfig;
import com.fasterxml.jackson.databind.introspect.AnnotatedMember;
import com.fasterxml.jackson.databind.introspect.BeanPropertyDefinition;
import com.fasterxml.jackson.databind.ser.BeanPropertyWriter;
import com.fasterxml.jackson.databind.ser.BeanSerializerModifier;
import com.fasterxml.jackson.databind.util.NameTransformer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rewrites {@link FileUrl}-annotated properties so responses expose an access
 * URL field instead of the stored object key.
 */
public class FileUrlSerializerModifier extends BeanSerializerModifier {

    private final FileUrlResolver fileUrlResolver;

    public FileUrlSerializerModifier(FileUrlResolver fileUrlResolver) {
        this.fileUrlResolver = fileUrlResolver;
    }

    @Override
    public List<BeanPropertyWriter> changeProperties(
            SerializationConfig config,
            BeanDescription beanDescription,
            List<BeanPropertyWriter> beanProperties
    ) {
        Map<String, FileUrl> fileUrlAnnotations = fileUrlAnnotations(beanDescription);
        List<BeanPropertyWriter> properties = new ArrayList<>(beanProperties.size());

        for (BeanPropertyWriter property : beanProperties) {
            FileUrl annotation = fileUrlAnnotations.get(property.getName());
            if (annotation == null) {
                properties.add(property);
                continue;
            }

            String originalName = property.getName();
            String outputName = outputName(annotation, originalName);
            BeanPropertyWriter renamed = property.rename(
                    new PropertyRenameTransformer(originalName, outputName));
            renamed.assignSerializer(new FileUrlSerializer(fileUrlResolver));
            properties.add(renamed);
        }

        return properties;
    }

    private Map<String, FileUrl> fileUrlAnnotations(BeanDescription beanDescription) {
        Map<String, FileUrl> annotations = new HashMap<>();

        for (BeanPropertyDefinition property : beanDescription.findProperties()) {
            FileUrl annotation = findFileUrl(property);
            if (annotation == null) {
                continue;
            }

            if (property.getName() != null) {
                annotations.put(property.getName(), annotation);
            }
            if (property.getInternalName() != null) {
                annotations.put(property.getInternalName(), annotation);
            }
        }

        return annotations;
    }

    private FileUrl findFileUrl(BeanPropertyDefinition property) {
        AnnotatedMember[] members = {
                property.getField(),
                property.getGetter(),
                property.getConstructorParameter(),
                property.getPrimaryMember(),
                property.getAccessor()
        };

        for (AnnotatedMember member : members) {
            if (member == null) {
                continue;
            }
            FileUrl annotation = member.getAnnotation(FileUrl.class);
            if (annotation != null) {
                return annotation;
            }
        }

        return null;
    }

    private String outputName(FileUrl annotation, String propertyName) {
        if (annotation.name() != null && !annotation.name().isBlank()) {
            return annotation.name();
        }
        if (propertyName.endsWith("Key")) {
            return propertyName.substring(0, propertyName.length() - 3) + "Url";
        }
        if (propertyName.endsWith("Url")) {
            return propertyName;
        }
        return propertyName + "Url";
    }

    private static final class PropertyRenameTransformer extends NameTransformer {

        private final String originalName;
        private final String outputName;

        private PropertyRenameTransformer(String originalName, String outputName) {
            this.originalName = originalName;
            this.outputName = outputName;
        }

        @Override
        public String transform(String name) {
            return outputName;
        }

        @Override
        public String reverse(String name) {
            return originalName;
        }
    }
}
