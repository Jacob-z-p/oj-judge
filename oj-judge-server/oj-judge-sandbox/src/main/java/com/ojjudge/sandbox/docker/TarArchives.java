package com.ojjudge.sandbox.docker;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;

/**
 * 工作卷归档读写。只接受普通文件，并限制读取字节数。
 *
 * @author jacobzp
 */
public final class TarArchives {

    private TarArchives() {}

    public static InputStream pack(List<TarFile> files) {
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            try (TarArchiveOutputStream tar = new TarArchiveOutputStream(buffer)) {
                tar.setLongFileMode(TarArchiveOutputStream.LONGFILE_POSIX);
                for (TarFile file : files) {
                    byte[] content = file.content();
                    TarArchiveEntry entry = new TarArchiveEntry(file.path());
                    entry.setSize(content.length);
                    entry.setMode(file.mode());
                    entry.setUserId(file.uid());
                    entry.setGroupId(file.gid());
                    tar.putArchiveEntry(entry);
                    tar.write(content);
                    tar.closeArchiveEntry();
                }
            }
            return new ByteArrayInputStream(buffer.toByteArray());
        } catch (IOException ex) {
            throw new IllegalStateException("failed to pack tar", ex);
        }
    }

    public static byte[] readFirstRegularFile(InputStream tarStream, int maxBytes)
            throws IOException {
        try (TarArchiveInputStream tar = new TarArchiveInputStream(tarStream)) {
            TarArchiveEntry entry;
            while ((entry = tar.getNextTarEntry()) != null) {
                if (!entry.isFile() || entry.isSymbolicLink()) {
                    continue;
                }
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int total = 0;
                int n;
                while ((n = tar.read(buf)) >= 0) {
                    int allowed = Math.min(n, Math.max(0, maxBytes - total));
                    if (allowed > 0) {
                        out.write(buf, 0, allowed);
                    }
                    total += n;
                    if (total > maxBytes) {
                        break;
                    }
                }
                return out.toByteArray();
            }
        }
        return new byte[0];
    }

    public static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    public static List<TarFile> files() {
        return new ArrayList<>();
    }

    public record TarFile(String path, byte[] content, int mode, int uid, int gid) {}
}
