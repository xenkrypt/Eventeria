package com.eventeria.events;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eventeria.IntegrationTest;
import com.eventeria.auth.entity.Role;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

class PosterUploadIntegrationTest extends IntegrationTest {

    private static final byte[] PNG = {
        (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D, 'I', 'H', 'D', 'R'
    };

    private ResultActions upload(String token, MockMultipartFile file) throws Exception {
        var request = multipart("/api/uploads/posters").file(file);
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        return mvc.perform(request);
    }

    @Test
    void organizerUploadsPngAndItIsServedBack() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        String url = read(upload(organizer.token(), new MockMultipartFile("file", "poster.png", "image/png", PNG))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.url").value(startsWith("/uploads/posters/")))
                .andExpect(jsonPath("$.url").value(endsWith(".png")))).get("url").asText();

        byte[] served = mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(served).isEqualTo(PNG);
    }

    @Test
    void rejectsNonImageContentEvenWhenNamedAsImage() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);

        upload(organizer.token(), new MockMultipartFile("file", "poster.png", "image/png", "not an image".getBytes()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Only JPEG, PNG or WebP images are allowed"));
    }

    @Test
    void rejectsFilesOverFiveMegabytes() throws Exception {
        TestUser organizer = register(Role.ORGANIZER);
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);

        upload(organizer.token(), new MockMultipartFile("file", "big.png", "image/png", big))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.status").value(413));
    }

    @Test
    void uploadRequiresAuthentication() throws Exception {
        upload(null, new MockMultipartFile("file", "poster.png", "image/png", PNG))
                .andExpect(status().isUnauthorized());
    }
}
