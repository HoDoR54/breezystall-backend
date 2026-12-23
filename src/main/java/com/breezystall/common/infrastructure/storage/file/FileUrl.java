package com.breezystall.common.infrastructure.storage.file;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a response DTO field that contains an object-storage key. Jackson
 * serializes it as an access URL instead of exposing the stored key.
 *
 * <p>By convention {@code imageKey} is written as {@code imageUrl}. Use
 * {@link #name()} when a different output name is required.
 */
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface FileUrl {

    /**
     * Serialized property name. When blank, a trailing {@code Key} is replaced
     * with {@code Url} ({@code imageKey -> imageUrl}); other names get
     * {@code Url} appended.
     */
    String name() default "";
}
