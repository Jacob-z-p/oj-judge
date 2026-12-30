package com.ojjudge.sandbox.docker;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.github.dockerjava.api.model.VolumeOptions;

/**
 * 为 docker-java 3.7.1 补上卷子路径。{@code NoCopy} 仍由父类字段序列化。
 *
 * @author jacobzp
 */
public final class SubpathVolumeOptions extends VolumeOptions {

    @JsonProperty("Subpath")
    private final String subpath;

    public SubpathVolumeOptions(String subpath) {
        this.subpath = subpath;
        withNoCopy(true);
    }

    public String getSubpath() {
        return subpath;
    }
}
