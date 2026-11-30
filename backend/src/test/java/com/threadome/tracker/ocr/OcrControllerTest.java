package com.threadome.tracker.ocr;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

// THREAD-23: POST /api/ocr/upload
@SpringBootTest
@AutoConfigureMockMvc
class OcrControllerTest {

    // The first bytes of real JPG and PNG files, followed by some filler
    static final byte[] JPEG = bytes(0xFF, 0xD8, 0xFF, 0xE0, 0x00, 0x10, 'J', 'F', 'I', 'F', 0x00);
    static final byte[] PNG = bytes(0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0x00, 0x00, 0x00, 0x0D);

    @Autowired
    private MockMvc mockMvc;

    @Test
    void jpgPhoto_isAccepted() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "tag.jpg", "image/jpeg", JPEG);

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value("tag.jpg"))
                .andExpect(jsonPath("$.contentType").value("image/jpeg"))
                .andExpect(jsonPath("$.sizeBytes").value(JPEG.length))
                .andExpect(jsonPath("$.message").value("Photo received"));
    }

    @Test
    void pngPhoto_isAccepted() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "tag.png", "image/png", PNG);

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.contentType").value("image/png"));
    }

    @Test
    void textFile_isRejectedWithFriendlyMessage() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "45% COTTON".getBytes());

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Please upload a JPG or PNG photo under 10 MB"))
                .andExpect(jsonPath("$.details[0]").value("That file isn't a JPG or PNG image."));
    }

    @Test
    void pdfRenamedToJpg_isRejected() throws Exception {
        // The name and claimed type say JPG, but the bytes are a PDF
        MockMultipartFile file = new MockMultipartFile("file", "tag.jpg", "image/jpeg", "%PDF-1.7 ...".getBytes());

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value("That file isn't a JPG or PNG image."));
    }

    @Test
    void otherImageType_isRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "tag.gif", "image/gif", "GIF89a....".getBytes());

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Please upload a JPG or PNG photo under 10 MB"));
    }

    @Test
    void emptyFile_isRejected() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "tag.jpg", "image/jpeg", new byte[0]);

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[0]").value("The file is empty."));
    }

    @Test
    void photoOver10Mb_isRejectedWith413() throws Exception {
        byte[] big = new byte[(int) TagPhotoValidator.MAX_BYTES + 1];
        System.arraycopy(JPEG, 0, big, 0, JPEG.length);
        MockMultipartFile file = new MockMultipartFile("file", "huge.jpg", "image/jpeg", big);

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.error").value("Please upload a JPG or PNG photo under 10 MB"))
                .andExpect(jsonPath("$.details[0]").value("The photo is bigger than 10 MB."));
    }

    @Test
    void photoOfExactly10Mb_isAccepted() throws Exception {
        byte[] max = new byte[(int) TagPhotoValidator.MAX_BYTES];
        System.arraycopy(PNG, 0, max, 0, PNG.length);
        MockMultipartFile file = new MockMultipartFile("file", "max.png", "image/png", max);

        mockMvc.perform(multipart("/api/ocr/upload").file(file))
                .andExpect(status().isOk());
    }

    @Test
    void missingFileField_isRejected() throws Exception {
        MockMultipartFile wrongField = new MockMultipartFile("photo", "tag.jpg", "image/jpeg", JPEG);

        mockMvc.perform(multipart("/api/ocr/upload").file(wrongField))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("No file was sent"));
    }

    static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }
}