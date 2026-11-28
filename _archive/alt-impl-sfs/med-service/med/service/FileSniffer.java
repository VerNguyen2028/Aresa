package com.aresa.med.service;

import com.aresa.med.domain.FileType;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

/** Xác định loại thật từ nội dung (MIME client gửi không đáng tin). */
public final class FileSniffer {
    private FileSniffer() {}

    public static Optional<FileType> sniff(Path path) throws IOException {
        byte[] h = new byte[16];
        int n;
        try (InputStream in = Files.newInputStream(path)) {
            n = in.readNBytes(h, 0, h.length);
        }
        if (n >= 5 && h[0] == '%' && h[1] == 'P' && h[2] == 'D' && h[3] == 'F' && h[4] == '-') return Optional.of(FileType.PDF);
        if (n >= 8 && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G') return Optional.of(FileType.PNG);
        if (n >= 3 && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) return Optional.of(FileType.JPG);
        if (n >= 6 && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8') return Optional.of(FileType.GIF);
        if (n >= 12 && h[4] == 'f' && h[5] == 't' && h[6] == 'y' && h[7] == 'p') return Optional.of(FileType.MP4);
        if (n >= 4 && h[0] == 'P' && h[1] == 'K' && h[2] == 3 && h[3] == 4) {
            try (ZipFile z = new ZipFile(path.toFile())) {
                if (z.getEntry("word/document.xml") != null) return Optional.of(FileType.DOCX);
                if (z.getEntry("xl/workbook.xml") != null) return Optional.of(FileType.XLSX);
            } catch (ZipException e) {
                return Optional.empty();
            }
            return Optional.empty();
        }
        if (isUtf8Text(path)) return Optional.of(FileType.TEXT);
        return Optional.empty();
    }

    private static boolean isUtf8Text(Path path) throws IOException {
        try (Reader r = new InputStreamReader(Files.newInputStream(path),
                StandardCharsets.UTF_8.newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT))) {
            char[] buf = new char[8192];
            int n;
            while ((n = r.read(buf)) != -1) {
                for (int i = 0; i < n; i++) if (buf[i] == '\u0000') return false;
            }
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    /** Heuristic: >1 Graphic Control Extension (0x21 0xF9 0x04) => GIF động. */
    public static boolean isAnimatedGif(Path path) throws IOException {
        byte[] d = Files.readAllBytes(path);
        int frames = 0;
        for (int i = 0; i + 2 < d.length; i++) {
            if (d[i] == 0x21 && (d[i + 1] & 0xFF) == 0xF9 && d[i + 2] == 0x04) frames++;
        }
        return frames > 1;
    }
}
