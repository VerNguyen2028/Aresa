package com.aresa.feed.adapter.in.web;

import com.aresa.feed.domain.PostImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

final class PostImageUpload {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final long MAX_PIXELS = 24_000_000;

    static PostImage read(MultipartFile file) {
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh vượt quá 5 MB.");
        }
        try {
            byte[] bytes = file.getBytes();
            try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var readers = ImageIO.getImageReaders(stream);
                if (!readers.hasNext()) throw invalid();
                var reader = readers.next();
                try {
                    String contentType = switch (reader.getFormatName().toLowerCase(java.util.Locale.ROOT)) {
                        case "jpeg" -> "image/jpeg";
                        case "png" -> "image/png";
                        default -> throw invalid();
                    };
                    reader.setInput(stream);
                    if ((long) reader.getWidth(0) * reader.getHeight(0) > MAX_PIXELS) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ảnh vượt quá 24 megapixel.");
                    }
                    var parameters = reader.getDefaultReadParam();
                    int stride = Math.max(1, Math.max(reader.getWidth(0), reader.getHeight(0)) / 512);
                    parameters.setSourceSubsampling(stride, stride, 0, 0);
                    reader.read(0, parameters);
                    return new PostImage(contentType, bytes);
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException error) {
            throw invalid();
        }
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vui lòng chọn ảnh JPG hoặc PNG hợp lệ.");
    }
}
