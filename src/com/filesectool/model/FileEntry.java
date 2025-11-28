package com.filesectool.model;

import java.io.File;
import java.util.Objects;

public class FileEntry {
    private final File file;

    public FileEntry(File file) {
        this.file = file;
    }

    public File getFile() { return file; }

    @Override
    public String toString() {
        return file.getAbsolutePath();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FileEntry)) return false;
        FileEntry that = (FileEntry) o;
        return Objects.equals(file.getAbsolutePath(), that.file.getAbsolutePath());
    }

    @Override
    public int hashCode() {
        return Objects.hash(file.getAbsolutePath());
    }
}
