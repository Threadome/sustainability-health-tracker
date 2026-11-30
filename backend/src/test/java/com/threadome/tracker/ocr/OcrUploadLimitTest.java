package com.threadome.tracker.ocr;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

// THREAD-23: a real server (not MockMvc), to check Spring's own 10 MB upload limit answers with our JSON error
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OcrUploadLimitTest {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void uploadOver10Mb_getsFriendly413() {
        byte[] big = new byte[12 * 1024 * 1024];
        System.arraycopy(OcrControllerTest.JPEG, 0, big, 0, OcrControllerTest.JPEG.length);

        ResponseEntity<Map> response = rest.postForEntity("/api/ocr/upload", form(big, "huge.jpg"), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.PAYLOAD_TOO_LARGE);
        assertThat(response.getBody()).containsEntry("error", "Please upload a JPG or PNG photo under 10 MB");
    }

    @Test
    void normalPhoto_isAccepted() {
        ResponseEntity<Map> response = rest.postForEntity("/api/ocr/upload",
                form(OcrControllerTest.PNG, "tag.png"), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).containsEntry("contentType", "image/png");
    }

    private static HttpEntity<MultiValueMap<String, Object>> form(byte[] content, String name) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return name;
            }
        });
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        return new HttpEntity<>(body, headers);
    }
}